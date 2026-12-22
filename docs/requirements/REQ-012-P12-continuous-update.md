# REQ-012 · VoxelHorizon P12：玩家跨 section 持续更新

- **状态**：已完成
- **对应版本**：0.11.0 → 0.12.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

玩家移动到新的 32³ section 时重新采样 3×3，并替换渲染器 VBO：

- `ClientWorldProbe`：首次 40 tick 采样后，记录当前 center/baseY；中心变化时重新采样，20 tick 冷却；
- `ClientLodGlRenderer`：采样列表身份变化时重建 VBO 并每次日志；
- 新增测试钩子 `voxelhorizon-automove`：测试时 160 tick 后把玩家 X+32，触发第二次采样。

## 2. 为什么

P11 只采样一次；P12 让 LOD 随玩家移动更新，验证从“静态快照”到“持续更新”的链路。

## 3. 不做什么

- 不做增量只重建受影响 section；当前整组 3×3 重采样。
- 不做后台线程/双缓冲；采样仍在客户端主线程、有 20 tick 冷却。
- 不做 LOD 层级/距离剔除。

## 4. 验收标准

- [x] 首次采样日志 `world probe: PASS center=... sampled=9 ...`。
- [x] `voxelhorizon-automove` 测试日志 `automove: moved +32 X`，随后出现第二条 `world probe: PASS` 与新 `uploading 9 sections ...`。
- [x] 截图 `docs/evidence/p12-devclient-lod-update.png`。
- [x] `./gradlew test` 通过（34 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.12.0` = CHANGELOG 第一标题。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 自动进世界 VHTest 测试世界 | P8-P11 实测 | 测试用 |
| 3×3 采样耗时约数十 ms | P8 实测 | 20 tick 冷却降低重采样频率 |
| 采样在客户端主线程 | 当前实现 | 可能有一次性卡顿；P14 再优化 |

## 6. 方案

1. `ClientWorldProbe` 用 `lastCenterX/baseY/centerZ` 检测 section 变化；cooldown 20 tick。
2. 采样后替换静态 `sampledSections` 列表；`ClientLodGlRenderer` 检测列表身份变化并重建 VBO。
3. 测试钩子 `voxelhorizon-automove` 在 160 tick 后移动玩家 X+32，验证连续更新。
4. 版本 0.12.0，测试，dev client 验证。

**跳过独立调研/审计划：复用 P8/P9 的采样与 VBO 路径；本步只加变化检测和冷却。**

## 7. 天花板

- 整组 3×3 重采样，不增量；没有后台线程；主线程卡顿未测。
- 没有 LOD 层级选择/距离剔除；仍只 3×3。
- 自动移动仅测试钩子，不是玩家控制优化。

## 8. 验收记录

- [x] 首次采样 `center=32,64,160 sampled=9 nonEmpty=8 nonAir=46360 quads=25366`。
- [x] `automove: moved +32 X` 后出现 `center=64,64,160 ...` 与新 `uploading 9 sections (...)`；随后回拉出现第二次 `center=32,64,160` 与重新上传。
- [x] 截图 `docs/evidence/p12-devclient-lod-update.png`。
- [x] `./gradlew test --no-daemon` → 34 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.12.0.jar`。
- [x] 版本 0.12.0 = CHANGELOG 第一标题；文档更新。
