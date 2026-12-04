# 描图台 Tracing Table — 产品与空间规格（SPEC）

> 版本：v0.1.2（versionCode 3），文档日期 2026-12-04
> 状态：实现基线。本文描述的能力均对应仓库当前代码；文件引用为仓库相对路径，可用 grep 逐条核对。
> 目标平台：PICO Space Pro（PICO OS 6 / Android 16），PICO Spatial SDK **6.3.4**（Kotlin + Spatial Compose），`compileSdk = targetSdk = minSdk = 35`，仅 `arm64-v8a`。
> 包名：`dev.spacepro.tracing`；应用名随系统语言显示「描图台」（中文）/「Tracing Table」（其他语言）；许可：MIT。
> 配套文档：[`ROADSHOW.md`](ROADSHOW.md)（3 分钟路演脚本与问答）、[`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md)（30 分钟头显浸泡协议与风险表）、[`../README.md`](../README.md)（构建与验证）。
> 真实性约定：本文区分「代码已实现且有 JVM 测试」与「尚需 PICO Space Pro 真机复验」两类陈述；后者集中在第 9 节，路演与问答不得把未真机验证的事项说成已验证。

---

## 1. 产品定义

### 1.1 一句话

描图台是一个**全离线、无账号、无网络权限的 PICO 混合透视空间描图工具**：选一张参考图（内置原创银杏线稿或自己的图片，含 U 盘与系统分享入口），在头显能识别的平坦纸面/画板/墙面上用三个纸角按真实米制尺寸标定，然后调节透明度、大小与旋转，把参考图叠在真实纸面上照着描；随时隐藏图层查看自己的笔迹。

### 1.2 它解决什么问题

传统「把图片垫在纸下描」受限于纸张透光与尺寸；平板/手机描图需要低头看屏、无法与真实纸面同视场。描图台利用 PICO Space Pro 的彩色透视与平面跟踪，把数字参考图以**真实物理尺寸**固定到真实纸面上，佩戴者在同一视场里同时看到参考线稿、纸角和自己的铅笔。它是 `pico-space-pro-kit` 中 `examples/tracing-table` 示例（源提交 `114d087`）的独立开源打包，并在参赛文档阶段补齐了第二个空间窗口（见第 4 节）与确定性浸泡回归测试。

### 1.3 目标用户与场景

1. 绘画/书法/手工爱好者：想把线稿、字帖、图案按原尺寸转到纸上，需要可调透明度与旋转。
2. 设计/制图学习者：用 100 mm 银杏校准图检验空间标定精度，在桌面、画板、墙面等不同朝向表面上临摹。
3. PICO Space Program 评委与早期用户：考察原生 Spatial SDK 能力（平面跟踪、头姿、AttachmentPanel、多 WindowContainer、眼手/手柄输入）与完成度。
4. 隐私敏感用户：参考图可能是未公开画稿；应用图片只在本机解码，Manifest 无 `INTERNET`。

核心场景：坐姿或站姿，在桌面铺一张普通纸（建议先用随仓 [`../calibration/ginkgo.svg`](../calibration/ginkgo.svg) 打印 100×100 mm 校准框），戴头显完成一次三点标定，随后 10–30 分钟描图，期间反复调节图层、隐藏查看笔迹、必要时重新标定。

### 1.4 非目标（当前版本不做）

- 不做笔迹采集/回放、不做画布保存、不做多人协作、不做云同步与账号。
- 不做自动平面识别纸张边界（纸张四角由用户用准星手动取点；PICO 平面检测只提供可命中的表面三角形）。
- 不做图片编辑（裁剪、滤镜、多图图层）；只做单张参考图的解码、适配与变换。
- 不声明眼动/手势专属特性；交互走 Spatial Compose 标准点击，凝视+捏合与手柄射线为系统等价输入路径。

---

## 2. 核心流程

| 步 | 用户动作 | 代码行为与界面 | 关键文件 |
| --- | --- | --- | --- |
| 0. 启动 | 应用库启动「描图台」 | `TracingActivity`（继承 `SpatialLaunchActivity`）+ `TracingApplication` 在 `launch { … }` 中声明主窗口、第二窗口与 Stage；主窗口 `DefaultWindowContainer`（Manifest 元数据 `MainPlanarWindow`，680×480 dp Planar）显示选图台 `ReferenceDesk`/`TraceWelcome` | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt)、[`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) |
| 1. 选图 | 直接用内置银杏线稿；或点「选择图片」经 `ACTION_OPEN_DOCUMENT` 选本机/U 盘图片；或从其他应用「打开方式/分享」送入 | `ReferenceLibrary` 用 `ImageDecoder` 本机解码（长边 ≤2048、sRGB、软件分配器），文件名去控制字符并截断 160；支持持久读授权的提供方可恢复上次文档，U 盘不可读时进入 `MissingReference` 恢复页（重新读取/另选/用银杏） | [`ReferenceImage.kt`](../app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt)、[`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt) |
| 2. 权限与进入 | 点「标定纸面」；首次请求 `com.picovr.permission.SPATIAL_DATA`；拒绝后再次点击引导到系统应用设置 | 已授权则 `LocalSpatialNavigator.openStage(StageId, StageStyle.Mixed, …)` 打开 `TracePaperStage`（`Immersion(0,0,100)` 彩色 Mixed 透视）；拒绝时主窗口仍可看图并显示引导 | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt)（`ReferenceDesk`）、[`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) |
| 3. 环顾与瞄准 | 把纸放在可识别平坦表面，缓慢环顾；中央开口双色准星随视线命中表面 | `TraceTracking` 每 50 ms 用 `PlaneTrackingManager` 平面三角形 + `HMDTrackingProvider` 头姿做有界射线求交；准星 `TraceReticlePainter` 画四条深外缘/白内芯刻线（8 mm 方框、中心至少 3.6 mm 直径留空），准星面板 0.12 m  backing 缩放到 8 mm | [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt)、[`TraceReticle.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceReticle.kt)、[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt) |
| 4. 三点取角 | 点「倒计时取点」，3 秒内转头让准星对准**左上角**并保持；依次取**右上角、左下角**；倒计时最后一拍调用 `TraceTracking.mark()` | 纯状态机 `PaperRegistration.add` 校验：同一平面 id、点有限、边距 2 cm–3 m、第三点相对顶边 skew ≤ 边长 42%（容手动瞄准误差）、高度 2 cm–3 m；成功后建立 `PaperFrame`（中心/右/上/法线/宽高，米）。失败显示中文原因且不丢已取角，可重试或「重新取点」 | [`TraceGeometry.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt)、[`TraceCountdown.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceCountdown.kt)、[`TraceControls.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceControls.kt) |
| 5. 调图描线 | 在 Stage HUD 或第二「校准状态窗」调透明度（滑块数值为透明程度 0–100%，默认显示 38% 即 62% 不透明）、大小 25%–200%、旋转 ±180°（1° 步进、保持原比例）；点「隐藏参考图」查看笔迹 | 参考图在 0.5 m 透明 `AttachmentPanel` 内按纸面米制坐标绘制：`fittedPixelMeters` 做宽高适配（含旋转后的包围盒），`paperTransform` 把面板缩放到标定矩形并沿法线抬升 1 mm；同一 `TraceSession` 状态驱动 HUD 与第二窗口 | [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt)、[`TraceSession.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceSession.kt)、[`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt) |
| 6. 失效与退出 | 跟踪丢失/纸移动时应用自动撤销叠加；点「退出」或系统返回关闭 Stage | 头姿 >300 ms 未更新、锚点 REMOVED、已取角不再被新边界覆盖、固定基准变动 >1 mm 时清空 `PaperRegistration`/叠加并提示；`BackHandler` 与退出按钮都走 `navigator.closeStage()`；Stage 销毁时取消跟踪协程、反注册监听、停止 PICO provider、销毁 ECS 实体 | [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt)、[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt)、[`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt) |

异常恢复路径：权限被关 → Stage 内状态提示「空间数据权限已关闭，请退出后重新授权」；场景渲染异常 → `TraceStage.fail` 置失败态并自动 `closeStage`，回到主窗口显示 `library.showStageError()`；上次 U 盘图不可读 → 主窗口 `MissingReference` 三按钮恢复；外部分享的临时 URI 不持久化，仅本次使用（[`ReferenceImage.kt`](../app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt) `open(uri, save=false)`）。

---

## 3. 空间能力与 PICO Spatial SDK 6.3.4 组件（grep 核验）

以下组件均在当前源码中实际 import 并调用；版本由 [`gradle/libs.versions.toml`](../gradle/libs.versions.toml) 的 `spatialBom = "6.3.4"` 锁定，依赖来自 PICO Volcengine Maven。

| 空间能力 | 实际使用的 SDK 6.3.4 组件 | 代码位置（已 grep 核验） | 测试/证据 |
| --- | --- | --- | --- |
| 平面检测 | `com.pico.spatial.sense.plane.PlaneTrackingManager`：`subscribeAnchorUpdate`、`start()`、`stop()`、`loadAllAnchors()`、`state`；`com.pico.spatial.sense.base.PlaneAnchor`、`AnchorUpdate`（`Event.ADDED/LOADED/UPDATED/REMOVED`）、`TrackingState.RUNNING`；`com.pico.spatial.core.lifecycle.Cancellable` | [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt):11-14（import）、:144、:162-175、:181-182、:210、:258 | `TraceGeometryTest` 9 例覆盖多边形/边界/锚点移除；真机平面质量待验 |
| 头部跟踪 | `com.pico.spatial.tracking.hmd.HMDTrackingProvider`、`HMDTrackingData`；`com.pico.spatial.tracking.DataProvider`（`DataListener`、`State.STARTED`、`SupportState.WITHOUT_PERMISSION/DEVICE_NOT_SUPPORTED`） | [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt):15-17、:125-129、:177-179、:194-198、:208-209 | `isFreshPose` 边界由 `TraceGeometryTest` 与 `TraceSoakTest` 36 000 tick 时间线覆盖 |
| 有界射线求交 | 本仓 vendored 的 `dev.spacepro.measure.nearestSurfaceHit` / `PlanePatch` / `SurfaceHit` / `V3`（MIT，逐字来自 pico-space-pro-kit `examples/spatial-measure` 提交 `114d087`，含射线-凸多边形相交与自交校验） | [`Geometry.kt`](../app/src/main/kotlin/dev/spacepro/measure/Geometry.kt) 全文；调用点 [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt):227；`coversPoint` 见 [`TraceGeometry.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt):30-40 | `TraceGeometryTest`、`TracingDeviceTest`（androidTest，需设备） |
| 空间视图与附件面板 | `com.pico.spatial.ui.foundation.content.SpatialView`、`SpatialViewContent`、`SpatialViewAttachments`、`AttachmentPanel`、`panelSize`；`…spatialhittest.enableSpatialHittestProvider(false)`（准星面板不参与命中，避免遮挡视线射线） | [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):28-31、:63-83 | `TraceReticleTest` 核验准星像素几何；`TraceSceneGeometryTest` 核验变换 |
| 空间 ECS | `com.pico.spatial.core.ecs.Entity`、`AnchorEntity`、`AnchorComponent`、`TransformComponent`、`ecs.anchor.AnchorTarget.createCameraTarget()`；实体增删/父子关系与 `destroy(recursively=false)` | [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):19-23、:163-165、:215-231、:235-242、:252-273 | 无 JVM 测试（依赖原生 ECS）；soak 协议要求反复进出 Stage 观察实体/内存 |
| 空间数学 | `com.pico.spatial.core.math.Matrix4`、`Quat`、`Transform`、`Vector3`（头姿位置/旋转、基向量旋转、面板位姿） | [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt):8-10、:220-232、:289-295；[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):24-27、:283-305 | `TraceSceneGeometryTest` 2 例断言四元数旋转与缩放 |
| Spatial Compose 设计系统 | `com.pico.spatial.ui.design.PicoTheme`、`Button`/`ButtonDefaults`、`Slider`/`SliderDefaults`、`Text` | [`TraceControls.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceControls.kt):48-52；主题包裹见 [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):59、68、71 与 [`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt) | 编译通过；交互真机待验 |
| 窗口/舞台 DSL | `com.pico.spatial.ui.foundation.dsl`：`DefaultWindowContainer`、`WindowContainer`、`WindowContainerSize`、`Form.Planar`、`WorldScale.Dynamic`、`Stage`、`Immersion`、`launch(SpatialAppScope)`；`com.pico.spatial.ui.platform.resize.ContainerResizeType.Automatic` | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):27-34、:58-73 | 编译通过（离线依赖缓存）；W2 真机开关待验 |
| 空间导航 | `com.pico.spatial.ui.platform.containers.LocalSpatialNavigator`、`SpatialNavigator.openStage/closeStage/openWindowContainer/closeWindowContainer`、`StageStyle.Mixed`、`OpenStageResult.Allowed`；`com.pico.spatial.ui.platform.ability.UpperLimbRenderMode.Default` | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):35-38、:120、:139、:207、:260；[`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt):141-164 | 编译通过；导航结果真机待验 |
| Activity 基类与返回 | `com.pico.spatial.ui.platform.stub.SpatialLaunchActivity`；`androidx.activity.compose.BackHandler`；Manifest `android:enableOnBackInvokedCallback="true"`、`configChanges`、`singleTask`、VIEW/SEND intent-filter | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):58-79；[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):93-96；[`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml):16、35-54 | `TracingDeviceTest` 核验 VIEW/SEND 可解析 |
| 系统图片与权限 | `android.graphics.ImageDecoder`（含 `setTargetSize`/`ALLOCATOR_SOFTWARE`/sRGB）；`ActivityResultContracts.OpenDocument`、`RequestPermission`；`ContentResolver.takePersistableUriPermission` | [`ReferenceImage.kt`](../app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt):35-57、:103-146；[`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):109-111、:131 | 解码尺寸由 `TracingDeviceTest.checksReferenceAndTenCentimetres…` 在设备上断言 3072×128→2048×85 |
| PICO 清单元数据 | `pico.spatial.use_experimental_api=1`（Spatial UI/SensePack 实验 API）；三层 1024 空间图标 `icon.3d.list`/`icon.sdf.list`（PXRC-Package-R1001）；主窗口 `pico.spatial.windowcontainer.*`（id `MainPlanarWindow`、style 1=Planar、默认 680×480 dp） | [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml):22-33、:56-74；图标数组 [`res/values/drawables_3d.xml`](../app/src/main/res/values/drawables_3d.xml) | Vibe Lab 检查器 APK/图标/对齐全 PASS |

输入模态说明：所有可点元素都是 Spatial Compose `Button`/`Slider` 或标准 Compose 手势，没有自定义手势拦截；在 PICO 宿主中由系统提供凝视高亮+捏合与手柄射线+扳机两条等价路径，系统返回键经 OnBackInvoked/`BackHandler` 关闭 Stage。代码未使用触觉/音频 API（本应用无音效与震动）。

---

## 4. 窗口清单与 Window plan（多窗口核查）

### 4.1 精确清点（按代码，不按宣传口径）

当前 APK 中应用声明并可能出现的空间表面共 **1 个主平面窗口 + 1 个第二平面窗口 + 1 个 Mixed Stage（内含 3 个 AttachmentPanel）**：

| # | 表面 | SDK 类型与 id | 尺寸/形态 | 何时出现 | 宿主内容 | 代码位置 |
| --- | --- | --- | --- | --- | --- | --- |
| W1 | 选图台主窗口 | `DefaultWindowContainer`，对应 Manifest 元数据 `pico.spatial.windowcontainer.id=MainPlanarWindow`，style=1（Form.Planar） | 680×480 dp 默认，系统材质背景 | 启动即出现 | `ReferenceDesk`：`TraceWelcome`（选图/标定/状态窗入口）或 `MissingReference`（文档恢复） | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):59；[`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml):56-74 |
| W2 | 校准状态窗（本次新增） | `WindowContainer(id="trace_calibration_console")`，`Form.Planar`、`WorldScale.Dynamic`、`ContainerResizeType.Automatic`、`enableMaterialBackground=true` | 440×640 dp 默认，可由系统缩放/移动 | **不自动弹出**；由 W1「校准状态窗」按钮或 Stage HUD「状态窗」按钮经 `navigator.openWindowContainer(id,id,Bundle())` 打开；窗内「关闭状态窗」调用 `closeWindowContainer` | `TraceConsoleWindow`：参考图信息、三点进度与实时状态/边长、与 HUD 同一 `TraceAdjustmentPanel` 的调节滑块、进入 Stage/隐藏图层/关窗 | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):60-69、:139、:260；[`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt)；id 常量 [`TraceSession.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceSession.kt):14 |
| S1 | MR 标定舞台 | `Stage(id="TracePaperStage", immersion=Immersion(0,0,100))`，运行时 `openStage(..., StageStyle.Mixed, ...)` | 全彩色透视 Stage | W1/W2 点「标定纸面/进入透视标定」且权限允许时打开 | 一个 `SpatialView`，含三个 AttachmentPanel（见下） | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):70-72、:120；[`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt):141 |
| P1 | 参考图面板 | `AttachmentPanel(id="tracing-paper-image")`，`panelSize(0.5m,0.5m)`，透明 | 0.5 m backing，按标定矩形缩放（如 100 mm 框时缩放约 0.2） | 标定成功且图层可见时启用 | `PaperImage` Canvas：纸面坐标系内绘制位图 | [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):39、:69-72、:111-140 |
| P2 | 舞台控制台面板 | `AttachmentPanel(id="tracing-controls")`，宽 556 dp、高上限 400 dp、可滚动 | 相机锚定在头前下方偏移 `(0,-0.31,-1.35)` m；相机锚不可用时退化为固定世界实体 | Stage 内常驻 | `TraceHud`：取角引导/倒计时/按钮，或调节面板+隐藏/重标定/状态窗/退出 | [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):40、:73-76、:207-233；[`TraceControls.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceControls.kt) |
| P3 | 开口准星面板 | `AttachmentPanel(id="tracing-open-reticle")`，`panelSize(0.12m,0.12m)` | backing 0.12 m，统一缩放到 8 mm 刻线方框 | 标定完成前且有命中时启用；标定后隐藏 | `TraceReticlePainter` 离屏 Android Canvas 绘制 8 个矩形刻线 | [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):41、:77-83、:292-298；[`TraceReticle.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceReticle.kt) |

**多窗口核查结论**：在本次文档任务之前，仓库只有 W1 一个 `WindowContainer`；S1 是独立 Stage（空间舞台），P1–P3 是同一 `SpatialView` 内的 AttachmentPanel，它们是多个空间表面，但不是 rubric 通常所指的多个可并排管理的平面 WindowContainer。为满足赛事「多窗口是基本要求」并增加真实价值，本次实现了 W2（见 4.2）。因此最终口径是：**2 个平面 WindowContainer（W1 主选图窗、W2 校准状态窗）+ 1 个 Mixed Stage（含 3 个空间面板）**。

### 4.2 Window plan：第二窗口的方案、实现与边界

**提出的具体方案（任务要求的规划项）**：新增一个独立竖版平面窗口「校准状态窗」，定位为描图工作台的**常驻仪表/副控台**，而不是第二个主流程：

- 价值 1（信息）：把 Stage HUD 上短暂的中文状态、角点进度、倒计时、标定纸面厘米尺寸镜像到一个可放在视野侧边的平面窗口，评委/佩戴者不必在取角时盯着随头移动的 HUD。
- 价值 2（协同）：窗口内提供与 HUD 完全相同的透明度/大小/旋转控件与隐藏开关，两个表面共享同一进程状态，任一处拖动即时同步到 3D 叠加——这是可现场演示的多窗口协同。
- 价值 3（入口）：W2 可从 W1 在进入 Stage 前打开，内含「进入透视标定」按钮与 100 mm 校准提示，形成「主窗口选图 → 状态窗看进度/调参 → Stage 描图」的三表面工作台。

**实现方式（小而可测的变更）**：

1. 新增 [`TraceSession.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceSession.kt)：进程级 `TraceSession`（Compose 快照状态持有 opacity/scale/rotation/visible 与发布的 cornerCount/status/countdown/frame 尺寸/ready），以及纯逻辑 `TraceAdjustments`（滑块值↔状态映射与全部范围钳制）、`TraceCalibrationText`（角名、步骤文案、米→厘米）和窗口 id 常量。
2. 新增 [`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt)：W2 内容树（参考图信息、三点进度 chips、实时状态/尺寸/倒计时、复用的 `TraceAdjustmentPanel`、进入 Stage/隐藏/关窗按钮、校准提示）。
3. [`TraceControls.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceControls.kt)：把原 HUD 内私有的调节面板抽为 `internal TraceAdjustmentPanel`，映射改走 `TraceAdjustments` 纯函数（算术与范围与原实现逐行等价）；`TraceHud` 增加「状态窗」按钮与 `onOpenConsole` 参数；共享样式/按钮/反馈改为 `internal`。
4. [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt)：`TracingApplication` 持有 `session` 并在同一 `launch` 作用域声明 W2 `WindowContainer`；`PaperStage` 改为读写 `session`，用 `SideEffect` 把标定进度发布到 session；W1 与 Stage HUD 各加打开 W2 的导航调用。
5. 测试：新增 [`TraceConsoleLogicTest.kt`](../app/src/test/kotlin/dev/spacepro/tracing/TraceConsoleLogicTest.kt) 5 例（映射往返/钳制、−/＋步进路径、文案与厘米格式、session 发布与钳制）；连同倒计时与浸泡回归，JVM 测试从 14 例增至 **27 例 / 6 个测试类，0 失败**。

**明确的验证边界（不夸大）**：本打包环境没有 PICO 设备且任务约束不运行 adb，因此 W2 的**真机打开、窗口摆放/缩放、与 Stage 同屏、跨窗口重组时序、`openWindowContainer` 在 6.3.4 运行时的实际行为**尚未在设备上验证；已验证的是：离线 `testDebugUnitTest`（27 例）、`assembleDebug` 与 `assembleRelease` 编译打包成功、Vibe Lab 检查 FAIL 0、新逻辑有纯 JVM 测试。W2 已列入 [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md) 的必测项（反复开关 ≥10 次、双表面滑块同步）与路演「必须真机演示」清单；若真机上 W2 导航不可用，回退方案是保留 Stage 内 P2 HUD 的全部控件（主流程不依赖 W2），W2 不阻断核心描图闭环。

---

## 5. 标定与渲染的关键规则（代码即规格）

- **坐标单位**：跟踪空间与纸面坐标系均为米（`V3` Float，求交内部用 Double 精度，见 [`Geometry.kt`](../app/src/main/kotlin/dev/spacepro/measure/Geometry.kt)）。
- **三点定义**：`marks[0]`=左上角、`marks[1]`=右上角（顶边 `right`）、`marks[2]`=左下角；`width=|m1-m0|`，`right=(m1-m0)/width`；第三点在顶边方向的投影 `skew` 允许 `|skew| ≤ span*0.42`；垂直分量取负归一化为 `up`（从下边指向上边）；`normal = right × up`；中心 `m0 + right*width/2 - up*height/2`。见 [`TraceGeometry.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt):42-82。
- **边长范围**：两条边均须在 `[0.02, 3]` m（2 cm–3 m）；非法输入保留已取角并返回中文错误。
- **头姿新鲜度**：`now - observedAt ≤ 300 ms` 且时间戳非未来；过期/缺失即 `loseTracking` 清空标定（[`TraceGeometry.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt):24-25、[`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt):214-219）。
- **锚点稳定性**：平面基准四个变换点与上次固定基准比较，任一点位移超出 `[0, 0.001]` m（1 mm）即判定平面移动并撤销该锚点标定；新边界不再覆盖已取角或当前命中点时同样清除（[`TraceGeometry.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt):27-28、[`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt):273-285）。
- **准星尺寸**：刻线内缘 1.80 mm、外缘 3.95 mm、深色线宽 0.80 mm；白色内芯内缘 2.04、外缘 3.71、线宽 0.34 mm；8 条矩形（每方向深/白各一），中心留空直径 ≥3.6 mm；测试断言 8 个矩形、内缘间距 3.60 mm、外缘 7.90 mm（[`TraceReticle.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceReticle.kt):7-46、[`TraceReticleTest.kt`](../app/src/test/kotlin/dev/spacepro/tracing/TraceReticleTest.kt)）。
- **图像适配**：`fittedPixelMeters` 在旋转 θ 下取 `min(paperW/(c·wPx+s·hPx), paperH/(s·wPx+c·hPx))`，保证任意旋转角度与纸张比例下图片完整落在纸面内且保持原比例；缩放倍率再乘用户 `scale`（[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):276-281）。
- **叠加抬升**：透明面板零厚度，位姿沿法线偏移 1 mm 避免与纸面 z-fighting（[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):283-290）。
- **倒计时**：3 秒，每秒一拍；纯函数 `countdownTick` 决定递减与最后一拍取点（[`TraceCountdown.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceCountdown.kt)）；倒计时期间页面暂停/权限丢失/tracker 更换会取消 `LaunchedEffect`，生命周期 onPause 重置秒数与 tracker。

---

## 6. 状态、线程与生命周期

- **进程级单例**：`TracingApplication.library`（`ReferenceLibrary`，持有当前 `TraceReference`、busy/detail/awaitingDocument 与一个 `Dispatchers.Main.immediate + SupervisorJob` 作用域；解码切 `Dispatchers.IO`；`generation` 代号丢弃过期解码结果；新读取取消旧 Job）与 `TracingApplication.session`（`TraceSession`，W1/W2/S1 共享快照状态）。
- **Stage 内跟踪**：`PaperStage` 以 `remember(reference.bitmap) { TraceTracking() }` 持有 tracker；`LaunchedEffect(active, permitted, failed, tracker)` 调 `tracker.run()`；`run()` 在 `Dispatchers.Main.immediate` 上经进程级 `planeProviderLock` 串行化 PICO 平面 provider 的启停（注释说明 provider 进程级共享，需等上一个 Stage 停止）。
- **50 ms 循环**：`collectRoom` 的 `coroutineScope` 内 `while (isActive) { …; delay(50) }`；锚点更新回调内 `launch { … }` 是该 scope 的子协程；`loadSnapshot` 的 `loadAllAnchors` 有 3500 ms 超时与「快照期间变更优先」合并规则。
- **清理**：`finally` 中 `active=false`、取消 snapshot、`Cancellable.cancel()` 退订、`removeListener`、`head.stop()`、`PlaneTrackingManager.stop()`，全部 `runCatching`；Compose `DisposableEffect` 移除生命周期观察者并 `tracker.reset()`；`TraceStage.close()` 分离并销毁 ECS 实体。
- **窗口状态**：W2 是声明式 `WindowContainer`，注册在应用作用域但仅在导航调用后显示；重复打开由系统导航器按固定 id 幂等处理；W2 关闭只调 `closeWindowContainer`，不影响 Stage 与 session。

---

## 7. 数据与隐私边界

- **权限**：合并 Manifest 仅声明 `com.picovr.permission.SPATIAL_DATA`（PICO 空间数据）；另有 AGP/AndroidX 自动生成的 `dev.spacepro.tracing.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`。`aapt2 dump permissions` 已核验；**无 `INTERNET`、无相机、无麦克风、无共享存储读取权限**（Vibe Lab 检查与 README 记录一致）。
- **网络**：主源码无任何网络客户端/URL 连接/统计 SDK；Gradle 依赖仅在构建期从 google()/mavenCentral()/Gradle Plugin Portal/PICO Volcengine Maven 拉取，运行时不联网。
- **图片数据**：参考图经 SAF 获得用户所选单个 content URI 的临时或持久读授权；解码在本机 `ImageDecoder` 完成；不离开设备、不上传。持久化的只有「上次所选文档」的 URI 字符串（`SharedPreferences("reference")`）与（若提供方支持）持久读授权；换图、选内置银杏或文档恢复失败后选样例时会 `releasePersistableUriPermission` 并清除该键；`android:allowBackup="false"`。清除应用数据即删除该引用，不触碰用户原始文件。
- **空间数据**：平面三角形与头姿仅在 Stage 运行期间于内存中用于求交与渲染；不写入磁盘、不记录日志外发。
- **法律文本**：[`../PRIVACY.md`](../PRIVACY.md) 为中文全文 + English，与 Manifest 和代码行为一致；商店发行方待填字段（运营主体、联系邮箱、隐私 URL、生效日期、适龄分级）以占位保留，见 [`../vibelab.yaml`](../vibelab.yaml)。
- **许可与署名**：应用代码 MIT（Copyright (c) 2026 Boulea7）；vendored `Geometry.kt` 同为 MIT 并在文件头与 [`../THIRD_PARTY_NOTICES.md`](../THIRD_PARTY_NOTICES.md) 署名；内置银杏线稿、图标、铅笔模型为原创素材。

---

## 8. 测试与质量门禁（2026-12-04 本机离线复跑）

- 验收命令（JDK 21 Temurin + Android SDK 35；在仓库根执行）：
  ```sh
  export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
  export ANDROID_HOME="$HOME/Library/Android/sdk"
  ./gradlew --offline testDebugUnitTest assembleDebug
  ```
  （`JAVA_HOME`/`ANDROID_HOME` 按本机 JDK/SDK 安装位置调整；仓库根的 `local.properties` 被 gitignore，需含 `sdk.dir=...`。）
- JVM 单元测试 **6 个测试类、27 个用例、0 失败/0 错误/0 跳过**：
  - `TraceGeometryTest` 9：水平/垂直/倾斜纸面、非法/共线/交叉取点、边长范围、畸形命中、锚点移除与固定基准、边界覆盖、过期/未来头姿；
  - `TraceReticleTest` 3：四种 backing 尺寸下 8 矩形与 3.6/7.9 mm 几何、亮暗底像素对比、准星变换含头滚转；
  - `TraceSceneGeometryTest` 2：旋转适配与水平/垂直/反向表面朝向；
  - `TraceCountdownTest` 5（本次新增）：3-2-1 递减、末拍取点、空闲/负值、500 次取消周期、1000 次完整周期；
  - `TraceSoakTest` 3（本次新增）：固定种子 2000 个随机朝向标定周期 + 注入坏取点、36 000 tick（30 分钟/50 ms）头姿时间线、5000 次重置循环有界性；
  - `TraceConsoleLogicTest` 5（本次新增）：W2/ HUD 共享映射的往返、钳制、−/＋步进路径、中文文案与厘米格式、session 状态钳制。
- 设备测试 [`TracingDeviceTest.kt`](../app/src/androidTest/kotlin/dev/spacepro/tracing/TracingDeviceTest.kt) 3 例（文档恢复、亮暗纸准星像素对比、公开合成图解码 3072×128→2048×85 与 10 cm 几何、VIEW/SEND 入口解析）需 PICO 设备与 adb，本环境按任务约束未运行；可用 `./gradlew connectedDebugAndroidTest` 在头显环境执行。
- 构建产物：`app/build/outputs/apk/debug/app-debug.apk`（约 30.0 MiB，AGP debug 签名）与 `app/build/outputs/apk/release/app-release-unsigned.apk`（约 23.7 MiB，工程无签名配置，release 签名由仓库外脚本/云完成）；`assembleRelease` 本次同样通过。
- Vibe Lab：`python3 -I <vibelab-starter>/tools/vibelab_check.py <repo>` 结果 `汇总: PASS 25 · WARN 1 · FAIL 0`，退出码 0；唯一 WARN 是本机 gitignored `local.properties`。APK 体积、`zipalign -c -P 16`、原生库 16 KB ELF 对齐均 PASS。
- CI（[`../.github/workflows/ci.yml`](../.github/workflows/ci.yml)）在 Ubuntu + JDK 21 + SDK 35 跑 `:app:testDebugUnitTest :app:assembleRelease` 并上传测试结果/APK，另对 Python 物料脚本做字节码语法检查；本打包按约束未配置 remote、未推送，CI 尚未在 GitHub 实际运行。

---

## 9. 已知限制与仍需头显验证的事项

1. **物理精度未实测**：三点取点是手动瞄准，桌面移动、房间光照、PICO 平面网格精度与头姿抖动都会影响对齐；必须用 [`../calibration/ginkgo.svg`](../calibration/ginkgo.svg) 的 100 mm 方框与卷尺检查边中点、叶柄及侧/正面对齐，不能用 JVM 测试替代。
2. **W2 真机行为未验**：第二 WindowContainer 的打开/摆放/缩放、与 Mixed Stage 的同屏关系、跨窗口状态同步时序仅经编译与纯逻辑测试；按 [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md) 第 2 节执行。
3. **准星可辨识距离**：8 mm 刻线在真实房间光照、浅纸/深纸上的佩戴辨识距离需实测；JVM 像素测试只证明绘制算法与对比度阈值。
4. **输入链路**：凝视+捏合、手柄射线操作 HUD 滑块/按钮、系统返回在真机固件上的表现未验；代码使用标准 Compose 控件，理论等价但需现场确认。
5. **长时稳定性**：30 分钟 soak 的 PSS 稳态、温控降频、PICO provider/ECS 句柄生命周期、反复进出 Stage 与反复开 W2 的资源表现，以 [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md) 协议为准；JVM 浸泡测试只覆盖纯状态机。
6. **U 盘/分享恢复**：SAF 对 U 盘提供方的持久授权与断开重连行为、`ACTION_SEND` 临时 URI 在真机的解码需设备验证（androidTest 已覆盖逻辑但未运行）。
7. **商店发行**：国区字段（运营主体、联系邮箱、隐私 URL、生效日期、适龄分级）与正式 release 签名/SHA-256/上架资质由所有者在仓库外完成；`store/` 物料与 `vibelab.yaml` 已按 Vibe Lab 尺寸准备，`store/detail-5.jpg` 是合成纸底准星渲染对比（图内已标注），不是真机截图；`docs/media/*.webp` 中选图窗口为 Android API 35 离屏渲染的正式窗口画面，纸面对齐画面为合成对比。
8. **版本范围**：当前仅 arm64-v8a、minSdk 35（仅 PICO Space Pro 类新设备）；不支持手机/其他 XR 设备；无英文界面文案（应用名随系统语言，界面文案为简体中文）。

---

## 10. 变更记录（本文档任务）

- 2026-12-04：新增 `docs/SPEC.md`；新增倒计时纯函数与 5 例测试（提交 `fix: extract corner countdown tick into tested pure transition`）；新增 2000 周期浸泡回归 3 例（`chore: add deterministic calibration-cycle soak regression tests`）；实现 W2 校准状态窗与 `TraceSession` 共享状态、抽取共享调节面板、新增 5 例窗口逻辑测试（`feat: add second calibration console window with shared session state`）；README 与 `vibelab.yaml` 测试计数同步。
