package com.galaxy.airviewdictionary.ui.screen.overlay.targethandle

/**
 * 핸들을 한 번 끈 동안의 경과. 손을 뗄 때 [failure] 로 "끌었는데 왜 대상이 정해지지 않았나" 를 판정한다 — 애널리틱스 보고와 첫 사용자 안내에 쓴다.
 * 손으로 끈 제스처만 본다. 두드리기와 설정 화면의 미리보기 번역은 [dragged] 가 false 로 남아 판정하지 않는다.
 */
class HandleGesture {

    /** 값은 애널리틱스의 reason 으로 나간다. 바꾸면 지난 자료와 이어지지 않는다. */
    enum class Failure(
        val reason: String,
        /** 앱의 오류가 아니라 핸들을 다루는 방법을 몰라 생길 수 있는 실패. */
        val isUsage: Boolean = false,
    ) {
        /** 인터넷이 없다. [TargetHandleView] 가 안내 창을 띄운다. */
        OFFLINE("offline"),

        /** 화면 캡처 권한이 없어 권한 요청 화면을 열었다. */
        CAPTURE_PERMISSION("capture_permission"),
        CAPTURE("capture_error"),

        /** Play 서비스가 글자 인식 모델을 아직 내려받지 못했다. */
        MODEL_NOT_READY("model_not_ready"),
        OCR("ocr_error"),

        /** 인식이 끝나기 전에 손을 뗐다. */
        RELEASED_EARLY("released_early", isUsage = true),

        /** 화면 전체에 글이 없다. 캡처가 막혀 검게 찍힌 화면도 여기에 속한다. */
        NO_TEXT_ON_SCREEN("no_text_on_screen", isUsage = true),
        NO_TEXT_AT_POINTER("no_text_at_pointer", isUsage = true),

        /** 인식은 끝났으나 포인터가 멈춘 적이 없다. */
        NOT_STOPPED("not_stopped", isUsage = true),

        /** 대상은 정해졌으나 번역이 오기 전에 손을 뗐다. 요청이 취소되어 아무것도 뜨지 않는다. */
        RELEASED_BEFORE_TRANSLATION("released_before_translation", isUsage = true),
    }

    var dragged = false
    var targetFound = false
    var stoppedOnBlank = false

    /** 번역이나 번역 실패 안내가 떴다. */
    var answered = false

    /** 인식된 문단 수. null 이면 결과가 오지 않았다. */
    var paragraphCount: Int? = null

    /** 연결 · 캡처 · 인식 단계의 실패. */
    var error: Failure? = null

    fun failure(): Failure? {
        val paragraphs = paragraphCount
        return when {
            !dragged || answered -> null
            targetFound -> Failure.RELEASED_BEFORE_TRANSLATION
            error != null -> error
            paragraphs == null -> Failure.RELEASED_EARLY
            paragraphs == 0 -> Failure.NO_TEXT_ON_SCREEN
            stoppedOnBlank -> Failure.NO_TEXT_AT_POINTER
            else -> Failure.NOT_STOPPED
        }
    }
}
