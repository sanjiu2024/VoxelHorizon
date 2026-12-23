# REQ-024 · VoxelHorizon P24：邻居感知边界剔除与水面恢复

- **状态**：已完成（D3D12 实机复验通过）
- **对应版本**：0.23.0 → 0.24.0
- **提出**：用户，2026-12-23，指出 LOD 浮岛/孔洞，且 1024 区块被跳过水后看起来只剩原版

## 1. 要做什么

1. `LodSection` 保留 `coarse` 体素；
2. `LodMeshBuilder` 支持 6 邻居体素：边界外表面只在邻居对应格非实心时才生成；
3. `Lod256Job` 收集全部 4 层 LOD1，完成后按邻居重建网格，不再跳过所有边界；
4. 恢复水/流动水（8/9）参与 LOD，避免 1024 区块里海洋被整片丢掉。

## 2. 为什么

P23 的 `cullSectionBoundary` 对所有 section 边界直接跳过，导致相邻 section 接缝处缺失面，出现浮岛/孔洞；同时 LOD 跳过水后，海洋占多数的 1024 区块看起来像没渲染。P24 改成邻居感知剔除，并恢复水面。

## 3. 不做什么

- 不做水透明/折射；水 LOD 为不透明面。
- 不做异步采样/4096 格半径。
- 不改 1024 区块范围（32×32 chunks）。

## 4. 验收标准

- [x] `LodSection` 保存 coarse；`Lod1Sampler` 透传。
- [x] `LodMeshBuilder.build(section, neighbors)` 邻居实心时剔除边界；无邻居/空气时生成。
- [x] `Lod256Job` 4 层全部采样后按邻居重建。
- [x] 恢复 8/9 水块。
- [x] `./gradlew test` 通过（36 tests / 0 fail）。
- [x] 实机 D3D12 画面复验：`lod1024 probe ... nonEmpty=75 quads=181194 sampleMs=9044.145 jobTicks=256`；`uploading 75 sections (60833 quads, 364998 vertices, 29 batches)`；FPS 120。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 4 层 LOD1 = 256 section | 1024 区块 | 采样约 8.7s |
| 邻居重建需要全部 section | 本实现 | 先采样全部再建网格 |
| 水不透明 | 本实现 | 远处海面为蓝色实面 |

## 6. 方案

1. `LodSection` 加 `coarse`；`Lod1Sampler.buildFromSources` 传入。
2. `LodMeshBuilder` 新增 `build(section, VoxelizedSection[] neighbors)`；边界外检查邻居对应格。
3. `Lod256Job.all` 收集全部；`commitLod256` 建坐标 map，按 6 邻居重建 `LodMesh`。
4. 移除水块跳过。
5. 版本 0.24.0，单测，实机待复验。

**跳过独立调研/审计划：根因由 P23 截图与代码直接定位；先修复，实机复验被环境内存阻塞。**

## 7. 天花板

- 仍未异步/流式；1024 区块采样 8.7s。
- 水面不透明，不是 Voxy 级水面。
- 4096 格半径未完成。

## 8. 验收记录

- [x] `./gradlew test --no-daemon` → 36 tests / 0 fail。
- [x] `./gradlew compileJava --no-daemon` → BUILD SUCCESSFUL。
- [x] D3D12 实机画面复验：`docs/evidence/p24-devclient-d3d12-auto1024.png`；75 个非空 section、29 batches、FPS 120。
