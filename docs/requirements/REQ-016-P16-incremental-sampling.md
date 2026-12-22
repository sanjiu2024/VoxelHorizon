# REQ-016 · VoxelHorizon P16：分帧增量采样与双缓冲切换

- **状态**：已完成
- **对应版本**：0.15.0 → 0.16.0
- **提出**：用户，2026-12-23，“那你继续制作吧”

---

## 1. 要做什么

把 P15 一次性 271ms 的采样拆到多个 tick，并在完成后切换列表：

- `ClientWorldProbe` 改为 `Job` 状态机；
- 每 tick 最多处理 `SECTIONS_PER_TICK=2` 个候选 section；
- 采样/构建写入 job 的临时列表；job 完成后一次性替换 `sampledSections/renderSections`（双缓冲）；
- 日志增加 `jobTicks=`，耗时仍记录整组 `sampleMs/meshMs`。

## 2. 为什么

P15 实测 8×8（256 区块）一次采样 271ms + mesh 39ms，主线程明显卡顿。P16 先把整组工作分帧，保持旧渲染列表直到新列表完成，降低单帧峰值。

## 3. 不做什么

- 不做后台线程；仍在客户端主线程，只是分帧。
- 不做 LOD1；仍 32³ 全细节。
- 不做 VBO 双缓冲/异步上传；VBO 仍在列表切换后重建。

## 4. 验收标准

- [x] 256 区块测试日志 `jobTicks=`（64 候选 / 2 per tick 约 32）且 `sampleMs` 仍记录总耗时。
- [x] 分帧期间不崩溃；完成后 `uploading 48 sections (149326 quads, 597304 vertices)` 正常。
- [x] `./gradlew test` 通过（34 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.16.0` = CHANGELOG 第一标题。
- [x] 截图/日志 `docs/evidence/p16-devclient-incremental.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| P15 8×8 采样 271ms | P15 | 分帧目标 |
| 2 section/tick | 本设计 | 64 section 约 32 tick；默认 20 section 约 10 tick |
| 列表切换后 VBO 重建 | P9/P12 | 仍可能有一帧上传开销 |

## 6. 方案

1. `Job` 保存 center/grid/渲染距离、候选遍历游标、临时列表与统计。
2. `onClientTick` 在无 world 时清空 job；有 job 时每 tick `processJob`。
3. 每 tick 最多处理 2 个候选（距离外跳过）；采样/构建累计到 job。
4. job 结束 `commit` 替换静态列表并记录 `jobTicks`。
5. 版本 0.16.0，测试，dev client 256 区块验证。

**跳过独立调研/审计划：复用 P15 的采样循环，只把循环状态搬到 Job 并分帧。**

## 7. 天花板

- 仍在主线程；只降低单帧峰值，不消除总工作量。
- VBO 重建仍是同步一帧；无 LOD1/流式。
- 无后台线程、无增量只更新变化 section。

## 8. 验收记录

- [x] `grid=8x8 chunks=256 candidates=64 sampled=64 visible=48 ... jobTicks=32`。
- [x] `sampleMs=294.1363 meshMs=33.0357`，`uploading 48 sections (149326 quads, 597304 vertices)`，无崩溃。
- [x] `./gradlew test --no-daemon` → 34 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.16.0.jar`。
- [x] 截图 `docs/evidence/p16-devclient-incremental.png`。
- [x] 版本 0.16.0 = CHANGELOG 第一标题；文档更新。
