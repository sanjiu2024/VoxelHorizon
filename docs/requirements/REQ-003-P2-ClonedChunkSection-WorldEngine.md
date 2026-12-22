# REQ-003 · VoxelHorizon P2：ClonedChunkSection 适配与 WorldEngine 骨架

- **状态**：已完成
- **对应版本**：0.2.0 → 0.3.0
- **提出**：用户，2026-12-22，“继续制作”

---

## 1. 要做什么

P1 的 32³ 数据核心只有合成快照。P2 把它接到 GTNH 2.9.3 的真实区块路径，并起 WorldEngine 骨架：

- `SectionSource` 接口 + `SectionSnapshot.fromSource(...)`：从任意 16³ 源生成 `SectionSnapshot`；
- `ClonedChunkSectionSource`：把 Angelica 的 `ClonedChunkSection` 适配为 `SectionSource`（blockId/metadata/biome/blockLight/skyLight）；
- `WorldEngine`：按 (level,x,y,z) 存 `VoxelizedSection`，`insertLevel0` 插入 0 级段并通过 `Mipper.downsample` 向上传播到 0~4 级 LOD（缺 8 个子段就停）；
- JUnit 5 测试覆盖适配与传播；版本 0.2.0→0.3.0。

## 2. 为什么（不做的后果）

没有这一层，P1 的 `VoxelizedSection` 永远只是测试数据：真实 `ClonedChunkSection` 可能拿错 block id/light/坐标，WorldEngine 不知道父段何时可算，P3 渲染层就没法从游戏拿数据。

## 3. 不做什么

- 不做渲染、GPU upload、Celeritas hook。
- 不做完整 WorldEngine（无持久化、无 LRU/引用计数、无并发、无 SectionSavingService）。
- 不读真实存档；`ClonedChunkSectionSource` 只编译验证，不启动 client。
- 不改 GTNH 实例。

## 4. 验收标准

- [x] `SectionSource` + `SectionSnapshot.fromSource(SectionSource)`：fake source 的所有 blockId/meta/biome/blockLight/skyLight 逐位一致；`SectionSnapshot implements SectionSource`。
- [x] `ClonedChunkSectionSource` 编译通过（`compileOnly com.github.GTNewHorizons:Angelica:2.2.53:dev` 能从 GTNH Maven 解析），实现 `SectionSource` 5 个方法；`getBlockId` 用 `Block.getIdFromBlock(section.getBlock(...))`、`getBiomeId` 用 `getBiomeForNoiseGen(...).biomeID`、光用 `getLightArray(EnumSkyBlock)*`。
- [x] `WorldEngine.insertLevel0` 在 8 个 level-0 子段齐时生成 level-1 父段（等于 `Mipper.downsample(children)`）；缺 1 个不生成；插入乱序也正确；`MAX_LOD_LAYER=4`；64 个 level-0 可生成 1 个 level-2。
- [x] `./gradlew test` 全绿（新增 P2 测试；总数 > P1 的 14）；
- [x] `./gradlew build` 全绿；`gradle.properties::version=0.3.0` = CHANGELOG 第一标题；
- [x] 文档更新。

## 5. 已知约束（调研事实）

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| ClonedChunkSection API：`getBlock(x,y,z):Block`、`getBlockMetadata`、`getBiomeData()`、`getBiomeForNoiseGen(x,z)`、`getLightArray(EnumSkyBlock):NibbleArray`、`getSectionLightData()` | `mods/angelica-2.2.53.jar` javap / subagent efe3abd1 报告 | 适配用这些 getter |
| SectionLightData.getRGB/getSkyRGB 每通道 0-15，打包 `(r<<8)|(g<<4)|b`，无则 -1 | subagent 报告 | 可直接用 getLightArray 时优先 NibbleArray |
| ClonedChunkSectionCache.acquire(x,y,z) 是 section 坐标；release(ClonedChunkSection[])；方法 synchronized 但返回对象非线程安全、引用计数共享 | subagent 报告 | 适配器只借用快的 snapshot，不保留引用 |
| Angelica 2.2.53 在 GTNH Maven：groupId `com.github.GTNewHorizons`，artifact `Angelica`，classifier `dev` | nexus metadata 200 | `compileOnly "com.github.GTNewHorizons:Angelica:2.2.53:dev"` |
| 1.7.10 `Block.getIdFromBlock(Block)`、`BiomeGenBase.biomeID`、`NibbleArray.get(x,y,z)` 存在 | build/rfg/recompiled_minecraft-1.7.10.jar javap | 适配器可编译 |
| 上一轮 `SectionSnapshot` 是 public fields：blockIds short[4096]、metadata byte[4096]、biomeIds short[256]、blockLight byte[4096]、skyLight byte[4096] | `src/main/java/.../SectionSnapshot.java` | fromSource 按这些写 |

## 6. 方案

1. `core/SectionSource.java` 接口（5 个 getter，均 int）。
2. `SectionSnapshot implements SectionSource` + `static SectionSnapshot fromSource(SectionSource src)`。
3. `integration/ClonedChunkSectionSource.java`：wrap `ClonedChunkSection`，构造时缓存 `getLightArray(EnumSkyBlock.BLOCK/SKY)`（可为 null → 0）；`getBlockId -> Block.getIdFromBlock(section.getBlock)`, `getMetadata`, `getBiomeId -> section.getBiomeForNoiseGen(x,z).biomeID`, lights -> nibble.get。
4. `core/WorldEngine.java`：`Map<SectionKey,VoxelizedSection>`（SectionKey level/x/y/z，equals/hashCode；无坐标位宽限制）；`key(level,x,y,z)`；`put/get/sectionCount`；`insertLevel0(x,y,z,s)` 存 level0 后 for l=1..4 取 `(px,py,pz)` 的 8 个子段（`px<<1|sx` 等），齐则 `Mipper.downsample(children)` 存入父段，否则 return；使用 `Math.floorDiv` 处理负坐标。
5. `src/test/java`：`SectionSourceTest`/`WorldEngineTest`；测试无 Minecraft 依赖。
6. `dependencies.gradle` 加 `compileOnly "com.github.GTNewHorizons:Angelica:2.2.53:dev"`（只编译）。
7. 版本 0.3.0；CHANGELOG；docs 状态。

**计划已审：已审（subagent 5886fd70）。采纳：按 level 分表/自定义 SectionKey 防坐标位宽；fromSource 当场深拷贝；先契约+fake 测试 -> adapter -> WorldEngine。**

## 7. 天花板

- WorldEngine 是内存 HashMap 骨架，无并发/持久化/引用计数。
- ClonedChunkSectionSource 只做编译验证，无实机测试。
- 不覆盖 `getBiomeData()` 顺序问题（用 getBiomeForNoiseGen）。

## 8. 验收记录

- [x] `SectionSource` + `SectionSnapshot.fromSource` → `SectionSourceTest` 2 tests 全过（逐位一致 + SectionSnapshot implements SectionSource）。
- [x] `ClonedChunkSectionSource` → `compileJava` 成功（Angelica 2.2.53 dev compileOnly），实现 5 个 getter；`Block.getIdFromBlock` / `getBiomeForNoiseGen(...).biomeID` / `getLightArray(EnumSkyBlock.Block/Sky).get`；无 runtime test。
- [x] `WorldEngine` → `WorldEngineTest` 6 tests 全过（1/8 不建 parent、8 建 level1、乱序、64 建 level2、负坐标、key）。
- [x] `./gradlew test --no-daemon` → `BUILD SUCCESSFUL in 21s`，`22 tests completed, 0 failed`。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL in 20s`，`build/libs/voxelhorizon-0.3.0.jar`；`gradle.properties::version=0.3.0` = CHANGELOG 第一标题。
- [x] 文档更新：docs/状态.md、docs/工程.md、docs/设计.md、README 指到 P2 / REQ-003。
