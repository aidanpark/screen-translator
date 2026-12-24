package com.galaxy.airviewdictionary.ui.screen.practice

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galaxy.airviewdictionary.data.local.preference.PreferenceRepository
import com.galaxy.airviewdictionary.data.local.vision.OcrModelInstaller
import com.galaxy.airviewdictionary.data.remote.firebase.AnalyticsRepository
import com.galaxy.airviewdictionary.ui.screen.overlay.targethandle.FirstTranslationPractice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PracticeViewModel @Inject constructor(
    val preferenceRepository: PreferenceRepository,
    private val analyticsRepository: AnalyticsRepository,
) : ViewModel() {

    fun onShown(context: Context) {
        analyticsRepository.practiceReport(AnalyticsRepository.PracticeStage.SHOWN)
        viewModelScope.launch(Dispatchers.IO) { OcrModelInstaller.ensure(context) }
    }

    /** 해 보지 않고 넘어간다. 다음부터 체험 화면을 띄우지 않는다. */
    fun skip() {
        preferenceRepository.update(PreferenceRepository.PRACTICE_RESULT, FirstTranslationPractice.RESULT_SKIPPED)
        analyticsRepository.practiceReport(AnalyticsRepository.PracticeStage.SKIP)
    }
}
