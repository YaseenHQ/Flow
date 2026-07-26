package io.github.aedev.flow.ui.screens.settings

import androidx.compose.runtime.Composable
import io.github.aedev.flow.ui.screens.personality.FlowPersonalityScreen
import io.github.aedev.flow.ui.screens.sync.SyncScreen
import io.github.aedev.flow.ui.theme.CustomThemePalettes
import io.github.aedev.flow.ui.theme.ThemeMode
import io.github.aedev.flow.ui.theme.ThemeVariant

@Composable
fun SettingsTabletDetailContent(
    destination: String,
    currentTheme: ThemeMode,
    themeVariant: ThemeVariant,
    customThemePalettes: CustomThemePalettes,
    systemLightThemeMode: ThemeMode,
    systemDarkThemeMode: ThemeMode,
    systemDarkThemeVariant: ThemeVariant,
    onThemeChange: (ThemeMode) -> Unit,
    onThemeVariantChange: (ThemeVariant) -> Unit,
    onCustomThemePalettesChange: (CustomThemePalettes) -> Unit,
    onSystemLightThemeChange: (ThemeMode) -> Unit,
    onSystemDarkThemeChange: (ThemeMode) -> Unit,
    onSystemDarkThemeVariantChange: (ThemeVariant) -> Unit
) {
    val keepSettingsOpen: () -> Unit = {}

    when (destination) {
        "personality" -> FlowPersonalityScreen(onNavigateBack = keepSettingsOpen)
        "settings/appearance" -> AppearanceScreen(
            currentTheme = currentTheme,
            themeVariant = themeVariant,
            customThemePalettes = customThemePalettes,
            systemLightThemeMode = systemLightThemeMode,
            systemDarkThemeMode = systemDarkThemeMode,
            systemDarkThemeVariant = systemDarkThemeVariant,
            onThemeChange = onThemeChange,
            onThemeVariantChange = onThemeVariantChange,
            onCustomThemePalettesChange = onCustomThemePalettesChange,
            onSystemLightThemeChange = onSystemLightThemeChange,
            onSystemDarkThemeChange = onSystemDarkThemeChange,
            onSystemDarkThemeVariantChange = onSystemDarkThemeVariantChange,
            onNavigateBack = keepSettingsOpen
        )
        "settings/player_appearance" -> PlayerAppearanceScreen(onNavigateBack = keepSettingsOpen)
        "settings/content" -> ContentSettingsScreen(onBackClick = keepSettingsOpen)
        "settings/datetime" -> DateTimeSettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/user_preferences" -> UserPreferencesScreen(onNavigateBack = keepSettingsOpen)
        "settings/player" -> PlayerSettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/proxy" -> ProxySettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/sponsorblock" -> SponsorBlockSettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/video_quality" -> VideoQualitySettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/shorts_quality" -> ShortsVideoQualitySettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/buffer" -> BufferSettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/downloads" -> DownloadSettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/notifications" -> NotificationSettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/search_history" -> SearchHistorySettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/time_management" -> TimeManagementScreen(onNavigateBack = keepSettingsOpen)
        "settings/export" -> ExportDataScreen(onNavigateBack = keepSettingsOpen)
        "settings/import" -> ImportDataScreen(onNavigateBack = keepSettingsOpen)
        "settings/auto_backup" -> AutoBackupSettingsScreen(onNavigateBack = keepSettingsOpen)
        "settings/sync_devices" -> SyncScreen(onNavigateBack = keepSettingsOpen)
        "settings/about" -> AboutScreen(
            onNavigateBack = keepSettingsOpen
        )
        "settings/app_icon" -> AppIconPickerScreen(onNavigateBack = keepSettingsOpen)
        "settings/diagnostics" -> DiagnosticsScreen(onNavigateBack = keepSettingsOpen)
        "settings/discord" -> DiscordSettingsScreen(onNavigateBack = keepSettingsOpen)
    }
}
