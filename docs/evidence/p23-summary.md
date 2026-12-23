# P23 D3D12 默认 + 自动 1024 区块 4 层 LOD 证据

日期：2026-12-23 · VoxelHorizon 0.23.0

## 结果

- `runClient25` 默认 D3D12；日志 `backend=SDL GPU (direct3d12) sdlGpu=true minGlsl=460`。
- 无测试标记时自动 1024 区块：
  `lod1024 probe: PASS grid=8x8x4 chunks=1024 sampled=256 nonEmpty=74 quads=107721 sampleMs=8708.0412 jobTicks=256`
- 逐 section VBO：`uploading 74 sections (30486 quads, 182916 vertices, 28 batches)`
- 帧率：`fps=120.0 drawMs=0.052`（D3D12，1024 区块 4 层 LOD1）
- 截图：`docs/evidence/p23-devclient-d3d12-auto1024.png`

## 修复的根因

1. 原版 far plane = renderDistanceChunks×32，远处 LOD 被裁；LOD 改用自己的 2048 远平面。
2. Mipper 忽略空气导致 LOD1 地形膨胀；改为空气参与多数投票。
3. 相邻 LOD1 section 边界重复面形成巨墙；`LodMeshBuilder` 支持跳过 section 边界外表面。
4. LOD1 覆盖原版近景；按原版区块视距跳过近景。
5. 水/流动水渲染成蓝色大平板；LOD 网格跳过 8/9。
6. D3D12 单 4MB VBO 分配失败；改为逐 section 小 VBO。
7. 1024 区块原来只有 y=64 一层；改为 y=0/64/128/192 四层，覆盖 0–256。

## 当前边界

- 1024 区块是 32×32 chunks 的 LOD1，不是 4096 格半径；4096 模式可选但重。
- 采样 256 个 LOD1 约 8.7 秒、256 tick；仍同步。
- LOD 为粗网格，不是完整 Voxy 级多级流式。
