# P7 GL 顶点缓冲与 LOD 绘制证据

日期：2026-12-23 · VoxelHorizon 0.7.0

## 单元测试

```powershell
$env:GRADLE_USER_HOME='D:/gtnh模组优化/.gradle-home'
$env:TEMP='D:/gtnh模组优化/.tmp'; $env:TMP='D:/gtnh模组优化/.tmp'
./gradlew test --no-daemon
```

结果：`BUILD SUCCESSFUL`，`32 tests, 0 failures`（新增 `LodMeshBufferTest` 3 个：24 顶点/base 偏移/满 32³ 顶点数）。

## 开发客户端

```powershell
Set-Content -Path run/client/voxelhorizon-autoworld -Value 1
./gradlew.bat runClient25 --no-daemon --username Developer
```

实际日志：

```
[02:29:26] VoxelHorizon 0.7.0 loaded (dev client)
[02:29:28] VoxelHorizon autoworld: launching New World
[02:29:32] VoxelHorizon world probe: PASS base=-96,64,256 nonAir=314 sections=1 quads=1196 playerBlock=0
[02:29:32] VoxelHorizon lod gl renderer: uploading 1196 quads (4784 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p7-devclient-lod-gl.png`（真实世界 + GL VBO 绘制的彩色 LOD 面）。

完整日志：`build/evidence/p7/runclient-gl3.log`、`run/client/logs/fml-client-latest.log`（不入库）。
