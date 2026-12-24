package com.galaxy.airviewdictionary.ui.screen.overlay.targethandle

import com.galaxy.airviewdictionary.ui.screen.overlay.targethandle.HandleGesture.Failure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HandleGestureTest {

    private fun dragged(block: HandleGesture.() -> Unit = {}) = HandleGesture().apply { dragged = true; block() }.failure()

    @Test
    fun `tap or preview is not judged`() = assertNull(HandleGesture().apply { error = Failure.OCR }.failure())

    @Test
    fun `an answer once is a success even if the pointer later rests on a blank`() =
        assertNull(dragged { paragraphCount = 3; targetFound = true; answered = true; stoppedOnBlank = true })

    @Test
    fun `releasing on a target before the answer is told apart`() =
        assertEquals(Failure.RELEASED_BEFORE_TRANSLATION, dragged { paragraphCount = 3; targetFound = true })

    @Test
    fun `error is reported before the missing result`() =
        assertEquals(Failure.MODEL_NOT_READY, dragged { error = Failure.MODEL_NOT_READY })

    @Test
    fun `no result yet means released early`() = assertEquals(Failure.RELEASED_EARLY, dragged())

    @Test
    fun `result without text is told apart from a blank spot`() {
        assertEquals(Failure.NO_TEXT_ON_SCREEN, dragged { paragraphCount = 0; stoppedOnBlank = true })
        assertEquals(Failure.NO_TEXT_AT_POINTER, dragged { paragraphCount = 3; stoppedOnBlank = true })
        assertEquals(Failure.NOT_STOPPED, dragged { paragraphCount = 3 })
    }
}
