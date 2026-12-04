package com.abdownloadmanager.shared.storage.appsettings

actual object PlatformDefaultSettings : DefaultAppSettings() {
    override val useSparseFileAllocation: Boolean get() = false

    override val defaultDownloadFolder: String get() = "/storage/emulated/0/下载文件"

    val browserIconInLauncher: Boolean get() = false
}