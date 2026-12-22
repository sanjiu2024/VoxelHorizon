# P20 LOD3 512³ 实跑证据

日期：2026-12-23 · VoxelHorizon 0.20.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-lod3`。

实际日志：

```
[06:42:33] VoxelHorizon 0.20.0 loaded (dev client)
[06:42:44] VoxelHorizon lod3 probe: PASS base=0,0,0 quads=2514 scale=8
[06:42:44] VoxelHorizon world probe: PASS center=32,64,160 grid=5x5 chunks=100 candidates=25 sampled=20 visible=19 nonEmpty=19 nonAir=93135 quads=44676 sampleMs=161.6546 meshMs=33.8824 jobTicks=13 playerBlock=0
[06:42:45] VoxelHorizon lod gl renderer: uploading 20 sections (47190 quads, 188760 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p20-devclient-lod3.png`。

## 结果

- LOD3 由 512 个 32³ 采样递归经三级 Mipper 得到 32³ 粗网格，scale=8，覆盖 512³；
- 本次 LOD3：base=0,0,0，2514 quads；
- 与 19 个 LOD0 一起上传 20 个 section（47190 quads、188760 顶点）；
- LOD3 构建期间客户端有明显停顿（约 6 秒），仍为主线程同步；
- LOD4 代码路径存在，但本机未实跑（4096 次 32³ 采样）。

完整日志：`build/evidence/p20/runclient-lod3.log`、`run/client/logs/fml-client-latest.log`（不入库）。
