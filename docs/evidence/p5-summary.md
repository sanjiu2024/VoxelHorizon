# P5 真实世界采样证据

日期：2026-12-23 · VoxelHorizon 0.5.0

## 命令

```powershell
$env:GRADLE_USER_HOME='D:/gtnh模组优化/.gradle-home'
$env:TEMP='D:/gtnh模组优化/.tmp'; $env:TMP='D:/gtnh模组优化/.tmp'
.\gradlew.bat runClient25 --no-daemon --username Developer
```

UI 操作：Singleplayer → 选择 `New World` → Play Selected World；进入世界后等 40 tick。

## 实际日志

```
[00:16:37] Java is OpenJDK 64-Bit Server VM, version 25.0.5.1
[00:16:44] LWJGL Version: 3.4.2+13
[00:16:53] VoxelHorizon 0.5.0 loaded (dev client)
[00:16:54] Forge Mod Loader has successfully loaded 17 mods
[00:17:59] VoxelHorizon world probe: PASS base=-96,64,256 nonAir=314 sections=1 playerBlock=0
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p5-devclient-world.png`（真实世界画面，HUD 可见）。

完整日志：`build/evidence/p5/runclient-world2.log`、`run/client/logs/fml-client-latest.log`（不入库）。
