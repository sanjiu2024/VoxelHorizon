# P16 分帧增量采样/双缓冲证据

日期：2026-12-23 · VoxelHorizon 0.16.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-256chunks`。

实际日志：

```
[05:59:53] VoxelHorizon 0.16.0 loaded (dev client)
[06:00:01] VoxelHorizon world probe: PASS center=32,64,160 grid=8x8 chunks=256 candidates=64 sampled=64 visible=48 nonEmpty=48 nonAir=286743 quads=149326 sampleMs=294.1363 meshMs=33.0357 jobTicks=32 playerBlock=0
[06:00:01] VoxelHorizon lod gl renderer: uploading 48 sections (149326 quads, 597304 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p16-devclient-incremental.png`。

## 结果解读

- 8×8 共 64 个候选，按每 tick 2 个分 32 tick 完成（`jobTicks=32`），不再单帧阻塞 294ms；
- 采样/构建总耗时仍约 `294.1 / 33.0 ms`，但分散到 32 帧；
- 完成后一次性替换列表，上传 48 个非空 section、149326 quads、597304 顶点。

完整日志：`build/evidence/p16/runclient-incremental.log`、`run/client/logs/fml-client-latest.log`（不入库）。
