package com.example.autosprucefarmer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * Auto farm mega spruce 2x2, đứng yên 1 chỗ:
 *  vị trí 2x2 do người chơi đặt (phím G) -> trồng 4 sapling -> bón bone meal -> chặt 1 lần -> lặp lại.
 * Nếu AUTO_FIND = true và chưa đặt vị trí thì tự tìm ô trong bán kính RADIUS.
 */
public final class SpruceFarmLogic {
    private static final int RADIUS = 4;
    private static final double REACH = 4.5;
    private static final int CLEAR_HEIGHT = 7;
    private static final int BONE_MEAL_SLOT = 8; // ô hotbar 9 (index 0-8)
    private static final int SAPLING_SLOT = 7;   // ô hotbar 8
    private static final int ACTION_DELAY = 2;
    private static final int CHOP_WAIT = 20;
    private static final boolean LOOK_AT = true;
    private static final boolean AUTO_FIND = false; // true: chưa đặt vị trí thì tự tìm ô trong bán kính

    private BlockPos target; // góc (x nhỏ nhất, z nhỏ nhất) của ô 2x2
    private boolean locked;  // true: vị trí do người chơi đặt, không tự đổi
    private int timer;

    /** Gọi khi bật/tắt: giữ nguyên vị trí đã đặt. */
    public void reset() {
        if (!locked) target = null;
        timer = 0;
    }

    /** Đặt vị trí: nhìn vào mặt trên block đất, ngay điểm giữa 4 block (giao điểm góc) rồi bấm G. */
    public void setPosition(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;

        HitResult hr = mc.hitResult;
        if (!(hr instanceof BlockHitResult bhr) || hr.getType() != HitResult.Type.BLOCK
                || bhr.getDirection() != Direction.UP) {
            msg(mc, "Hãy nhìn vào mặt trên của block đất (giữa 4 block) rồi bấm lại");
            return;
        }

        Vec3 loc = bhr.getLocation();
        // 2x2 có tâm ở điểm lưới gần nhất với chỗ đang nhìn
        BlockPos corner = new BlockPos(
                (int) Math.round(loc.x) - 1,
                bhr.getBlockPos().getY() + 1,
                (int) Math.round(loc.z) - 1);

        String why = check(mc, corner);
        if (why != null) {
            msg(mc, "Không đặt được: " + why);
            return;
        }
        target = corner;
        locked = true;
        timer = 0;
        msg(mc, "Đã đặt vị trí: " + corner.getX() + " " + corner.getY() + " " + corner.getZ());
    }

    public void clearPosition(Minecraft mc) {
        target = null;
        locked = false;
        timer = 0;
        msg(mc, "Đã xóa vị trí đã đặt");
    }

    public void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.screen != null) return;
        if (timer > 0) { timer--; return; }

        // 1) Cây đã mọc -> chặt gốc
        if (target != null) {
            BlockPos log = findBaseLog(mc, target);
            if (log != null) { chop(mc, log); return; }
        }

        // 2) Xác định vị trí trồng
        if (target == null) {
            if (!AUTO_FIND) {
                msg(mc, "Chưa đặt vị trí: nhìn vào giữa 4 block đất rồi bấm G");
                timer = 40;
                return;
            }
            target = findSpot(mc);
            if (target == null) {
                msg(mc, "Không có ô 2x2 hợp lệ trong bán kính " + RADIUS);
                timer = 40;
                return;
            }
        } else {
            String why = check(mc, target);
            if (why != null) {
                if (locked) { // vị trí do người chơi đặt: chỉ báo lý do, không tự đổi chỗ
                    msg(mc, "Vị trí đã đặt: " + why);
                    timer = 40;
                    return;
                }
                target = findSpot(mc);
                if (target == null) { timer = 40; return; }
            }
        }

        // 3) Trồng đủ 4 sapling
        BlockPos empty = firstEmpty(mc, target);
        if (empty != null) { plant(mc, empty); return; }

        // 4) Đủ 4 sapling -> bón bone meal
        if (countSaplings(mc, target) == 4) boneMeal(mc, target);
    }

    // ---------- Hành động ----------

    private void chop(Minecraft mc, BlockPos log) {
        LocalPlayer p = mc.player;
        int axe = findHotbar(p, s -> s.is(ItemTags.AXES));
        if (axe < 0) { fail(mc, "Không có rìu trong hotbar!"); return; }

        p.getInventory().setSelectedSlot(axe);
        if (LOOK_AT) lookAt(p, Vec3.atCenterOf(log));

        // gọi mỗi tick tới khi block vỡ (rìu chặt cả cây nên chỉ cần phá 1 block gốc)
        mc.gameMode.continueDestroyBlock(log, Direction.UP);
        p.swing(InteractionHand.MAIN_HAND);

        if (!mc.level.getBlockState(log).is(Blocks.SPRUCE_LOG)) timer = CHOP_WAIT;
    }

    private void plant(Minecraft mc, BlockPos pos) {
        if (!prepare(mc, Items.SPRUCE_SAPLING, SAPLING_SLOT, "spruce sapling")) return;
        BlockPos ground = pos.below();
        Vec3 hit = new Vec3(ground.getX() + 0.5, ground.getY() + 1.0, ground.getZ() + 0.5);
        use(mc, ground, Direction.UP, hit);
    }

    private void boneMeal(Minecraft mc, BlockPos corner) {
        if (!prepare(mc, Items.BONE_MEAL, BONE_MEAL_SLOT, "bone meal")) return;
        use(mc, corner, Direction.UP, Vec3.atCenterOf(corner));
    }

    private void use(Minecraft mc, BlockPos clicked, Direction side, Vec3 hitPos) {
        if (LOOK_AT) lookAt(mc.player, hitPos);
        BlockHitResult hit = new BlockHitResult(hitPos, side, clicked, false);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        mc.player.swing(InteractionHand.MAIN_HAND);
        timer = ACTION_DELAY;
    }

    // ---------- Hotbar / inventory ----------

    /** Chọn item vào tay; nếu chỉ có trong túi thì nạp vào ô hotbar chỉ định. */
    private boolean prepare(Minecraft mc, Item item, int hotbarSlot, String name) {
        LocalPlayer p = mc.player;

        int h = findHotbar(p, s -> s.is(item));
        if (h >= 0) {
            p.getInventory().setSelectedSlot(h);
            return true;
        }

        Inventory inv = p.getInventory();
        for (int i = 9; i < 36; i++) { // túi chính
            if (inv.getItem(i).is(item)) {
                // SWAP: đổi chỗ ô túi i với ô hotbar hotbarSlot
                mc.gameMode.handleInventoryMouseClick(
                        p.inventoryMenu.containerId, i, hotbarSlot, ClickType.SWAP, p);
                timer = 3; // chờ server đồng bộ
                return false;
            }
        }

        fail(mc, "Hết " + name + " trong túi đồ!");
        return false;
    }

    private int findHotbar(LocalPlayer p, Predicate<ItemStack> test) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty() && test.test(s)) return i;
        }
        return -1;
    }

    // ---------- Tìm & kiểm tra ô đất ----------

    private BlockPos findSpot(Minecraft mc) {
        BlockPos p = mc.player.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                for (int y = -2; y <= 2; y++) {
                    BlockPos c = p.offset(x, y, z);
                    double d = c.distSqr(p);
                    if (d > RADIUS * RADIUS || d >= bestDist) continue;
                    if (canUse(mc, c)) { best = c; bestDist = d; }
                }
            }
        }
        return best;
    }

    private boolean canUse(Minecraft mc, BlockPos c) {
        return check(mc, c) == null;
    }

    /** Trả về null nếu ô 2x2 dùng được, ngược lại trả về lý do. */
    private String check(Minecraft mc, BlockPos c) {
        Vec3 eye = mc.player.getEyePosition();
        for (BlockPos pos : square(c)) {
            if (eye.distanceToSqr(Vec3.atCenterOf(pos)) > REACH * REACH)
                return "ngoài tầm với, hãy đứng gần hơn";
            if (!mc.level.getBlockState(pos.below()).is(BlockTags.DIRT))
                return "block bên dưới không phải đất/cỏ/podzol";

            BlockState s = mc.level.getBlockState(pos);
            if (!(s.isAir() || s.is(Blocks.SPRUCE_SAPLING) || s.is(Blocks.SPRUCE_LOG)))
                return "có block chắn tại ô trồng";
            if (mc.level.getRawBrightness(pos, 0) < 9)
                return "thiếu ánh sáng (cần ≥ 9)";

            for (int h = 1; h <= CLEAR_HEIGHT; h++) {
                BlockState up = mc.level.getBlockState(pos.above(h));
                if (!(up.isAir() || up.is(BlockTags.LEAVES)))
                    return "không đủ chỗ trống phía trên cho cây lớn";
            }
        }
        return null;
    }

    private BlockPos[] square(BlockPos c) {
        return new BlockPos[]{ c, c.east(), c.south(), c.south().east() };
    }

    private BlockPos firstEmpty(Minecraft mc, BlockPos c) {
        for (BlockPos pos : square(c)) {
            if (mc.level.getBlockState(pos).isAir()) return pos;
        }
        return null;
    }

    private int countSaplings(Minecraft mc, BlockPos c) {
        int n = 0;
        for (BlockPos pos : square(c)) {
            if (mc.level.getBlockState(pos).is(Blocks.SPRUCE_SAPLING)) n++;
        }
        return n;
    }

    private BlockPos findBaseLog(Minecraft mc, BlockPos c) {
        for (BlockPos pos : square(c)) {
            if (mc.level.getBlockState(pos).is(Blocks.SPRUCE_LOG)) return pos;
        }
        return null;
    }

    // ---------- Tiện ích ----------

    private void lookAt(LocalPlayer p, Vec3 v) {
        Vec3 d = v.subtract(p.getEyePosition());
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        p.setYRot((float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0));
        p.setXRot((float) -Math.toDegrees(Math.atan2(d.y, flat)));
    }

    private void msg(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(text), true);
    }

    private void fail(Minecraft mc, String text) {
        msg(mc, text);
        AutoSpruceFarmerClient.disable();
    }
}
