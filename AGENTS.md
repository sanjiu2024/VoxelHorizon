# VoxelHorizon — agent 项目约定

状态/日期：2026-12-23 · P22 SDL GPU 后端 + 256/1024 区块合并渲染通过

## 必读

先读 [docs/状态.md](docs/状态.md) 和 [docs/requirements/REQ-001-P0-GL46-mesher.md](docs/requirements/REQ-001-P0-GL46-mesher.md)。需求边界以 REQ 文档为准。

## 命令（已实测）

```powershell
# P0 全流程：CMake 构建 + GL 4.6 探针 + Java/C++ mesher 对比
pwsh -NoProfile -File tools\run_p0_tests.ps1

# 反向验证：改坏 C++ mesher 的面剔除，比较必须失败
pwsh -NoProfile -File tools\run_reverse_check.ps1
```

```bat
cmake -S native -B build\native -G "Visual Studio 18 2026" -A x64
cmake --build build\native --config Release
```

- C++ 编译器：`D:\Program Files (x86)\18\VC\Tools\MSVC\14.52.37025\bin\Hostx64\x64\cl.exe`（MSVC 19.52）
- P0 证据目录：`build/evidence/p0/`（不入库，docs/状态.md 记录摘要）

## 开发客户端

```powershell
$env:GRADLE_USER_HOME='D:/gtnh模组优化/.gradle-home'
$env:TEMP='D:/gtnh模组优化/.tmp'; $env:TMP='D:/gtnh模组优化/.tmp'
.\gradlew.bat runClient25 --no-daemon --username Developer
```

日志：`run/client/logs/`；证据：`docs/evidence/p22-summary.md`、`docs/evidence/p22-devclient-sdlgpu-256lod.png`、`docs/evidence/p22-devclient-sdlgpu-1024lod.png`。

自动进世界（测试用）：创建 `run/client/voxelhorizon-autoworld` 后运行 `runClient25`，退出后删除该标记。

## 代码约定

- C++ 标准 C++17；对外只导出 `extern "C"` 的 C ABI（`native/include/voxelhorizon_native.h`）；不跨边界传 STL/异常/虚类。
- Java 目标 JDK 21-25；`Tags.VERSION` 由 Gradle 生成；不依赖 JDK 25 专属 API。
- 包名：`com.sanjiu.voxelhorizon`；modId：`voxelhorizon`。
- 版本号唯一来源：`gradle.properties` 的 `version`；每次功能变更同步 `CHANGELOG.md` 第一个 `## [x]` 标题。
- 每个 REQ 的 §8 只填**实际跑过的命令 + 实际输出**；没跑过的不勾。

## 禁区

- **不要复制 Voxy（MCRcortex/voxy）的源码**：`LICENSE.md` 是 All-Rights-Reserved；只做独立实现或接口级参考。
- 不要改 `D:\mc\.minecraft\versions\GTNH 2.9.3` 的 mods/config（P0 只读探针）。
- 不提交 `build/`、`.gradle/`、`tools/gl_probe/lib/*.jar`、本地路径 tmp 文件。
- 不把 `long[]` 直接传给 native；跨边界用 off-heap buffer（后续阶段）。
- 6GB VRAM / 实例已有 native OOM：所有内存测试必须设硬上限。

