package dev.spacepro.tracing

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.Immersion
import com.pico.spatial.ui.foundation.dsl.Stage
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.foundation.dsl.WorldScale
import com.pico.spatial.ui.foundation.dsl.launch
import com.pico.spatial.ui.platform.ability.UpperLimbRenderMode
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.OpenStageResult
import com.pico.spatial.ui.platform.containers.StageStyle
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val StageId = "TracePaperStage"
private const val SpatialData = "com.picovr.permission.SPATIAL_DATA"

class TracingApplication : Application() {
    internal lateinit var library: ReferenceLibrary
        private set

    /** Process-wide state shared by the desk window, stage HUD and console window. */
    internal val session = TraceSession()

    override fun onCreate() {
        super.onCreate()
        library = ReferenceLibrary(this)
        launch {
            DefaultWindowContainer { PicoTheme { ReferenceDesk(library) } }
            WindowContainer(
                id = ConsoleWindowId,
                resizeType = ContainerResizeType.Automatic,
                defaultSize = WindowContainerSize(width = 440.dp, height = 640.dp, depth = 0.dp),
                form = Form.Planar,
                worldScale = WorldScale.Dynamic,
                enableMaterialBackground = true,
            ) {
                PicoTheme { TraceConsoleWindow(session, library) }
            }
            Stage(id = StageId, immersion = Immersion(0, 0, 100)) {
                PicoTheme { PaperStage(library.reference, library::showStageError, session) }
            }
        }
    }
}

class TracingActivity : SpatialLaunchActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openSharedImage(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openSharedImage(intent)
    }

    private fun openSharedImage(intent: Intent?) {
        val uri = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            else -> null
        } ?: return
        (application as TracingApplication).library.open(uri, save = false)
    }
}

@Composable
private fun ReferenceDesk(library: ReferenceLibrary) {
    val context = LocalContext.current
    val navigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    var entering by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { feedback = null; library.open(uri, save = true) }
    }
    val pickImage: () -> Unit = {
        feedback = null
        try { picker.launch(arrayOf("image/*")) } catch (_: RuntimeException) {
            feedback = "系统文件选择器未能打开，可以从文件应用分享一张图片。"
        }
    }
    val openStage: () -> Unit = {
        scope.launch {
            try {
                if (navigator.openStage(StageId, StageStyle.Mixed, Bundle(), UpperLimbRenderMode.Default)
                    != OpenStageResult.Allowed) feedback = "无法进入透视空间。请返回 PICO 主界面后重试。"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: RuntimeException) {
                feedback = "未能进入透视空间，请重试。"
            } finally { entering = false }
        }
        Unit
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) openStage() else {
            entering = false
            feedback = "需要空间数据权限。再次点「标定纸面」可打开系统应用设置。"
        }
    }
    val openConsole: () -> Unit = {
        try {
            navigator.openWindowContainer(ConsoleWindowId, ConsoleWindowId, Bundle())
        } catch (_: RuntimeException) {
            feedback = "校准状态窗未能打开，请重试。"
        }
    }
    if (library.awaitingDocument) {
        MissingReference(library.busy, feedback ?: library.detail,
            onRetry = { feedback = null; library.retryDocument() }, onPick = pickImage,
            onUseSample = { feedback = null; library.useBundledReference() })
        return
    }
    TraceWelcome(library.reference, entering || library.busy, feedback ?: library.detail,
        onPick = pickImage,
        onOpenConsole = openConsole,
        onEnter = {
            feedback = null
            if (context.checkSelfPermission(SpatialData) == PackageManager.PERMISSION_GRANTED) {
                entering = true
                denied = false
                openStage()
            } else if (denied) {
                val settings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { context.startActivity(settings) } catch (_: RuntimeException) {
                    feedback = "请在系统设置中打开描图台的空间数据权限。"
                }
            } else {
                entering = true
                try { permission.launch(SpatialData) } catch (_: RuntimeException) {
                    entering = false
                    feedback = "请在系统设置中打开描图台的空间数据权限。"
                }
            }
        })
}

@Composable
private fun PaperStage(reference: TraceReference, reportFailure: () -> Unit, session: TraceSession) {
    val context = LocalContext.current
    val navigator = LocalSpatialNavigator.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val tracker = remember(reference.bitmap) { TraceTracking() }
    var active by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var failed by remember { mutableStateOf(false) }
    var seconds by remember(tracker) { mutableIntStateOf(0) }
    var previousMarks by remember(tracker) { mutableIntStateOf(0) }
    var exitError by remember { mutableStateOf(false) }
    val permitted = context.checkSelfPermission(SpatialData) == PackageManager.PERMISSION_GRANTED
    DisposableEffect(lifecycle, tracker) {
        val observer = LifecycleEventObserver { _, _ ->
            active = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (!active) { seconds = 0; tracker.reset() }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); tracker.reset() }
    }
    LaunchedEffect(active, permitted, failed, tracker) {
        if (active && permitted && !failed) tracker.run()
    }
    val marks = tracker.marks.size
    LaunchedEffect(marks) {
        if (marks < previousMarks) seconds = 0
        previousMarks = marks
    }
    LaunchedEffect(failed) {
        if (failed) {
            reportFailure()
            try { navigator.closeStage() } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: RuntimeException) { exitError = true }
        }
    }
    LaunchedEffect(seconds, active, tracker, permitted, failed) {
        if (seconds > 0 && active && permitted && !failed) {
            delay(1000)
            val tick = countdownTick(seconds)
            seconds = tick.nextSeconds
            if (tick.captureCorner) tracker.mark()
        }
    }
    val ready = active && permitted && !failed
    val status = when {
        exitError -> "请按系统主键返回，或再点一次退出。"
        failed -> "绘图表面无法显示，请退出后重新打开。"
        !permitted -> "空间数据权限已关闭，请退出后重新授权。"
        else -> tracker.message
    }
    // Mirror the stage's live calibration state into the process session so the
    // independent console WindowContainer renders the same progress/status.
    SideEffect {
        session.publishCalibration(
            cornerCount = marks,
            status = status,
            countdown = seconds,
            frameWidthMeters = tracker.frame?.width ?: 0f,
            frameHeightMeters = tracker.frame?.height ?: 0f,
            ready = ready,
        )
    }
    TraceScene(reference.bitmap, tracker.frame.takeIf { ready }, tracker.aim.takeIf { ready },
        session.opacity, session.scale, session.rotation.toFloat(), session.visible,
        onSceneFailure = { failed = true; tracker.reset() },
        exitStage = {
            seconds = 0
            scope.launch {
                try { navigator.closeStage() } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: RuntimeException) { exitError = true }
            }
        }) { onClose ->
        TraceHud(marks, status, seconds, session.opacity, session.scale, session.rotation, session.visible,
            canMark = ready && tracker.frame == null,
            onCount = { seconds = if (seconds == 0) 3 else 0 },
            onReset = { seconds = 0; session.updateVisible(true); tracker.reset() },
            onOpacity = session::updateOpacity,
            onScale = session::updateScale,
            onRotate = session::updateRotation,
            onToggle = session::toggleVisible,
            onExit = onClose,
            onOpenConsole = {
                runCatching { navigator.openWindowContainer(ConsoleWindowId, ConsoleWindowId, Bundle()) }
            })
    }
}
