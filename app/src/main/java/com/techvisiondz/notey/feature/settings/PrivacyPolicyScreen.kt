package com.techvisiondz.notey.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techvisiondz.notey.R
import com.techvisiondz.notey.ui.components.TonalIcon

@Composable
fun PrivacyPolicyScreen(onClose: () -> Unit) {
    SettingsScaffold(
        title = stringResource(R.string.privacy_title),
        subtitle = stringResource(R.string.privacy_subtitle),
        onClose = onClose
    ) { padding ->
        SettingsBody(padding) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Text(
                    text = stringResource(R.string.privacy_intro),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            PrivacySection(
                icon = Icons.Default.Storage,
                title = stringResource(R.string.privacy_local_title),
                body = stringResource(R.string.privacy_local_body)
            )
            PrivacySection(
                icon = Icons.Default.PersonOff,
                title = stringResource(R.string.privacy_accounts_title),
                body = stringResource(R.string.privacy_accounts_body)
            )
            PrivacySection(
                icon = Icons.Default.CloudOff,
                title = stringResource(R.string.privacy_cloud_title),
                body = stringResource(R.string.privacy_cloud_body)
            )
            PrivacySection(
                icon = Icons.Default.VisibilityOff,
                title = stringResource(R.string.privacy_analytics_title),
                body = stringResource(R.string.privacy_analytics_body)
            )
            PrivacySection(
                icon = Icons.Default.Block,
                title = stringResource(R.string.privacy_ads_title),
                body = stringResource(R.string.privacy_ads_body)
            )
            PrivacySection(
                icon = Icons.Default.Security,
                title = stringResource(R.string.privacy_permissions_title),
                body = stringResource(R.string.privacy_permissions_body)
            )
            PrivacySection(
                icon = Icons.Default.Storage,
                title = stringResource(R.string.privacy_backup_title),
                body = stringResource(R.string.privacy_backup_body)
            )
            PrivacySection(
                icon = Icons.Default.Security,
                title = stringResource(R.string.privacy_control_title),
                body = stringResource(R.string.privacy_control_body)
            )

            SettingsFooter(stringResource(R.string.privacy_footer))
        }
    }
}

@Composable
private fun PrivacySection(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            TonalIcon(
                icon = icon,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                size = 38.dp,
                iconSize = 19.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}