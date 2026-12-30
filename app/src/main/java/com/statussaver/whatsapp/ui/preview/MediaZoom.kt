package com.statussaver.whatsapp.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.toSize
import com.statussaver.whatsapp.R

private const val MaxScale = 5f
private const val DoubleTapScale = 2.5f

// Page-local gesture state in viewport pixels. Scale and offset are applied independently of playback controls.
internal class MediaZoomState {
    var scale by mutableStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    private var viewport = Size.Zero
    private var mediaSize = Size.Zero

    fun resize(viewport: Size = this.viewport, mediaSize: Size = this.mediaSize) {
        if (this.viewport == viewport && this.mediaSize == mediaSize) return
        this.viewport = viewport
        this.mediaSize = mediaSize
        scale = 1f
        offset = Offset.Zero
    }

    fun doubleTap(position: Offset) {
        transform(position, if (scale > 1f) 0f else DoubleTapScale, Offset.Zero)
    }

    fun transform(focus: Offset, zoom: Float, pan: Offset) {
        if (viewport.isEmpty() || mediaSize == Size.Unspecified || mediaSize.isEmpty()) return
        val nextScale = (scale * zoom).coerceIn(1f, MaxScale)
        // Keep the same media point under the fingers as their distance changes.
        val pivot = focus - viewport.center
        val nextOffset = pivot + (offset - pivot) * (nextScale / scale) + pan

        // ContentScale.Fit may leave empty space along one axis.
        val fit = minOf(viewport.width / mediaSize.width, viewport.height / mediaSize.height)
        val maxX = ((mediaSize.width * fit * nextScale - viewport.width) / 2f).coerceAtLeast(0f)
        val maxY = ((mediaSize.height * fit * nextScale - viewport.height) / 2f).coerceAtLeast(0f)
        offset = if (nextScale == 1f) Offset.Zero else Offset(
            nextOffset.x.coerceIn(-maxX, maxX),
            nextOffset.y.coerceIn(-maxY, maxY)
        )
        scale = nextScale
    }
}

internal fun Modifier.mediaZoomGestures(
    state: MediaZoomState,
    onTap: ((Offset) -> Unit)? = null
): Modifier = this
    .clipToBounds()
    .onSizeChanged { state.resize(viewport = it.toSize()) }
    .pointerInput(state, onTap) {
        detectTapGestures(
            onTap = onTap,
            onDoubleTap = state::doubleTap
        )
    }
    .pointerInput(state) {
        awaitEachGesture {
            // Native playback controls receive the initial down first.
            val down = awaitFirstDown()
            var transforming = false
            do {
                val event = awaitPointerEvent()
                // Leave ordinary swipes to HorizontalPager. Once a pinch starts, keep
                // the gesture until all fingers lift, even if it returns to 1x.
                if (!transforming) {
                    val drag = event.changes.first().position - down.position
                    transforming = event.changes.size > 1 ||
                        (state.scale > 1f && drag.getDistance() > viewConfiguration.touchSlop)
                }
                if (transforming) {
                    val focus = event.calculateCentroid(useCurrent = false)
                    if (focus != Offset.Unspecified) {
                        state.transform(focus, event.calculateZoom(), event.calculatePan())
                    }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }

internal fun Modifier.photoZoom(state: MediaZoomState): Modifier = mediaZoomGestures(state)
    .graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offset.x
        translationY = state.offset.y
    }

@Preview
@Composable
private fun PhotoZoomPreview() {
    val painter = painterResource(R.drawable.sample_mountain)
    val state = remember(painter) { MediaZoomState().apply { resize(mediaSize = painter.intrinsicSize) } }
    Image(painter, contentDescription = null, modifier = Modifier.fillMaxSize().photoZoom(state))
}
