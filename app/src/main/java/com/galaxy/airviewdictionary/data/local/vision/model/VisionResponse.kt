package com.galaxy.airviewdictionary.data.local.vision.model

sealed interface VisionResponse {
    data class Success(val result: VisionResult) : VisionResponse
    data class Error(val t: Throwable) : VisionResponse
}

/** Play 서비스가 ML Kit 글자 인식 모델을 아직 내려받지 못해 읽은 엔진이 하나도 없다. */
class OcrModelNotReadyException : Exception("OCR model is not downloaded yet")

