package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.datastore.PageLayoutMode
import com.example.core.datastore.ScrollDirection
import com.example.core.datastore.ThemeMode
import com.example.core.datastore.UserPreferences
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalNovaStrings
import com.example.core.pdf.FileFormatters
import com.example.core.ui.GlassCard
import com.example.ui.theme.NovaTheme

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    totalDocs: Int,
    totalPagesRead: Int,
    totalReadTimeSeconds: Long,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetAiLanguage: (AppLanguage) -> Unit,
    onSetScrollDirection: (ScrollDirection) -> Unit,
    onSetPageLayoutMode: (PageLayoutMode) -> Unit,
    onSetDefaultNightMode: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearCache: () -> Unit
) {
    val strings = LocalNovaStrings.current
    val tokens = NovaTheme.tokens

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Appearance & Language
            item {
                SettingsSectionCard(
                    title = strings.sectionAppearance,
                    icon = Icons.Filled.DarkMode,
                    tint = tokens.accentBlue
                ) {
                    Text(strings.themeMode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.SYSTEM to strings.themeSystem
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = tokens.glassBorder)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.accentViolet)
                        Text(strings.appLanguage, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = preferences.appLanguage == lang,
                                onClick = { onSetAppLanguage(lang) },
                                label = { Text(lang.displayName) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Reading Experience
            item {
                SettingsSectionCard(
                    title = strings.sectionReading,
                    icon = Icons.Filled.MenuBook,
                    tint = tokens.accentCyan
                ) {
                    Text(strings.defaultScroll, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.scrollDirection == ScrollDirection.VERTICAL,
                            onClick = { onSetScrollDirection(ScrollDirection.VERTICAL) },
                            label = { Text(strings.readerScrollVertical) }
                        )
                        FilterChip(
                            selected = preferences.scrollDirection == ScrollDirection.HORIZONTAL,
                            onClick = { onSetScrollDirection(ScrollDirection.HORIZONTAL) },
                            label = { Text(strings.readerScrollHorizontal) }
                        )
                    }

                    Text(strings.defaultPageMode, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.pageLayoutMode == PageLayoutMode.CONTINUOUS,
                            onClick = { onSetPageLayoutMode(PageLayoutMode.CONTINUOUS) },
                            label = { Text(strings.readerContinuous) }
                        )
                        FilterChip(
                            selected = preferences.pageLayoutMode == PageLayoutMode.SINGLE_PAGE,
                            onClick = { onSetPageLayoutMode(PageLayoutMode.SINGLE_PAGE) },
                            label = { Text(strings.readerSinglePage) }
                        )
                    }

                    HorizontalDivider(color = tokens.glassBorder)
                    SettingsToggleRow(
                        label = strings.defaultNightMode,
                        checked = preferences.defaultNightMode,
                        onCheckedChange = onSetDefaultNightMode
                    )
                    SettingsToggleRow(
                        label = strings.keepScreenOn,
                        checked = preferences.keepScreenOn,
                        onCheckedChange = onSetKeepScreenOn
                    )
                }
            }

            // AI Assistant
            item {
                SettingsSectionCard(
                    title = strings.sectionAi,
                    icon = Icons.Filled.AutoAwesome,
                    tint = tokens.accentViolet
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.accentViolet.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tokens.accentViolet.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(strings.aiStatusTitle, style = MaterialTheme.typography.labelMedium, color = tokens.accentViolet)
                            Text(strings.aiStatusConnected, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Text(strings.aiPreferredLang, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = preferences.aiLanguage == lang,
                                onClick = { onSetAiLanguage(lang) },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                    Text(
                        strings.aiOfflineNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Backup & Storage
            item {
                SettingsSectionCard(
                    title = strings.sectionData,
                    icon = Icons.Filled.Backup,
                    tint = tokens.success
                ) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_export_backup")
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportBackup)
                    }
                    OutlinedButton(
                        onClick = onRestoreBackup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_restore_backup")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.restoreBackup)
                    }
                    OutlinedButton(
                        onClick = onClearCache,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("settings_clear_cache")
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.clearCache)
                    }
                }
            }

            // Stats & Privacy
            item {
                SettingsSectionCard(
                    title = strings.sectionAbout,
                    icon = Icons.Filled.Security,
                    tint = tokens.accentBlue
                ) {
                    Text(
                        "${strings.totalDocs}: $totalDocs · ${strings.totalPagesRead}: $totalPagesRead · ${FileFormatters.formatDuration(totalReadTimeSeconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        strings.privacySummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "PDF Nova v1.0 · com.aistudio.pdfnova.qrvkxm",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    content: @Composable () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
