# REQ-006 · VoxelHorizon P6：CPU LOD mesher + 世界内调试渲染

- **状态**：已完成
- **对应版本**：0.5.0 → 0.6.0
- **提出**：用户，2026-12-22，“你自己继续测试和制作吧”

---

## 1. 要做什么

把 P5 的真实世界 32³ `VoxelizedSection` 变成可画的 quad，并在 dev client 的世界里用 Tessellator 画出来：

- `LodMeshBuilder.build(VoxelizedSection)`：暴露面剔除 → 64-bit quad（与 P0 C++ 编码一致）；
- `LodMesh`：quad 数组 + count；
- `ClientWorldProbe` 采样后构建 mesh 并保存；
- `ClientLodDebugRenderer`：`RenderWorldLastEvent` 中用 `Tessellator` 画彩色 quad（调试用，非最终渲染）。

## 2. 为什么

P5 只证明数据能读进内存；P6 要证明 32³ 数据能变成可绘制几何，并在真实世界画出来。

## 3. 不做什么

- 不做 Voxy 级 GPU 渲染/SSBO/indirect；不做纹理、光照、透明 pass、Celeritas 集成。
- 不做 greedy merge；只做暴露面剔除。
- 不改 GTNH 实例。

## 4. 验收标准

- [ ] `LodMeshBuilder`：空 section 0 quad；单方块 6 面；相邻两方块 10 面；满 32³ 只有外表面 6×32²=6144；`LodMesh.quad` 越界抛异常。
- [ ] `./gradlew test` 通过（P5 25 + LodMeshBuilderTest 4 = 29 tests，0 fail）。
- [ ] `./gradlew build` 通过；`version=0.6.0` = CHANGELOG 第一标题。
- [ ] dev client 进世界日志 `world probe: PASS ... quads=<n>`，`quads > 0`；截图显示彩色调试面。
- [ ] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 1.7.10 Tessellator 可用 startDrawingQuads/addVertex/setColorRGBA_F/draw | build/rfg/recompiled_minecraft-1.7.10.jar javap | 调试渲染直接用 Tessellator |
| RenderWorldLastEvent 在 recompiled_minecraft jar 中 | unzip 列表 | 用 Forge 事件总线注册 |
| P5 已能真实世界采样 32³ | P5 实测 | 可直接对 sampledSection 建 mesh |

## 6. 方案

1. `core/LodMesh`、`core/LodMeshBuilder`（64-bit quad：x 5b/y 5b/z 5b/face 3b/blockId 16b）。
2. `ClientWorldProbe` 保存 sampledSection/sampledMesh/base 坐标，日志加 `quads=`。
3. `ClientLodDebugRenderer`：`RenderWorldLastEvent`；`GL11` 保存状态、关纹理/剔除/光照、开 blend；逐 quad 按 face 画 4 个顶点，按 blockId 哈希上色；Tessellator 画。
4. `VoxelHorizon.init` 注册 `MinecraftForge.EVENT_BUS` 渲染器。
5. 版本 0.6.0，测试，dev client 进世界截图。

**跳过独立调研/审计划：复用 P0 mesher 编码和 P5 世界采样；Tessellator/Forge 事件 API 已在本机 jar 中 javap 核实，小步调试渲染。**

## 7. 天花板

- 调试渲染不是最终渲染器：无纹理/无光照/无 GPU 加速/可能被地形遮挡。
- 只在采样 32³ 区域画一次，不随玩家移动更新。
- 无透明/半透明材质区分。

## 8. 验收记录

- [x] `LodMeshBuilder`：4 个单测通过（空 0 / 单方块 6 / 相邻 10 / 满 32³ 6144）；`LodMesh.quad` 越界抛 `IndexOutOfBoundsException`。
- [x] `./gradlew test --no-daemon` → `BUILD SUCCESSFUL in 16s`，29 tests / 0 failed。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.6.0.jar`。
- [x] `runClient25`（autoworld 标记）→ `world probe: PASS ... quads=1196`、`debug renderer: drawing 1196 quads`；截图 `docs/evidence/p6-devclient-lod-debug.png`。
- [x] 版本 0.6.0 = CHANGELOG 第一标题；文档更新。
