# REQ-026 · P29 GPU 优先 LOD 架构（参考 Distant Horizons）

- **状态**：方案中（未实现，未验收）
- **目标**：1024 个区块正常渲染、无渲染问题、帧率高；大部分工作 GPU，效率和效果优于 Distant Horizons
- **参考**：GTNewHorizons/DistantHorizons（本地 `D:\gtnh模组优化\DH-Ref`，commit 9a14c1c）

## 1. DH 的做法（已核对源码）

- DH 不是实时采样 World，而是监听 chunk load/save，把 chunk 写入持久 LOD 数据库（`dh/forge/src/main/java/.../ForgeClientProxy.java` 的 ChunkEvent，`Common/.../wrappers/chunk/ChunkWrapper`）。
- LOD 从数据库读，多级 LOD + 异步；没生成的区块它也没有。
- 它的 LOD 构建/纹理/光照大量在 CPU 线程；GPU 只做最终 draw。

## 2. 本项目的硬要求

1. **不能照搬 DH 的 CPU LOD 构建**：chunk→coarse voxel→mesh 必须 GPU compute 完成。
2. **不能实时采样 World 当数据源**：必须有 chunk ingest/persistent LOD store。
3. **1024 区块**：需预生成/探索过的 LOD 数据；数据没有就不能渲染。
4. **效果不能比 DH 差**：无缝 LOD、正确边界、正确水面、无浮岛/孔洞。
5. **效率必须比 DH 好**：GPU compute + 单/少 draw call + 异步上传，帧率高。

## 3. 计划

- P29a：LOD 数据库 + `ChunkEvent.Load` ingest（先生成 32³ coarse voxel）
- P29b：GPU compute 网格生成（SSBO 输入 voxel，原子计数器输出 quads）
- P29c：GPU frustum culling + 单次 indirect draw
- P29d：异步上传/多级 LOD/流式
- 验收：1024 区块截图 + 帧率/GPU 时间对比 DH；无渲染错误

## 4. 当前状态

- 尚未实现任何 P29 代码
- 已知旧实现失败：实时 World 采样只能采到客户端已加载/存档已有 chunk，far=0
