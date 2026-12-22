# REQ-007 · VoxelHorizon P7：GL 顶点缓冲与 LOD 绘制

- **状态**：已完成
- **对应版本**：0.6.0 → 0.7.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

把 P6 的 Tessellator 调试面替换为 GL 顶点缓冲绘制：

- `LodMeshBuffer.pack(LodMesh, baseX, baseY, baseZ)`：把 quad 展开成 4 顶点 × (x,y,z,r,g,b,a) 的交错顶点数组；
- `ClientLodGlRenderer`：首次绘制时 `glGenBuffers` + `glBufferData` 上传 ARRAY_BUFFER，之后 `glDrawArrays(GL_QUADS)`；
- 更新 `VoxelHorizon.init` 注册新渲染器；删除旧的 `ClientLodDebugRenderer`。

## 2. 为什么

P6 只能证明数据能画；P7 要证明几何能进入 GL 缓冲并由 GPU 绘制，为后续 LOD section 选择、SSBO/indirect 和正式 shader 打基础。

## 3. 不做什么

- 不做 shader、纹理、光照、透明材质区分、SSBO、indirect draw、Celeritas 集成。
- 不做持续区块更新；只绘制 P5 采样的一次 32³ 区域。
- 不改 GTNH 实例。

## 4. 验收标准

- [x] `LodMeshBuffer`：单方块 24 顶点；带 base 偏移的 +X 面首顶点坐标正确；满 32³ 为 6144×4=24576 顶点；越界抛异常。
- [x] `./gradlew test` 通过（P6 29 + LodMeshBufferTest 3 = 32 tests，0 fail）。
- [x] `./gradlew build` 通过；`version=0.7.0` = CHANGELOG 第一标题。
- [x] dev client 进世界日志 `lod gl renderer: uploading 1196 quads (4784 vertices)`；截图显示 GL 绘制的彩色面。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 1.7.10 游戏上下文支持 `GL15` buffer 与 client arrays | P6 Tessellator 已用 GL11 状态；LWJGL 3.4.3 | 用兼容式 vertex/color pointer，暂不写 shader |
| `RenderManager.renderPosX/Y/Z` 在 `RenderWorldLastEvent` 前更新 | `RenderGlobal.java` 源码 | 用静态相机偏移平移 |
| P5/P6 已在 dev client 进入真实世界并采样 1196 quads | P6 实测 | 可直接复用采样结果测试 |

## 6. 方案

1. `core/LodMeshBuffer`：按 face 展开 4 顶点，颜色按 blockId 哈希；提供 `asFloatBuffer()`。
2. `client/ClientLodGlRenderer`：每 mesh 上传一次 VBO；`glPushMatrix` + `glTranslated(-renderPos)`；关闭纹理/剔除/光照，开 blend；`glVertexPointer/glColorPointer/glDrawArrays(GL_QUADS)`；恢复状态。
3. `VoxelHorizon.init` 改为注册 `ClientLodGlRenderer`；删除旧调试渲染器。
4. 版本 0.7.0，测试，dev client autoworld 验证 + 截图。

**跳过独立调研/审计划：复用 P6 的几何与 P0 的 GL 4.6 能力实测；本步只是把 Tessellator 换为 VBO，事实已由 P6 和本机 javap 核实。**

## 7. 天花板

- 兼容式 client arrays，不是现代 VAO/shader 管线。
- 无纹理/光照/透明；不是最终画质。
- 只画一个采样区域，无 LOD 层级选择/裁剪。

## 8. 验收记录

- [x] `LodMeshBufferTest`：4 测试通过（24 顶点、base 偏移、满 32³ 24576 顶点、越界异常）。
- [x] `./gradlew test --no-daemon` → `BUILD SUCCESSFUL`，32 tests / 0 failed。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.7.0.jar`。
- [x] `runClient25`（autoworld）→ `world probe: PASS ... quads=1196`、`lod gl renderer: uploading 1196 quads (4784 vertices)`；截图 `docs/evidence/p7-devclient-lod-gl.png`。
- [x] 版本 0.7.0 = CHANGELOG 第一标题；文档更新。
