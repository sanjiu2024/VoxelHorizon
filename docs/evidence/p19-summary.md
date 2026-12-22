# P19 LOD2-4 递归构建器与 LOD2 实测证据

日期：2026-12-23 · VoxelHorizon 0.19.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。创建 `voxelhorizon-autoworld` 与 `voxelhorizon-lod2`。

实际日志：

```
[06:30:33] VoxelHorizon 0.19.0 loaded (dev client)
[06:30:41] VoxelHorizon lod2 probe: PASS base=0,0,128 quads=5540 scale=4
[06:30:41] VoxelHorizon world probe: PASS center=32,64,160 grid=5x5 chunks=100 candidates=25 sampled=20 visible=19 nonEmpty=19 nonAir=93135 quads=44676 sampleMs=114.227 meshMs=27.4623 jobTicks=13 playerBlock=0
[06:30:41] VoxelHorizon lod gl renderer: uploading 20 sections (50216 quads, 200864 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p19-devclient-lod2.png`。

## 结果

- `LodLevelSampler` 递归构建器已实现 level 0..4；LOD2 由 64 个 32³ 采样经两级 Mipper 得到 32³ 粗网格，scale=4，覆盖 128³；
- 本次 LOD2：base=0,0,128，5540 quads；
- 与 19 个 LOD0 一起上传 20 个 section（50216 quads、200864 顶点）；
- LOD3/4 代码路径存在，但本机未实跑（需 512/4096 次 32³ 采样）。

完整日志：`build/evidence/p19/runclient-lod2.log`、`run/client/logs/fml-client-latest.log`（不入库）。
