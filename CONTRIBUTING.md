# 参与描图台开发

[简体中文](README.md) · [English](README.en.md) · [Issues](https://github.com/Boulea7/tracing-table-xr/issues)

## 从改动定位测试

| 改动 | [Kotlin 入口](app/src/main/kotlin/dev/spacepro/tracing/) | [JVM 回归测试](app/src/test/kotlin/dev/spacepro/tracing/) |
| --- | --- | --- |
| 三角形命中、锚点变化与头姿时效 | `TraceGeometry.kt`、`TraceTracking.kt` | `TraceGeometryTest`、`TraceSoakTest` |
| 纸面朝向、准星与倒计时 | `TraceScene.kt`、`TraceReticle.kt`、`TraceCountdown.kt` | `TraceSceneGeometryTest`、`TraceReticleTest`、`TraceCountdownTest` |
| 第二窗口与 HUD 同步 | `TraceConsoleWindow.kt`、`TraceSession.kt`、`TraceControls.kt` | `TraceConsoleLogicTest` |

修改 `ReferenceImage.kt` 或 `TracingApp.kt` 时，对照 [Manifest](app/src/main/AndroidManifest.xml) 和 [隐私说明](PRIVACY.md)，分别检查文件选择器的持久授权和外部分享的临时授权。修改 [Geometry.kt](app/src/main/kotlin/dev/spacepro/measure/Geometry.kt) 时请保留 [MIT 归属](THIRD_PARTY_NOTICES.md)，同步更新其中关于原样复制的描述。

## 复现 CI

按 [构建说明](README.md#构建) 配置 JDK 21 和 Android SDK 35。在仓库根运行与 [CI](.github/workflows/ci.yml) 对应的检查。第二条使用 Python 3.12，只检查辅助脚本语法。

```sh
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleRelease
python3 -I -m py_compile artwork/pencil.py artwork/render_icon.py calibration/prepare_reference.py
```

连接 PICO 设备后可运行 `./gradlew :app:connectedDebugAndroidTest`。[设备用例](app/src/androidTest/kotlin/dev/spacepro/tracing/TracingDeviceTest.kt) 不启动空间界面。涉及定位、双窗口或跟踪恢复时，请按 [真机检查表](docs/SOAK_CHECKLIST.md) 另行记录结果。

## 提交 PR

说明复现步骤、改动前后的表现、执行的检查和未测项。定位问题请附纸面尺寸、光照、观察角度及用尺量出的偏差。截图请用[公开银杏图](calibration/ginkgo.svg)，注明是离屏渲染、合成示意还是真机画面。改动操作流程时请同步五种语言的 README。不要提交本机 SDK 路径、签名材料或私人图片。
