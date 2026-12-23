# P24 邻居感知边界剔除/水面恢复实机证据

日期：2026-12-23 · VoxelHorizon 0.24.0

## 实机（D3D12）

- 后端：`backend=SDL GPU (direct3d12) sdlGpu=true minGlsl=460`
- 自动 1024：`lod1024 probe: PASS grid=8x8x4 chunks=1024 sampled=256 nonEmpty=75 quads=181194 sampleMs=9044.145 jobTicks=256`
- 上传：`uploading 75 sections (60833 quads, 364998 vertices, 29 batches)`
- 帧率：`fps=120.0 drawMs=0.05`
- 截图：`docs/evidence/p24-devclient-d3d12-auto1024.png`

## 修复验证

- 邻居感知边界剔除：不再直接跳过所有 section 边界；`Lod256Job` 4 层全部采样后按 6 邻居重建。
- 恢复水 8/9：1024 区块海面重新出现。
- 仍保留 D3D12 默认、自动 1024、4 层 LOD1。

## 当前画面问题

- LOD1 仍为 64³ 粗网格，远景观感与 Voxy 有差距。
- 水 LOD 为不透明蓝色面，不是 Voxy 级水面。
- 1024 区块采样 9.0 秒 / 256 tick，仍同步。
