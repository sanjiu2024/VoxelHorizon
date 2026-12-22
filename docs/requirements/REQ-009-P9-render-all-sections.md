# REQ-009 · VoxelHorizon P9：渲染 3×3 全部 section

- **状态**：已完成
- **对应版本**：0.8.0 → 0.9.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

把 P8 只画中心 section 的渲染器扩展为绘制 3×3 采样到的全部非空 section：

- `ClientLodGlRenderer` 为每个 `LodSection` 单独 `glGenBuffers/glBufferData`；
- 每帧遍历全部已上传 VBO，统一相机平移/状态，逐 section `glDrawArrays(GL_QUADS)`；
- 保留 `glPolygonOffset(-1,-1)`；日志输出 `uploading <n> sections (<q> quads, <v> vertices)`。

## 2. 为什么

P8 已经采到 3×3 的 section 并建好 mesh，但只画中心。P9 让外圈 section 真正进入渲染，验证多 section 选择与提交链路。

## 3. 不做什么

- 不做 shader、纹理、光照、透明材质、Celeritas 集成、持续更新。
- 不做按距离剔除/优先级队列；3×3 全画。
- 不改 GTNH 实例。

## 4. 验收标准

- [ ] dev client 日志 `world probe: PASS ... sampled=9 nonEmpty=8 ...`。
- [ ] dev client 日志 `lod gl renderer: uploading 8 sections (25362 quads, 101448 vertices)`（数值随世界/时间可能变化）。
- [ ] 截图显示 3×3 多个 section 的彩色 LOD 面（`docs/evidence/p9-devclient-lod-all.png`）。
- [ ] `./gradlew test` 通过（32 tests / 0 fail）。
- [ ] `./gradlew build` 通过；`version=0.9.0` = CHANGELOG 第一标题。
- [ ] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 单 section VBO + polygon offset 已可见（P8） | P8 实测 | 逐 section VBO 复用同一路径 |
| 合并 9 section 单 VBO 在 1.7.10 runtime 未产生可见几何 | P8 尝试 | P9 不用合并 VBO，改逐 section |
| 3×3 采样耗时约数十 ms | P8 实测 | 只做一次，后续 P10 做增量 |
| 测试时窗口失焦会暂停/死亡 | P8 实测 | 测试临时 `pauseOnLostFocus:false` + VHTest + 禁用伤害/冻结下落 |

## 6. 方案

1. `ClientLodGlRenderer`：`List<UploadedSection>`，每 section 一个 VBO，保留 base 坐标打包。
2. 采样列表变化时重建 VBO 列表；每帧统一设置状态后遍历绘制，最后恢复状态。
3. 版本 0.9.0，测试，dev client VHTest 验证 + 截图。

**跳过独立调研/审计划：复用 P8 的 3×3 采样、LodSection 与单 VBO 已验证路径；本步只是从画中心改为画全部。**

## 7. 天花板

- 3×3 全画，无 LOD 层级/距离剔除；无纹理/光照/shader。
- 每个 section 独立 VBO，draw call 数 = section 数（当前 8）。
- 仍只采样一次，不随玩家移动更新。

## 8. 验收记录

- [x] dev client 日志 `world probe: PASS ... sampled=9 nonEmpty=8 nonAir=46359 quads=25362`。
- [x] dev client 日志 `lod gl renderer: uploading 8 sections (25362 quads, 101448 vertices)`。
- [x] 截图 `docs/evidence/p9-devclient-lod-all.png`。
- [x] `./gradlew test --no-daemon` → 32 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.9.0.jar`。
- [x] 版本 0.9.0 = CHANGELOG 第一标题；文档更新。
