# P6 CPU LOD mesher + 世界内调试渲染证据

日期：2026-12-23 · VoxelHorizon 0.6.0

## 单元测试

```powershell
$env:GRADLE_USER_HOME='D:/gtnh模组优化/.gradle-home'
$env:TEMP='D:/gtnh模组优化/.tmp'; $env:TMP='D:/gtnh模组优化/.tmp'
./gradlew test --no-daemon
```

结果：`BUILD SUCCESSFUL in 16s`，`29 tests, 0 failures`（新增 `LodMeshBuilderTest` 4 个：空/单方块/相邻/满 32³）。

## 开发客户端

```powershell
# 先创建自动进世界标记（测试用；退出后删除）
Set-Content -Path run/client/voxelhorizon-autoworld -Value 1
./gradlew.bat runClient25 --no-daemon --username Developer
```

实际日志：

```
[00:52:18] VoxelHorizon 0.6.0 loaded (dev client)
[00:52:19] Forge Mod Loader has successfully loaded 17 mods
[00:52:19] VoxelHorizon autoworld: launching New World
[00:52:23] VoxelHorizon world probe: PASS base=-96,64,256 nonAir=314 sections=1 quads=1196 playerBlock=0
[00:52:23] VoxelHorizon debug renderer: drawing 1196 quads
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p6-devclient-lod-debug.png`（世界内彩色 LOD 调试面）。

完整日志：`build/evidence/p6/runclient-renderer.log`、`run/client/logs/fml-client-latest.log`（不入库）。
