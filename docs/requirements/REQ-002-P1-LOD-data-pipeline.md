# REQ-002 · VoxelHorizon P1：32³ LOD section 数据管线

- **状态**：已完成
- **对应版本**：0.1.0 → 0.2.0
- **提出**：用户，2026-12-22，“你自己看着继续制作吧，并且可以引入外部库”

---

## 1. 要做什么

用户说：“你自己看着继续制作吧，并且可以引入外部库”。本轮把 VoxelHorizon 从 P0 探针推进到 **P1：32³ LOD section 数据管线核心**——用纯 Java、可单测验证：

- 16³ `SectionSnapshot`（blockId/meta/biome/blockLight/skyLight）→ 2×2×2 组装 → 32³ `VoxelizedSection`；
- 32³→ 2×2×2 `Mipper` 降采样（下一 LOD 级）；
- `SectionPalette` 调色板压缩；
- `SectionCodec` 用 Zstd 序列化/反序列化 roundtrip；
- JUnit 5 测试覆盖，外部库用 `junit-jupiter`、`zstd-jni`。

## 2. 为什么（不做的后果）

P0 只证明了 GL 4.6 能力。P1 先把最底层的数据格式、位布局、边界定义和压缩定死，否则 P2 的渲染层没有可用的数据模型，下一个人还得重猜一遍。

## 3. 不做什么

- 不接 Minecraft/Forge 世界、不调 `ClonedChunkSection`（P2）；不写 GL 渲染、GPU upload、Celeritas hook。
- 不做完整 WorldEngine、存储 DB、服务器同步、多人。
- 不做真实世界导入；数据用合成的 `SectionSnapshot`。
- 不优化性能到最终形态；只要正确 + 可测。

## 4. 验收标准

- [x] `./gradlew test` 通过 JUnit 5 测试并 exit 0（新增测试类覆盖 1~4）。
- [x] `VoxelizedSection`：32³ = 32768 个 `long`，单 voxel 打包 `stateId`（blockId 16 + meta 4）+ `biomeId` 12 + `blockLight` 4 + `skyLight` 4；get/set 往返和越界抛异常。
- [x] `SectionConverter.fromSnapshots(SectionSnapshot[8])`：8 个 16³ snapshot 按固定象限顺序拼成 32³，block/meta/biome/light 8 象限逐位一致；空 section 的 nonAirCount=0。
- [x] `Mipper.downsample(VoxelizedSection[8])`：32³ 的 5 级 mip 最多到 level 4（每级 2×2×2 降采样）；输出 32³；多数非 air block 取众数（tie 取最小 stateId），biome 众数，光取最大；测试通过。
- [x] `SectionCodec.encode/decode`：Zstd roundtrip 后 `long[32768]` 完全相等，且压缩后 < 原始 256KiB（测试数据）。
- [x] `SectionPalette`：`distinctCount`、`palette`、`indices` 往返；palette ≤ 65536（16-bit index）抛/截断规则明确。
- [x] `./gradlew build` 保持绿；`gradle.properties` 版本 = `CHANGELOG.md` 第一标题（0.2.0）。
- [x] 文档更新：docs/状态.md、docs/工程.md、docs/设计.md 指到 P1；README 链接 REQ-002。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| P0 已通过，项目可 Gradle build | `docs/状态.md` / `build/evidence/p0/summary.txt` | P1 直接在同一 Gradle 工程加代码 |
| Gradle `test` 当前 NO-SOURCE（没配测试） | `./gradlew build` 输出 `> Task :test NO-SOURCE` | 需要加 testImplementation + useJUnitPlatform |
| 模板 `enableModernJavaSyntax = jabel` | `gradle.properties:47` | 主代码写 Java 8 语法，避免 javac 25 新语法坑 |
| GTNH 原版 1.7.10 `ExtendedBlockStorage` 只有 8-bit blockLSB + 4-bit nibble MSB；GTNH EndlessIDs 可扩到 16-bit block id | `build/rfg/recompiled_minecraft-1.7.10.jar` javap + 实例 mods 有 endlessids 1.7.4 | P1 snapshot 的 blockId 用 `short`（16-bit）+ meta byte 4-bit |
| 实例 6GB VRAM / 3 份 hs_err native OOM | `D:\mc\.minecraft\versions\GTNH 2.9.3\hs_err_pid37572.log` 等 | P1 只做小数据测试（32³×8 = 2MB） |
| 外部库可用网络代理 127.0.0.1:7897 | 之前 Gradle 构建走过 | JUnit/zstd-jni 能从 mavenCentral 拉 |

## 6. 方案

1. 新建 `src/main/java/com/sanjiu/voxelhorizon/core/`：
   - `VoxelizedSection.java`：`SIZE=32`, `VOLUME=32768`, `long[] data`；位定义：stateId bits 0..19（`blockId (16) | meta (4) << 16`）、biome bits 20..31、blockLight bits 32..35、skyLight bits 36..39。
   - `SectionSnapshot.java`：16³ 源数据（`short[] blockIds` 4096、`byte[] meta` 4096、`short[] biome` 256、`byte[] blockLight` 4096、`byte[] skyLight` 4096）。
   - `SectionConverter.java`：`fromSnapshots(SectionSnapshot[8])`；象限 index = `sx | (sy << 1) | (sz << 2)`（无符号排序），x = sx*16+lx 等。
   - `Mipper.java`：`downsample(VoxelizedSection[8])` 2×2×2；选择：多数非空 state（tie 最小 stateId）、biome 众数、光最大。
   - `SectionPalette.java`：state->16-bit index map；`encode(long[] states)`/`decode()`。
   - `SectionCodec.java`：`MAGIC=VXHS`, version 1, raw `long[]` little-endian → `Zstd.compress` → frame; `decode` 校验 magic/version/length。
2. `src/test/java/...` 写 JUnit 5 tests：`VoxelizedSectionTest`, `SectionConverterTest`, `MipperTest`, `SectionPaletteTest`, `SectionCodecTest`。
3. `dependencies.gradle` 加 `testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")`、`testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")`、`implementation("com.github.luben:zstd-jni:1.5.7-4")`；`build.gradle.kts` 加 `tasks.test { useJUnitPlatform() }`。
4. 版本 0.1.0→0.2.0 并 CHANGELOG 加 `## [0.2.0] - 2026-12-22`。
5. 跑 `./gradlew test`、`./gradlew build` → 填 §8 → commit/push。

**计划已审：已审（subagent 35b5f783）。采纳：先锁 40-bit 位段、先定 8 份快照索引序、Gradle 必须 useJUnitPlatform；无阻塞。**

## 7. 天花板

- 只是纯 Java 数据核心：没有 ClonedChunkSection 真实适配、没有 WorldEngine、没有渲染。
- Mipper 是简化多数/最大算法，不是最终 Voxy 质量。
- 不读 GTNH 存档。

## 8. 验收记录

- [x] `./gradlew test --no-daemon` → `BUILD SUCCESSFUL in 22s`，`14 tests completed, 0 failed`（MipperTest 4 / SectionCodecTest 1 / SectionConverterTest 3 / SectionPaletteTest 2 / VoxelizedSectionTest 4），exit 0；见 `docs/evidence/p1-summary.md`。
- [x] `VoxelizedSection` 位段/get-set/越界测试 → `VoxelizedSectionTest` 4 tests 全过（stateId 20bit、biome12、blockLight4、skyLight4）。
- [x] `SectionConverter.fromSnapshots(SectionSnapshot[8])` → `SectionConverterTest` 3 tests 全过（8 象限逐位一致，空 section nonAirCount=0）。
- [x] `Mipper.downsample` → `MipperTest` 4 tests 全过（多数/tie/quadrant/light max；`MAX_LEVEL=4`）。
- [x] `SectionCodec` Zstd roundtrip → `SectionCodecTest` 1 test 全过（压缩后 < RAW_BYTES，反序列化数据相等）。
- [x] `SectionPalette` → `SectionPaletteTest` 2 tests 全过（`distinctCount`、palette/indices 往返、single palette=1）。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL in 26s`，`build/libs/voxelhorizon-0.2.0.jar`；`gradle.properties::version=0.2.0` = CHANGELOG 第一个标题。
- [x] 文档更新：docs/状态.md、docs/工程.md、docs/设计.md、README 已指到 P1 / REQ-002。
