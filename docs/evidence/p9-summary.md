# P9 3×3 全部 section 渲染证据

日期：2026-12-23 · VoxelHorizon 0.9.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。

```powershell
Set-Content -Path run/client/voxelhorizon-autoworld -Value 1
./gradlew.bat runClient25 --no-daemon --username Developer
```

实际日志：

```
[04:19:26] VoxelHorizon 0.9.0 loaded (dev client)
[04:19:32] VoxelHorizon world probe: PASS center=32,64,160 sampled=9 nonEmpty=8 nonAir=46359 quads=25362 playerBlock=0
[04:19:32] VoxelHorizon lod gl renderer: uploading 8 sections (25362 quads, 101448 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p9-devclient-lod-all.png`（夜间场景，可见中心/相邻 section 的 LOD 彩色面）。

完整日志：`build/evidence/p9/runclient-all.log`、`run/client/logs/fml-client-latest.log`（不入库）。
