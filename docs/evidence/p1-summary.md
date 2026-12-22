# P1 验收证据摘要

日期：2026-12-22 · VoxelHorizon 0.2.0

## JUnit 5（`./gradlew test --no-daemon`）

```
BUILD SUCCESSFUL in 22s
14 tests completed, 0 failed

MipperTest          4 tests
SectionCodecTest    1 test
SectionConverterTest 3 tests
SectionPaletteTest  2 tests
VoxelizedSectionTest 4 tests
```

## Gradle build（`./gradlew build --no-daemon`）

```
BUILD SUCCESSFUL in 26s
build/libs/voxelhorizon-0.2.0.jar
```

## 外部库

- `org.junit.jupiter:junit-jupiter:5.11.4`
- `org.junit.platform:junit-platform-launcher:1.11.4`
- `com.github.luben:zstd-jni:1.5.7-4`

完整输出见 `build/evidence/p1/gradle-test-tail.txt`、`build/evidence/p1/test-results-summary.txt`（不入库，可重跑复现）。
