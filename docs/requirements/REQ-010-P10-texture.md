# REQ-010 · VoxelHorizon P10：方块纹理映射

- **状态**：已完成
- **对应版本**：0.9.0 → 0.10.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

让 3×3 LOD section 使用 1.7.10 方块纹理图集绘制：

- `LodMeshBuilder` 把 block metadata 编进 quad（bits 34..37）；
- `LodTextureLookup` 返回面 UV 矩形；`MinecraftTextureLookup` 用 `Block.getIcon(side, meta)` 取图标；
- `LodMeshBuffer` 顶点扩展为 9 float：位置 3 + 颜色 4 + UV 2；颜色改为面明暗（顶 1.0、底 0.5、X 0.7、Z 0.85）；
- `ClientLodGlRenderer` 绑定 `Minecraft.getTextureMapBlocks().getGlTextureId()`，上传 UV 并 `glTexCoordPointer`。

## 2. 为什么

P9 只画纯色面；P10 让 LOD 面带上原版方块纹理，是向 Voxy 级画质迈出的第一步。

## 3. 不做什么

- 不做光照（sky/block light）、透明/半透明材质区分、动画纹理、mipmap、shader、SSBO。
- 不改 GTNH 实例；不写存档。
- 不保证所有 mod 方块图标都正确（无图标回退石头）。

## 4. 验收标准

- [x] `LodMeshBuilder` meta bits 34..37；`LodMeshBuffer.pack(..., lookup)` 输出 UV；meta/UV 单测通过。
- [x] `./gradlew test` 通过（32 + 1 = 33 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.10.0` = CHANGELOG 第一标题。
- [x] dev client 日志 `uploading 8 sections (...)`；截图显示带原版纹理的 LOD 面。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 1.7.10 `Block.getIcon(side, meta)` 返回 `IIcon`，有 minU/maxU/minV/maxV | `javap` 本机 recompiled jar | 可生成 UV |
| `Minecraft.getTextureMapBlocks().getGlTextureId()` 可取方块图集 | `javap` | 直接绑定图集纹理 |
| `LodMeshBuffer` 用 direct FloatBuffer 上传 | P7 实测 | 顶点格式改为 9 float / 36 字节 |

## 6. 方案

1. `LodMeshBuilder` 在 quad 位 34..37 写入 meta。
2. `LodTextureLookup` + `MinecraftTextureLookup`：face→side 映射，取图标 UV；空图标回退 `Blocks.stone`。
3. `LodMeshBuffer` 9 float 顶点，UV 按面方向展开；面明暗颜色。
4. `ClientLodGlRenderer` 绑定方块图集，stride 36，`glTexCoordPointer(2, GL_FLOAT, 36, 28L)`。
5. 版本 0.10.0，测试，dev client 验证 + 截图。

**跳过独立调研/审计划：API 已用 javap 本机核实；本步只扩展顶点格式与纹理绑定，复用 P9 已验证的 section/VBO 路径。**

## 7. 天花板

- 无光照/透明/anim/mipmap；纹理 UV 方向按面近似，不处理所有 mod 自定义模型。
- 仍只做一次采样；无 LOD 层级选择。
- 只在本机 Windows / GTX 1060 验证。

## 8. 验收记录

- [x] `LodMeshBuilder` meta bits 34..37；`LodMeshBuffer` 9 float 顶点；`passesMetaAndPacksUv` 通过。
- [x] `./gradlew test --no-daemon` → `BUILD SUCCESSFUL`，33 tests / 0 failed。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.10.0.jar`。
- [x] `runClient25`（VHTest）→ `world probe: PASS ... nonEmpty=8 nonAir=46360 quads=25366`、`uploading 8 sections (25366 quads, 101464 vertices)`；截图 `docs/evidence/p10-devclient-lod-texture.png`。
- [x] 版本 0.10.0 = CHANGELOG 第一标题；文档更新。
