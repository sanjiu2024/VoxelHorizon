# P15 256 区块测试模式证据

日期：2026-12-23 · VoxelHorizon 0.15.0

## 测试口径

256 区块 = 16×16 chunks = 256×256 方块；用 8×8 个 32³ section 表示（每个 32³ = 2×2 区块 = 4 区块）。
这不是 256 区块半径（4096 格）。

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-256chunks`。

实际日志：

```
[05:50:35] VoxelHorizon 0.15.0 loaded (dev client)
[05:50:41] VoxelHorizon world probe: PASS center=32,64,160 grid=8x8 chunks=256 candidates=64 sampled=64 visible=47 nonEmpty=47 nonAir=264504 quads=134134 sampleMs=271.3996 meshMs=38.8471 playerBlock=0
[05:50:41] VoxelHorizon lod gl renderer: uploading 47 sections (134134 quads, 536536 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p15-devclient-256chunks.png`。

## 结论

- 8×8=64 个 section 全部采样成功，无崩溃；
- 47 个非空 section、134134 quads、536536 顶点上传并绘制；
- 主线程采样 `271.4 ms`、mesh `38.8 ms`，明显卡顿，需要 P16 异步/增量；
- 本次验证的是 **256 个区块总数**，不是 256 区块半径。

完整日志：`build/evidence/p15/runclient-256.log`、`run/client/logs/fml-client-latest.log`（不入库）。
