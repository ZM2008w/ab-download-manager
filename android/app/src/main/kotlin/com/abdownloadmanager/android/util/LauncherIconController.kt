package com.abdownloadmanager.android.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * 控制桌面图标显示/隐藏。
 * 桌面入口由 manifest 里的 activity-alias 提供，
 * 隐藏时只禁用 alias，MainActivity 本身不受影响。
 */
object LauncherIconController {
    private const val ALIAS = "com.abdownloadmanager.android.HomeIconAlias"

    fun setEnabled(context: Context, enabled: Boolean) {
        val newState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context.packageName, ALIAS),
                newState,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
