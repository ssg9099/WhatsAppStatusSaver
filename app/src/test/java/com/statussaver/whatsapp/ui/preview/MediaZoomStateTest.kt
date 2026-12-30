package com.statussaver.whatsapp.ui.preview

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaZoomStateTest {
    private val state = MediaZoomState().apply {
        resize(viewport = Size(400f, 400f), mediaSize = Size(800f, 800f))
    }

    @Test
    fun doubleTapZoomsAroundTapThenRestoresFit() {
        val tap = Offset(300f, 150f)
        state.doubleTap(tap)
        assertEquals(2.5f, state.scale)
        assertEquals(Offset(-150f, 75f), state.offset)

        state.doubleTap(tap)
        assertEquals(1f, state.scale)
        assertEquals(Offset.Zero, state.offset)
    }

    @Test
    fun consecutivePinchesTrackMovingFocus() {
        state.transform(Offset(250f, 200f), 2f, Offset(10f, 20f))
        state.transform(Offset(260f, 220f), 1.5f, Offset.Zero)
        assertEquals(3f, state.scale)
        assertEquals(Offset(-90f, 20f), state.offset)
    }

    @Test
    fun panBoundsAccountForLetterboxingAndScaleLimits() {
        state.resize(mediaSize = Size(800f, 400f))
        val center = Offset(200f, 200f)
        state.transform(center, 2f, Offset(900f, 900f))
        assertEquals(Offset(200f, 0f), state.offset)

        state.transform(center, 4f, Offset(-2000f, 900f))
        assertEquals(5f, state.scale)
        assertEquals(Offset(-800f, 300f), state.offset)

        state.transform(center, 0.1f, Offset(100f, 100f))
        assertEquals(1f, state.scale)
        assertEquals(Offset.Zero, state.offset)
    }

    @Test
    fun portraitPhotoStaysCenteredHorizontallyUntilItFillsWidth() {
        state.resize(mediaSize = Size(400f, 800f))
        state.transform(Offset(200f, 200f), 1.5f, Offset(200f, -300f))
        assertEquals(Offset(0f, -100f), state.offset)
    }

    @Test
    fun repeatedVideoLayoutPreservesZoomUntilFrameSizeChanges() {
        val frame = Size(400f, 225f)
        state.resize(mediaSize = frame)
        state.doubleTap(Offset(240f, 200f))
        state.resize(mediaSize = frame)
        assertEquals(2.5f, state.scale)
        assertEquals(Offset(-60f, 0f), state.offset)

        state.resize(mediaSize = Size(225f, 400f))
        assertEquals(1f, state.scale)
        assertEquals(Offset.Zero, state.offset)
    }

    @Test
    fun gesturesBeforeVideoLayoutAreIgnored() {
        val pending = MediaZoomState()
        pending.resize(viewport = Size(400f, 400f))
        pending.doubleTap(Offset(100f, 100f))
        assertEquals(1f, pending.scale)
        assertEquals(Offset.Zero, pending.offset)
    }
}
