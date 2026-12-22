# P8 3×3 多 section 采样与中心选择渲染证据

日期：2026-12-23 · VoxelHorizon 0.8.0

## 开发客户端

测试用 `VHTest` 世界；临时 `pauseOnLostFocus:false`，测试后恢复 `true`。

```powershell
Set-Content -Path run/client/voxelhorizon-autoworld -Value 1
./gradlew.bat runClient25 --no-daemon --username Developer
```

实际日志：

```
[04:11:00] VoxelHorizon 0.8.0 loaded (dev client)
[04:11:07] VoxelHorizon world probe: PASS center=32,64,160 sampled=9 nonEmpty=8 nonAir=46359 quads=25362 playerBlock=0
[04:11:07] VoxelHorizon lod gl renderer: rendering center section 3706 quads (14824 vertices)
```

`RUNCLIENT_EXIT=0`。截图：`docs/evidence/p8-devclient-lod-center.png`（中心 32³ section 的彩色 LOD 面；深色地形上可见橙色面）。

完整日志：`build/evidence/p8/runclient-center2.log`、`run/client/logs/fml-client-latest.log`（不入库）。
