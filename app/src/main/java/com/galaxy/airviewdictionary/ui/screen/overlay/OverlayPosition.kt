package com.galaxy.airviewdictionary.ui.screen.overlay

/**
 * 화면 크기가 [oldExtent] 에서 [newExtent] 로 바뀐 뒤(회전 · 접이식 기기) 뷰의 한 축 좌표. 가로와 세로에 각각 쓴다.
 * 가장자리에 붙어 있었으면 그대로 붙이고, 아니면 뷰의 중심을 화면 크기에 비례하게 옮긴다.
 *
 * 다크 모드 · 언어 · 글꼴 크기가 바뀌어도 구성 변경 이벤트가 온다. 그때는 화면 크기가 같으므로 좌표를 건드리지 않는다.
 */
fun repositionOnResize(position: Int, viewExtent: Int, oldExtent: Int, newExtent: Int): Int {
    if (oldExtent == newExtent || oldExtent <= 0) return position
    val moved = when {
        position == 0 -> 0
        position + viewExtent == oldExtent -> newExtent - viewExtent
        else -> (position + viewExtent / 2) * newExtent / oldExtent - viewExtent / 2
    }
    return moved.coerceIn(0, (newExtent - viewExtent).coerceAtLeast(0))
}
