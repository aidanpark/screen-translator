package com.galaxy.airviewdictionary.data.local.vision

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.galaxy.airviewdictionary.R
import com.galaxy.airviewdictionary.data.local.vision.kit.TextRecognizerType
import com.galaxy.airviewdictionary.data.local.vision.kit.paddle.PaddleModelFiles
import com.google.android.gms.common.api.OptionalModuleApi
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * 언번들(GMS) ML Kit OCR 모델을 미리 내려받고, 준비됐는지 알려 준다.
 * 번들 대신 Play 서비스가 모델을 제공하므로 앱 크기가 크게 줄지만, 신규 기기에서는 첫 사용 전 모델을 받아야 한다.
 *
 * 새로 설치한 직후의 첫 요청은 Play 서비스가 곧바로 실패(STATE_FAILED)로 답할 때가 있어, 잠시 뒤 다시 청한다([retryDelaysMillis]).
 */
object OcrModelInstaller {

    /** 모델이 준비된 인식기. */
    val readyFlow = MutableStateFlow<Set<TextRecognizerType>>(emptySet())

    /** 모델을 내려받는 중인가. 실패하면 false 로 돌아간다. */
    val installingFlow = MutableStateFlow(false)

    private const val TAG = "MLKit"

    /** 가용성을 확인하거나 설치를 청해 두고 끝나기를 기다리는 중. */
    private val busy = AtomicBoolean(false)

    private val announced = AtomicBoolean(false)

    /** 설치에 실패하면 이만큼 기다렸다 다시 청한다. 다 쓰면 다음에 [ensure] 를 부를 때 청한다. */
    private val retryDelaysMillis = listOf(15_000L, 60_000L, 180_000L)

    private val retries = AtomicInteger(0)

    private val mainHandler = Handler(Looper.getMainLooper())

    private val modules: Map<TextRecognizerType, OptionalModuleApi> by lazy {
        mapOf(
            TextRecognizerType.TEXT to TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS),
            TextRecognizerType.CHINESE to TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build()),
            TextRecognizerType.KOREAN to TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build()),
            TextRecognizerType.JAPANESE to TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build()),
            TextRecognizerType.DEVANAGARI to TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()),
        )
    }

    /**
     * 없는 모델을 내려받는다. 이미 다 있거나 받는 중이면 아무 일도 하지 않고, 앞선 내려받기가 실패했으면 다시 청한다.
     * 앱을 시작할 때, 첫 번역 체험이 뜰 때, 모델이 없어 인식하지 못했을 때 부른다.
     */
    fun ensure(context: Context) {
        try {
            request(context.applicationContext)
        } catch (e: Exception) {
            // 미리 받기는 생략해도 다음에 다시 청한다
            Timber.tag(TAG).w(e, "OCR 모델 준비 생략")
            busy.set(false)
        }
    }

    private fun request(context: Context) {
        // PP-OCRv5 모델 팩(fast-follow). Play 가 설치 직후 받아 주지만, 곧바로 앱을 열면 아직일 수 있어 한 번 청한다
        PaddleModelFiles(context).requestIfMissing()
        if (readyFlow.value.size == modules.size || !busy.compareAndSet(false, true)) return

        val moduleInstall = ModuleInstall.getClient(context)
        // 하나라도 있으면 그것부터 쓸 수 있게 따로 확인한다(라틴은 앱 설치 때 함께 받는다)
        modules.forEach { (type, module) ->
            moduleInstall.areModulesAvailable(module).addOnSuccessListener { response ->
                if (response.areModulesAvailable()) readyFlow.update { it + type }
            }
        }
        moduleInstall.areModulesAvailable(*modules.values.toTypedArray())
            .addOnSuccessListener { response ->
                Timber.tag(TAG).d("OCR 모델 가용성: 전체=${response.areModulesAvailable()} 준비됨=${readyFlow.value}")
                if (response.areModulesAvailable()) finish(context, installed = true) else install(context)
            }
            // 가용성 확인에 실패해도 설치는 청한다
            .addOnFailureListener { install(context) }
    }

    private fun install(context: Context) {
        val moduleInstall = ModuleInstall.getClient(context)
        installingFlow.value = true
        val listener = object : InstallStatusListener {
            override fun onInstallStatusUpdated(update: ModuleInstallStatusUpdate) {
                Timber.tag(TAG).d("OCR 모델 설치 상태: ${update.installState}")
                when (update.installState) {
                    InstallState.STATE_PENDING,
                    InstallState.STATE_DOWNLOADING,
                    InstallState.STATE_INSTALLING -> {
                        // 실제로 내려받을 때만 한 번 알린다
                        if (announced.compareAndSet(false, true)) showToast(context, context.getString(R.string.ocr_model_preparing))
                    }

                    InstallState.STATE_COMPLETED,
                    InstallState.STATE_FAILED,
                    InstallState.STATE_CANCELED -> {
                        if (update.errorCode != 0) Timber.tag(TAG).w("OCR 모델 설치 실패: error=${update.errorCode}")
                        moduleInstall.unregisterListener(this)
                        finish(context, installed = update.installState == InstallState.STATE_COMPLETED)
                    }
                }
            }
        }
        val request = ModuleInstallRequest.newBuilder()
            .apply { modules.values.forEach { addApi(it) } }
            .setListener(listener)
            .build()
        moduleInstall.installModules(request)
            .addOnSuccessListener { response ->
                Timber.tag(TAG).d("OCR 모델 설치 요청: session=${response.sessionId} 이미 있음=${response.areModulesAlreadyInstalled()}")
                // 이미 다 있으면 상태 알림이 오지 않는다
                if (response.areModulesAlreadyInstalled()) {
                    moduleInstall.unregisterListener(listener)
                    finish(context, installed = true)
                }
            }
            .addOnFailureListener { e ->
                Timber.tag(TAG).w(e, "OCR 모델 다운로드 요청 실패 — 다음에 다시 청한다")
                moduleInstall.unregisterListener(listener)
                finish(context, installed = false)
            }
    }

    private fun finish(context: Context, installed: Boolean) {
        if (installed) readyFlow.value = modules.keys
        installingFlow.value = false
        busy.set(false)
        if (!installed) {
            retryDelaysMillis.getOrNull(retries.getAndIncrement())?.let { delay -> mainHandler.postDelayed({ ensure(context) }, delay) }
        }
    }

    private fun showToast(context: Context, message: String) {
        mainHandler.post {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
}
