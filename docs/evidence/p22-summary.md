# P22 SDL GPU 后端 + 256/1024 区块合并渲染证据

日期：2026-12-23 · VoxelHorizon 0.22.0

## 后端

- `ClientLodBackendRenderer` 通过 `BackendManager.RENDER_BACKEND` 走 Angelica 后端；
- SDL GPU (Vulkan)：`backend=SDL GPU (vulkan) sdlGpu=true minGlsl=460`；
- shader `#version 460 core`；所有 section 合并为 1 个 VBO，1 次 `drawArrays(GL_TRIANGLES)`。

## 256 区块（4×4 LOD1）

```
[07:25:24] backend=SDL GPU (vulkan) sdlGpu=true minGlsl=460
[07:25:27] lod256 probe: PASS grid=4x4 chunks=256 baseY=64 sampled=16 nonEmpty=16 quads=37196 sampleMs=776.0422 jobTicks=16
[07:25:27] shader ready program=26 uMVP=0 uTex=1
[07:25:27] uploading 16 sections (37196 quads, 223176 vertices, 74392 triangles)
[07:25:28] fps=122.0 sections=16 vertices=223176 drawMs=0.060
[07:25:29] fps=113.2 sections=16 vertices=223176 drawMs=0.074
```

## 1024 区块（8×8 LOD1）

```
[07:28:51] backend=SDL GPU (vulkan) sdlGpu=true minGlsl=460
[07:28:56] lod1024 probe: PASS grid=8x8 chunks=1024 baseY=64 sampled=64 nonEmpty=30 quads=60504 sampleMs=2184.5415 jobTicks=64
[07:28:56] shader ready program=28 uMVP=0 uTex=1
[07:28:56] uploading 30 sections (60504 quads, 363024 vertices, 121008 triangles)
[07:28:57] fps=116.9 sections=30 vertices=363024 drawMs=0.079
[07:28:59] fps=119.2 sections=30 vertices=363024 drawMs=0.050
```

## 结论

- 256 区块：16 个 LOD1、37196 quads，SDL GPU FPS 113–122，drawMs 0.037–0.074；
- 1024 区块：30 个非空 LOD1、60504 quads，SDL GPU FPS 115–120，drawMs 0.028–0.079；
- 帧率上限受垂直同步/120 FPS 限制；单帧提交 1 次 draw。
- 1024 区块采样总耗时 2.18 秒，分摊到 64 tick（每 tick 约 34ms）。
- 不是 4096 格半径；无 frustum culling/异步采样。

截图：`docs/evidence/p22-devclient-sdlgpu-256lod.png`、`docs/evidence/p22-devclient-sdlgpu-1024lod.png`。
