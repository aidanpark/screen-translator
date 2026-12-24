package com.galaxy.airviewdictionary.ui.screen.overlay.targethandle

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Point
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.galaxy.airviewdictionary.R
import com.galaxy.airviewdictionary.core.OverlayService
import com.galaxy.airviewdictionary.data.local.preference.PreferenceRepository
import com.galaxy.airviewdictionary.extensions.toPx
import com.galaxy.airviewdictionary.ui.screen.overlay.Event
import com.galaxy.airviewdictionary.ui.screen.overlay.OverlayView
import kotlinx.coroutines.delay
import javax.inject.Singleton

/**
 * 번역에 성공한 적이 없는 사용자가 설정 화면을 처음 닫았을 때 딱 한 번, 핸들을 글자 위로 끌라고 알려주는 카드.
 * 화면을 덮지 않는다 — [SettingsReopenHintView] 처럼 덮으면 안내대로 핸들을 끄는 첫 손짓을 안내 창이 가져간다.
 * 핸들을 잡거나([TargetHandleViewModel] 이 캡처 전에 닫는다) 카드를 두드리거나 [VISIBLE_MILLIS] 가 지나면 사라진다.
 */
@Singleton
class DragHintView private constructor() : OverlayView() {

    companion object {
        val INSTANCE: DragHintView by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { DragHintView() }

        private const val VISIBLE_MILLIS = 10_000L

        /** 카드가 차지할 높이의 어림값(그림자 여백 포함). 핸들과 겹치지 않게 놓는 데만 쓴다. */
        private val CARD_HEIGHT = 124.dp
    }

    private lateinit var targetHandleViewModel: TargetHandleViewModel

    override lateinit var layoutParams: WindowManager.LayoutParams

    override val composable: @Composable () -> Unit = @Composable {
        val lift by rememberInfiniteTransition(label = "drag hint").animateFloat(
            initialValue = 1f,
            targetValue = -1f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "lift",
        )
        Box(modifier = Modifier.padding(16.dp)) { // 그림자 여유
            HintCard(
                text = stringResource(id = R.string.hint_drag_handle),
                iconModifier = Modifier.graphicsLayer { translationY = lift * 6.dp.toPx() },
            )
        }
    }

    override val touchListener: (Context) -> View.OnTouchListener? = {
        object : View.OnTouchListener {
            @SuppressLint("ClickableViewAccessibility")
            override fun onTouch(v: View, event: MotionEvent): Boolean {
                if (event.action == MotionEvent.ACTION_DOWN) clear()
                return true
            }
        }
    }

    suspend fun cast(applicationContext: Context, handleTopLeft: Point) {
        val cardHeight = CARD_HEIGHT.toPx(applicationContext)
        val handleHeight = applicationContext.resources.getDimensionPixelSize(R.dimen.target_handle_height)
        // 끌 방향(위)을 가리지 않는 아래쪽이 낫지만, 핸들이 화면 아래쪽에 도킹해 있으면 위에 놓는다
        val screenHeight = applicationContext.resources.displayMetrics.heightPixels
        val below = handleTopLeft.y + handleHeight
        val y = if (below + cardHeight < screenHeight * 0.85f) below else (handleTopLeft.y - cardHeight).coerceAtLeast(0)

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            0,
            y,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        super.cast(applicationContext)
        if (!isRunning.get()) return
        targetHandleViewModel.preferenceRepository.update(PreferenceRepository.IS_DRAG_HINT_SHOWN, true)
        launchInOverlayViewCoroutineScope {
            delay(VISIBLE_MILLIS)
            clear()
        }
    }

    override fun onServiceConnected(overlayService: OverlayService) {
        targetHandleViewModel = overlayService.getTargetHandleViewModel()
        super.onServiceConnected(overlayService)
    }

    override fun onOverlayServiceEvent(overlayService: OverlayService, event: Event) {
        when (event) {
            Event.ConfigurationChanged -> clear()
            else -> {}
        }
        super.onOverlayServiceEvent(overlayService, event)
    }
}
