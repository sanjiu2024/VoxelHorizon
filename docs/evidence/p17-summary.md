# P17 LOD1 64³ 粗网格证据

日期：2026-12-23 · VoxelHorizon 0.17.0

## 单元测试

```powershell
$env:GRADLE_USER_HOME='D:/gtnh模组优化/.gradle-home'
$env:TEMP='D:/gtnh模组优化/.tmp'; $env:TMP='D:/gtnh模组优化/.tmp'
./gradlew test --no-daemon
```

结果：`BUILD SUCCESSFUL`，`36 tests, 0 failures`（新增 scale 坐标测试 + `Lod1SamplerTest`）。

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-lod1`。

实际日志：

```
[06:14:12] VoxelHorizon 0.17.0 loaded (dev client)
[06:14:19] VoxelHorizon lod1 probe: PASS base=0,64,128 quads=2644 scale=2
[06:14:19] VoxelHorizon world probe: PASS center=32,64,160 grid=5x5 chunks=100 candidates=25 sampled=20 visible=19 nonEmpty=19 nonAir=93136 quads=44682 sampleMs=122.8608 meshMs=24.6156 jobTicks=13 playerBlock=0
[06:14:19] VoxelHorizon lod gl renderer: uploading 20 sections (47326 quads, 189304 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p17-devclient-lod1.png`。

## 结果

- LOD1 由 8 个 32³ section 经 Mipper 降采样成 32³ 粗网格，scale=2 覆盖 64³；
- 本次额外构建 1 个 LOD1（2644 quads），与 19 个 LOD0 一起上传 20 个 section；
- 仍是测试钩子，不是完整 LOD 层级选择。

完整日志：`build/evidence/p17/runclient-lod1.log`、`run/client/logs/fml-client-latest.log`（不入库）。
