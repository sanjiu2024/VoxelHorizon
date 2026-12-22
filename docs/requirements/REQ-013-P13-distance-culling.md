# REQ-013 · VoxelHorizon P13：5×5 采样与 80 格距离剔除

- **状态**：已完成
- **对应版本**：0.12.0 → 0.13.0
- **提出**：用户，2026-12-23，“继续”

---

## 1. 要做什么

扩大采样面并按距离只绘制附近 section：

- `ClientWorldProbe` 采样半径从 3×3 扩到 5×5（25 个 32³ section）；
- 以玩家坐标到 section 中心 (base+16) 的 3D 距离判断，`<=80` 格才进入 `renderSections`；
- `ClientLodGlRenderer` 改为只渲染 `renderSections`；
- 日志增加 `sampled=25 visible=<n>`。

## 2. 为什么

P12 的 3×3 覆盖太小、也没有裁剪；P13 先建立“采样范围 > 渲染范围”的分离，为后续 LOD 层级/按距离降级铺路。

## 3. 不做什么

- 不做按距离切换不同 mesh 精度（LOD 层级），只做可见/不可见。
- 不做 frustum culling；不做后台线程/增量。
- 不做 shader。

## 4. 验收标准

- [x] 日志 `sampled=25 visible=<n>`；`ClientLodGlRenderer` `uploading <visible> sections (...)`。
- [x] `./gradlew test` 通过（34 tests / 0 fail）。
- [x] `./gradlew build` 通过；`version=0.13.0` = CHANGELOG 第一标题。
- [x] 截图 `docs/evidence/p13-devclient-lod-cull.png`。
- [x] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| `LodSection` 有 baseX/Y/Z | P8 | 中心 = base+16 |
| 5×5 采样 25 个 32³ 区域 | 本机 i7/36核/63G | 主线程一次性采样更重；仅 center 变化时触发 |
| 80 格半径 | 设计值 | 5×5 四角被剔除，可见约 21 个非空 section |

## 6. 方案

1. `SAMPLE_RADIUS_SECTIONS=2`；循环 -2..2。
2. 计算玩家 `(px,py,pz)` 到 `(bx+16,baseY+16,bz+16)` 的平方距离；`<=80²` 加入 `renderSections`。
3. 渲染器读取 `getRenderSections()`，其余沿用 P9/P10/P11。
4. 版本 0.13.0，测试，dev client 验证 + 截图。

**跳过独立调研/审计划：距离公式与 section 中心都是已有数据；本步只加过滤列表。**

## 7. 天花板

- 无真正 LOD 层级：远处仍用同一套 32³ mesh；只是画/不画。
- 无 frustum culling；距离外整体跳过。
- 5×5 采样在主线程，可能卡顿；P14 再优化。

## 8. 验收记录

- [x] `world probe: PASS ... sampled=25 visible=19 nonEmpty=22 nonAir=117486 quads=55048`。
- [x] `lod gl renderer: uploading 19 sections (44684 quads, 178736 vertices)`。
- [x] 截图 `docs/evidence/p13-devclient-lod-cull.png`。
- [x] `./gradlew test --no-daemon` → 34 tests / 0 fail。
- [x] `./gradlew build --no-daemon` → `BUILD SUCCESSFUL`，`build/libs/voxelhorizon-0.13.0.jar`。
- [x] 版本 0.13.0 = CHANGELOG 第一标题；文档更新。
