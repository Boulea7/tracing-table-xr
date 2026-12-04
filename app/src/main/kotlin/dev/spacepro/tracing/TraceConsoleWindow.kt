package dev.spacepro.tracing

import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.ability.UpperLimbRenderMode
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.OpenStageResult
import com.pico.spatial.ui.platform.containers.StageStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * W2 — the independent planar calibration console window
 * ([ConsoleWindowId], 440×640 dp, Form.Planar). It is declared next to the
 * main [com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer] and the
 * [com.pico.spatial.ui.foundation.dsl.Stage] in `TracingApplication`, and is
 * opened at runtime from the desk window or the stage HUD via
 * `LocalSpatialNavigator.openWindowContainer`.
 *
 * It shares the process-wide [TraceSession] with the stage HUD: live corner
 * progress / status / frame size are published by PaperStage, and the
 * adjustment panel writes the same opacity / scale / rotation fields that
 * drive the reference overlay. The window can also launch the Mixed stage and
 * close itself.
 */
@Composable
internal fun TraceConsoleWindow(session: TraceSession, library: ReferenceLibrary) {
    val navigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Glass, Sheet)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("描图台 · 校准状态窗", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Text("第二空间窗口：与透视舞台的 HUD 共享同一份标定进度和调节状态。",
            color = MutedInk, fontSize = 15.sp)

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(96.dp).clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCDE0E8E2)),
                contentAlignment = Alignment.Center,
            ) {
                val preview = remember(library.reference.bitmap) {
                    library.reference.bitmap.asImageBitmap()
                }
                Image(
                    preview,
                    contentDescription = "参考图预览",
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                    contentScale = ContentScale.Fit,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(library.reference.name, color = Ink, fontSize = 18.sp,
                    fontWeight = FontWeight.Medium, maxLines = 2)
                Text(
                    "${library.reference.bitmap.width}×${library.reference.bitmap.height} px · 头显本机解码（长边 ≤ 2048）",
                    color = MutedInk, fontSize = 14.sp,
                )
            }
        }

        Column(
            Modifier.fillMaxWidth().background(Color(0x141B6458), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("三点标定", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            ConsoleCornerSteps(session.cornerCount)
            Text(
                session.status.ifBlank {
                    "尚未进入透视标定：在主窗口点「标定纸面」，或点下方「进入透视标定」。"
                },
                color = MutedInk, fontSize = 15.sp,
            )
            TraceCalibrationText.frameSizeLabel(session.frameWidthMeters, session.frameHeightMeters)
                ?.let { Text(it, color = Jade, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
            if (session.countdown > 0) {
                Text("${session.countdown} 秒后自动取点", color = Jade, fontSize = 15.sp,
                    fontWeight = FontWeight.Medium)
            }
        }

        Text("参考图调节（与舞台 HUD 实时同步）", color = Ink, fontSize = 19.sp,
            fontWeight = FontWeight.Medium)
        TraceAdjustmentPanel(
            opacity = session.opacity,
            scale = session.scale,
            rotation = session.rotation,
            onOpacity = session::updateOpacity,
            onScale = session::updateScale,
            onRotate = session::updateRotation,
        )

        Actions {
            TraceButton(
                "进入透视标定",
                {
                    feedback = null
                    scope.launch {
                        try {
                            val result = navigator.openStage(
                                StageId,
                                StageStyle.Mixed,
                                Bundle(),
                                UpperLimbRenderMode.Default,
                            )
                            if (result != OpenStageResult.Allowed) {
                                feedback = "无法进入透视空间。请返回 PICO 主界面后重试。"
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: RuntimeException) {
                            feedback = "未能进入透视空间，请重试。"
                        }
                    }
                },
                primary = true,
            )
            TraceButton(
                if (session.visible) "隐藏参考图" else "显示参考图",
                { session.toggleVisible() },
            )
            TraceButton("关闭状态窗", {
                runCatching { navigator.closeWindowContainer(ConsoleWindowId, ConsoleWindowId) }
            })
        }
        feedback?.let { Feedback(it) }

        Text(
            "校准建议：随仓 calibration/ginkgo.svg 是 100×100 mm 原尺寸银杏线稿；" +
                "按实际尺寸打印后标出 100 mm 方框，取框的三个角标定，再用尺检查边中点与叶柄。" +
                "真实对齐精度、漂移与佩戴辨识距离需在 PICO Space Pro 上实测。",
            color = MutedInk, fontSize = 13.sp,
        )
    }
}

@Composable
private fun ConsoleCornerSteps(cornerCount: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("左上角", "右上角", "左下角").forEachIndexed { index, name ->
            val done = index < cornerCount
            val current = index == cornerCount && cornerCount < 3
            val background = when {
                done -> Jade
                current -> Color(0xFFBACDC2)
                else -> Color(0x22455E58)
            }
            val foreground = when {
                done -> Color.White
                current -> Ink
                else -> MutedInk
            }
            val suffix = when {
                done -> " · 已取"
                current -> " · 对准中"
                else -> ""
            }
            Box(
                Modifier.background(background, RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("${index + 1}. $name$suffix", color = foreground, fontSize = 14.sp)
            }
        }
    }
}
