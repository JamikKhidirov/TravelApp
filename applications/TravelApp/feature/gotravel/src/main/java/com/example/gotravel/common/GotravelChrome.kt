package com.example.gotravel.common

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop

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

    /** Счётчик запросов «проскроллить активную вкладку наверх». */
    var scrollToTopRequests: Int by mutableStateOf(0)
        private set

    fun showBottomBar() {
        if (!isBottomBarVisible) isBottomBarVisible = true
    }

    fun hideBottomBar() {
        if (isBottomBarVisible) isBottomBarVisible = false
    }

    fun requestScrollToTop() {
        scrollToTopRequests += 1
    }
}

val LocalGotravelChrome = staticCompositionLocalOf { GotravelChromeController() }

/** Высота самой панели без системной полосы навигации. */
val GotravelBottomBarHeight: Dp = 62.dp

/**
 * Нижний отступ для списков на вкладках: панель теперь плавающая и не меняет
 * размер контента при скрытии, поэтому место под неё резервируем в списке.
 */
val GotravelTabBottomPadding: Dp = 88.dp

/**
 * Нижний отступ для экранов без собственного Scaffold (например, главной):
 * учитывает и панель, и системную полосу навигации.
 */
@Composable
fun gotravelTabBottomContentPadding(): Dp =
    GotravelTabBottomPadding +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/**
 * Вешается на [LazyListState] экрана: скрывает нижнюю навигацию при скролле
 * вниз и показывает её при скролле вверх. Небольшие колебания гасятся
 * накопленным смещением, чтобы бар не дёргался.
 */
@Composable
fun LazyListState.GotravelHideBarsOnScroll() {
    val chrome = LocalGotravelChrome.current
    val density = LocalDensity.current
    val hideThresholdPx = with(density) { 64.dp.toPx() }
    val showThresholdPx = with(density) { 32.dp.toPx() }
    val topEdgePx = with(density) { 8.dp.toPx() }

    LaunchedEffect(this, chrome, hideThresholdPx, showThresholdPx, topEdgePx) {
        var lastIndex = firstVisibleItemIndex
        var lastOffset = firstVisibleItemScrollOffset
        var downAccum = 0f
        var upAccum = 0f

        snapshotFlow { firstVisibleItemIndex to firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                val delta = when {
                    index > lastIndex -> hideThresholdPx
                    index < lastIndex -> -showThresholdPx
                    else -> (offset - lastOffset).toFloat()
                }
                lastIndex = index
                lastOffset = offset

                if (index == 0 && offset <= topEdgePx) {
                    downAccum = 0f
                    upAccum = 0f
                    chrome.showBottomBar()
                    return@collect
                }

                if (delta > 0f) {
                    downAccum += delta
                    upAccum = 0f
                    if (downAccum > hideThresholdPx) {
                        downAccum = 0f
                        chrome.hideBottomBar()
                    }
                } else if (delta < 0f) {
                    upAccum += -delta
                    downAccum = 0f
                    if (upAccum > showThresholdPx) {
                        upAccum = 0f
                        chrome.showBottomBar()
                    }
                }
            }
    }

    // Повторный тап по активной вкладке — мягкий скролл списка наверх.
    LaunchedEffect(this, chrome) {
        snapshotFlow { chrome.scrollToTopRequests }
            .drop(1)
            .collect {
                if (canScrollBackward) animateScrollToItem(0)
            }
    }
}
