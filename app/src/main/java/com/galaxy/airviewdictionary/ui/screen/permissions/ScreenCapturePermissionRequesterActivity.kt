package com.galaxy.airviewdictionary.ui.screen.permissions

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.galaxy.airviewdictionary.R
import com.galaxy.airviewdictionary.data.local.capture.CaptureRepository
import com.galaxy.airviewdictionary.ui.screen.AVDActivity
import timber.log.Timber


/**
 * 화면 캡처 권한을 요청하는 Activity.
 * 권한이 획득 되면 CaptureRepository 에 획득한 intent 를 저장한다.
 *
 * 시스템 동의 창은 앱 전체에서 동시에 하나만 표시한다. 동의 창이 떠 있는 동안에는 이 Activity 가 맨 위가 아니어서
 * singleTop 이 중복 실행을 막지 못한다. 설정 화면과 번역 핸들이 각각 요청하면 동의 창이 여러 개 쌓이고,
 * 사용자가 확인이나 취소를 눌러도 아래에 쌓인 창이 차례로 다시 나타났다 (2026-12 S26 보고).
 * 그래서 요청이 진행 중이면 새로 생성된 인스턴스는 동의 창을 열지 않고 RESULT_CANCELED 로 즉시 종료한다.
 * @see CaptureRepository
 */
class ScreenCapturePermissionRequesterActivity : AVDActivity() {

    companion object {
        private const val KEY_OWNS_REQUEST = "owns_request"

        /** 시스템 동의 창을 연 인스턴스가 살아 있는 동안 참. 메인 스레드에서만 읽고 쓴다. */
        private var isRequestInProgress = false

        /**
         * 이 프로세스에서 사용자가 마지막 동의 창을 취소했으면 참, 허용하면 거짓.
         * 설정 화면은 이 값이 참이면 동의를 자동으로 다시 요청하지 않는다. 번역을 시도하면 그때 다시 요청한다.
         */
        var wasDeclined = false
            private set
    }

    /** 이 인스턴스가 시스템 동의 창을 연 주인인지. 중복 인스턴스는 거짓이며 진행 상태를 건드리지 않는다. */
    private var ownsRequest = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val mediaProjectionManager: MediaProjectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val screenCaptureLauncher: ActivityResultLauncher<Intent> = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            Timber.tag(TAG).d("ActivityResultContracts MediaProjection resultCode ${result.resultCode} token ${result.data} ")
            val resultIntent = Intent()
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                CaptureRepository.mediaProjectionToken = result.data!!.clone() as Intent
                wasDeclined = false
                setResult(Activity.RESULT_OK, resultIntent)
            } else {
                wasDeclined = true
                setResult(Activity.RESULT_CANCELED, resultIntent)
            }
            // finish() 이후 onDestroy 까지의 틈에 들어온 요청도 받을 수 있도록 여기서 먼저 해제한다.
            releaseRequest()
            finish()
        }

        if (savedInstanceState != null) {
            // 동의 창이 떠 있는 동안 회전 등으로 재생성된 경우. 결과는 위 launcher 로 전달되므로 다시 요청하지 않는다.
            ownsRequest = savedInstanceState.getBoolean(KEY_OWNS_REQUEST, false)
            return
        }

        if (isRequestInProgress) {
            Timber.tag(TAG).i("화면 캡처 동의 창이 이미 열려 있음 — 중복 요청 무시")
            setResult(Activity.RESULT_CANCELED, Intent())
            finish()
            return
        }
        isRequestInProgress = true
        ownsRequest = true

        // 화면 캡처 권한 요청.
        // Android 14(API 34)+ 에서는 '단일 앱 / 전체 화면' 선택지가 뜨는데,
        // 전체 화면 캡처로 고정하여 사용자가 헷갈리지 않고 전체 화면만 공유하도록 한다.
        val captureIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // 일부 기기(커스텀 ROM 등)는 API 34 를 표방하면서도 MediaProjectionConfig 클래스가 없어
            // ClassNotFoundException/NoClassDefFoundError 가 난다 → 기본 캡처 인텐트로 폴백 (2.6.0 크래시)
            try {
                mediaProjectionManager.createScreenCaptureIntent(
                    MediaProjectionConfig.createConfigForDefaultDisplay()
                )
            } catch (t: Throwable) {
                mediaProjectionManager.createScreenCaptureIntent()
            }
        } else {
            mediaProjectionManager.createScreenCaptureIntent()
        }
        if (!launchConsent(screenCaptureLauncher, captureIntent)
            && !launchConsent(screenCaptureLauncher, mediaProjectionManager.createScreenCaptureIntent())
        ) {
            // 이 기기에서는 동의를 받을 수 없다. 취소로 처리하여 설정 화면이 자동으로 다시 요청하지 않게 한다.
            Toast.makeText(applicationContext, R.string.error_screen_capture_unavailable, Toast.LENGTH_LONG).show()
            wasDeclined = true
            setResult(Activity.RESULT_CANCELED, Intent())
            releaseRequest()
            finish()
        }
    }

    /**
     * 시스템 동의 창을 연다. 기기에 동의 화면이 없으면 false.
     * 일부 기기는 시스템의 MediaProjectionPermissionActivity 가 없어 ActivityNotFoundException 이 발생한다
     * (2026-12 Crashlytics, 2.8.15 Android 16 PTP-AN10).
     */
    private fun launchConsent(launcher: ActivityResultLauncher<Intent>, intent: Intent): Boolean {
        return try {
            launcher.launch(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Timber.tag(TAG).w(e, "화면 캡처 동의 화면이 없음")
            false
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_OWNS_REQUEST, ownsRequest)
    }

    override fun onDestroy() {
        // 결과 없이 사라지는 경우(시스템이 Activity 를 정리 등)에도 진행 상태가 남아 이후 요청이 모두 막히지 않게 한다.
        if (!isChangingConfigurations) releaseRequest()
        super.onDestroy()
    }

    private fun releaseRequest() {
        if (ownsRequest) {
            ownsRequest = false
            isRequestInProgress = false
        }
    }
}
