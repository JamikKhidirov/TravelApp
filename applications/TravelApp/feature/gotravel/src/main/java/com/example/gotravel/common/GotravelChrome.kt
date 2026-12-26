package com.example.gotravel.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Общий контроллер «хрома» GoTravel: нижняя навигация и верхние панели.
 *
 * Экраны сообщают ему о направлении скролла:
 *  - скролл вниз — нижний бар плавно уезжает вниз, верхняя панель сжимается;
 *  - скролл вверх или возврат к началу списка — бар возвращается.
 *
 * Так переходы и скролл ощущаются цельно на всех экранах, как в нативных
 * приложениях Ozon Travel.
 */
@Stable
class GotravelChromeController {

    var isBottomBarVisible: Boolean by mutableStateOf(true)
        private set

    fun showBottomBar() {
        if (!isBottomBarVisible) isBottomBarVisible = true
    }

    fun hideBottomBar() {
        if (isBottomBarVisible) isBottomBarVisible = false
    }
}

val LocalGotravelChrome = staticCompositionLocalOf { GotravelChromeController() }

/**
 * Вешается на [LazyListState] экрана: скрывает нижнюю навигацию при скролле
 * вниз и показывает её при скролле вверх. Небольшие колебания гасятся
 * накопленным смещением, чтобы бар не дёргался.
 */
@Composable
fun LazyListState.GotravelHideBarsOnScroll() {
    val chrome = LocalGotravelChrome.current
    LaunchedEffect(this, chrome) {
        var lastIndex = firstVisibleItemIndex
        var lastOffset = firstVisibleItemScrollOffset
        var downAccum = 0
        var upAccum = 0

        snapshotFlow { firstVisibleItemIndex to firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                val delta = when {
                    index != lastIndex -> (index - lastIndex) * 400 + (offset - lastOffset)
                    else -> offset - lastOffset
                }
                lastIndex = index
                lastOffset = offset

                if (index == 0 && offset <= 8) {
                    downAccum = 0
                    upAccum = 0
                    chrome.showBottomBar()
                    return@collect
                }

                if (delta > 0) {
                    downAccum += delta
                    upAccum = 0
                    if (downAccum > HIDE_THRESHOLD_PX) chrome.hideBottomBar()
                } else if (delta < 0) {
                    upAccum += -delta
                    downAccum = 0
                    if (upAccum > SHOW_THRESHOLD_PX) chrome.showBottomBar()
                }
            }
    }
}

private const val HIDE_THRESHOLD_PX = 40
private const val SHOW_THRESHOLD_PX = 22
