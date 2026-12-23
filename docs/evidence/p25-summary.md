# P25 默认自动 4096 区块（D3D12）证据

日期：2026-12-23 · VoxelHorizon 0.25.0

- 后端：`backend=SDL GPU (direct3d12) sdlGpu=true minGlsl=460`
- 自动 4096：`lod4096 probe: PASS grid=16x16x2 chunks=4096 sampled=512 nonEmpty=85 quads=209488 sampleMs=17001.5642 jobTicks=512`
- 上传：`uploading 85 sections (86707 quads, 520242 vertices, 39 batches)`
- FPS：120（drawMs 0.17–0.29）
- 截图：`docs/evidence/p25-devclient-d3d12-auto4096.png`

## 当前限制

- 2 层 LOD1 只覆盖 y=0–128。
- 4096 采样 17 秒、512 tick，仍同步。
- 画面为 LOD1 粗网格，不是 Voxy 级异步流式。
