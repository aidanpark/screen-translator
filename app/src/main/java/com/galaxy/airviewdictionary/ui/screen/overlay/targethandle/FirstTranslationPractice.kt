package com.galaxy.airviewdictionary.ui.screen.overlay.targethandle

import android.graphics.Rect
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * 첫 번역 체험 — 아직 번역에 성공한 적이 없는 사용자에게, 권한을 받은 뒤 별도 화면
 * ([com.galaxy.airviewdictionary.ui.screen.practice.PracticeActivity])의 예문으로 핸들을 끌어 보게 한다.
 * 실제 캡처 · 인식 · 번역 경로를 그대로 쓰되, 예문 자리만 예문의 언어로 읽는다. 화면의 안내는 사용자의 언어라, 화면 전체를 자동
 * 감지에 맡기면 예문이 아닌 글에 맞춰 엔진을 고르거나 "읽을 수 없는 문자" 로 끝날 수 있다.
 *
 * 체험 화면과 핸들(제스처)이 이 상태를 함께 본다. 체험의 번역은 사용량 · 번역 통계에 넣지 않고 광고도 띄우지 않는다.
 */
object FirstTranslationPractice {

    /** 체험 화면이 떠 있다. */
    val screenLiveFlow = MutableStateFlow(false)

    /** 이번 체험에서 번역에 성공했다. 체험 화면을 새로 열면 거짓이 된다. */
    val doneFlow = MutableStateFlow(false)

    /** 핸들을 손으로 잡고 있다 — 캡처에 찍히지 않게 시범 동작을 숨긴다. */
    val handleTouchedFlow = MutableStateFlow(false)

    /** 화면에 보이는 예문. 예문이 잘려 보이거나 화면 밖이면 null. */
    @Volatile
    var sample: Sample? = null

    /** @param bounds 예문 자리(화면 좌표). */
    data class Sample(val languageCode: String, val bounds: Rect)

    /** 지금 시작하는 제스처가 체험이면 그 예문. 성공한 뒤 다시 끌어 보는 것도 체험이다. */
    fun current(): Sample? = sample.takeIf { screenLiveFlow.value }

    /** 예문의 언어. 번역 대상 언어와 달라야 하고, 앱 설치 때 함께 받는 라틴 인식기로 읽혀야 한다. */
    fun sampleLanguage(targetLanguageCode: String): String =
        if (targetLanguageCode.substringBefore('-').equals("en", ignoreCase = true)) "es" else "en"

    fun sampleText(languageCode: String): String = when (languageCode) {
        "es" -> "Hoy hace muy buen tiempo."
        else -> "The weather is beautiful today."
    }

    /** 저장된 체험 결과([com.galaxy.airviewdictionary.data.local.preference.PreferenceRepository.PRACTICE_RESULT]). */
    const val RESULT_DONE = "done"
    const val RESULT_SKIPPED = "skipped"

    /** 체험 화면을 띄울까 — 체험을 마치거나 건너뛴 적이 없고, 번역에 성공한 적도 없다. */
    fun isNeeded(result: String?, trialCount: Int): Boolean = result == null && trialCount == 0

    /** 설정 화면을 닫을 때의 안내. 번역하는 법을 모르면 그것부터 알린다. */
    fun knowsHowToTranslate(result: String?, trialCount: Int): Boolean = result == RESULT_DONE || trialCount > 0
}
