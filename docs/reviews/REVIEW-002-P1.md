# VoxelHorizon P1 审查记录

日期：2026-12-22 · REQ-002

## 计划审查（subagent 35b5f783，通用入口）

- 最易返工：先锁 40-bit 位段 → 采纳（VoxelizedSection 集中定义 stateId 20 + biome12 + light4+4）。
- 隐含依赖：先定 8 份快照 2×2×2 索引序 → 采纳（`SectionConverter.snapshotIndex = sx | sy<<1 | sz<<2`）；Gradle 必须 `useJUnitPlatform()` → 已加。
- 更简单：Palette vs 直压 → P1 保留 SectionPalette（REQ 要求），不阻塞。

## 主测

- `./gradlew test --no-daemon` → BUILD SUCCESSFUL in 22s，14 tests, 0 failures
- `./gradlew build --no-daemon` → BUILD SUCCESSFUL in 26s，build/libs/voxelhorizon-0.2.0.jar
- 证据：docs/evidence/p1-summary.md

## 调研记录（subagent efe3abd1，ClonedChunkSection API）

- `ClonedChunkSection`: `getBlock(int,int,int):Block`、`getBlockMetadata(int,int,int):int`、`getBiomeData():BiomeGenBase[]`、`getBiomeForNoiseGen(int,int):BiomeGenBase`、`getLightArray(EnumSkyBlock):NibbleArray`、`getSectionLightData():SectionLightData`。
- `SectionLightData.getRGB/getSkyRGB`：每通道 0-15 亮度，打包 `(r<<8)|(g<<4)|b`，无则 -1。
- `ClonedChunkSectionCache.acquire(int,int,int)` 用 section 坐标（`ChunkSectionPos.asLong`），`release(ClonedChunkSection[])`；方法 synchronized 但返回对象非线程安全、引用计数共享，用完即 release，勿留引用。
- `ExtendedBlockStorageExt` 继承 `getBlockLSBArray():byte[]`、`getMetadataArray()`、`getBlocklightArray()`、`getSkylightArray():NibbleArray`（另有 `getBlockMSBArray()`）。
