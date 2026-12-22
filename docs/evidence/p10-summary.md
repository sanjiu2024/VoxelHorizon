# P10 方块纹理映射证据

日期：2026-12-23 · VoxelHorizon 0.10.0

## 单元测试

```powershell
$env:GRADLE_USER_HOME='D:/gtnh模组优化/.gradle-home'
$env:TEMP='D:/gtnh模组优化/.tmp'; $env:TMP='D:/gtnh模组优化/.tmp'
./gradlew test --no-daemon
```

结果：`BUILD SUCCESSFUL`，`33 tests, 0 failures`（新增 `passesMetaAndPacksUv`：metadata=3 与 UV 打包）。

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。

```powershell
Set-Content -Path run/client/voxelhorizon-autoworld -Value 1
./gradlew.bat runClient25 --no-daemon --username Developer
```

实际日志：

```
[04:34:49] VoxelHorizon 0.10.0 loaded (dev client)
[04:34:56] VoxelHorizon world probe: PASS center=32,64,160 sampled=9 nonEmpty=8 nonAir=46360 quads=25366 playerBlock=0
[04:34:56] VoxelHorizon lod gl renderer: uploading 8 sections (25366 quads, 101464 vertices)
```

`RUNCLIENT_EXIT=0`，无 `missing block texture id` 日志。截图：`docs/evidence/p10-devclient-lod-texture.png`（白天 VHTest，雨天场景）。

完整日志：`build/evidence/p10/runclient-texture.log`、`run/client/logs/fml-client-latest.log`（不入库）。
