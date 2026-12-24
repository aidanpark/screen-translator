package com.galaxy.airviewdictionary.ui.screen.practice

import android.content.Intent
import android.graphics.Point
import android.graphics.Rect
import android.os.Bundle
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.galaxy.airviewdictionary.R
import com.galaxy.airviewdictionary.data.local.screen.ScreenInfoHolder
import com.galaxy.airviewdictionary.data.local.vision.OcrModelInstaller
import com.galaxy.airviewdictionary.data.local.vision.kit.TextRecognizerType
import com.galaxy.airviewdictionary.ui.common.safeSystemBarsPadding
import com.galaxy.airviewdictionary.ui.screen.AVDActivity
import com.galaxy.airviewdictionary.ui.screen.intro.SplashActivity
import com.galaxy.airviewdictionary.ui.screen.main.SettingsActivity
import com.galaxy.airviewdictionary.ui.screen.overlay.targethandle.FirstTranslationPractice
import com.galaxy.airviewdictionary.ui.screen.overlay.targethandle.TargetHandleView
import com.galaxy.airviewdictionary.ui.theme.ScreenTranslatorTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 첫 번역 체험 화면([FirstTranslationPractice]) — 권한을 다 받은 뒤, 설정 화면에 앞서 한 번 띄운다. 검은 바탕에 예문과 핸들만 두어
 * 할 일이 하나로 보이게 한다. 마치거나 건너뛰면 설정 화면으로 간다. 도중에 나가면 다음에 앱을 열 때 다시 뜬다.
 */
@AndroidEntryPoint
class PracticeActivity : AVDActivity() {

    private val viewModel: PracticeViewModel by viewModels()

    private var handlePlaced = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(barStyle, barStyle)
        ScreenInfoHolder.collectAndStoreScreenInfo(this)

        if (savedInstanceState == null) {
            FirstTranslationPractice.doneFlow.value = false
        }
        setContent { ScreenTranslatorTheme { Practice() } }
    }

    override fun onStart() {
        super.onStart()
        FirstTranslationPractice.screenLiveFlow.value = true
    }

    override fun onResume() {
        super.onResume()
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(this, SplashActivity::class.java))
            finish()
            return
        }
        // 화면 공유 동의는 SplashActivity 가 받았다. 프로세스가 다시 시작되어 동의가 사라졌으면 핸들을 끌 때 다시 요청한다
        if (!handlePlaced || !TargetHandleView.INSTANCE.isRunning.get()) {
            handlePlaced = true
            lifecycleScope.launch {
                TargetHandleView.INSTANCE.startCenterYFraction = HANDLE_Y
                TargetHandleView.INSTANCE.cast(applicationContext)
            }
        }
        viewModel.onShown(applicationContext)
    }

    /** 설정 화면으로 넘어갈 때는 그 화면이 뜬 뒤에 불린다 — 둘 다 떠 있지 않은 틈이 없어, 핸들이 앱을 떠난 것으로 보지 않는다. */
    override fun onStop() {
        FirstTranslationPractice.screenLiveFlow.value = false
        FirstTranslationPractice.handleTouchedFlow.value = false
        super.onStop()
    }

    override fun onDestroy() {
        TargetHandleView.INSTANCE.startCenterYFraction = TargetHandleView.DEFAULT_CENTER_Y
        super.onDestroy()
    }

    private fun leave() {
        startActivity(Intent(this, SettingsActivity::class.java))
        finish()
    }

    @Composable
    private fun Practice() {
        val done by FirstTranslationPractice.doneFlow.collectAsStateWithLifecycle()
        // 예문은 라틴 인식기로 읽는다. 내려받는 중이 아니면(확인 실패 · 설치 실패) 막지 않고 끌어 보게 둔다
        val readyModels by OcrModelInstaller.readyFlow.collectAsStateWithLifecycle()
        val installing by OcrModelInstaller.installingFlow.collectAsStateWithLifecycle()
        val preparing = !done && installing && TextRecognizerType.TEXT !in readyModels
        val handleTouched by FirstTranslationPractice.handleTouchedFlow.collectAsStateWithLifecycle()
        val deviceLanguage = LocalConfiguration.current.locales[0].language
        val targetLanguageCode by viewModel.preferenceRepository.targetLanguageCodeFlow.collectAsStateWithLifecycle(deviceLanguage)
        var sampleBounds by remember { mutableStateOf<Rect?>(null) }

        DisposableEffect(Unit) {
            onDispose { FirstTranslationPractice.sample = null }
        }

        // 번역하지 못하고 손을 뗐으면 핸들을 처음 자리로 되돌려, 같은 시범을 보고 다시 해 보게 한다
        var tried by remember { mutableStateOf(false) }
        LaunchedEffect(handleTouched) {
            if (handleTouched) {
                tried = true
            } else if (tried) {
                delay(1500)
                if (!FirstTranslationPractice.doneFlow.value) TargetHandleView.INSTANCE.cast(applicationContext)
            }
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Sample(
                language = FirstTranslationPractice.sampleLanguage(targetLanguageCode),
                modifier = Modifier
                    .align(BiasAbsoluteAlignment(0f, SAMPLE_Y * 2 - 1))
                    .alpha(if (preparing) 0.4f else 1f),
                onPositioned = { sampleBounds = it },
            )

            Column(
                modifier = Modifier.fillMaxSize().safeSystemBarsPadding().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.CenterEnd) {
                    if (!done) {
                        TextButton(onClick = {
                            viewModel.skip()
                            leave()
                        }) {
                            Text(text = stringResource(R.string.practice_skip), color = Color(0xFFBDBDBD), fontSize = 16.sp)
                        }
                    }
                }
                Guide(done = done, preparing = preparing)
                Spacer(modifier = Modifier.weight(1f))
                AnimatedVisibility(visible = done, enter = fadeIn(tween(400))) {
                    Button(
                        onClick = { leave() },
                        modifier = Modifier.padding(bottom = 40.dp).widthIn(min = 200.dp).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    ) {
                        Text(text = stringResource(R.string.practice_start), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 핸들을 잡으면 시범을 숨긴다 — 예문을 덮은 채 캡처에 찍히면 글자를 잘못 읽는다
            sampleBounds?.takeIf { !done && !preparing && !handleTouched }?.let { DragDemo(it) }
        }
    }

    @Composable
    private fun Guide(done: Boolean, preparing: Boolean) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (done) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 12.dp).size(26.dp),
                    tint = Color(0xFF48BAEF),
                )
            } else if (preparing) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(end = 12.dp).size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            }
            Text(
                text = stringResource(
                    when {
                        done -> R.string.practice_done
                        preparing -> R.string.ocr_model_preparing
                        else -> R.string.practice_drag
                    }
                ),
                modifier = Modifier.weight(1f, fill = false),
                color = Color.White,
                textAlign = TextAlign.Center,
                fontSize = 20.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    @Composable
    private fun Sample(language: String, modifier: Modifier, onPositioned: (Rect) -> Unit) {
        Text(
            text = FirstTranslationPractice.sampleText(language),
            modifier = modifier
                .padding(horizontal = 20.dp)
                // 예문 자리를 화면 좌표로 알린다. 잘려 보이면 체험으로 다루지 않는다
                .onGloballyPositioned { coordinates ->
                    val origin = coordinates.positionOnScreen()
                    val bounds = Rect(
                        origin.x.toInt(),
                        origin.y.toInt(),
                        origin.x.toInt() + coordinates.size.width,
                        origin.y.toInt() + coordinates.size.height,
                    )
                    val fullyVisible = coordinates.boundsInWindow().height >= coordinates.size.height - 1
                    FirstTranslationPractice.sample = if (fullyVisible) FirstTranslationPractice.Sample(language, bounds) else null
                    onPositioned(bounds)
                }
                .padding(4.dp),
            color = Color.White,
            textAlign = TextAlign.Center,
            fontSize = 22.sp,
            lineHeight = 30.sp,
            // 예문은 늘 라틴 문자다. 아랍어 화면에서 마침표가 앞으로 가지 않게 한다
            style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
        )
    }

    /** 핸들의 그림자가 핸들 자리에서 올라와 표적을 예문에 얹고 잠시 머무는 시범. */
    @Composable
    private fun DragDemo(sample: Rect) {
        val progress = remember { Animatable(0f) }
        val visibility = remember { Animatable(0f) }
        var from by remember { mutableStateOf<Point?>(null) }
        var origin by remember { mutableStateOf(Point()) }
        LaunchedEffect(Unit) {
            while (true) {
                from = TargetHandleView.INSTANCE.positionOnScreen()
                if (from == null) {
                    delay(200)
                    continue
                }
                progress.snapTo(0f)
                visibility.animateTo(0.75f, tween(300))
                progress.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))
                delay(1100)
                visibility.animateTo(0f, tween(300))
                delay(700)
            }
        }
        val width = dimensionResource(R.dimen.target_handle_width)
        val pointerSize = dimensionResource(R.dimen.target_pointer_dimen)
        Box(
            modifier = Modifier.fillMaxSize().onGloballyPositioned {
                val position = it.positionOnScreen()
                origin = Point(position.x.toInt(), position.y.toInt())
            }
        ) {
            // 핸들([TargetHandleView])과 같은 치수로 그린다
            Column(
                modifier = Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .graphicsLayer {
                        val start = from
                        if (start == null) {
                            alpha = 0f
                            return@graphicsLayer
                        }
                        val endX = sample.exactCenterX() - width.toPx() / 2
                        val endY = sample.exactCenterY() - pointerSize.toPx() / 2
                        translationX = start.x + (endX - start.x) * progress.value - origin.x
                        translationY = start.y + (endY - start.y) * progress.value - origin.y
                        alpha = visibility.value
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.drag_pointer),
                    contentDescription = null,
                    modifier = Modifier.size(pointerSize),
                )
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.target_handle_pointer_thumb_space)))
                Box(modifier = Modifier.size(width), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.drag_handle_dark),
                        contentDescription = null,
                        colorFilter = TargetHandleView.onBlackFilter,
                        modifier = Modifier.size(dimensionResource(R.dimen.target_handle_thumb_dimen)),
                    )
                }
            }
        }
    }

    private companion object {
        /** 예문과 핸들의 세로 자리(화면 높이에 대한 비). 예문 위에는 번역창이, 핸들과의 사이에는 끄는 거리가 있어야 한다. */
        const val SAMPLE_Y = 0.38f
        const val HANDLE_Y = 0.64f
    }
}
