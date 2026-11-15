package com.techvisiondz.notey.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.techvisiondz.notey.R
import com.techvisiondz.notey.ui.components.TonalIcon

@Composable
fun PermissionsScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val resumeTick = rememberResumeTick()
    var manualTick by remember { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { manualTick++ }

    val notificationsEnabled = remember(resumeTick, manualTick) {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val permissionRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val permissionGranted = remember(resumeTick, manualTick) {
        !permissionRequired || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
    val granted = notificationsEnabled && permissionGranted
    val openFailedMessage = stringResource(R.string.permissions_open_failed)

    SettingsScaffold(
        title = stringResource(R.string.permissions_title),
        subtitle = stringResource(R.string.permissions_subtitle),
        onClose = onClose
    ) { padding ->
        SettingsBody(padding) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Text(
                    text = stringResource(R.string.permissions_intro),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            SectionCard(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.permissions_notifications_title),
                body = stringResource(R.string.permissions_notifications_why),
                statusText = when {
                    !notificationsEnabled -> stringResource(R.string.permissions_status_denied)
                    permissionRequired && !permissionGranted -> stringResource(R.string.permissions_status_denied)
                    permissionRequired -> stringResource(R.string.permissions_status_granted)
                    else -> stringResource(R.string.permissions_status_granted)
                },
                statusPositive = notificationsEnabled && permissionGranted
            )

            if (!permissionRequired) {
                Text(
                    text = stringResource(R.string.permissions_notifications_version_note),
                    modifier = Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        if (!context.openAppSettings()) {
                            Toast.makeText(context, openFailedMessage, Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = stringResource(R.string.permissions_open_settings_action),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (permissionRequired && !granted) {
                    Button(
                        onClick = {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.permissions_request_action),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.permissions_refresh_hint),
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SectionCard(
                icon = Icons.Default.Shield,
                title = stringResource(R.string.permissions_no_other_title),
                body = stringResource(R.string.permissions_no_other_body),
                statusText = null,
                statusPositive = true
            )

            SettingsFooter(stringResource(R.string.settings_footer))
        }
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    statusText: String?,
    statusPositive: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TonalIcon(
                    icon = if (statusText != null && statusPositive) {
                        Icons.Default.CheckCircle
                    } else {
                        icon
                    },
                    containerColor = if (statusText != null && statusPositive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (statusText != null && statusPositive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (statusText != null) {
                    StatusPill(text = statusText, positive = statusPositive)
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
