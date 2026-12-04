# 描图台 Tracing Table — 3 分钟路演脚本与评委问答

> 面向 PICO Space Program / Vibe Lab 路演的中文演示手册。所有功能陈述与当前仓库代码一致
> （`dev.spacepro.tracing` 0.1.2，PICO Spatial SDK 6.3.4）；文件引用为仓库相对路径。
> 本套件包含：(1) 0:00–3:00 分镜表（画面 + 口播）；(2) 演示前准备与输入兜底；
> (3) 10 个评委问题与诚实回答；(4) 评分六维 → 代码证据映射；(5) 必须在头显上现场演示的清单。
>
> 一句话定位：**把自己的参考图按真实尺寸叠到真实纸面上，在 PICO 彩色透视里照着描**——
> 一个全离线、无网络权限、MIT 开源的空间描图工具，具备主选图窗、校准状态窗两个
> `WindowContainer` 与一个三点标定 Mixed Stage。

---

## 1. 三分钟故事板（0:00–3:00）

> 时间按「现场真机演示」设计；标定环节预留重试缓冲。赛前必须按第 2 节彩排并跑完
> [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md) 的 30 分钟协议。若现场投屏不支持透视画面，
> 用笔记本打开 `store/detail-1.jpg`～`detail-5.jpg` 与 `docs/media/tracing-table-reticle.webp`
> 兜底，并明确说明这些是离屏渲染/合成对比而非现场画面。

| 时间 | 段落 | 现场操作 | 评委应看到（画面） | 口播要点 |
| --- | --- | --- | --- | --- |
| 0:00–0:20 | **钩子：一张会落在纸上的图** | 头显已在应用库；启动「描图台」，投屏主窗口 W1（680×480 dp 玻璃选图台），预览区是内置原创银杏线稿 | W1 标题「描图台」、银杏预览、文件名「银杏校准图」、「选择图片」「标定纸面」「校准状态窗」三个按钮；`docs/media/tracing-table-entry.webp` 是同一窗口的 API 35 离屏渲染帧 | 「描图的人都知道，把手机放在纸旁边描，尺寸和视角永远对不上。描图台做一件事：把参考图按真实毫米尺寸，叠到你面前的真纸上，透过 PICO 透视边看边描。这是一个已经能离线构建、27 个单元测试全绿的完整应用。」 |
| 0:20–0:42 | **问题与方法** | 举起/指向桌上已铺好的纸：打印的 100×100 mm 银杏校准框（`calibration/ginkgo.svg`）与铅笔；笔记本切到 `store/detail-2.jpg`（三点标定详情图）备用 | 真实纸面 + 100 mm 方框；投屏或照片展示三点标定示意；口播时可展示 `calibration/ginkgo.svg` 画布规格（100×100 mm） | 「方法很简单：头显用 PICO 平面检测识别纸面，我用准星取纸的左上角、右上角、左下角三个角，应用在米制坐标里建立纸面坐标系，两条边允许 2 厘米到 3 米。之后参考图就固定在这张纸上，移动头部也不飘。」 |
| 0:42–1:05 | **进入透视 + 权限** | 在 W1 点「标定纸面」（首次会弹 `SPATIAL_DATA` 授权；彩排已授权时直接进入）；戴上头显缓慢环顾桌面 | 彩色 Mixed 透视 Stage（`TracePaperStage`）：真实桌面与纸；中央开口双色准星随视线移动，四条深外缘白内芯刻线，中心留空能看见纸角；下方 HUD 显示「正在启动平面跟踪/缓慢环顾…」与「倒计时取点」 | 「我们只申请一个空间数据权限，没有网络、相机、麦克风权限。准星是专门设计的开口刻线：8 毫米方框、中心至少 3.6 毫米留空，取角时纸角必须看得见。它的像素对比度有单元测试在亮纸暗纸上分别核验。」 |
| 1:05–1:45 | **节拍 1：三点取角（核心）** | 点「倒计时取点」→ 3 秒内把准星中心对准纸框**左上角**并保持；HUD 倒计时 3→2→1 后自动取点；重复对准**右上角**、**左下角**。若某次提示几何不合法，按提示重试（这本身是真实交互） | HUD 角点引导图依次点亮三个角；文案从「对准纸面左上角」→「第 2 个角」→「第 3 个角」；每次成功有状态文案；第三点后参考图面板启用，银杏线稿以 100 mm 左右真实尺寸落在框内（沿法线抬升 1 mm） | 「倒计时给你转头对准的时间，最后一拍才取点。三个角必须在同一块被识别的平面上，边长 2 厘米到 3 米，第三点还要接近直角——这些校验都在纯 Kotlin 状态机里，9 个几何测试加 2000 轮随机周期浸泡测试覆盖。跟踪超过 300 毫秒没新头姿、平面锚点丢失或移动超过 1 毫米，叠加会自动撤销，绝不让一张过期的图误导描线。」 |
| 1:45–2:15 | **节拍 2：调图与看笔迹** | 在 Stage HUD 选「透明度」拖滑块（或点 −/＋ 1% 步进）；切「大小」拖到约 120% 再回 100%；切「旋转」转 5° 再回 0；点「隐藏参考图」，用铅笔在纸上描几笔/指向已有笔迹，再「显示参考图」 | 叠加图透明度连续变化（滑块数值是透明程度：0% 全不透明、100% 全透明，默认 38%）；缩放保持原比例；旋转后图片仍适配纸面不溢出；隐藏后只剩真实纸面与笔迹；HUD 按钮在 556 dp 玻璃面板内 | 「透明度、25% 到 200% 大小、正负 180 度旋转且 1 度步进，旋转时按纸面米制坐标重新做宽高适配，图片永远保持原比例。一键隐藏，就能检查自己的线条；再显示继续描。所有调节都是即时的。」 |
| 2:15–2:42 | **节拍 3：多窗口协同（评分基本要求）** | 点 HUD 上的「状态窗」（或赛前从 W1 点「校准状态窗」）；W2 独立 440×640 dp 平面窗口出现在空间中；在 W2 拖「大小」滑块、点「隐藏参考图」；指给评委看 W2 的三点 chips、实时状态与「标定纸面 10 × 10 cm」 | W2「描图台 · 校准状态窗」：参考图名与像素尺寸、三个角「已取/对准中」chips、实时状态文案、纸面厘米尺寸、同一套调节滑块；在 W2 拖动时 Stage 里的叠加与 HUD 数值同步变化；W2「关闭状态窗」可关闭 | 「这是赛事要求的多窗口：主选图窗 W1、独立校准状态窗 W2 两个 PICO `WindowContainer`，加上标定 Stage 和它里面的三个空间面板。W2 和舞台 HUD 共享同一个进程状态，在任意一个窗口拖滑块，纸上的图和另一个窗口立刻同步。W2 还能看到角点进度和实测边长，相当于描图工作台的仪表台。」 |
| 2:42–2:55 | **节拍 4：工程与隐私快切** | 退出 Stage（HUD「退出」或系统返回）回到 W1；可快速展示笔记本上的仓库 README/测试结果或 `store/poster-2560x1440.jpg` | W1 重新出现；投屏切到仓库页面/测试 XML 或海报；口播测试与检查数字 | 「工程上：Kotlin + Spatial Compose + SDK 6.3.4，JDK 21 离线构建，27 个 JVM 测试 0 失败，另有 3 个设备测试；Vibe Lab 检查 0 FAIL，APK 16 KB 对齐；MIT 开源，共享几何文件逐字 vendored 并署名。图片只在本机解码，应用没有联网代码。」 |
| 2:55–3:00 | **收尾** | 画面停在 W1 或宽海报；手持银杏校准纸面向镜头 | `store/poster-2560x1440.jpg`（2560×1440）或 W1 主窗口 | 「描图台 Tracing Table：让每一张参考图都能落到真实的纸上。代码、物料、文档全部在 GitHub 开源。谢谢评委。」 |

**时间控制**：核心三连是 1:05–2:42（取角 → 调图/隐藏 → 双窗口）。若现场标定两次仍不成功，立即切兜底：用赛前已标定好的同一纸张（应用退出 Stage 会清标定，可在彩排时保持 Stage 不退出，或用预录的 `store/detail-2/3.jpg` 讲解），把现场时间让给调图与 W2。任何情况下不要在台上调试权限或构建。

---

## 2. 演示前准备与输入兜底（彩排完成，不上台操作）

1. 在 PICO Space Pro 安装当前 debug 或签名 release APK（`app/build/outputs/apk/debug/app-debug.apk`），应用库确认出现「描图台」。
2. 用 [`calibration/ginkgo.svg`](../calibration/ginkgo.svg) 按 **100×100 mm 实际尺寸**打印（打印对话框选「实际大小/100%」，关闭适应页面），在纸上标出 100 mm 方框与三个取角点（左上、右上、左下）；备一张浅纸和一张深色纸用于准星对比。
3. 桌面光照均匀、无强反光；纸用胶带固定防止移动；备一把卷尺/直尺（赛后/问答中证明精度核验方法）。
4. 完整彩排第 1 节三遍：重点练「3 秒倒计时内转头对准」的节奏（建议倒计时开始后立刻把准星移到角点并保持，不要等最后一秒）；记录平均取角成功率与耗时。
5. 首次授权在彩排时完成（允许 `SPATIAL_DATA`）；确认系统投屏/录屏链路能拍到透视画面；笔记本提前打开仓库 `store/` 目录与 `docs/media/` 作为画面兜底。
6. 输入主路径：**手柄射线 + 扳机**（最稳，投屏可见射线）；备选**凝视 + 捏合**。所有按钮/滑块都是 Spatial Compose 标准控件，两条路径走同一回调。本应用没有专门的键盘快捷键绑定；如需蓝牙键盘，仅能用系统焦点遍历（Tab/方向键）操作，不作为演示路径。
7. 赛前按 [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md) 跑完 30 分钟浸泡并记录；路演当天启动后先做一次完整标定-调节-退出循环确认状态。
8. 若 W2 在真机上打不开或不同步（该窗口为本次新增、尚未真机验收），不要反复尝试：Stage HUD 的 P2 面板包含全部取角与调节功能，主流程不依赖 W2；问答中按 Q2/Q8 如实说明。

---

## 3. 十个可能的评委问题与诚实回答

**Q1：这些画面是真机录的吗？应用真的在 PICO 上跑过吗？**
工程是完整可构建的 Kotlin + PICO Spatial SDK 6.3.4 工程：本机用 JDK 21 离线跑通 `testDebugUnitTest`（27 例）、`assembleDebug` 与 `assembleRelease`，Vibe Lab 检查 0 FAIL。`docs/media/tracing-table-entry.webp` 是 Android API 35 离屏渲染的正式选图窗口（680×480 dp 主窗口）；`docs/media/tracing-table-reticle.webp` 与 `store/detail-5.jpg` 是在合成亮/暗纸底上用**生产准星绘制代码**渲染的对比图，图内已标注合成纸样，不是真机截图。真实平面标定精度、W2 真机行为和 30 分钟 soak 已在 `docs/SPEC.md` 第 9 节与 `docs/SOAK_CHECKLIST.md` 列为头显必验项；今天路演的核心流程会在这台 Space Pro 上现场操作，欢迎看实时画面。

**Q2：评分说多窗口是基本要求，这个应用到底有几个窗口？**
按代码精确清点：两个 PICO `WindowContainer`——W1 主选图窗 `MainPlanarWindow`（Manifest 元数据 680×480 dp Planar，启动即现）和 W2 校准状态窗 `trace_calibration_console`（440×640 dp Planar，本次新增，由 W1 或 Stage HUD 的「状态窗」按钮经 `openWindowContainer` 打开）；另外有一个 `TracePaperStage` Mixed 舞台，舞台内一个 `SpatialView` 带三个 `AttachmentPanel`（参考图 0.5 m 面板、556 dp HUD 控制台、0.12 m 准星面板）。W2 与 Stage HUD 共享进程级 `TraceSession`，滑块双向同步。诚实边界：W2 的真机开关与同屏表现还没在设备上跑过（本打包环境无设备且约束不使用 adb），它有 5 个纯逻辑单测和编译验证，且即使 W2 异常，Stage HUD 仍提供全部功能。

**Q3：三点标定的精度是多少毫米？怎么证明？**
我不会在没有真机测量时报一个精度数字。代码保证的是几何与校验：三点在 PICO 平面三角形的命中点上，坐标用米；顶边与高度允许 2 cm–3 m；第三点相对顶边的瞄准偏差超过边长 42% 会被判为非直角并要求重取；头姿超过 300 ms、锚点移除、边界不再覆盖角点或固定基准移动超过 1 mm 就撤销叠加。验证方法是随仓的 100×100 mm 银杏校准图：按实际尺寸打印、标出方框、取三个角，然后用尺量边中点与叶柄的偏差，并从侧面/正面检查对齐；这套协议写在 README 和 SOAK 清单里，需要在 Space Pro 上由机主执行并记录。JVM 层有 9 个几何测试和 2000 个随机朝向周期的浸泡测试保证状态机正确。

**Q4：应用联网吗？会不会上传我的画稿？**
不联网、无账号、无统计 SDK。Manifest 只声明 `com.picovr.permission.SPATIAL_DATA` 一个功能权限；对构建产物跑 `aapt2 dump permissions`，合并权限只有它和 AndroidX 自动生成的内部接收者权限，没有 `INTERNET`、相机、麦克风或存储权限；主源码没有任何网络 API 调用。参考图通过系统文件选择器获得单个 Uri 的读授权，用 Android `ImageDecoder` 在本机解码（长边 ≤2048、转 sRGB）。唯一持久化是上次所选文档的 Uri 字符串（若提供方支持持久授权），换图或选内置线稿时会释放授权并清除；`allowBackup=false`。完整中英文隐私政策在 `PRIVACY.md`。

**Q5：支持哪些图片来源？U 盘里的图能用吗？**
三条入口：内置原创银杏线稿（900×900 位图，由矢量 `calibration_leaf.xml` 离屏绘制）；系统文件选择器 `ACTION_OPEN_DOCUMENT`（MIME `image/*`，可浏览系统文件与已挂载 U 盘）；其他应用通过 Android「打开方式」(`ACTION_VIEW`, content image/*) 或「分享」(`ACTION_SEND`) 送入。解码处理 EXIF 方向、透明通道与超大图缩放（3072×128 的测试图被断言缩到 2048×85）。U 盘图片如果上次选过、这次暂时读不到，主窗口会进入恢复页：接回 U 盘点「重新读取」，或另选图片、或明确切回银杏线稿；换图时旧的持久授权会释放。设备测试 `TracingDeviceTest` 覆盖了恢复逻辑与入口解析，但按任务约束本次没有连接设备运行。

**Q6：空间跟踪具体用了 PICO SDK 的哪些能力？**
PICO Spatial SDK 6.3.4：`PlaneTrackingManager` 的 `subscribeAnchorUpdate`（ADDED/LOADED/UPDATED/REMOVED）、`start/stop`、`loadAllAnchors` 与 `state==RUNNING`；`PlaneAnchor` 的变换矩阵、顶点与索引；`HMDTrackingProvider` + `DataProvider.DataListener<HMDTrackingData>` 取头部位姿与旋转；`LocalSpatialNavigator.openStage/closeStage/openWindowContainer/closeWindowContainer`；渲染用 `SpatialView` + 三个 `AttachmentPanel`、ECS 的 `Entity/AnchorEntity(AnchorTarget.createCameraTarget())/TransformComponent/AnchorComponent` 与 `Matrix4/Quat/Transform/Vector3` 数学。射线与平面多边形求交是本仓 vendored 的 MIT `Geometry.kt`（源自同团队 pico-space-pro-kit 的 spatial-measure 示例提交 114d087，文件头与 THIRD_PARTY_NOTICES 有署名），构建不引用仓库外路径。

**Q7：凝视+捏合和手柄都能用吗？有没有无障碍考虑？**
所有操作都是 Spatial Compose 的 `Button`/`Slider` 与标准布局，没有自定义手势或拦截，因此系统的凝视高亮+捏合、手柄射线+扳机走同一 `onClick`/`onValueChange` 回调；按钮最小热区 60 dp（`sizeIn(minWidth=60.dp, minHeight=60.dp)`），滑块最小高度 60 dp；关键文案带 `contentDescription`（如「减少透明度」）和 `LiveRegionMode.Polite` 状态播报；HUD 用 FlowRow 自适应换行、面板可滚动；错误都有中文文字反馈并给恢复按钮。诚实边界：眼手/手柄的真机手感、滑块拖拽与凝视稳定性还没在 Space Pro 上验收，SOAK 清单把「同一按钮是否需要点两次、射线焦点是否丢失」列为每 5 分钟观察项；本应用没有触觉/音效，也没有专门键盘快捷键。

**Q8：连续运行 30 分钟会不会崩、会不会内存泄漏？**
赛事准入要求 30 分钟无崩溃/卡死/数据丢失。代码侧我们做了：跟踪协程在 Stage 离开组合时取消并在 `finally` 里退订平面监听、移除头姿监听、停止两个 provider；ECS 实体在 `TraceStage.close()` 中分离销毁；倒计时是键控 `LaunchedEffect`，暂停即重置；标定列表硬性最多 3 个角；平面 Map 按锚点 UUID 增删、三角形列表每次重建；图片解码有 2048 上限且过期解码结果按 generation 丢弃。新增的 `TraceSoakTest` 用固定种子跑 2000 个随机标定周期、注入坏取点、模拟 36 000 个 50 ms tick 的头姿时间线和 5000 次重置，断言列表有界、帧合法、无异常。但 JVM 测试证明不了原生句柄与帧时间；`docs/SOAK_CHECKLIST.md` 给机主准备了完整 30 分钟人工协议和 `dumpsys meminfo/logcat/gfxinfo` 采集命令与通过判据，这是赛前必须完成的真机交付物。

**Q9：这个作品的创新点是什么？和官方示例、和手机描图 App 有什么不同？**
它的源头是 PICO 官方 kit 的 tracing-table 示例（我们按 MIT 独立打包、vendored 共享几何、补了构建/测试/商店物料），产品化增量在三处：一是把「三点标定」做成有完整校验、中文引导、失效语义（300 ms 头姿/1 mm 基准/边界覆盖）和 27 个测试守护的可靠流程；二是专门设计了亮暗纸上都可辨识的开口双色准星，并用像素测试锁定几何与对比度；三是本次补齐了第二个 `WindowContainer` 校准状态窗与共享状态，形成主窗-仪表窗-Stage 的多窗口工作台。相对手机/平板描图，差异是参考图与真实纸面在同一透视视场、以米制物理尺寸固定、头部移动不漂移，并且全程离线隐私。我们不声称发明了平面跟踪或射线算法——这些是 PICO SDK 与 vendored 几何的能力，我们的工作是把它做成可发布、可测试、文档诚实的完整应用。

**Q10：完成度如何？开源和后续计划？**
参赛版 0.1.2 已具备完整主流程：选图（内置/SAF/U 盘/分享/恢复）→ 权限 → 三点标定 → 三参数调节 → 隐藏查看 → 重标定/退出；工程上离线双 APK 构建通过、27 个 JVM 测试 + 3 个设备测试（待设备运行）、GitHub Actions CI 配置、Vibe Lab 检查 0 FAIL、MIT 许可、中英隐私政策、第三方署名、全套精确尺寸商店物料与三份参赛文档。仓库将公开在 `https://github.com/Boulea7/tracing-table-xr`（本打包按约束未配置 remote、未推送）。已知裁剪：不保存/回放笔迹、不做图片编辑与多图层、无云同步/账号、界面仅简体中文、仅 arm64-v8a/API 35；国区商店发行字段与正式签名由仓库外流程完成。赛后计划：真机精度标定报告、W2 真机验收与可能的相机/透视辅助、笔迹导出。

---

## 4. 评分项 → 代码证据映射（只陈述已存在的实现）

评分口径（任务给定）：创新 25 / 界面视觉 15 / 交互体验 15（原文明确多窗口为基本要求）/ 功能设计 25 / 完成度 10 / 路演 10。

| 评分项（分值） | 评委关注点 | 本应用的实现与证据（文件 / 测试 / 物料） | 路演展示点 |
| --- | --- | --- | --- |
| **创新（25）** | 空间原生性、场景差异化、技术亮点 | ① MR 透视 + 米制三点纸面标定的描图工作流：[`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt)（平面+头姿+50 ms 射线）、[`TraceGeometry.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt)（三点坐标系）。② 严格的过期/移动失效语义（300 ms、1 mm、边界覆盖）。③ 开口双色准星与像素级测试 [`TraceReticle.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceReticle.kt)、[`TraceReticleTest.kt`](../app/src/test/kotlin/dev/spacepro/tracing/TraceReticleTest.kt)。④ 双 WindowContainer + Stage 三面板的多表面工作台：[`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):58-73、[`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt)、[`TraceSession.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceSession.kt)。⑤ 全离线零网络权限 + MIT 开源 + 原创素材。诚实标注：核心示例源自 pico-space-pro-kit `examples/tracing-table`@114d087，几何文件 vendored（[`THIRD_PARTY_NOTICES.md`](../THIRD_PARTY_NOTICES.md)） | 节拍 1–3：真实取角、叠加落纸、W2 同步 |
| **界面视觉（15）** | 美术完成度、品牌一致性、材质与排版 | 翡翠-墨色-霜白设计令牌（`Ink #203632`、`Jade #1B6458`、`Glass` 纵向渐变、30 dp 圆角 Sheet，[`TraceControls.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceControls.kt):55-60）；统一 `TraceButton`（主按钮 Jade 实底、次按钮 Frost 玻璃）、PICO `Slider` 定制色；原创银杏线稿矢量 [`res/drawable/calibration_leaf.xml`](../app/src/main/res/drawable/calibration_leaf.xml) 与 900² 位图；三层 1024 3D 图标元数据 [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml):27-33；商店物料 [`store/`](../store/README.md)（icon 1024²、2560×1440 海报与 5 张详情图、1024² 方海报，全部过 Vibe Lab 尺寸校验）；选图窗口离屏渲染帧 [`docs/media/tracing-table-entry.webp`](../docs/media/tracing-table-entry.webp) | W1 玻璃面板、准星刻线、海报与详情图；不把合成图称为真机截图 |
| **交互体验（15，含多窗口）** | 输入自然度、反馈、无障碍、多窗口协作 | ① 多窗口：W1 + W2 两个 `WindowContainer`（W2 可移动/缩放/窗内关闭、固定 id 幂等打开）+ Stage 三 AttachmentPanel；W2 与 HUD 共享 `TraceSession`，调节双向同步（[`TraceConsoleLogicTest.kt`](../app/src/test/kotlin/dev/spacepro/tracing/TraceConsoleLogicTest.kt) 5 例）。② 输入：标准 Compose 点击/滑块，凝视捏合与手柄射线同入口；60 dp 最小热区、滑块 60 dp 高；`contentDescription`/`LiveRegion` 语义。③ 引导：角点示意图 `CornerGuide`、三步文案、倒计时语音级视觉播报、错误即时中文反馈与重试。④ 防错：倒计时取消、取角校验不丢已取点、重置/重标定、返回关闭 Stage。⑤ 人体工学：HUD 相机锚定头前下 1.35 m/下 0.31 m，不可用时退化为固定实体 | 节拍 1–3 全程；尤其 W2 拖滑块与纸上叠加同步；手柄路径现场操作 |
| **功能设计（25）** | 功能完整度、主流程闭环、异常处理 | 选图三入口 + SAF + ImageDecoder 方向/透明/2048/sRGB（[`ReferenceImage.kt`](../app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt)）；持久 URI 授权与 U 盘恢复页；三点标定状态机（同平面/边长/直角/畸形/共线/交叉多边形）；透明度/大小/旋转（1°、保比例、旋转适配公式）；隐藏/显示、重新标定、退出；跟踪失效自动清叠加；权限拒绝→设置引导；100 mm 校准 SVG 与准备脚本 [`calibration/`](../calibration/)、[`artwork/`](../artwork/) | 节拍 0–2 与问答 Q3/Q5；评委可要求看代码与测试 |
| **完成度（10）** | 可构建、可测试、门禁、物料、诚实边界 | 离线 `testDebugUnitTest assembleDebug` 通过：**6 类 27 例 0 失败**；`assembleRelease` 产出未签名 APK；3 个 androidTest 设备用例；[`.github/workflows/ci.yml`](../.github/workflows/ci.yml) 跑单测+release+Python 语法；`vibelab_check.py` **PASS 25 · WARN 1 · FAIL 0**（WARN 仅本机 gitignored `local.properties`）；APK 权限清单、zipalign、16 KB ELF 对齐 PASS；LICENSE(MIT)、PRIVACY(中英)、THIRD_PARTY_NOTICES、vibelab.yaml、store/、tools/、docs/ 三件套齐全；README/SPEC 明确列出未真机验证项 | 主动展示测试数、检查结论与文档；不夸大真机状态 |
| **路演（10）** | 叙事、演示稳定性、问答准备 | 本文件：3 分钟分镜（第 1 节）、彩排与兜底（第 2 节）、10 问 10 答（第 3 节）、评分映射（本节）、真机必演清单（第 5 节）；[`SPEC.md`](SPEC.md) 与 [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md) 提供工程与稳定性背书；演示画面全部来自真实代码路径或已标注性质的渲染/合成物料 | 演讲者按表走场；兜底物料提前打开 |

---

## 5. 必须在头显上现场演示的清单（不可用截图替代）

以下各项是评分与准入的核心，路演现场必须在 PICO Space Pro 上真实发生；截图/视频只能作为兜底或补充：

1. **真实启动**：从 PICO 应用库启动「描图台」，W1 选图台出现并显示内置银杏线稿（或现场选的无个人信息图片）。
2. **权限与透视**：`SPATIAL_DATA` 授权流程（首次弹窗或已授权状态）与进入彩色 Mixed Stage 后真实透视桌面/纸张。
3. **真实准星**：开口双色准星在真实纸面上命中，中心留空处能看见纸角；建议浅纸、深纸各看一次。
4. **三次取角成功**：用倒计时依次取左上、右上、左下，HUD 角点进度与文案真实推进，最终参考图叠加到纸上；若现场出现重试，展示错误提示与恢复也是有效演示。
5. **调节与笔迹**：透明度/大小/旋转滑块（至少各动一次）真实改变纸上叠加；「隐藏参考图」后能看到真实纸面与铅笔笔迹，再恢复。
6. **多窗口协同**：打开 W2 校准状态窗，展示角点 chips/状态/厘米尺寸；在 W2 与 Stage HUD 各操作一次同一滑块，证明同步；关闭 W2。
7. **退出与重进**：退出 Stage 回到 W1，再点「标定纸面」重新进入（验证 Stage 反复开关与跟踪重启）。
8. **（加分项）图片入口**：现场用系统文件选择器选一张图，或用另一台设备通过分享/打开方式送入图片。
9. **赛前必做（不在 3 分钟内）**：机主按 [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md) 完成 30 分钟浸泡并保存记录（PID、meminfo、logcat、检查点表），确认 0 崩溃/ANR、内存稳态、W2 反复开关正常。

## 6. 演示物料索引

- 本套件：`docs/ROADSHOW.md`；规格：[`docs/SPEC.md`](SPEC.md)；浸泡协议：[`docs/SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md)
- 项目说明（中英）：[`README.md`](../README.md)；提交清单底稿：[`vibelab.yaml`](../vibelab.yaml)
- 界面离屏渲染帧：[`docs/media/tracing-table-entry.webp`](../docs/media/tracing-table-entry.webp)（W1 选图窗口）、[`docs/media/tracing-table-reticle.webp`](../docs/media/tracing-table-reticle.webp)（准星对比）
- 商店物料：[`store/poster-2560x1440.jpg`](../store/poster-2560x1440.jpg)、[`store/square-poster-1024.jpg`](../store/square-poster-1024.jpg)、`store/detail-1.jpg`～`detail-5.jpg`（尺寸与用途见 [`store/README.md`](../store/README.md)）
- 校准图：[`calibration/ginkgo.svg`](../calibration/ginkgo.svg)（100×100 mm）
