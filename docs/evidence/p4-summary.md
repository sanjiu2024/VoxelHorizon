# P4 开发客户端冒烟测试证据

日期：2026-12-23 · VoxelHorizon 0.4.0

## 命令

```powershell
$env:GRADLE_USER_HOME='D:\gtnh模组优化\.gradle-home'
$env:TEMP='D:\gtnh模组优化\.tmp'; $env:TMP='D:\gtnh模组优化\.tmp'
.\gradlew.bat runClient25 --no-daemon --username Developer
```

- 第一次尝试因 C: 盘满（80G，剩 44K）在 Gradle 依赖解析阶段失败；把 `C:\Users\Administrator\.gradle` 迁到 `D:\gtnh模组优化\.gradle-home`（C 释放约 4.37GB）后重跑。
- `RUNCLIENT_EXIT=0`（Gradle `runClient25` 正常退出）。

## 实际日志

```
[00:02:47] Java is OpenJDK 64-Bit Server VM, version 25.0.5.1
[00:02:54] LWJGL Version: 3.4.2+13
[00:03:04] voxelhorizon(VoxelHorizon:0.4.0): voxelhorizon-0.4.0-dev.jar
[00:03:04] VoxelHorizon 0.4.0 loaded (dev client)
[00:03:04] VoxelHorizon dev self-test: PASS volume=32768 nonAir=32768 sections=9
[00:03:05] Lwjgl3ify preInit - Java version 25
[00:03:05] Forge Mod Loader has successfully loaded 17 mods
```

截图：`docs/evidence/p4-devclient-mainmenu.png`（主菜单显示 `17 mods loaded, 17 mods active`）。

完整输出：`build/evidence/p4/runclient-out3.log`（不入库）。
