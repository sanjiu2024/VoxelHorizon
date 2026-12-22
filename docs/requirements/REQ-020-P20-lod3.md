# REQ-020 · VoxelHorizon P20：LOD3 512³ 实跑

- **状态**：已完成
- **对应版本**：0.19.0 → 0.20.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

用真实世界验证递归 LOD3（512³，scale=8）：

- 测试文件 `voxelhorizon-lod3` 存在时：
  - `LodLevelSampler.sample(world, 3, baseX, baseY, baseZ)`，需要 512 次 32³ 采样；
  - 加入 `renderSections`，日志 `lod3 probe: PASS base=..., quads=..., scale=8`；
- LOD4 仍保留代码路径（4096 次采样，本机不实跑）。

## 2. 为什么

P19 验证到 LOD2；P20 继续验证 LOD3 的 512 次递归采样链，确认 LOD2-4 构建器在真实世界能工作。

## 3. 不做什么

- 不做 LOD4 实跑（4096 次 32³ 采样）。
- 不做 256 区块半径流式加载（需要多级 LOD 流式调度）。
- 不做异步 LOD 构建。

## 4. 验收标准

- [x] 日志 `lod3 probe: PASS base=..., quads=..., scale=8`。
- [x] `uploading` 数量包含 LOD3。
- [x] `./gradlew test` 通过（36 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.20.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p20-devclient-lod3.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| LOD2 64 次采样 | P19 | LOD3 需 8×64=512 次 |
| 512 次 32³ 采样在主线程 | 本测试 | 预计数秒卡顿 |
| LOD4 4096 次采样 | 递归 8^4 | 本机不实跑 |

## 6. 方案

1. `ClientWorldProbe` 检测 `voxelhorizon-lod3`。
2. commit 时按 256 对齐选择 base，调用 `LodLevelSampler.sample(world,3,...)`，加入 render。
3. 日志输出 base/quads/scale。
4. 版本 0.20.0，测试，dev client 验证。

**跳过独立调研/审计划：递归构建器已在 P19 实现，本步只加 LOD3 测试入口。**

## 7. 天花板

- 只测试一个 LOD3 section；不是 256 区块半径。
- 主线程同步 512 次采样，可能卡顿数秒。
- LOD4 只保留代码路径。

## 8. 验收记录

- [x] `lod3 probe: PASS base=0,0,0 quads=2514 scale=8`。
- [x] `uploading 20 sections (47190 quads, 188760 vertices)`，包含 LOD3。
- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.20.0.jar`。
- [x] 截图 `docs/evidence/p20-devclient-lod3.png`。
- [x] 版本 0.20.0 = CHANGELOG 第一标题；文档更新。
