package com.abdownloadmanager.android.repository

import android.content.Context

import com.abdownloadmanager.android.pages.browser.BrowserActivity
import com.abdownloadmanager.android.util.LauncherIconController
import com.abdownloadmanager.android.storage.AppSettingsStorage
import com.abdownloadmanager.shared.IApplicationBackgroundTracker
import com.abdownloadmanager.shared.repository.BaseAppRepository
import com.abdownloadmanager.shared.util.DownloadSystem
import com.abdownloadmanager.shared.util.autoremove.RemovedDownloadsFromDiskTracker
import com.abdownloadmanager.shared.util.category.CategoryManager
import com.abdownloadmanager.shared.util.proxy.ProxyManager
import com.abdownloadmanager.shared.util.systemusage.SystemUsageMonitor
import ir.amirab.downloader.DownloadSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class AppRepository(
    private val context: Context,
    scope: CoroutineScope,
    appSettings: AppSettingsStorage,
    proxyManager: ProxyManager,
    downloadSystem: DownloadSystem,
    downloadSettings: DownloadSettings,
    removedDownloadsFromDiskTracker: RemovedDownloadsFromDiskTracker,
    categoryManager: CategoryManager,
    appUsageMonitor: SystemUsageMonitor,
    backgroundTracker: IApplicationBackgroundTracker,
) : BaseAppRepository(
    scope = scope,
    appSettings = appSettings,
    proxyManager = proxyManager,
    downloadSystem = downloadSystem,
    downloadSettings = downloadSettings,
    removedDownloadsFromDiskTracker = removedDownloadsFromDiskTracker,
    categoryManager = categoryManager,
    appUsageMonitor = appUsageMonitor,
    backgroundTracker = backgroundTracker,
) {
    init {
        // 一次性把这两个开关打开（覆盖老安装里已经存下来的 false）
        val forcePrefs = context.getSharedPreferences(
            "ab_force_defaults",
            Context.MODE_PRIVATE,
        )
        if (!forcePrefs.getBoolean("tracking_switches_on_v1", false)) {
            appSettings.trackDeletedFilesOnDisk.value = true
            appSettings.deletePartialFileOnDownloadCancellation.value = true
            forcePrefs.edit().putBoolean("tracking_switches_on_v1", true).apply()
        }
        appSettings.browserIconInLauncher
            .debounce(500)
            .distinctUntilChanged()
            .onEach { enabled ->
                BrowserActivity.Companion.Launcher.setEnabled(enabled)
            }.launchIn(scope)
        appSettings.hideLauncherIcon
            .debounce(500)
            .distinctUntilChanged()
            .onEach { hidden ->
                LauncherIconController.setEnabled(context, !hidden)
            }.launchIn(scope)
    }
}
