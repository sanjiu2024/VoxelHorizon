# P3 验收证据摘要

日期：2026-12-22 · VoxelHorizon 0.4.0

## JUnit 5（`./gradlew test --no-daemon`）

```
BUILD SUCCESSFUL in 22s
25 tests completed, 0 failed

新增：LodSectionBuilderTest 3
原有：MipperTest 4、SectionCodecTest 1、SectionConverterTest 3、SectionPaletteTest 2、SectionSourceTest 2、VoxelizedSectionTest 4、WorldEngineTest 6
```

## Gradle build（`./gradlew build --no-daemon`）

```
BUILD SUCCESSFUL in 21s
build/libs/voxelhorizon-0.4.0.jar
```

## 新增类型

- `com.sanjiu.voxelhorizon.core.LodSectionBuilder`
- `com.sanjiu.voxelhorizon.integration.ClonedChunkSectionBatch`
- `com.sanjiu.voxelhorizon.integration.ChunkSectionIngest`
