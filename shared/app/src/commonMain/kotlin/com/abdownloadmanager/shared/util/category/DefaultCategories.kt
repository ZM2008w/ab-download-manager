package com.abdownloadmanager.shared.util.category

import com.abdownloadmanager.shared.util.ui.IMyIcons

/**
 * 本版本不再内置任何下载分类：所有文件都直接落在默认下载目录里。
 */
class DefaultCategories(
    @Suppress("unused") private val icons: IMyIcons,
    @Suppress("unused") private val getDefaultDownloadFolder: () -> String,
) {
    fun getCategoryOfFileName(name: String): Category? = null

    fun getDefaultCategories(): List<Category> = emptyList()

    fun isDefault(categories: List<Category>): Boolean = categories.isEmpty()
}
