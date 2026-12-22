# P12 玩家跨 section 持续更新证据

日期：2026-12-23 · VoxelHorizon 0.12.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-automove` 标记。

实际日志（节选）：

```
[04:53:29] VoxelHorizon 0.12.0 loaded (dev client)
[04:53:35] VoxelHorizon world probe: PASS center=32,64,160 sampled=9 nonEmpty=8 nonAir=46360 quads=25366 playerBlock=0
[04:53:35] VoxelHorizon lod gl renderer: uploading 8 sections (25366 quads, 101464 vertices)
[04:53:42] VoxelHorizon automove: moved +32 X
[04:53:42] VoxelHorizon world probe: PASS center=64,64,160 sampled=9 nonEmpty=9 nonAir=40426 quads=21594 playerBlock=1
[04:53:42] VoxelHorizon lod gl renderer: uploading 9 sections (21594 quads, 86376 vertices)
[04:53:43] VoxelHorizon world probe: PASS center=32,64,160 sampled=9 nonEmpty=8 nonAir=46360 quads=25366 playerBlock=0
[04:53:43] VoxelHorizon lod gl renderer: uploading 8 sections (25366 quads, 101464 vertices)
```

`RUNCLIENT_EXIT=0`。测试钩子移动玩家后服务器把玩家拉回原位置，因此出现两次更新（64→32），正好验证连续重建。截图：`docs/evidence/p12-devclient-lod-update.png`。

完整日志：`build/evidence/p12/runclient-update.log`、`run/client/logs/fml-client-latest.log`（不入库）。
