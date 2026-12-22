# P14 采样前距离剔除与耗时基线证据

日期：2026-12-23 · VoxelHorizon 0.14.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。

实际日志：

```
[05:25:26] VoxelHorizon 0.14.0 loaded (dev client)
[05:25:32] VoxelHorizon world probe: PASS center=32,64,160 candidates=25 sampled=20 visible=19 nonEmpty=19 nonAir=93137 quads=44688 sampleMs=114.7358 meshMs=27.8505 playerBlock=0
[05:25:32] VoxelHorizon lod gl renderer: uploading 19 sections (44688 quads, 178752 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p14-devclient-lod-perf.png`。

## 结果解读

- 5×5 候选 25 个；按 80 格提前剔除后实际采样 20 个；
- 其中 1 个全空，visible/nonEmpty 19 个，上传 19 个 VBO；
- 本机单次主线程采样 `114.7 ms`、mesh `27.9 ms`，是下一步异步/增量优化的基线。

完整日志：`build/evidence/p14/runclient-perf.log`、`run/client/logs/fml-client-latest.log`（不入库）。
