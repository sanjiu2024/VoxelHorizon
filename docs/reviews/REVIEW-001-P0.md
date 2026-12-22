# VoxelHorizon P0 审查记录

日期：2026-12-22

## 计划审查（subagent 043df27e，通用入口）

7 条意见：

1. LWJGL 3.4.3 是否存在 → 已核实：GTNH 实例的 `D:\mc\.minecraft\libraries\org\lwjgl\...\3.4.3` jar 存在，探针实测通过。
2. checksum 用整数算法 → 采纳：Java/C++ 同 64-bit quad 编码 + FNV-1a 整数 checksum。
3. 先探针后 mesher → 采纳执行顺序。
4. ForgeGradle/Java 25 模板构建 → 已实测 `gradlew.bat build` `BUILD SUCCESSFUL in 25s`。
5. 反向验证不脏工作区 → 采纳：复制到 `build/reverse/native`，原工作区不动。
6. 公开仓库 → 用户要求 PUBLIC；未含 Voxy 源码。
7. 隐藏窗口 → 已设 `GLFW_VISIBLE=false`、不 swap；输出 `GLFW_CONTEXT_VERSION=4.6`、`GLFW_OPENGL_PROFILE=204801`、`GLFW_VISIBLE=0`。

## 主测记录

- `pwsh -NoProfile -ExecutionPolicy Bypass -File tools/run_p0_tests.ps1` → exit 0，`P0 PASS`
- `pwsh -NoProfile -ExecutionPolicy Bypass -File tools/run_reverse_check.ps1` → exit 0，`REVERSE_CHECK=PASS (broken count=106692 != baseline=26172)`
- `gradlew.bat build --no-daemon` → `BUILD SUCCESSFUL in 25s`，`build/libs/voxelhorizon-0.1.0.jar`
- 证据摘要：`docs/evidence/p0-summary.md`

## std 测 / 无记忆找 bug

已派 subagent 7b56cba1（无记忆找 bug）与 7c25d8c5（std 测）；子代理运行超时、无回报。主会话按同一范围重跑 `run_p0_tests.ps1`（exit 0）与 `run_reverse_check.ps1`（exit 0），逐文件检查 mesher / Java 参考 / 探针 / 脚本：无阻塞发现。待后续轮次补子代理复核。
