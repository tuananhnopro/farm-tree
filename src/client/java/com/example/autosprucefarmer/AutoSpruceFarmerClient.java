package com.example.autosprucefarmer;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class AutoSpruceFarmerClient implements ClientModInitializer {
    private static boolean enabled = false;
    private static final SpruceFarmLogic FARM = new SpruceFarmLogic();

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(AutoSpruceFarmer.MOD_ID, "controls")
    );

    private static final KeyMapping TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                    "key.autosprucefarmer.toggle",
                    InputConstants.Type.KEYSYM,
                    InputConstants.KEY_K,
                    CATEGORY
            )
    );

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_KEY.consumeClick()) {
                enabled = !enabled;
                FARM.reset();

                if (client.player != null) {
                    String status = enabled ? "ON" : "OFF";
                    client.player.displayClientMessage(
                            Component.literal("Auto Spruce Farmer: " + status), true);
                }
                AutoSpruceFarmer.LOGGER.info("Auto Spruce Farmer toggled: {}", enabled);
            }

            if (enabled) FARM.tick(client);
        });
    }

    public static void disable() {
        enabled = false;
        FARM.reset();
    }

    public static boolean isEnabled() {
        return enabled;
    }
}
