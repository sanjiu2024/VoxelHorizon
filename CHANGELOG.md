# Changelog

所有重要变更都记在这里。版本号与 `gradle.properties` 的 `version` 保持一致。

## [0.25.0] - 2026-12-23

- P25：默认自动 4096 区块（16×16×2 LOD1，D3D12）

## [0.24.0] - 2026-12-23

- P24：邻居感知 LOD 边界剔除 + 恢复水面

## [0.23.0] - 2026-12-23

- P23：D3D12 默认、自动 1024 区块 4 层 LOD1、远平面/接缝/空气/水修复

## [0.22.0] - 2026-12-23

- P22：Angelica RenderBackend 合并 VBO 渲染（SDL GPU 兼容）+ 256/1024 区块 LOD1 模式

## [0.21.0] - 2026-12-23

- P21：256 区块 LOD1 渲染（4×4 个 64³ section，分 16 tick 构建）

## [0.20.0] - 2026-12-23

- P20：LOD3 512³ 实跑（512 次 32³ 采样，scale=8）

## [0.19.0] - 2026-12-23

- P19：LOD2-4 递归构建器 + LOD2 128³ 实机测试

## [0.18.0] - 2026-12-23

- P18：LOD0 中心 3×3 + LOD1 外环 4 组选择测试

## [0.17.0] - 2026-12-23

- P17：LOD1 64³ 粗网格（Lod1Sampler + scale=2 渲染）

## [0.16.0] - 2026-12-23

- P16：分帧增量采样 + 双缓冲列表切换

## [0.15.0] - 2026-12-23

- P15：256 区块测试模式（8×8 个 32³ section，256 格渲染距离）

## [0.14.0] - 2026-12-23

- P14：采样前 80 格剔除 + 采样/构建耗时日志

## [0.13.0] - 2026-12-23

- P13：5×5 采样 + 80 格距离剔除

## [0.12.0] - 2026-12-23

- P12：玩家跨 section 持续更新（3×3 重采样 + VBO 刷新 + 20 tick 冷却）

## [0.11.0] - 2026-12-23

- P11：天空光/方块光着色（相邻格光照编码 + 亮度调制）

## [0.10.0] - 2026-12-23

- P10：方块纹理映射（metadata + UV + 方块图集绑定）

## [0.9.0] - 2026-12-23

- P9：3×3 全部 section 独立 VBO 渲染

## [0.8.0] - 2026-12-23

- P8：3×3 多 section LOD 采样与中心 section 选择渲染

## [0.7.0] - 2026-12-23

- P7：GL 顶点缓冲（LodMeshBuffer + ClientLodGlRenderer），替换 Tessellator 调试渲染

## [0.6.0] - 2026-12-23

- P6：CPU LOD mesher（LodMesh/LodMeshBuilder）与 Tessellator 世界内调试渲染

## [0.5.0] - 2026-12-23

- P5：真实世界 32³ 采样探针（WorldSectionSource、WorldLodSampler、ClientWorldProbe）；dev client 进入世界后自测 PASS

## [0.4.0] - 2026-12-22

- P3：Celeritas 区块接入（LodSectionBuilder、ClonedChunkSectionBatch、ChunkSectionIngest）与 LOD 构建桥接

## [0.3.0] - 2026-12-22

- P2：ClonedChunkSection 适配（SectionSource / ClonedChunkSectionSource）与 WorldEngine 0~4 级 LOD 插入/传播骨架（22 tests）

## [0.2.0] - 2026-12-22

- P1：32³ LOD section 数据管线（VoxelizedSection、SectionSnapshot、SectionConverter、Mipper、SectionPalette、SectionCodec）+ JUnit 5 测试

## [0.1.0] - 2026-12-22

- 新增 VoxelHorizon P0 骨架：GTNH 2.9.3 Forge 1.7.10 mod 入口、GL 4.6 能力探针、C++17 mesher 微基准、P0 测试脚本与文档
