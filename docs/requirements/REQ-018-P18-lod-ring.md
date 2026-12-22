# REQ-018 · VoxelHorizon P18：LOD0 核心 + LOD1 外环选择

- **状态**：已完成
- **对应版本**：0.17.0 → 0.18.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

建立 LOD0/LOD1 混合层级选择测试：

- 测试文件 `voxelhorizon-lod1ring` 存在时：
  - LOD0 只保留中心 3×3 section；
  - 外环 4 个 64³ LOD1（scale=2）分别位于中心 64 网格的四个外角；
  - LOD0 + LOD1 一起加入 `renderSections`；
- 日志 `lod1 ring probe: PASS groups=4 baseY=... quads=... scale=2`。

## 2. 为什么

P17 只构建了单个 LOD1 测试 section；P18 把 LOD0 核心与外圈 LOD1 组合，验证层级选择的渲染链路。

## 3. 不做什么

- 不做 LOD2/3/4；不做 256 区块半径流式加载。
- 不做异步 LOD1 构建（仍同步 32 次 32³ 采样）。
- 不替换正式默认模式（仅 `voxelhorizon-lod1ring` 测试）。

## 4. 验收标准

- [x] 日志 `lod1 ring probe: PASS groups=4 baseY=... quads=... scale=2`。
- [x] `uploading` 数量包含 3×3 LOD0 + 4 LOD1（受非空影响）。
- [x] `./gradlew test` 通过（36 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.18.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p18-devclient-lod-ring.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| LOD1 64³ 由 8 个 32³ 采样 | P17 | 4 组需 32 次采样，主线程开销大 |
| LOD0 3×3 覆盖中心 96×96 | 5×5 采样 | LOD1 外环位于 64 网格四角 |
| LOD1 scale=2 | P17 | 坐标放大 2 |

## 6. 方案

1. `ClientWorldProbe` 增加 `lod1RingMode` 文件检测。
2. commit 时过滤 LOD0 为中心 3×3；计算 64 网格中心，在 `(c64x-128, c64z-128)`、`(c64x+64, ...)` 四个外角构建 LOD1。
3. 将 LOD0 + LOD1 加入 `renderSections`；日志输出 groups/quads。
4. 版本 0.18.0，测试，dev client 验证。

**跳过独立调研/审计划：复用 P17 `Lod1Sampler` 与 P16 job 列表；本步只做组合/过滤。**

## 7. 天花板

- LOD1 外环仅 4 组；没有 LOD2/3/4，不是 256 区块半径。
- LOD1 构建在主线程同步，可能明显卡顿。
- 未做按距离动态切换 LOD 层级；仅测试模式。

## 8. 验收记录

- [x] `lod1 ring probe: PASS groups=4 baseY=64 quads=5958 scale=2`。
- [x] `uploading 12 sections (31328 quads, 125312 vertices)`（8 个非空 LOD0 + 4 个 LOD1）。
- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.18.0.jar`。
- [x] 截图 `docs/evidence/p18-devclient-lod-ring.png`。
- [x] 版本 0.18.0 = CHANGELOG 第一标题；文档更新。
