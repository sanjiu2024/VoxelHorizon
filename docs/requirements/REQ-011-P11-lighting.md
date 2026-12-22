# REQ-011 · VoxelHorizon P11：天空光/方块光着色

- **状态**：已完成
- **对应版本**：0.10.0 → 0.11.0
- **提出**：用户，2026-12-23，“还有多少个步骤，继续制作”

---

## 1. 要做什么

把 `VoxelizedSection` 的 sky light / block light 带进 LOD 顶点颜色：

- `LodMeshBuilder` 取暴露面邻格的 skyLight、blockLight，编码进 quad bits 38..45；
- `LodMeshBuffer` 解码并用 `max(sky, block) / 15` 计算亮度，乘到面明暗上；
- 颜色改为 `0.25 + 0.75 * light`，保留 0.25 环境亮度下限。

## 2. 为什么

P10 只有面明暗，没有世界光照；P11 让洞穴/夜晚/方块光区域产生明暗差异，向 Voxy 画质靠近。

## 3. 不做什么

- 不做平滑光照、AO、阴影、透明/半透明材质、shader。
- 不改变纹理/UV 选择；不处理 mod 方块特殊光照。
- 不写存档、不改 GTNH 实例。

## 4. 验收标准

- [x] `LodMeshBuilder` 邻格 sky/block light 编码进 quad bits 38..45。
- [x] `LodMeshBuffer` 亮度公式 `max(sky, block)/15`，`0.25 + 0.75*light`。
- [x] 新增 `usesNeighborSkyLightForShading` 单测通过；`./gradlew test` 34 tests / 0 fail。
- [x] `./gradlew build` 通过；`version=0.11.0` = CHANGELOG 第一标题。
- [x] dev client 日志 `uploading 8 sections (...)`；无异常。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| `VoxelizedSection` 存有 skyLight / blockLight 0..15 | P1/P3 数据管线 | 直接取邻格 |
| `LodMeshBuffer` 顶点已有 color 4 分量 | P10 实测 | 只改颜色计算，不改 stride |
| 纹理与颜色相乘由固定管线完成 | P10 实测 | 颜色作为调制亮度 |

## 6. 方案

1. `LodMeshBuilder`：暴露面时取邻格（越界取当前格）的 sky/block light。
2. quad 位 38..41 = sky，42..45 = blockLight。
3. `LodMeshBuffer.shadeFor(face, sky, blockLight)`：面明暗 × `(0.25 + 0.75 * max/15)`。
4. 版本 0.11.0，单测，dev client 验证。

**跳过独立调研/审计划：光照数据与顶点格式已在 P1/P10 实现；本步只是多编码 8 bit 并改颜色公式。**

## 7. 天花板

- 只取暴露面邻格光，不做平滑插值/AO；夜里整体偏暗。
- 无 shader；亮度与纹理由固定管线调制。
- 仍未做持续更新/LOD 层级选择。

## 8. 验收记录

- [x] 邻格 sky/block light 编码到 bits 38..45；`usesNeighborSkyLightForShading` 通过。
- [x] `./gradlew test --no-daemon` → `BUILD SUCCESSFUL`，34 tests / 0 failed。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.11.0.jar`。
- [x] `runClient25`（VHTest）→ `uploading 8 sections (25366 quads, 101464 vertices)`；截图 `docs/evidence/p11-devclient-lod-light.png`。
- [x] 版本 0.11.0 = CHANGELOG 第一标题；文档更新。
