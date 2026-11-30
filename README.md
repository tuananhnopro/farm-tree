# Auto Spruce Farmer

Fabric client mod project for Minecraft Java 1.21.11.

## Included in this starter build

- Fabric Loader + Fabric API project configuration.
- Java 21 and Mojang official mappings.
- Client keybind: press **K** to toggle the farm.
- In-game action-bar status message.
- GitHub Actions workflow to build the JAR and upload it as an artifact.

## Chức năng (0.2.0)

Đứng yên một chỗ. Trước tiên **đặt vị trí**: nhìn vào mặt trên block đất, ngay giữa 4 block sẽ là cây 2x2, rồi bấm **G** (Shift + G để xóa). Sau đó bấm **K** để farm: trồng 4 spruce sapling, bón bone meal tới khi mọc mega spruce, chặt 1 lần vào gốc bằng rìu chặt cả cây, rồi lặp lại. Tự nạp bone meal (ô hotbar 9) và sapling (ô hotbar 8) từ túi đồ. Rìu cần nằm sẵn trong hotbar. Chỉnh hằng số ở đầu `SpruceFarmLogic.java`.

## Build with GitHub Actions

1. Create a GitHub repository and upload the contents of this folder.
2. Open the repository's **Actions** tab.
3. Select **Build Auto Spruce Farmer**.
4. Click **Run workflow**.
5. When the workflow finishes, open the run and download the `Auto-Spruce-Farmer-JAR` artifact.
6. Put the built JAR in `.minecraft/mods` together with Fabric API.

## Build locally

Install JDK 21 and Gradle 8.14.3, open a terminal in this folder, then run:

```bash
gradle build
```

The distributable JAR will be in `build/libs/`.

## Controls

Default toggle key: **K**. You can change it in Options → Controls → Key Binds → Auto Spruce Farmer.
