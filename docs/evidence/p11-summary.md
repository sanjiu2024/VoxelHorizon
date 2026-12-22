# P11 天空光/方块光着色证据

日期：2026-12-23 · VoxelHorizon 0.11.0

## 单元测试

```powershell
$env:GRADLE_USER_HOME='D:/gtnh模组优化/.gradle-home'
$env:TEMP='D:/gtnh模组优化/.tmp'; $env:TMP='D:/gtnh模组优化/.tmp'
./gradlew test --no-daemon
```

结果：`BUILD SUCCESSFUL`，`34 tests, 0 failures`（新增 `usesNeighborSkyLightForShading`：邻格 sky=15 → +X 面颜色 0.7）。

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。

实际日志：

```
[04:44:58] VoxelHorizon 0.11.0 loaded (dev client)
[04:45:04] VoxelHorizon world probe: PASS center=32,64,160 sampled=9 nonEmpty=8 nonAir=46360 quads=25366 playerBlock=0
[04:45:04] VoxelHorizon lod gl renderer: uploading 8 sections (25366 quads, 101464 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p11-devclient-lod-light.png`（白天雨天场景，带纹理+光照的 LOD 面）。

完整日志：`build/evidence/p11/runclient-light.log`、`run/client/logs/fml-client-latest.log`（不入库）。
