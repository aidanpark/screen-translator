package com.galaxy.airviewdictionary

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.initialize
import com.galaxy.airviewdictionary.data.local.preference.PreferenceRepository
import com.galaxy.airviewdictionary.data.local.vision.OcrModelInstaller
import com.galaxy.airviewdictionary.data.remote.translation.TranslationKitType
import com.galaxy.airviewdictionary.data.remote.translation.claude.ClaudeKit
import com.galaxy.airviewdictionary.data.remote.translation.deepl.DeepLKit
import com.galaxy.airviewdictionary.data.remote.translation.gemini.GeminiKit
import com.galaxy.airviewdictionary.data.remote.translation.openai.OpenAiKit
import com.galaxy.airviewdictionary.ui.screen.ads.AdGateActivity
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {

    @Inject
    lateinit var preferenceRepository: PreferenceRepository

    override fun onCreate() {
        super.onCreate()

        // timber
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        if (!BuildConfig.DEBUG) {
            // firebase
            Firebase.initialize(context = this)

            // firebase app check
            Firebase.appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance(),
            )

            /**
             * Google 애널리틱스에서 동의 설정 확인 및 업데이트하기
             * https://support.google.com/analytics/answer/14275483?hl=ko&utm_id=ad
             */
            val consentMap = mapOf(
                FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE to FirebaseAnalytics.ConsentStatus.GRANTED,
                FirebaseAnalytics.ConsentType.AD_STORAGE to FirebaseAnalytics.ConsentStatus.GRANTED,
                FirebaseAnalytics.ConsentType.AD_PERSONALIZATION to FirebaseAnalytics.ConsentStatus.GRANTED,
                FirebaseAnalytics.ConsentType.AD_USER_DATA to FirebaseAnalytics.ConsentStatus.GRANTED
            )
            Firebase.analytics.setConsent(consentMap)

            // 2.8.15 까지는 설정 화면의 전원 버튼이 수집을 껐고, 그 값은 앱을 다시 시작해도 유지된다 — 꺼진 기기를 되살린다
            Firebase.analytics.setAnalyticsCollectionEnabled(true)

            // 위장 프레임워크 관측: SDK_INT 는 34+ 라면서 API 34 필수 메서드가 없는
            // 가상/개조 기기(에뮬레이터·클라우드폰)를 크래시와 애널리틱스에서 분류한다.
            // (2.6.1 의 WindowInsetsCompat systemOverlays NoSuchMethodError 가 이 부류)
            val integrity = FrameworkIntegrity.label
            Firebase.crashlytics.apply {
                setCustomKey("framework_integrity", integrity)
                setCustomKey("build_fingerprint", Build.FINGERPRINT)
                setCustomKey("hardware", Build.HARDWARE)
                val dm = resources.displayMetrics
                setCustomKey("screen", "${dm.widthPixels}x${dm.heightPixels}@${dm.densityDpi}dpi")
            }
            Firebase.analytics.setUserProperty("framework_integrity", integrity)
        }

        // 광고 SDK 초기화는 AdGateActivity 가 동의 수집 후 백그라운드에서 수행한다.
        // (여기서의 중복 초기화는 콜드스타트에 SDK 내부 락을 잡아 ANR 을 유발했다 — 2.6.0)
        // OCR 모델 프리페치도 클라이언트 생성(바인더 IPC)이 있어 메인스레드 밖에서 돌린다.
        CoroutineScope(Dispatchers.IO).launch {
            OcrModelInstaller.ensure(this@App)
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                resetKitWithoutKey()
            } catch (e: Exception) {
                Timber.tag("TranslationKit").w(e, "엔진 점검 생략")
            }
        }

        registerAdGateBackgroundCleanup()
    }

    /**
     * 고른 번역 엔진의 API 키가 없으면 Google 로 되돌린다.
     *
     * 재설치 · 기기 변경 때 Android 자동 백업이 설정(고른 엔진)은 복원하지만, API 키는 이 기기의 Keystore 로 암호화해
     * 기기 보호 저장소에 두므로 함께 살아나지 않는다. 그러면 키 없는 AI 엔진이 선택된 채 번역이 모두 실패한다 (2026-12 S26).
     * 키를 지울 때의 정리(SettingsViewModel.afterKeyRemoved)와 같은 처리다.
     */
    private suspend fun resetKitWithoutKey() {
        val kitType = preferenceRepository.translationKitTypeFlow.first()
        val hasKey = when (kitType) {
            TranslationKitType.GOOGLE -> true
            TranslationKitType.DEEPL -> DeepLKit.getStoredApiKey(this) != null
            TranslationKitType.OPENAI -> OpenAiKit.getStoredApiKey(this) != null
            TranslationKitType.GEMINI -> GeminiKit.getStoredApiKey(this) != null
            TranslationKitType.CLAUDE -> ClaudeKit.getStoredApiKey(this) != null
        }
        if (!hasKey) {
            Timber.tag("TranslationKit").w("$kitType 의 API 키가 없어 Google 로 되돌림")
            preferenceRepository.update(PreferenceRepository.TRANSLATION_KIT_TYPE, TranslationKitType.GOOGLE.name)
        }
    }

    /**
     * 앱의 모든 액티비티가 stop 되면(=사용자가 앱을 떠나면) 살아 있는 광고 게이트를 정리한다.
     *
     * 게이트는 onCreate 에서 플로팅 오버레이를 숨기고 onDestroy 에서 복원하는데,
     * 광고 도중/직후에 홈키로 나가면 stop 만 되고 destroy 는 되지 않아 핸들과 메뉴바가
     * 숨겨진 채 남는다. lifecycle-process 의존성 없이 started 액티비티 수를 세어 판정한다.
     *
     * 전면 광고(AdActivity)도 우리 프로세스의 액티비티라, 광고가 떠 있는 동안에는
     * 카운트가 0 이 되지 않는다. 광고를 클릭해 나갔다가 광고 화면으로 돌아오면 오버레이를 다시 가린다 —
     * 보상을 받은 뒤라 게이트가 이미 닫혔어도 그렇다.
     */
    private fun registerAdGateBackgroundCleanup() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private var startedCount = 0

            override fun onActivityStarted(activity: Activity) {
                startedCount++
                // 게이트나 광고 화면이 앞에 오면 오버레이를 가린다(광고 클릭 후 복귀 시 핸들이 광고 위에 뜨지 않도록).
                if (AdGateActivity.coversOverlays(activity)) {
                    AdGateActivity.coverOverlays()
                }
            }

            override fun onActivityStopped(activity: Activity) {
                startedCount--
                if (AdGateActivity.isAdScreen(activity)) {
                    AdGateActivity.onAdScreenStopped()
                }
                if (startedCount > 0) return
                startedCount = 0
                // 구성 변경(회전 등)으로 인한 재생성 중에는 카운트가 순간 0 이 된다.
                // 이때 게이트를 닫으면 회전만으로 광고가 스킵되므로 제외한다.
                if (activity.isChangingConfigurations) return
                AdGateActivity.finishIfAppBackgrounded()
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }
}
