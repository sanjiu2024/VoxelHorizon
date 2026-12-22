# P18 LOD0 核心 + LOD1 外环选择证据

日期：2026-12-23 · VoxelHorizon 0.18.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-lod1ring`。

实际日志：

```
[06:21:56] VoxelHorizon 0.18.0 loaded (dev client)
[06:22:03] VoxelHorizon lod1 ring probe: PASS groups=4 baseY=64 quads=5958 scale=2
[06:22:03] VoxelHorizon world probe: PASS center=32,64,160 grid=5x5 chunks=100 candidates=25 sampled=20 visible=19 nonEmpty=19 nonAir=93136 quads=44682 sampleMs=143.0186 meshMs=28.587 jobTicks=13 playerBlock=0
[06:22:03] VoxelHorizon lod gl renderer: uploading 12 sections (31328 quads, 125312 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p18-devclient-lod-ring.png`。

## 结果

- LOD0 只保留中心 3×3（实际非空 8 个）；
- 外环 4 个 64³ LOD1 共 5958 quads，scale=2；
- 一起上传 12 个 section、31328 quads、125312 顶点；
- 仍是测试模式，未做 256 区块半径流式加载。

完整日志：`build/evidence/p18/runclient-lod-ring.log`、`run/client/logs/fml-client-latest.log`（不入库）。
