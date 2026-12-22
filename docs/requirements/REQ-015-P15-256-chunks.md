# REQ-015 · VoxelHorizon P15：256 区块测试模式

- **状态**：已完成
- **对应版本**：0.14.0 → 0.15.0
- **提出**：用户，2026-12-23，“继续，并且测试一下区块是否能渲染256区块”

---

## 1. 要做什么

增加 256 区块（chunk）压力测试模式，验证当前架构能否一次采样并渲染 256 个区块：

- 测试文件 `run/client/voxelhorizon-256chunks` 存在时：
  - 采样 8×8 个 32³ section（每个 32³ = 2×2 区块 = 4 区块，共 256 区块）；
  - 渲染距离 256 格，覆盖 256×256 方块范围；
  - 日志增加 `grid=8x8 chunks=256`；
- 默认仍为 5×5 / 80 格。

## 2. 为什么

用户要求验证 256 区块渲染能力。P14 当前只有 5×5（100 区块）。P15 用真实世界采样测试 8×8 section 的采样/构建/上传/绘制全链路，并测量耗时。

## 3. 不做什么

- 不做 256 **chunk 半径**（4096 格）；这里是 256 个区块（16×16 chunks = 256×256 blocks）。
- 不做 LOD1 降级 mesh；8×8 全部使用 32³ 全细节 mesh。
- 不做异步/后台线程；测试会暴露主线程耗时。

## 4. 验收标准

- [x] 创建 `voxelhorizon-256chunks` 后日志出现 `grid=8x8 chunks=256`，`candidates=64 sampled=64`。
- [x] `visible/nonEmpty` 与 `uploading <n> sections` 记录真实值。
- [x] 记录 `sampleMs`、`meshMs` 与是否崩溃/卡死。
- [x] 截图 `docs/evidence/p15-devclient-256chunks.png`。
- [x] `./gradlew test` 通过（34 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.15.0` = CHANGELOG 第一标题。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 5×5 20 采样约 114.7ms | P14 | 64 采样预计约 3 倍，主线程可能卡顿 |
| 32³ section = 2×2 区块 | 世界坐标 | 8×8=256 区块 |
| 80→256 格渲染距离 | 设计 | 8×8 全部在 256 格内 |

## 6. 方案

1. `ClientWorldProbe` 增加 `voxelhorizon-256chunks` 检测：
   - `grid=8`，循环 -4..3；
   - `renderDistance=256`；
   - 日志输出 `grid=8x8 chunks=256 candidates=64 sampled=64 ...`。
2. 复用 P9/P10/P11/P13 的 VBO/纹理/光照/距离列表。
3. 版本 0.15.0，测试，dev client 实测 256 区块。

**跳过独立调研/审计划：只是把既有 5×5 循环参数化到 8×8，并加测试文件开关。**

## 7. 天花板

- 这是 256 个区块（16×16）不是 256 区块半径；后者需要 LOD1/流式加载。
- 8×8 全细节采样/构建在主线程，预计明显卡顿。
- 未做异步、未做 LOD1；性能结论以实测为准。

## 8. 验收记录

- [x] `grid=8x8 chunks=256 candidates=64 sampled=64 visible=47 nonEmpty=47`。
- [x] `uploading 47 sections (134134 quads, 536536 vertices)`。
- [x] 采样 `271.3996 ms`、mesh `38.8471 ms`，无崩溃/卡死；主线程卡顿明显。
- [x] 截图 `docs/evidence/p15-devclient-256chunks.png`。
- [x] `./gradlew test --no-daemon` → 34 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.15.0.jar`。
- [x] 版本 0.15.0 = CHANGELOG 第一标题；文档更新。
