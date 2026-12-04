# 描图台 Tracing Table — 30 分钟头显浸泡与稳定性清单

> 适用版本：描图台 0.1.2（`dev.spacepro.tracing`，versionCode 3，PICO Space Pro /
> PICO OS 6 / Android 16 / PICO Spatial SDK 6.3.4）。本清单是赛事准入
> 「连续运行 30 分钟无崩溃、卡死、数据丢失」的**机主执行手册**：§1–§3 是头显上的
> 人工协议与采集命令，§4 是风险到代码位置的审计表，§5 是仓库内确定性 JVM 浸泡回归的
> 结果与边界。真机记录建议保存为 `docs/QA/SOAK-<日期>.md`（该目录不随本任务创建）。
>
> 本文件中的 adb 命令由机主在自己的电脑上运行；打包环境按任务约束不运行 adb，
> 因此本清单的真机结果目前是**待执行项**，不是已通过证据。

---

## 1. 开始前（约 3 分钟）

1. 头显电量 ≥ 80% 或接电；在均匀光照的桌面准备：
   - 用 [`../calibration/ginkgo.svg`](../calibration/ginkgo.svg) 按 **100×100 mm 实际尺寸**打印的银杏校准纸，标出 100 mm 方框与左上/右上/左下三个取角点，胶带固定；
   - 一张浅纸、一张深色纸（准星对比观察）；一支铅笔；一把直尺/卷尺；
   - （可选）一个含一张无个人信息图片的 U 盘。
2. 安装当前构建（debug 包可直接用 adb 安装；release 需所有者签名）：
   ```sh
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   adb shell am start -n dev.spacepro.tracing/.TracingActivity
   # 若 Activity 名解析失败，用下面命令核对：
   adb shell cmd package resolve-activity --brief dev.spacepro.tracing
   ```
3. 首次启动在 W1 选图台确认内置「银杏校准图」预览正常；点一次「标定纸面」完成
   `com.picovr.permission.SPATIAL_DATA` 授权（若想在路演现场保留授权弹窗，可在
   系统设置里撤销后再按 §2 流程走一遍拒绝/重授路径）。
4. 电脑端开终端准备采集（头显使用中也可在电脑上跑）：
   ```sh
   adb devices
   adb shell pidof dev.spacepro.tracing          # 记录起始 PID（记为 PID0）
   adb logcat -c                                  # 清空旧日志
   adb shell dumpsys gfxinfo dev.spacepro.tracing reset
   ```
5. 准备 §3.4 的检查点记录表（纸或表格），每个 5 分钟检查点花 30 秒填写。

---

## 2. 30 分钟操作脚本（每 5 分钟一个检查点，至少 6 轮）

原则：**真实使用，不要只挂着**。每轮都要包含「标定 → 调节 → 隐藏看笔迹 → 重置/退出」
中的若干动作；全程累计：完整三点标定 ≥ 4 次、Stage 进出 ≥ 4 次、W2 开关 ≥ 10 次、
图片切换/重选 ≥ 2 次、Home 后台往返 ≥ 1 次。

| 时段 | 主动作 | 必含覆盖 |
| --- | --- | --- |
| 0–5 min | 启动后在 W1 点「校准状态窗」打开 **W2**（记录窗口是否出现、位置）；点「标定纸面」进入 Stage；缓慢环顾让平面跟踪识别桌面；按倒计时依次取 100 mm 框三个角，完成第 1 次标定；在 HUD 把透明度拖到约 50%、大小 100%、旋转 0° | 首次授权、Stage 启动、准星命中、三次取角、叠加出现、W2 已开 |
| 5–10 min | 看 W2 的三点 chips 与「标定纸面 10 × 10 cm」文案；在 **W2** 拖「大小」到 120%、拖「透明度」，确认 Stage 纸上叠加与 HUD 数值同步；在 HUD 点「隐藏参考图」，用铅笔沿银杏线描 3–5 笔，再「显示参考图」；点「重新标定」 | 双窗口状态同步、隐藏/显示、真实描线、重标定 |
| 10–15 min | 点 HUD「退出」回 W1（第 1 次 Stage 退出）；点「选择图片」选一张自备图片（或 U 盘图），确认预览与文件名；再点「标定纸面」进入 Stage 完成第 2 次标定；在浅纸/深纸之间观察准星中心是否都能看见纸角 | Stage 反复开关、SAF 选图、换图后 tracker 按 bitmap 重建、准星亮暗对比 |
| 15–20 min | 调节压力轮：透明度滑块从 0 拖到 100 往返 2 次；大小 25%↔200%；旋转 −180°↔180° 并用 −/＋ 做 1° 步进各 10 次；**W2 连续关闭/打开 5 个循环**（累计 W2 开关达 ≥ 8 次）；每次打开确认状态仍在 | 滑块边界、1° 步进、旋转适配、W2 反复开关幂等、无重复窗口 |
| 20–25 min | 失效恢复轮：标定成功后把纸移动约 10 cm（或用手/身体遮挡让平面丢失 1–2 秒），观察叠加是否自动清除并出现中文提示；把纸放回/重新铺平，点「倒计时取点」重新标定（第 3 次）；若有 U 盘，拔掉再插回，回 W1 点「重新读取」 | 锚点移动/丢失失效语义、300 ms 头姿超时、文档恢复页 |
| 25–30 min | 完整流程再跑 1–2 轮（第 4 次标定 + 描线）；按 PICO Home 键切到主界面停留 10 秒再回到应用（触发 onPause：倒计时清零、tracker.reset；回前台自动重启跟踪）；退出 Stage 回 W1，确认上次图片引用/预览正常；关闭 W2；电脑端导出采集 | 生命周期后台/前台、跟踪重启、进程存活、收尾采集 |

输入优先级：头显内用手柄射线+扳机为主（投屏可见射线），凝视+捏合为辅；
同一按钮需要点两次、射线焦点丢失、滑块拖不动都记为缺陷。本应用无键盘快捷键，
不要把键盘路径当作验收路径。

---

## 3. 每 5 分钟观察与采集

### 3.1 头显上用眼睛/手感看的四件事

- **卡顿/掉帧**：准星跟随头部是否平滑（代码以约 20 Hz 更新命中位姿并重组）、
  滑块拖动是否跟手、W2 与 HUD 滚动是否卡顿、玻璃面板转头时是否闪烁/重影。
- **跟踪与叠加正确性**：准星刻线是否始终贴合命中点；标定后参考图是否稳定贴在纸上
  （有无漂移、跳动、翻转）；移动头部时图像是否随纸面坐标系正确透视；
  跟踪丢失后旧叠加是否按设计消失而不是残留在空中。
- **输入与窗口**：按钮/滑块是否一次命中；W2 每次打开是否只有一个窗口、
  关闭后是否消失；W2 与 HUD 的数值是否始终一致；Stage 退出后 W1 是否可正常操作。
- **发热/体感**：头显机身/镜片温度（温热正常，烫到无法佩戴记异常）；
  是否降频导致动画/跟踪变慢；佩戴者是否头晕、眼干。

同时留意：系统内存警告、应用被系统杀掉后回到桌面、PID 变化（中途重启）、
选择器拉起失败、授权弹窗异常、logcat 中的异常堆栈。

### 3.2 每检查点执行的采集命令（电脑端）

```sh
# 每 5 分钟一次：进程是否存活、PID 是否变化（PID0 之外的变化=中途重启）
adb shell pidof dev.spacepro.tracing

# 内存：关注 TOTAL PSS / Java Heap / Native Heap 是否单调爬升不回落
adb shell dumpsys meminfo dev.spacepro.tracing | grep -E "TOTAL PSS|TOTAL RSS|Java Heap|Native Heap"

# 30 分钟内的崩溃 / ANR / 致命异常（检查点后回看）
adb logcat -d | grep -E "FATAL EXCEPTION|ANR in dev.spacepro.tracing|AndroidRuntime|TraceTracking|TraceStage"

# 帧率 / 卡顿（开始时 reset 过；结束时导出一次）
adb shell dumpsys gfxinfo dev.spacepro.tracing | grep -E "Total frames|Janky frames|50th|90th|99th"

# 可选：确认窗口/Activity 栈（W2 开关前后各跑一次，观察窗口数量与残留）
adb shell dumpsys activity activities | grep -iE "dev.spacepro.tracing"
adb shell dumpsys window windows | grep -iE "tracing|TracePaperStage|trace_calibration_console"
```

### 3.3 结束后的产物核对

```sh
# debug 包可调试，可查看持久化的上次文档 URI（不应含密码/令牌，只有 content:// URI）
adb shell run-as dev.spacepro.tracing cat /data/data/dev.spacepro.tracing/shared_prefs/reference.xml 2>/dev/null \
  || adb shell cat /data/data/dev.spacepro.tracing/shared_prefs/reference.xml 2>/dev/null

# 导出完整日志留档（自行脱敏后再分享）
adb logcat -d > docs/QA/soak-<日期>-logcat.txt
```

> `dumpsys meminfo` 不需要应用可调试；`run-as` 仅在 debug 包（可调试）上可用，
> release 包可能被拒，此时以 meminfo/logcat 为准。

### 3.4 检查点记录表（复制使用）

| 时间 | PID | TOTAL PSS (MB) | Java/Native Heap (MB) | 本轮完成动作 | 卡顿/输入/跟踪异常 | 发热(1-5) |
| --- | --- | --- | --- | --- | --- | --- |
| 0 min | PID0= |  |  | 启动 |  |  |
| 5 min |  |  |  | 第 1 次标定 |  |  |
| 10 min |  |  |  | 双窗口同步/描线 |  |  |
| 15 min |  |  |  | 换图/第 2 次标定 |  |  |
| 20 min |  |  |  | 调节压力/W2×5 |  |  |
| 25 min |  |  |  | 失效恢复/第 3 次 |  |  |
| 30 min |  |  |  | 第 4 轮/后台往返 |  |  |

精度记录（与稳定性分开）：第 1 次标定后用直尺量 100 mm 框的两条边在叠加图上的
对应长度、边中点偏移、银杏叶柄位置偏差（mm），并从侧面/正面各看一次对齐；
把数值写入 `docs/QA/SOAK-<日期>.md`。**精度是否达标由机主按比赛演示需要判定，
本清单不预设未经实测的毫米承诺。**

### 3.5 通过 / 不通过判据

**通过（全部满足）：**

1. 30 分钟内 **0 崩溃、0 ANR、0 进程重启**（PID 全程等于 PID0；logcat 无 FATAL/ANR）。
2. §2 每轮动作可在 5 分钟内完成；无输入路径完全失效超过 10 秒；核心标定-调节闭环
   至少成功 4 次。
3. `TOTAL PSS` 进入稳态：前 10 分钟允许随解码/跟踪缓存上升，之后每个 5 分钟检查点
   的增量趋近 0；不出现每 5 分钟持续 +数十 MB 的单调线性增长，无系统杀进程。
4. gfxinfo `Janky frames` 占比建议 < 5%，无连续掉帧段；准星跟随无明显拖影。
5. W2 累计开关 ≥ 10 次，每次都能打开/关闭且无重复窗口、无残留；W2 与 HUD 的
   透明度/大小/旋转/可见状态始终一致。
6. 跟踪丢失/纸张移动时叠加按设计清除，不出现永久残留的过期图像；后台往返后
   跟踪能恢复、应用不重启。
7. 发热在可佩戴范围，无降频导致的明显变慢；无阻断主流程的界面破损。

**不通过（任一即失败，修复后重跑完整 30 分钟）：** 任何 FATAL/ANR/PID 变化；
内存单调线性增长并伴随卡顿或被杀；W2 打不开/关不掉/出现重复窗口或状态不同步；
标定后叠加无法清除或持续错位阻断描图；滑块/按钮大面积无响应；明显过热降频。

---

## 4. 30 分钟风险 → 代码位置审计表

审计范围：`app/src/main/kotlin/dev/spacepro/tracing/` 与 `dev/spacepro/measure/Geometry.kt`。
结论分「结构/测试已覆盖」「真机 soak 观察项」。所有行号对应当前提交（2026-12-04）。

| 风险类别 | 代码位置（grep 可核） | 现状与防护 | 30 分钟关注点 |
| --- | --- | --- | --- |
| 倒计时定时器 | [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt) `PaperStage` 倒计时 `LaunchedEffect(seconds,…)`（约 :221-228）；纯转移 [`TraceCountdown.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceCountdown.kt)；测试 [`TraceCountdownTest.kt`](../app/src/test/kotlin/dev/spacepro/tracing/TraceCountdownTest.kt) 5 例 | 效果以 `seconds/active/tracker/permitted/failed` 为键，键变即取消；每秒一拍，末拍经 `countdownTick` 决定取点；onPause 与角点减少都会把 `seconds` 清零；纯函数含 1000 次完整周期与 500 次取消周期测试 | 倒计时是否稳定 3 秒、取消是否立即生效、末拍取点是否只触发一次；后台回来无残留倒计时 |
| 50 ms 跟踪循环 / 协程作用域 | [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt) `run()`（:103-122，`withContext(Main.immediate)` + 进程级 `planeProviderLock`）、`collectRoom()`（:124-212，`coroutineScope` + `while(isActive){ delay(50) }`）、快照 Job（:139-159） | 所有循环/快照/锚点回调子协程都在同一 `coroutineScope` 内，Stage 组合离开即取消；`finally` 取消 snapshot、退订、移除监听、stop 两个 provider（均 runCatching）；互斥锁保证上一个 Stage 停完再启动；`TraceSoakTest.simulatedThirtyMinutePoseTimeline…` 模拟 36 000 个 tick | 反复进出 Stage ≥4 次后 logcat 有无 provider 重复启动/异常；线程数与 meminfo Native Heap 是否稳态；Main 线程 50 ms 求交在多三角形下是否造成卡顿 |
| 监听器注册/反注册 | 平面订阅 [`TraceTracking.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt):162-173（`Cancellable.cancel()` 于 :207）；头姿监听 :127-129、:177、:208-209（`removeListener`/`head.stop`）；生命周期观察者 [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):196-202 | 用 `startedPlanes/startedHead/listeningHead` 标志保证只反注册已注册项；Compose `DisposableEffect` onDispose 移除观察者并 `tracker.reset()` | 多次进出 Stage 后是否有重复回调/重复提示音式状态抖动；logcat 无 listener 泄漏警告 |
| 动画 / 每帧重组 | 全仓 grep 无 `rememberInfiniteTransition`/`infiniteRepeatable`/无限动画；无 `animate*AsState`；UI 为静态 Compose + Canvas 重绘；准星 `Paint` 与 `RectF` 用 `remember` 复用（[`TraceReticle.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceReticle.kt):13-23、[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):113-114） | 跟踪命中以结构相等的 data class 状态驱动约 20 Hz 重组，是准星跟随的设计路径；调节滑块为有限用户输入；HUD 面板可滚动但无循环动画 | 30 分钟后准星跟随是否仍平滑；玻璃面板是否闪烁；gfxinfo jank 比例；发热降频 |
| Bitmap / 图片内存 | 解码上限 [`ReferenceImage.kt`](../app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt):35-45（长边 2048、ARGB 软件分配、sRGB）；内置图 900²（:27-33）；换图 generation 取消旧解码（:103-128）；绘制前 `!bitmap.isRecycled` 守卫 [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):106 | 旧参考图在状态替换后失去引用，由 GC + `NativeAllocationRegistry` 回收；代码**不主动 recycle** 旧位图，以避免与在途绘制竞争（这是刻意的安全选择）；单张最大约 2048×2048×4 ≈ 16.8 MB | 10–15 min 与 25–30 min 两次选图后对比 Native Heap/PSS：允许 GC 后回落，若每次选图后单调上涨不回落则记缺陷；连续选图 ≥10 张压力可在彩排加测 |
| 有界列表 / Map / 缓存 | 角点 `PaperRegistration.marks` 硬性 ≤3（[`TraceGeometry.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt):48-78，定位后再 add 返回错误不追加）；房间表 `TraceTracking.room` 按 anchorUUID 键控、REMOVED 时 `forget`（:252-256）、`faces` 每次由 room 重建（:284）；`changedDuringSnapshot` 每快照新建并在 finally 置空（:137、:156、:187）；文件名 `take(160)` 去控制字符（[`ReferenceImage.kt`](../app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt):55）；无日志/历史队列 | `TraceSoakTest.twoThousandCalibrationCycles…` 2000 周期断言 marks≤3、帧尺寸合法、重置为恒等；`repeatedFeedbackAndResetCycles…` 5000 次循环断言不增长 | 长时间平面细化后 `dumpsys meminfo` 与 logcat；房间锚点数量异常增长时观察 `faces` 求交耗时 |
| ECS 实体 / 空间面板生命周期 | [`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt) `TraceStage`（:142-274）：`DisposableEffect(scene){ onDispose { scene.close() } }`（:65）；`close()` 禁用并移除 paper/cursor/controls、移除并 destroy root/camera（:252-273）；`bindWorldPanel` 替换实体时先移除旧子（:194-205）；控件相机锚失败退化为固定实体（:207-233） | 所有原生实体销毁路径 runCatching；SpatialView 持有组合与附件实体，TraceStage 只管理自建 root/camera；失败时 `fail()` 禁用叠加并回调关闭 Stage | 反复进出 Stage ≥4 次、W2 开关 ≥10 次后 meminfo Native Heap/线程是否稳态；`dumpsys activity` 窗口栈无残留 Stage |
| 第二窗口共享状态 | [`TraceSession.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceSession.kt)（进程单例快照状态 + 纯映射）；W2 [`TraceConsoleWindow.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceConsoleWindow.kt)；声明与打开 [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):60-69、:139、:260；发布 `SideEffect`（:229-239）；共享面板 [`TraceControls.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceControls.kt) `TraceAdjustmentPanel` | 状态字段经纯函数钳制（`TraceConsoleLogicTest` 5 例）；W2 不拥有跟踪资源，关闭只调 `closeWindowContainer`；W2 异常不影响 Stage HUD 全功能 | **本次新增、未经真机验收**：W2 能否打开/摆放/缩放、与 Stage 同屏、滑块同步时序、快速连点开关是否产生重复窗口；这是 §2 的重点 |
| 权限 / 生命周期 / 返回 | 权限检查与请求 [`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):144-175（ReferenceDesk）、PaperStage `permitted`（:190）；拒绝后引导系统设置；Manifest `enableOnBackInvokedCallback` + `BackHandler`（[`TraceScene.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt):93-96）；Activity `singleTask` + `onNewIntent` 分享（[`TracingApp.kt`](../app/src/main/kotlin/dev/spacepro/tracing/TracingApp.kt):64-79） | 权限缺失时不启动 tracker（`LaunchedEffect` 条件含 permitted）；Stage 内权限关闭显示专用状态；分享 URI 走 `library.open(uri, save=false)` 不持久化 | 彩排加测：系统设置关闭 SPATIAL_DATA 后回到 Stage 的提示与退出；Home 往返；从文件应用分享图片到已运行应用 |
| 持久化文档 URI | [`ReferenceImage.kt`](../app/src/main/kotlin/dev/spacepro/tracing/ReferenceImage.kt):59-147：`SharedPreferences("reference")`、`takePersistableUriPermission`、替换/样例时 `releasePersistableUriPermission`；恢复页 `MissingReference` | 设备测试 `TracingDeviceTest.keepsAnUnavailableDocumentUntilTheUserChoosesTheSample` 覆盖不可读文档→awaiting→用样例清除（需设备运行） | U 盘断开/重连、重启头显后 W1 是否进入正确恢复态；`reference.xml` 内容核对 |

---

## 5. 代码侧确定性浸泡回归（JVM，已在本机通过）

测试命令（在仓库根；离线）：

```sh
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew --offline testDebugUnitTest
```

2026-12-04 本机结果：**6 个测试类、27 个用例、0 失败、0 错误、0 跳过**，全部测试类墙钟合计约 0.1 s：

| 测试类 | 用例数 | 与 30 分钟浸泡相关的覆盖 |
| --- | --- | --- |
| `TraceGeometryTest` | 9 | 三点标定几何、非法/共线/交叉取点、边长边界、锚点移除、基准 1 mm、边界覆盖、300 ms 头姿窗口 |
| `TraceReticleTest` | 3 | 准星 8 矩形/3.6 mm 中心留空/7.9 mm 外缘、亮暗底像素对比、含头滚转的变换 |
| `TraceSceneGeometryTest` | 2 | 旋转适配公式、水平/垂直/反向表面朝向与缩放 |
| `TraceCountdownTest` | 5 | 倒计时纯转移：3→2→1→取点、空闲/负值、500 次取消、1000 次完整周期 |
| `TraceSoakTest` | 3 | 固定种子 2000 个随机朝向标定周期 + 坏取点注入（断言 marks≤3、帧合法、重置恒等）；36 000 tick（=30 min × 50 ms）头姿新鲜度时间线；5000 次重置循环列表不增长（类耗时 0.019 s） |
| `TraceConsoleLogicTest` | 5 | W2/HUD 共享映射往返与钳制、−/＋ 步进路径、角名/厘米文案、`TraceSession` 发布与钳制 |

这些测试能证明：核心状态机在数千次标定/重置、随机朝向、坏输入与 30 分钟时间窗模拟下不抛异常、
有界结构不增长、不变量成立；倒计时与双窗口映射的纯逻辑正确。

**它们不能证明（必须靠 §1–§3 真机协议）**：真实 Compose/Spatial 重组与 Skia 光栅化帧时间、
PICO 平面/头姿 provider 与 ECS/窗口句柄的原生生命周期、内存 PSS/温控/降频、
凝视+捏合与手柄的真实输入链路、SAF/U 盘与真机文件系统、W2 与 Stage 的实际同屏行为。
因此本清单的真机 30 分钟记录仍是赛事准入的必需交付物；JVM 回归是可重复的代码侧前置门禁，
不替代真机 soak。
