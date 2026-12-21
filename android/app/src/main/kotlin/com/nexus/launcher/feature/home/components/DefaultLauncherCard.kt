package com.nexus.launcher.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nexus.launcher.R
import com.nexus.launcher.core.design.LocalNexusAppearance
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

@Composable
fun DefaultLauncherCard(
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val shape = RoundedCornerShape(NexusTokens.CardCornerRadius)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NexusTokens.glassSurface(theme, appearance.surfaceOpacity))
            .border(1.dp, NexusTokens.borderColor(theme), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.set_default_title),
            style = MaterialTheme.typography.titleMedium,
            color = theme.textPrimary
        )
        Text(
            text = stringResource(R.string.set_default_body),
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.dismiss),
                    color = theme.textSecondary
                )
            }
            Button(
                onClick = onSetDefault,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.primary,
                    contentColor = NexusTokens.onAccent(theme)
                )
            ) {
                Text(
                    text = stringResource(R.string.set_default_action),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
