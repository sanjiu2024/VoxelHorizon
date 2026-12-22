# REQ-021 · VoxelHorizon P21：256 区块 LOD1 渲染

- **状态**：已完成
- **对应版本**：0.20.0 → 0.21.0
- **提出**：用户，2026-12-23，“先实现256区块渲染”

---

## 1. 要做什么

用 4×4 个 64³ LOD1 section 覆盖 256 个区块（16×16 chunks = 256×256 方块）：

- 测试文件 `voxelhorizon-256lod` 存在时：
  - 以玩家所在 64³ 网格为中心，取 4×4 个 LOD1；
  - 每 tick 构建 1 个 LOD1（每个 8 次 32³ 采样），16 tick 完成；
  - 完成后 `renderSections` 替换为 16 个 LOD1；
  - 日志 `lod256 probe: PASS grid=4x4 chunks=256 ...`；
- 这是 `256 个区块`，不是 `256 区块半径`（4096 格）。

## 2. 为什么

P15 用 8×8 个 32³ LOD0 测试过 256 区块总数，但仍是测试模式。P21 给出一个 LOD1 的 256 区块渲染模式：16 个 64³ section，分 16 tick 构建，验证 LOD1 批量渲染。

## 3. 不做什么

- 不做 256 区块半径（4096 格）；需要 LOD4/流式调度。
- 不做 LOD2/3 的 256 区块模式。
- 不做异步线程；仍在客户端主线程分帧。

## 4. 验收标准

- [x] 日志 `lod256 probe: PASS grid=4x4 chunks=256 baseY=... sampled=16 nonEmpty=... quads=... sampleMs=... jobTicks=16`。
- [x] `uploading` 数量为 12 个非空 LOD1。
- [x] `./gradlew test` 通过（36 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.21.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p21-devclient-256lod.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 64³ LOD1 覆盖 4×4 区块 | chunk=16、LOD1=64 | 4×4 LOD1 = 16×16 区块 = 256 区块 |
| 每个 LOD1 需 8 次 32³ 采样 | `Lod1Sampler` | 16 个需 128 次采样 |
| 每 tick 1 个 LOD1 | 本实现 | `jobTicks=16`，总采样约 598ms |

## 6. 方案

1. `ClientWorldProbe` 增加 `voxelhorizon-256lod` 检测与独立 `Lod256Job`。
2. 玩家 64 网格中心 ±(−2..1) 取 4×4 LOD1；每 tick 构建 1 个。
3. 完成后替换 `renderSections`，日志 `lod256 probe`。
4. 版本 0.21.0，测试，dev client 验证。

**跳过独立调研/审计划：复用 P17 `Lod1Sampler` 与 P16 分帧/双缓冲；本步只做 4×4 LOD1 网格。**

## 7. 天花板

- 256 区块总数，不是 256 区块半径。
- 仅一层 64 高 LOD1；没有垂直 LOD 层级。
- 主线程每 tick 约 37ms；仍需异步/后台采样。

## 8. 验收记录

- [x] `lod256 probe: PASS grid=4x4 chunks=256 baseY=64 sampled=16 nonEmpty=12 quads=26338 sampleMs=598.4385 jobTicks=16`。
- [x] `uploading 12 sections (26338 quads, 105352 vertices)`。
- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.21.0.jar`。
- [x] 截图 `docs/evidence/p21-devclient-256lod.png`。
- [x] 版本 0.21.0 = CHANGELOG 第一标题；文档更新。
