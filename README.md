# 描图台 · Tracing Table

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

在 PICO Space Pro 上，把自己的参考图放在真实纸张、画板或墙面上，透过 PICO 透视空间描线。调节透明度、大小与旋转，随时隐藏图像查看纸上的笔迹。图片只在头显本机解码，应用不联网、无账号、无数据收集。

![描图台选图入口与自带银杏线稿](docs/media/tracing-table-entry.webp)

图中是 Android API 35 离屏渲染的正式选图窗口（680×480 dp 主窗口）。实体纸面上的位置与精度仍需佩戴头显对照标尺检验。

- 包名 `dev.spacepro.tracing`，版本 `0.1.2`（versionCode 3）
- Kotlin + PICO Spatial SDK 6.3.4（Spatial Compose），Gradle 8.13 / AGP 8.13.2 / JDK 21
- `compileSdk = targetSdk = minSdk = 35`，仅 `arm64-v8a`，MIT 许可

[从源码构建](#构建) · [参与贡献](CONTRIBUTING.md) · [参赛文档](#参赛文档)

## 使用

1. 打开描图台。可直接用内置银杏线稿，也可点「选择图片」从系统文件或 U 盘选图。其他应用可以通过 Android「打开方式」或「分享」把图片送进来。应用名随系统语言显示「描图台」（中文）或「Tracing Table」（其他语言），界面文案为简体中文。主窗口还有「校准状态窗」按钮，打开独立的第二个平面窗口（W2 `trace_calibration_console`，440×640 dp）：实时显示三点进度、状态与标定厘米尺寸，并提供与透视舞台 HUD 同源的调节滑块。
2. 点「标定纸面」，允许读取空间数据（`com.picovr.permission.SPATIAL_DATA`）后进入 PICO 混合透视 Stage。将纸放在头显能够识别的平坦表面上，缓慢环顾。画面中央的准星用四条深浅双色刻线标出命中位置，中心留空，可直接看见纸角。拒绝权限时仍可在选图窗口看图，界面会引导你到系统设置补开权限。
3. 点「倒计时取点」，在三秒内转头，让准星中心对准纸张左上角并保持；再对准右上角、左下角各取一次。三个角需落在同一块被识别的表面上，两条边长度须在 2 厘米至 3 米之间。没有命中或几何不合法时可以重试。
4. 选「透明度」「大小」或「旋转」调节参考图（透明度 0–100%、大小 25%–200%、旋转 ±180° 且支持 1° 微调，图片保持原比例）。点「隐藏参考图」查看笔迹，移动纸张后点「重新标定」，点「退出」返回选图窗口。

如果上次选的 U 盘图片暂时读不到，接回 U 盘后点「重新读取」即可找回原图；也可以选另一张图片，或明确选择「使用银杏线稿」。重新进入透视空间后再用纸上的三个角定位。

随附的银杏 SVG 画布为 **100 × 100 毫米**，墨迹略向内缩。按实际尺寸打印后，在纸上标出 100 毫米方框，取框的三个角进行比对。用尺分别检查边中点和叶柄，再从侧面和正面检查是否仍然对齐。桌面移动、房间照明与手动取点都会影响结果。[原尺寸测试图](calibration/ginkgo.svg)

![同一张亮纸与暗纸上的纸角，左侧为旧球体投影示意，右侧为 0.1.1 起正式准星的原生离屏绘制](docs/media/tracing-table-reticle.webp)

在同一处合成纸角放大后，右侧新版准星保留下方笔画。图中的旧球体按原半径绘制；新版使用正式 Android 绘制代码。`store/detail-5.jpg` 是同一对比的商店详情图版本，画面已标注合成纸样。

## 参赛文档

- [docs/SPEC.md](docs/SPEC.md) — 产品定义、核心流程、PICO Spatial SDK 6.3.4 实际使用组件（带文件行号 grep 引用）、数据与隐私边界、已知限制，以及第 4 节「窗口清单与 Window plan」（2 个 WindowContainer + 1 个 Stage + 3 个 AttachmentPanel 的精确清点与第二窗口实现/验证边界）。
- [docs/ROADSHOW.md](docs/ROADSHOW.md) — 3 分钟路演分镜表（画面 + 口播）、10 个评委问答、评分六维（创新 25 / 界面视觉 15 / 交互体验 15 含多窗口 / 功能设计 25 / 完成度 10 / 路演 10）代码证据映射，以及必须在头显上现场演示的清单。
- [docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md) — 30 分钟头显浸泡协议（每 5 分钟动作与观察、可选 adb `dumpsys` 采集、通过/不通过判据）、风险到代码位置审计表（定时器/动画/监听/位图/协程作用域/有界列表/ECS/双窗口）与 JVM 浸泡回归结果。

## 实现与验证

本项目独立打包自 `pico-space-pro-kit` 的 `examples/tracing-table`（提交 `114d087`）。

| 能力 | 实现及证据 |
| --- | --- |
| 开口准星 | 准星正对当前视线。四条深色外缘、白色内芯的刻线位于 8 毫米的方框内，中心至少留出 3.6 毫米直径让纸角透出。Android 后台测试在亮、暗两种底色上分别核验中心像素和刻线对比度（[TraceReticleTest](app/src/test/kotlin/dev/spacepro/tracing/TraceReticleTest.kt)，3 用例）。佩戴时的可辨识距离须在实际房间测量。[准星绘制](app/src/main/kotlin/dev/spacepro/tracing/TraceReticle.kt) |
| 读取参考图 | 系统文件选择器使用 `ACTION_OPEN_DOCUMENT`。Android `ImageDecoder` 处理图片方向、透明通道与尺寸，长边最多解码 2048 像素并转 sRGB。支持持久读取授权的提供方可恢复上一次所选文档；外部分享的临时 URI 只供这次使用（[ReferenceImage.kt](app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt)）。 |
| 平面定位 | PICO Spatial SDK 6.3.4 的 `PlaneTrackingManager` 提供带索引的平面三角形，`HMDTrackingProvider` 提供头部朝向。应用编译本仓 vendored 的有界射线相交代码（[Geometry.kt](app/src/main/kotlin/dev/spacepro/measure/Geometry.kt)，MIT，源自 spatial-measure 提交 `114d087`）。坐标使用米，三点依次确定右、上和表面法线。两条边允许 2 厘米至 3 米。[PICO 平面检测文档](https://developer.picoxr.com/document/spatial-sdk/plane-detection/) |
| 叠加与失效 | 参考图通过透明 `AttachmentPanel` 绘制，并固定到标定矩形。宽高适配、中心旋转与裁切均在纸面坐标系完成。跟踪暂停、超过 300 毫秒没有新头姿、已选锚点移除、几何边界不再覆盖标定点，或锚点的位置基准变动超过 1 毫米时，应用清除旧叠加。该阈值用于撤销过期定位；纸面物理精度需要用卷尺实测。[跟踪源码](app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt) · [渲染源码](app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt) |
| 多窗口协同 | 应用声明两个 PICO `WindowContainer`：启动即现的主选图窗 `MainPlanarWindow`（680×480 dp）与运行时按固定 id 打开的校准状态窗 `trace_calibration_console`（440×640 dp Planar）；另有 `TracePaperStage` Mixed 舞台及其中参考图/HUD/准星三个 `AttachmentPanel`。W2 与 Stage HUD 共享进程级 `TraceSession`，角点进度/状态/边长由 Stage 发布，透明度/大小/旋转/可见性双向同步；W2 也可直接打开 Stage 或关闭自身。W2 的真机开关与同屏行为尚待头显验收（见 [docs/SPEC.md](docs/SPEC.md) §4.2 与 [docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md)）。[窗口装配](app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt) · [状态窗](app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt) · [共享状态](app/src/main/kotlin/dev/spacepro/tracing/TraceSession.kt) |
| 公开素材 | 内置银杏线稿、纸笔图标和翡翠铅笔模型均为本例原创，依仓库 MIT 许可发布。三层 1024 图标源文件与生成步骤可以复用（[素材说明](artwork/README.md)、[商店物料](store/README.md)）。 |

应用包为 `dev.spacepro.tracing`。最低及目标 Android API 均为 35，仅包含 arm64-v8a。功能申请 PICO 空间数据权限，选图走 Android 文档授权。2026-12-04 对构建产物执行 `aapt2 dump permissions`，合并权限只有 `com.picovr.permission.SPATIAL_DATA` 与 AGP/AndroidX 自动生成的 `dev.spacepro.tracing.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`；APK 未声明互联网、摄像头、麦克风或共享存储读取权限。隐私说明见 [PRIVACY.md](PRIVACY.md)（中文全文 + English）。

## 构建

使用 JDK 21、Android SDK 35（`platforms;android-35`、`build-tools;35.0.0`）。将 `JAVA_HOME` 和 `ANDROID_HOME` 分别指向 JDK 与 SDK，或在本地 `local.properties` 中用 `sdk.dir` 指定 SDK 路径。首次构建需下载 Gradle 8.13 和 Google、Maven Central、Gradle Plugin Portal、PICO Volcengine Maven 上的依赖。缓存齐全后可加 `--offline`。

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:assembleRelease
```

2026-12-04 记录的产物大小如下。

- Debug：`app/build/outputs/apk/debug/app-debug.apk`（约 30.0 MiB，AGP 自动 debug 签名）
- Release：`app/build/outputs/apk/release/app-release-unsigned.apk`（约 23.7 MiB，未签名）

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) 在 Ubuntu + JDK 21 + Android SDK 35 上运行 `:app:testDebugUnitTest :app:assembleRelease` 并上传测试结果与 APK，另对 `artwork/`、`calibration/` 的 Python 脚本做字节码语法检查。

## 测试与自检

以下结果来自 2026-12-04 的打包记录，当前版本的真机表现仍需单独验证。

- **JVM 单元测试（已在本机通过）**：`./gradlew --offline testDebugUnitTest` 结果为 6 个测试类、27 个用例、0 失败、0 错误、0 跳过：
  - `TraceGeometryTest` 9 个：10 厘米水平/垂直/倾斜纸面、非法与共线/交叉多边形取点、边长范围、畸形命中、锚点移除与固定基准重定位、边界覆盖、过期/未来头姿；
  - `TraceReticleTest` 3 个：亮/暗底色上的准星中心像素与刻线对比度；
  - `TraceSceneGeometryTest` 2 个：水平/垂直/反向表面的图像朝向与不同旋转角度的物理宽高；
  - `TraceCountdownTest` 5 个：3-2-1 倒计时纯转移、末拍取点、取消与上千次周期；
  - `TraceSoakTest` 3 个：固定种子 2000 个随机朝向标定周期 + 坏取点注入、30 分钟/50 ms 共 36 000 tick 头姿时间线、5000 次重置有界性；
  - `TraceConsoleLogicTest` 5 个：第二窗口与 HUD 共享的透明度/大小/旋转映射、范围钳制、步进路径、中文文案与 `TraceSession` 状态钳制。
  - 30 分钟真机浸泡协议与风险表见 [docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md)；路演脚本见 [docs/ROADSHOW.md](docs/ROADSHOW.md)；产品规格见 [docs/SPEC.md](docs/SPEC.md)。
- **设备测试（未在本次打包运行）**：[`TracingDeviceTest.kt`](app/src/androidTest/kotlin/dev/spacepro/tracing/TracingDeviceTest.kt) 有 3 个 androidTest 用例，使用普通 Application 加载同一 APK 的公开合成图和解码器，核验图片打开与分享入口以及 10 厘米几何；它不启动 Activity 或传感器，但需要连接 PICO 设备与 adb。在头显环境可用 `./gradlew connectedDebugAndroidTest` 执行。
- **Vibe Lab 自检**：`python3 -I <vibelab-starter>/tools/vibelab_check.py .`（在仓库根）当时结果为 `汇总: PASS 25 · WARN 1 · FAIL 0`，退出码 0；APK 的体积、`zipalign -c -P 16` 与原生库 16 KB ELF 对齐均 PASS。唯一 WARN 是根目录存在本机 `local.properties` 且已被 `.gitignore` 忽略，属预期。

### 真机与发布验收

使用 PICO Space Pro 和最终签名包复验以下项目。

1. `SPATIAL_DATA` 授权流程与拒绝/重开引导在真机系统上的表现；
2. `PlaneTrackingManager` 对真实纸张/桌面/墙面的平面检测质量、三点标定精度与漂移，用 100 mm 银杏校准图和卷尺实测边中点、叶柄与三维对齐；
3. 准星在真实房间光照、浅纸/深纸上的可辨识距离，以及手柄射线 / 凝视+捏合操作 HUD 滑块与按钮；第二个校准状态窗 W2 的打开/摆放/缩放、与 Stage 同屏及双窗口滑块同步（按 [docs/SOAK_CHECKLIST.md](docs/SOAK_CHECKLIST.md) 执行）；
4. 跟踪丢失、纸张移动、U 盘断开重连等场景的实际恢复；
5. 国区商店发行字段（运营主体、联系邮箱、隐私 URL、生效日期、适龄分级）与正式 release 签名（仓库外脚本）、SHA-256 与上架资质。

## 商店物料

[`store/`](store/README.md) 含所有者 2026-12-04 准备的国区上架材料，全部已是 Vibe Lab 精确尺寸且未缩放：`icon-1024.png`（1024²）、`poster-2560x1440.jpg`、`square-poster-1024.jpg`、`detail-1.jpg`～`detail-5.jpg`（均 2560×1440）与 `icon-layers/` 三层图标源。`vibelab.yaml` 是 PICO 发布 CLI 与网页表单的填写底稿。

## 隐私与许可

- 隐私政策：[PRIVACY.md](PRIVACY.md)（中文全文 + English），与 Manifest 权限和代码行为一致；发行方与联系渠道为 GitHub 作者与公开 Issues。
- 应用代码以 [MIT License](LICENSE) 发布，Copyright (c) 2026 Boulea7。
- Vendored 的 `Geometry.kt` 同为 MIT（Copyright (c) 2026 Boulea7，源自 pico-space-pro-kit 提交 `114d087`），声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- 问题反馈：<https://github.com/Boulea7/tracing-table-xr/issues>
