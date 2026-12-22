# REQ-014 · VoxelHorizon P14：采样前距离剔除与耗时计时

- **状态**：已完成
- **对应版本**：0.13.0 → 0.14.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

减少 5×5 采样中的无效工作，并把耗时打出来：

- `ClientWorldProbe` 在 `WorldLodSampler.sample` 之前按 section 中心到玩家距离做 80 格剔除；
- 只采样/建 mesh 半径内 section；
- 日志增加 `candidates=25 sampled=19 visible=19`、`sampleMs=<n>`、`meshMs=<n>`。

## 2. 为什么

P13 先采样 25 个再过滤出 19 个，浪费 6 个 section 的采样/mesh 成本。P14 先过滤再采样，并给出可复跑的耗时数据，作为后续优化基线。

## 3. 不做什么

- 不做 LOD1 降级 mesh/层级选择。
- 不做后台线程/增量；仍在客户端主线程。
- 不改变 80 格半径与 5×5 采样范围。

## 4. 验收标准

- [x] 日志 `candidates=25 sampled=20 visible=19`（玩家接近 section 中心时；1 个采样后全空）。
- [x] 日志包含 `sampleMs=`、`meshMs=`。
- [x] `./gradlew test` 通过（34 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.14.0` = CHANGELOG 第一标题。
- [x] dev client 截图/日志记录。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 5×5 采样 25 个候选 | P13 | 提前剔除可减少约 6 个 |
| 80 格半径 | P13 | 保留 19 个可见 |
| 主线程采样 | P12/P13 | 计时用于判断是否要后台线程 |

## 6. 方案

1. 循环内先 `candidates++`，计算 section 中心距离，超过 80 直接 `continue`。
2. 距离内才 `WorldLodSampler.sample`；累计 `sampleNanos`。
3. 有非空气才 `LodMeshBuilder.build`；累计 `meshNanos`。
4. 日志输出 candidates/sampled/visible 与毫秒耗时。
5. 版本 0.14.0，测试，dev client 验证。

**跳过独立调研/审计划：过滤公式与耗时点都在 P13/P12 已有代码中；本步只调整顺序和加计时。**

## 7. 天花板

- 仍是主线程、整组重采样；没有 LOD1/降级 mesh。
- 计时是单次采样值，受 JVM 预热/世界负载影响。
- 只覆盖 5×5 范围；更远 LOD 仍未实现。

## 8. 验收记录

- [x] `world probe: PASS ... candidates=25 sampled=20 visible=19 nonEmpty=19 nonAir=93137 quads=44688 sampleMs=114.7358 meshMs=27.8505`。
- [x] 日志包含 `candidates=`、`sampled=`、`visible=`、`sampleMs=`、`meshMs=`。
- [x] `./gradlew test --no-daemon` → 34 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.14.0.jar`。
- [x] 截图 `docs/evidence/p14-devclient-lod-perf.png`。
- [x] 版本 0.14.0 = CHANGELOG 第一标题；文档更新。
