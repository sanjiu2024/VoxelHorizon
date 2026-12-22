# REQ-004 · VoxelHorizon P3：Celeritas 区块接入与 LOD 构建

- **状态**：已完成
- **对应版本**：0.3.0 → 0.4.0
- **提出**：用户，2026-12-22，“继续”

---

## 1. 要做什么

把 P2 的 `ClonedChunkSectionSource` 接成一条可调用链：从 Angelica `ClonedChunkSectionCache` 的 8 个 16³ 克隆段 → 32³ `VoxelizedSection` → `WorldEngine.insertLevel0`。

- `LodSectionBuilder.fromSections(SectionSource[8])`：8 个 SectionSource → VoxelizedSection（复用 `SectionSnapshot.fromSource` + `SectionConverter.fromSnapshots`）；
- `ClonedChunkSectionBatch`：按 32³ 父段坐标 acquire 8 个 `ClonedChunkSection`，构 SectionSource 数组，close() 时 `cache.release(...)`；
- `ChunkSectionIngest`：把上述 batch 产出的 section 交给 `WorldEngine.insertLevel0`。

## 2. 为什么（不做的后果）

P2 只有单个 16³ 的 `ClonedChunkSectionSource`，没有“8 个 16³ 段拼 32³ 段 → 入 WorldEngine”的桥；P3 不接，之前所有数据层就只在单元测试里，渲染层拿不到数据。

## 3. 不做什么

- 不写渲染、GPU upload、Celeritas render hook。
- 不做实际 Minecraft 启动/世界运行验证（batch 只编译验证；用 fake SectionSource 测 builder）。
- 不做持久化、并发、缓存淘汰。

## 4. 验收标准

- [x] `LodSectionBuilder.fromSections(SectionSource[8])` 对 fake source 与 `SectionConverter.fromSnapshots(SectionSnapshot.fromSource(...))` 结果一致；长度!=8 / null 抛 `IllegalArgumentException`。
- [x] `ClonedChunkSectionBatch` 编译通过：`ClonedChunkSectionCache.acquire(2*px+sx, 2*py+sy, 2*pz+sz)` 8 个，`close()` 时 `cache.release(ClonedChunkSection[])`；失败也要释放已拿到的。
- [x] `ChunkSectionIngest.ingest(px,py,pz)` 调 batch.buildSection 后 `WorldEngine.insertLevel0`，finally close。
- [x] 新增 JUnit 测试（≥3）全过；`./gradlew test --no-daemon` 总测试数 ≥25、0 fail。
- [x] `./gradlew build --no-daemon` 通过；`gradle.properties::version=0.4.0` = CHANGELOG 第一标题。
- [x] 文档更新（状态/工程/设计/接口/README）。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| ClonedChunkSectionCache.acquire(x,y,z) 是 **section 坐标**，返回 ClonedChunkSection；release 接受数组；对象非线程安全，用完即 release | subagent efe3abd1 报告 / Angelica javap | batch 用 section 坐标，close 必须 release |
| 32³ 父段由 8 个 16³ 子段按 `sx | sy<<1 | sz<<2` 拼 | P1 `SectionConverter` 约定 | 子段坐标 = 2*parent + (sx,sy,sz) |
| `ClonedChunkSection.getBiomeForNoiseGen(x,z).biomeID`、getLightArray(EnumSkyBlock.Block/Sky) 等 | P2 ClonedChunkSectionSource 已实现 | batch 复用 |
| P2 测试基线 22 tests | build/test-results/test | 新增后 ≥25 |

## 6. 方案

1. `core/LodSectionBuilder.java`：`public static VoxelizedSection fromSections(SectionSource[] sources)` -> 验证 8 个非空 -> 8 个 `SectionSnapshot.fromSource` -> `SectionConverter.fromSnapshots`。
2. `integration/ClonedChunkSectionBatch.java`：构造 `(ClonedChunkSectionCache cache, int px, int py, int pz)`；`buildSection()` acquire 8 个 `cache.acquire(2*px+sx, 2*py+sy, 2*pz+sz)`，包装 `new ClonedChunkSectionSource(...)` 数组 → `LodSectionBuilder.fromSections`；`close()` 释放；acquire null 抛 IllegalStateException 并释放已取。
3. `integration/ChunkSectionIngest.java`：构造 `(ClonedChunkSectionCache cache, WorldEngine engine)`；`ingest(px,py,pz)`：try-with-resources(ClonedChunkSectionBatch) → `engine.insertLevel0(px,py,pz,batch.buildSection())`。
4. `src/test/java/.../LodSectionBuilderTest.java`：fake source 全字段、长度错、null；测试 3。
5. 版本 0.4.0，CHANGELOG；docs。
6. 编译 `compileOnly Angelica` 已存在。

**计划已审：已审（subagent ebb6945a）。采纳：LodSectionBuilder 只薄适配已有 SectionConverter；2*px+sx 是 section 坐标；部分 acquire 失败逐个 release；先契约测试再 builder→batch→ingest。**

## 7. 天花板

- 没有传入 World/线程调度；`ClonedChunkSectionBatch` 只是建议的调用序列。
- 没有真实运行 client，无实测 chunk data。
- 没有实际 GL 渲染。

## 8. 验收记录

- [x] `LodSectionBuilder.fromSections` → `LodSectionBuilderTest` 3 tests 全过（与 SectionConverter 结果一致、长度错误、null 元素）；`./gradlew test --no-daemon` → 25 tests, 0 failed。
- [x] `ClonedChunkSectionBatch` → compileJava 通过（Angelica 2.2.53 compileOnly）；`cache.acquire(2*px+sx, 2*py+sy, 2*pz+sz)` 8 个；`close()` `cache.release(ClonedChunkSection[])`；acquire null 抛并释放已取。
- [x] `ChunkSectionIngest.ingest(px,py,pz)` → try-with-resources batch → `WorldEngine.insertLevel0`。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL in 21s`，`build/libs/voxelhorizon-0.4.0.jar`；`gradle.properties::version=0.4.0` = CHANGELOG 第一标题。
- [x] 文档更新：docs/状态.md、docs/工程.md、docs/设计.md、docs/接口.md、README 指到 P3 / REQ-004。
