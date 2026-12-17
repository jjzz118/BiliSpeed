package com.bilispeed.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.bilispeed.app.ui.theme.LocalBiliColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Flagship-feel in-window bottom sheet:
 * - Zero separate Android Dialog window attach/detach jank or status-bar flicker over WebView
 * - Asymmetric physics curve: crisp 250ms ease-out entry (fast lift, velvety no-bounce landing)
 *   and brisk 185ms slide-down exit on Back press, scrim tap, or programmatic dismissal
 * - 1:1 synchronized scrim fade + finger-follow pull-down dismissal (both handle & nested scroll top)
 */
private val SheetEnterEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
private val SheetExitEasing = CubicBezierEasing(0.36f, 0.0f, 0.72f, 1.0f)

@Composable
fun SmoothBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalBiliColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxOverdragPx = with(density) { 14.dp.toPx() }
    val flingVelocityThreshold = with(density) { 420.dp.toPx() }

    var isMounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(0f) }
    val dragOffset = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            isMounted = true
            dragOffset.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 250, easing = SheetEnterEasing)
            )
        } else if (isMounted) {
            val h = sheetHeightPx.coerceAtLeast(1f)
            val currentDrag = dragOffset.value.coerceAtLeast(0f)
            if (currentDrag > 0f) {
                val mergedProgress = (progress.value - currentDrag / h).coerceIn(0f, 1f)
                progress.snapTo(mergedProgress)
                dragOffset.snapTo(0f)
            }
            val durationMs = (185f * progress.value).roundToInt().coerceIn(95, 195)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = durationMs, easing = SheetExitEasing)
            )
            isMounted = false
        }
    }

    if (!isMounted) return

    BackHandler(enabled = visible) {
        onDismissRequest()
    }

    fun settleDrag(velocityY: Float) {
        val h = sheetHeightPx.coerceAtLeast(1f)
        val currentDrag = dragOffset.value
        val shouldDismiss = currentDrag > h * 0.24f || (currentDrag > 0f && velocityY > flingVelocityThreshold)
        if (shouldDismiss) {
            onDismissRequest()
        } else {
            scope.launch {
                dragOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 520f)
                )
            }
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && dragOffset.value > 0f && available.y < 0f) {
                    val next = (dragOffset.value + available.y).coerceAtLeast(0f)
                    val consumedY = next - dragOffset.value
                    scope.launch { dragOffset.snapTo(next) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    val next = dragOffset.value + available.y
                    scope.launch { dragOffset.snapTo(next) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset.value > 0f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val safeHeight = sheetHeightPx.coerceAtLeast(1f)
    val dragRatio = (dragOffset.value.coerceAtLeast(0f) / safeHeight).coerceIn(0f, 1f)
    val visualProgress = (progress.value * (1f - dragRatio)).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        // 1:1 synchronized dimming scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f * visualProgress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = visible,
                    onClick = onDismissRequest
                )
        )

        // Sheet container anchored at bottom
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = colors.bgSurface,
            border = BorderStroke(0.5.dp, colors.borderSubtle),
            shadowElevation = 18.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .padding(top = 48.dp)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    if (size.height > 0) sheetHeightPx = size.height.toFloat()
                }
                .graphicsLayer {
                    val h = if (sheetHeightPx > 0f) sheetHeightPx else size.height.coerceAtLeast(1f)
                    val dragY = if (dragOffset.value < 0f) {
                        (dragOffset.value * 0.14f).coerceAtLeast(-maxOverdragPx)
                    } else {
                        dragOffset.value
                    }
                    translationY = (1f - progress.value) * h + dragY
                }
                .nestedScroll(nestedScrollConnection)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // Dedicated drag-handle grab zone (smooth 1:1 pull-down with gentle overdrag resistance)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            val tracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = { tracker.resetTracking() },
                                onDragEnd = {
                                    val vy = tracker.calculateVelocity().y
                                    settleDrag(vy)
                                },
                                onDragCancel = { settleDrag(0f) },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    val next = (dragOffset.value + dragAmount).coerceAtLeast(-maxOverdragPx * 5f)
                                    scope.launch { dragOffset.snapTo(next) }
                                }
                            )
                        }
                        .padding(top = 10.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.textSecondary.copy(alpha = 0.34f))
                    )
                }

                content()
            }
        }
    }
}
