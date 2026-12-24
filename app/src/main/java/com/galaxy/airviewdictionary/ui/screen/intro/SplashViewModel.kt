package com.galaxy.airviewdictionary.ui.screen.intro

import androidx.lifecycle.ViewModel
import com.galaxy.airviewdictionary.data.local.capture.CaptureRepository
import com.galaxy.airviewdictionary.data.local.preference.PreferenceRepository
import com.galaxy.airviewdictionary.data.local.secure.SecureRepository
import com.galaxy.airviewdictionary.data.local.capture.CaptureResponse
import com.galaxy.airviewdictionary.data.local.vision.TextDetectMode
import com.galaxy.airviewdictionary.ui.screen.overlay.targethandle.FirstTranslationPractice
import com.galaxy.airviewdictionary.ui.screen.permissions.PermissionStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val secureRepository: SecureRepository,
    val preferenceRepository: PreferenceRepository,
    private val captureRepository: CaptureRepository,
) : ViewModel() {

    private val TAG = javaClass.simpleName

    suspend fun getMediaProjectionState(): PermissionStatus {
        try {
            val captureResponse: CaptureResponse = captureRepository.request()
            Timber.tag(TAG).i("getMediaProjectionState captureResponse $captureResponse")
            if (captureResponse is CaptureResponse.Success) {
                return PermissionStatus.Granted
            }
        } catch (e: Exception) {
        }
        return PermissionStatus.Prepared
    }

    /** 설정 화면에 앞서 첫 번역 체험을 띄울까. 영역 선택 · 고정 영역은 끄는 방법이 달라 예문으로 해 볼 수 없다. */
    suspend fun needsPractice(): Boolean {
        val textDetectMode = preferenceRepository.textDetectModeFlow.first()
        if (textDetectMode == TextDetectMode.SELECT || textDetectMode == TextDetectMode.FIXED_AREA) return false
        return FirstTranslationPractice.isNeeded(
            preferenceRepository.practiceResultFlow.first(),
            withContext(Dispatchers.IO) { secureRepository.getTrialCount() },
        )
    }

    init {
        Timber.tag(TAG).i("#### init ####")
        secureRepository.acquire()
        captureRepository.acquire()
    }

    override fun onCleared() {
        secureRepository.release()
        captureRepository.release()
        super.onCleared()
    }
}


