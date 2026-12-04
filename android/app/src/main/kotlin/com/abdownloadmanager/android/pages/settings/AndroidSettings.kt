package com.abdownloadmanager.android.pages.settings

import com.abdownloadmanager.android.pages.onboarding.permissions.ABDMPermissions
import com.abdownloadmanager.android.storage.AppSettingsStorage
import com.abdownloadmanager.android.ui.configurable.android.item.PermissionConfigurable
import com.abdownloadmanager.android.util.pagemanager.PermissionsPageManager
import com.abdownloadmanager.resources.Res
import com.abdownloadmanager.shared.ui.configurable.item.BooleanConfigurable
import com.abdownloadmanager.shared.ui.configurable.item.NavigatableConfigurable
import com.abdownloadmanager.shared.util.EmptyStringSource
import com.abdownloadmanager.shared.util.asToggledStringSource
import ir.amirab.util.compose.asStringSource
import kotlinx.coroutines.flow.MutableStateFlow


object AndroidSettings {
    fun permissionSettings(
        permissionsPageManager: PermissionsPageManager
    ): NavigatableConfigurable {
        return NavigatableConfigurable(
            title = Res.string.permissions.asStringSource(),
            description = EmptyStringSource,
            onRequestNavigate = {
                permissionsPageManager.openPermissionsPage(false)
            },
        )
    }

    fun helpGroup(
        aboutPageManager: com.abdownloadmanager.shared.pagemanager.AboutPageManager,
        openSourceLibrariesPageManager: com.abdownloadmanager.shared.pagemanager.OpenSourceLibrariesPageManager,
        translatorsPageManager: com.abdownloadmanager.shared.pagemanager.TranslatorsPageManager,
    ): List<com.abdownloadmanager.shared.ui.configurable.Configurable<*>> {
        return listOf(
            NavigatableConfigurable(
                title = Res.string.about.asStringSource(),
                description = EmptyStringSource,
                onRequestNavigate = { aboutPageManager.openAboutPage() }
            ),
            NavigatableConfigurable(
                title = Res.string.view_the_open_source_licenses.asStringSource(),
                description = EmptyStringSource,
                onRequestNavigate = { openSourceLibrariesPageManager.openOpenSourceLibrariesPage() }
            ),
            NavigatableConfigurable(
                title = Res.string.meet_the_translators.asStringSource(),
                description = EmptyStringSource,
                onRequestNavigate = { translatorsPageManager.openTranslatorsPage() }
            ),
            NavigatableConfigurable(
                title = Res.string.project_website.asStringSource(),
                description = EmptyStringSource,
                onRequestNavigate = {
                    com.abdownloadmanager.shared.util.URLOpener.openUrl(
                        com.abdownloadmanager.shared.util.SharedConstants.projectWebsite
                    )
                }
            ),
            NavigatableConfigurable(
                title = Res.string.donate.asStringSource(),
                description = EmptyStringSource,
                onRequestNavigate = {
                    com.abdownloadmanager.shared.util.URLOpener.openUrl(
                        com.abdownloadmanager.shared.util.SharedConstants.donateLink
                    )
                }
            ),
        )
    }

    fun browserIconInLauncher(
        appSettingsStorage: AppSettingsStorage
    ): BooleanConfigurable {
        return BooleanConfigurable(
            title = Res.string.settings_browser_in_launcher.asStringSource(),
            description = Res.string.settings_browser_in_launcher_description.asStringSource(),
            backedBy = appSettingsStorage.browserIconInLauncher,
            describe = {
                it.asToggledStringSource()
            }
        )
    }
}
