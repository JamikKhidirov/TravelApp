package com.example.khlink.feature.calls

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.view.WindowManager

/**
 * Управляет окном Activity во время звонка так, как это делает системный телефон:
 * - входящий звонок показывается поверх экрана блокировки и будит экран;
 * - во время звонка экран не гаснет;
 * - после нажатия «Ответить» блокировка снимается (на защищённом экране система
 *   попросит разблокировать устройство).
 *
 * [onCallScreenEntered]/[onCallScreenLeft] считают одновременно открытые экраны звонка:
 * при переходе между экранами звонка (или во время анимации навигации) флаги не
 * сбрасываются раньше времени, а после закрытия последнего экрана — снимаются.
 */
object CallWindowController {

    private var openCallScreens = 0

    /** Экран звонка появился в композиции. Вызывать из DisposableEffect. */
    fun onCallScreenEntered(activity: Activity, incoming: Boolean) {
        openCallScreens += 1
        keepScreenOn(activity)
        if (incoming) {
            showOverLockScreen(activity)
        }
    }

    /** Экран звонка закрыт/сменился. Вызывать из onDispose того же DisposableEffect. */
    fun onCallScreenLeft(activity: Activity) {
        openCallScreens = (openCallScreens - 1).coerceAtLeast(0)
        if (openCallScreens == 0) {
            clear(activity)
        }
    }

    /** Экран не гаснет, пока открыт экран звонка. */
    fun keepScreenOn(activity: Activity) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** Показывает Activity поверх ключа блокировки и включает экран. */
    @Suppress("DEPRECATION")
    fun showOverLockScreen(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            activity.setShowWhenLocked(true)
            activity.setTurnScreenOn(true)
        } else {
            activity.window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        keepScreenOn(activity)
    }

    /** Снимает флаги «поверх блокировки» (открыт не-звонок). */
    @Suppress("DEPRECATION")
    fun clearOverLockScreen(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            activity.setShowWhenLocked(false)
            activity.setTurnScreenOn(false)
        } else {
            activity.window.clearFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    /** Полностью снимает режим звонка с окна Activity. */
    fun clear(activity: Activity) {
        clearOverLockScreen(activity)
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** Снимает блокировку экрана после ответа на звонок. */
    @Suppress("DEPRECATION")
    fun dismissKeyguard(activity: Activity) {
        val keyguardManager = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (keyguardManager.isKeyguardLocked) {
                keyguardManager.requestDismissKeyguard(activity, null)
            }
        } else if (keyguardManager.inKeyguardRestrictedInputMode()) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        }
    }
}
