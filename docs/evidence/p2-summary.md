# P2 验收证据摘要

日期：2026-12-22 · VoxelHorizon 0.3.0

## JUnit 5（`./gradlew test --no-daemon`）

```
BUILD SUCCESSFUL in 21s
22 tests completed, 0 failed

新增：SectionSourceTest 2、WorldEngineTest 6
原有：MipperTest 4、SectionCodecTest 1、SectionConverterTest 3、SectionPaletteTest 2、VoxelizedSectionTest 4
```

## Gradle build（`./gradlew build --no-daemon`）

```
BUILD SUCCESSFUL in 20s
build/libs/voxelhorizon-0.3.0.jar
```

## Angelica compileOnly

- `com.github.GTNewHorizons:Angelica:2.2.53:dev`（GTNH Maven）→ compileJava 通过
- `ClonedChunkSectionSource` 使用 `Block.getIdFromBlock`、`getBiomeForNoiseGen(...).biomeID`、`getLightArray(EnumSkyBlock.Block/Sky).get(...)`

完整输出见 `build/evidence/p2/gradle-test-tail.txt`、`build/evidence/p2/gradle-build-tail.txt`、`build/evidence/p2/test-results-summary.txt`（不入库，可重跑复现）。
