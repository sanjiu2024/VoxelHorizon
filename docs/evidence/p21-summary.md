# P21 256 区块 LOD1 渲染证据

日期：2026-12-23 · VoxelHorizon 0.21.0

## 测试口径

256 区块 = 16×16 chunks = 256×256 方块；用 4×4 个 64³ LOD1 section 覆盖（每个 64³ = 4×4 区块）。
**这不是 256 区块半径（4096 格）。**

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-256lod`。

实际日志：

```
[06:53:10] VoxelHorizon 0.21.0 loaded (dev client)
[06:53:17] VoxelHorizon lod256 probe: PASS grid=4x4 chunks=256 baseY=64 sampled=16 nonEmpty=12 quads=26338 sampleMs=598.4385 jobTicks=16
[06:53:17] VoxelHorizon lod gl renderer: uploading 12 sections (26338 quads, 105352 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p21-devclient-256lod.png`。

## 结果

- 16 个 LOD1 section 全部采样/构建；12 个非空，26338 quads；
- 分 16 tick 完成，每 tick 约 37ms（总 sampleMs=598.4）；
- 渲染上传 12 个 VBO，105352 顶点；
- 覆盖 256×256 方块 = 256 个区块，不是 4096 格半径。

完整日志：`build/evidence/p21/runclient-lod256.log`、`run/client/logs/fml-client-latest.log`（不入库）。
