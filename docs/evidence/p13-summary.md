# P13 5×5 采样与 80 格距离剔除证据

日期：2026-12-23 · VoxelHorizon 0.13.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。

实际日志：

```
[05:01:55] VoxelHorizon 0.13.0 loaded (dev client)
[05:02:01] VoxelHorizon world probe: PASS center=32,64,160 sampled=25 visible=19 nonEmpty=22 nonAir=117486 quads=55048 playerBlock=0
[05:02:01] VoxelHorizon lod gl renderer: uploading 19 sections (44684 quads, 178736 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p13-devclient-lod-cull.png`。

完整日志：`build/evidence/p13/runclient-cull.log`、`run/client/logs/fml-client-latest.log`（不入库）。
