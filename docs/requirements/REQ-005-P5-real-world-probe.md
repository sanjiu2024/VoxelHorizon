# REQ-005 · VoxelHorizon P5：真实世界 32³ 采样探针

- **状态**：已完成
- **对应版本**：0.4.0 → 0.5.0
- **提出**：用户，2026-12-22，“你自己进真实世界测试去，并且继续制作”

---

## 1. 要做什么

在 dev client 真实进入世界后，用真实 `World` 数据跑通 `SectionSource -> SectionSnapshot -> 32³ VoxelizedSection`：

- `WorldSectionSource(World, baseX, baseY, baseZ)`：16³ 局部坐标读 block/metadata/biome/blockLight/skyLight；
- `WorldLodSampler.sample(World, baseX, baseY, baseZ)`：8 个 16³ → 32³ `VoxelizedSection`；
- `ClientWorldProbe`：进世界 40 tick 后，在玩家所在 32³ 对齐块采样一次，日志 `world probe: PASS ...`。

## 2. 为什么

P4 只验证了主菜单 + preInit 自测；P5 必须证明数据管线能在真实世界中从 `World` 读出非空区块，而不是只在合成数据上通过。

## 3. 不做什么

- 不写渲染、GPU upload、Celeritas hook。
- 不做 chunk 缓存/持久化/线程调度；只采样一次。
- 不改 GTNH 实例。

## 4. 验收标准

- [ ] `WorldSectionSource` 编译通过，读 `World.getBlock/getBlockMetadata/getBiomeGenForCoords/getSavedLightValue(EnumSkyBlock.Block/Sky)`。
- [ ] `WorldLodSampler.sample` 编译通过并返回 32³ `VoxelizedSection`。
- [ ] `runClient25` 进入真实世界后日志出现 `VoxelHorizon world probe: PASS base=... nonAir=... sections=1 ...`，且 `nonAir > 0`。
- [ ] 截图 `docs/evidence/p5-devclient-world.png` 显示真实世界画面。
- [ ] `./gradlew test` 仍 25 tests / 0 fail；`./gradlew build` 通过；`version=0.5.0` = CHANGELOG 第一标题。
- [ ] 文档更新。

## 5. 已知约束

| 约束 | 证据 | 影响 |
| --- | --- | --- |
| 1.7.10 World 提供 getBlock/getBlockMetadata/getBiomeGenForCoords/getSavedLightValue | build/rfg/recompiled_minecraft-1.7.10.jar javap | WorldSectionSource 直接读 |
| dev client 由 `runClient25` 启动，Java 25 + lwjgl3ify + Hodgepodge | P4 实测 | 进入世界即可用 |
| 主菜单需要 UI 自动化点击才能进世界 | P5 实跑（SendInput/mouse_event） | 记录截图与日志 |

## 6. 方案

1. `integration/WorldSectionSource`：实现 SectionSource；`Block.getIdFromBlock`、`BiomeGenBase.biomeID`、`World.getSavedLightValue`。
2. `integration/WorldLodSampler`：8 个 WorldSectionSource → `LodSectionBuilder.fromSections`。
3. `client/ClientWorldProbe`：`TickEvent.ClientTickEvent`，进世界 40 tick 后对玩家所在 32³ 块采样并记日志；`VoxelHorizon.init` 注册 FML 事件总线。
4. 用 `runClient25` 启动，点击 Singleplayer → Create New World → Create New World，等待 world probe 日志 + 截图。
5. 版本 0.5.0，文档。

**跳过独立调研/审计划：复用 P2/P3 的 SectionSource 契约与 P2 已调研的 World API；本步只加 client tick 探针，事实已由 P4 实测。**

## 7. 天花板

- 只采样一次，不持续更新、不入 WorldEngine 多级。
- 无渲染；无 Celeritas/ClonedChunkSection 真实数据。
- 世界只用于冒烟，不评估性能。

## 8. 验收记录

- [x] `./gradlew test --no-daemon` → 25 tests / 0 failed（P5 无新增单测，保持 P3 测试集）。
- [x] `./gradlew build --no-daemon` → BUILD SUCCESSFUL，`build/libs/voxelhorizon-0.5.0.jar`。
- [x] `runClient25` 进真实世界 → `VoxelHorizon 0.5.0 loaded`、`VoxelHorizon world probe: PASS base=-96,64,256 nonAir=314 sections=1 playerBlock=0`；截图 `docs/evidence/p5-devclient-world.png`。
- [x] 版本 0.5.0 = CHANGELOG 第一标题；文档更新。
