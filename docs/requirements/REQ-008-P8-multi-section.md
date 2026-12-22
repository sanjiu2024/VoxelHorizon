# REQ-008 · VoxelHorizon P8：3×3 多 section 采样与中心选择渲染

- **状态**：已完成
- **对应版本**：0.7.0 → 0.8.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

把 P7 的单 32³ 采样扩成 3×3 区域，并保留中心 section 渲染：

- `LodSection`：`baseX/baseY/baseZ + LodMesh`；
- `ClientWorldProbe`：采样玩家所在 32³ 为中心、水平 3×3 共 9 个 32³ section，记录非空段与 quad 总数；
- `ClientLodGlRenderer`：选择中心 `LodSection` 上传 VBO 并绘制；加 polygon offset 避免与原地形 z-fighting；
- 日志同时给出采样范围与渲染的 section。

## 2. 为什么

P7 只渲染一个 32³ 区域；P8 要先把采样扩到 3×3 并建立 section 选择结构，为后续多 section 渲染、LOD 层级选择打基础。

## 3. 不做什么

- 不渲染 3×3 的全部 section（只渲染中心 section；其余已采样、已建 mesh）。
- 不做 shader、纹理、光照、透明材质、Celeritas 集成、持续更新。
- 不改 GTNH 实例。

## 4. 验收标准

- [ ] `LodSection` 存在，`ClientWorldProbe` 返回 3×3 采样列表与中心 section。
- [ ] dev client 日志 `world probe: PASS center=... sampled=9 nonEmpty=<n> nonAir=<n> quads=<n>`。
- [ ] dev client 日志 `lod gl renderer: rendering center section <q> quads (<v> vertices)`。
- [ ] 截图显示中心 section 的彩色 LOD 面（`docs/evidence/p8-devclient-lod-center.png`）。
- [ ] `./gradlew test` 仍通过（32 tests / 0 fail）。
- [ ] `./gradlew build` 通过；`version=0.8.0` = CHANGELOG 第一标题。
- [ ] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 9 个 32³ 采样在 1.7.10 世界可承受 | P8 实测 8 个非空、约 4.6 万 nonAir | 一次采样约数十 ms 级，当前只做一次 |
| LOD 面与原地形同面会 z-fighting | P7/P8 实测 | 调试渲染加 `glPolygonOffset(-1,-1)` |
| 自动进世界需要测试世界与不掉落保护 | P8 实测 VHTest / 禁用伤害 / 冻结下落 | 仅测试用 |

## 6. 方案

1. `core/LodSection`：保存 section base 与 `LodMesh`。
2. `ClientWorldProbe`：3×3 采样；中心 section 单独保存；日志记录 `sampled=9/nonEmpty/nonAir/quads`。
3. `ClientLodGlRenderer`：上传中心 section 的 `LodMeshBuffer`；绘制前 `glPolygonOffset(-1,-1)`；其余逻辑复用 P7。
4. 版本 0.8.0，测试，dev client VHTest 验证 + 截图。

**过程说明：先尝试 GLSL shader 渲染器，但在 1.7.10 runtime 下未能产生可见几何，已回退到 P7 验证过的 VBO 路径，并把 P8 范围定为多 section 采样/选择。跳过独立审计划。**

## 7. 天花板

- 3×3 只采样，只画中心 section；外圈 section 尚未进入渲染。
- 无 shader/纹理/光照；不是最终画质。
- 只做一次采样，不随玩家移动更新。

## 8. 验收记录

- [x] `LodSection` + `ClientWorldProbe` 3×3 采样：`sampled=9 nonEmpty=8 nonAir=46359 quads=25362`。
- [x] `ClientLodGlRenderer` 中心 section：`rendering center section 3706 quads (14824 vertices)`。
- [x] 截图 `docs/evidence/p8-devclient-lod-center.png`。
- [x] `./gradlew test --no-daemon` → 32 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.8.0.jar`。
- [x] 版本 0.8.0 = CHANGELOG 第一标题；文档更新。
