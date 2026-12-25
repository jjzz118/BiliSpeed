package com.bilispeed.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bilispeed.app.ui.theme.LocalBiliColors

/**
 * Anchored in-window popover panel ("指哪出哪"):
 * - Waits one frame after first composition (withFrameNanos) so heavy sheet content finishes layout
 *   BEFORE animation starts — zero skipped/jumped opening frames.
 * - Blooms directly from the trigger button's TransformOrigin (e.g. top-right for Settings,
 *   bottom-left for Speed) with tiny 8dp drift and zero heavy full-screen vertical sliding.
 * - Exits immediately on Back press or scrim tap with a brisk zero-hesitation curve (150ms).
 */
private val PopEnterEasing = CubicBezierEasing(0.18f, 1.0f, 0.30f, 1.0f)
private val PopExitEasing = CubicBezierEasing(0.25f, 0.0f, 0.45f, 1.0f)

@Composable
fun AnchoredPopPanel(
    visible: Boolean,
    alignment: Alignment,
    transformOrigin: TransformOrigin,
    enterDriftY: Dp,
    maxWidth: Dp = 380.dp,
    outerPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalBiliColors.current
    val driftPx = with(LocalDensity.current) { enterDriftY.toPx() }

    var isMounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            isMounted = true
            progress.snapTo(0f)
            // Let the first frame compose & measure heavy child content before starting the clock
            withFrameNanos { }
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 205, easing = PopEnterEasing)
            )
        } else if (isMounted) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 150, easing = PopExitEasing)
            )
            isMounted = false
        }
    }

    if (!isMounted) return

    BackHandler(enabled = visible) {
        onDismissRequest()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Airy synchronized scrim — reads progress.value ONLY in draw phase (0 recompositions/frame!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color.Black.copy(alpha = 0.32f * progress.value))
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = visible,
                    onClick = onDismissRequest
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(outerPadding),
            contentAlignment = alignment
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.bgSurface,
                border = BorderStroke(1.dp, colors.borderSubtle),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth)
                    .graphicsLayer {
                        val p = progress.value
                        val scale = 0.85f + 0.15f * p
                        scaleX = scale
                        scaleY = scale
                        alpha = (p * 1.35f).coerceIn(0f, 1f)
                        translationY = (1f - p) * driftPx
                        this.transformOrigin = transformOrigin
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                ) {
                    content()
                }
            }
        }
    }
}
