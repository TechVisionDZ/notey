package com.techvisiondz.notey.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techvisiondz.notey.R
import com.techvisiondz.notey.settings.AppLanguage
import com.techvisiondz.notey.settings.AppTheme
import com.techvisiondz.notey.settings.UserPreferences
import com.techvisiondz.notey.ui.components.BrandMark
import com.techvisiondz.notey.ui.components.sunriseBrush
import com.techvisiondz.notey.ui.components.TonalIcon

@Composable
fun SettingsScreen(
    userPreferences: UserPreferences,
    onOpenNotifications: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onClose: () -> Unit
) {
    val theme by userPreferences.theme.collectAsState()
    val language by userPreferences.language.collectAsState()
    val context = LocalContext.current
    var showLanguageDialog by remember { mutableStateOf(false) }

    SettingsScaffold(
        title = stringResource(R.string.settings_title),
        subtitle = stringResource(R.string.settings_subtitle),
        onClose = onClose
    ) { padding ->
        SettingsBody(padding) {
            HeroCard()

            SettingsSectionLabel(stringResource(R.string.settings_appearance_title))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOption(
                            label = stringResource(R.string.theme_light),
                            description = stringResource(R.string.theme_light_desc),
                            selected = theme == AppTheme.LIGHT,
                            onClick = { userPreferences.setTheme(AppTheme.LIGHT) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOption(
                            label = stringResource(R.string.theme_dark),
                            description = stringResource(R.string.theme_dark_desc),
                            selected = theme == AppTheme.DARK,
                            onClick = { userPreferences.setTheme(AppTheme.DARK) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeOption(
                            label = stringResource(R.string.theme_system),
                            description = stringResource(R.string.theme_system_desc),
                            selected = theme == AppTheme.SYSTEM,
                            onClick = { userPreferences.setTheme(AppTheme.SYSTEM) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            SettingsCard(
                icon = Icons.Default.Language,
                title = stringResource(R.string.settings_language),
                body = language.displayName(),
                onClick = { showLanguageDialog = true }
            )

            SettingsSectionLabel(stringResource(R.string.settings_notifications_title))
            SettingsCard(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.settings_notifications_title),
                body = stringResource(R.string.settings_notifications_body),
                onClick = onOpenNotifications
            )

            SettingsSectionLabel(stringResource(R.string.settings_privacy_section_title))
            SettingsCard(
                icon = Icons.Default.Security,
                title = stringResource(R.string.settings_permissions_title),
                body = stringResource(R.string.settings_permissions_body),
                onClick = onOpenPermissions
            )
            SettingsCard(
                icon = Icons.Default.Lock,
                title = stringResource(R.string.settings_privacy_title),
                body = stringResource(R.string.settings_privacy_body),
                onClick = onOpenPrivacy
            )

            SettingsSectionLabel(stringResource(R.string.settings_about_title))
            SettingsCard(
                icon = Icons.Default.Info,
                title = stringResource(R.string.settings_about_title),
                body = stringResource(R.string.settings_about_body),
                onClick = onOpenAbout
            )

            SettingsFooter(stringResource(R.string.settings_footer))
        }
    }

    if (showLanguageDialog) {
        LanguageDialog(
            selected = language,
            onSelect = { chosen ->
                showLanguageDialog = false
                if (chosen != language) {
                    userPreferences.setLanguage(chosen)
                    context.findActivity()?.recreate()
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun HeroCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(sunriseBrush())
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BrandMark(size = 48.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun ThemeOption(
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.selectable(
            selected = selected,
            onClick = onClick,
            role = Role.RadioButton
        ),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun LanguageDialog(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(language) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(
                            selected = language == selected,
                            onClick = { onSelect(language) }
                        )
                        Text(
                            text = language.displayName(),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.language_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
internal fun AppLanguage.displayName(): String = when (this) {
    AppLanguage.ENGLISH -> stringResource(R.string.language_english)
    AppLanguage.ARABIC -> stringResource(R.string.language_arabic)
    AppLanguage.FRENCH -> stringResource(R.string.language_french)
    AppLanguage.RUSSIAN -> stringResource(R.string.language_russian)
}