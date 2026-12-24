package com.galaxy.airviewdictionary.ui.screen.overlay.targethandle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstTranslationPracticeTest {

    @Test
    fun `sample is never in the target language`() {
        listOf("en", "en-GB", "EN", "es", "ko", "zh-CN").forEach { target ->
            assertFalse(target, target.substringBefore('-').equals(FirstTranslationPractice.sampleLanguage(target), ignoreCase = true))
        }
        assertEquals("es", FirstTranslationPractice.sampleLanguage("en-GB"))
    }

    @Test
    fun `practice is for those who neither practised nor translated`() {
        assertTrue(FirstTranslationPractice.isNeeded(null, 0))
        assertFalse(FirstTranslationPractice.isNeeded(null, 1))
        assertFalse(FirstTranslationPractice.isNeeded(FirstTranslationPractice.RESULT_DONE, 0))
        assertFalse(FirstTranslationPractice.isNeeded(FirstTranslationPractice.RESULT_SKIPPED, 0))
    }

    @Test
    fun `skipping is not knowing`() {
        assertFalse(FirstTranslationPractice.knowsHowToTranslate(FirstTranslationPractice.RESULT_SKIPPED, 0))
        assertTrue(FirstTranslationPractice.knowsHowToTranslate(FirstTranslationPractice.RESULT_DONE, 0))
        assertTrue(FirstTranslationPractice.knowsHowToTranslate(FirstTranslationPractice.RESULT_SKIPPED, 1))
    }
}
