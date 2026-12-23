package com.nexus.launcher.feature.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.MediaPlaybackState
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusPrimaryButton
import com.nexus.launcher.core.design.NexusSlider
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.feature.settings.SettingsSectionCard
import java.util.Locale

@Composable
fun MediaCenterOverlay(
    visible: Boolean,
    mediaState: MediaPlaybackState,
    enabledByUser: Boolean,
    onRequestMediaAccess: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalNexusMotion.current
    val theme = LocalNexusThemeSpec.current

    AnimatedVisibility(
        visible = visible,
        enter = MotionEngine.overlayEnter(motion.config, motion.systemScale),
        exit = MotionEngine.overlayExit(motion.config, motion.systemScale),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexusTokens.drawerBackground(theme, 0.96f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Media Center", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
                        Text(
                            "Android MediaSessionManager",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                    NexusCloseButton(onClick = onClose, contentDescription = "Close media center")
                }

                when {
                    !enabledByUser -> SettingsSectionCard(
                        title = "Media Center disabled",
                        subtitle = "Re-enable in Settings Center → Privacy & Permissions."
                    ) {}

                    !mediaState.hasPermission -> SettingsSectionCard(
                        title = "Media Session Access Required",
                        subtitle = "Uses Android NotificationListenerService to read active media playback."
                    ) {
                        Text(
                            "NEXUS uses Notification Access strictly to read active track metadata and send play/pause/skip commands to your media apps. No audio or history is uploaded. On ColorOS, background restrictions or reboot may pause the listener until Notification Access is toggled back on.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        NexusPrimaryButton(
                            text = "Enable Notification Access",
                            onClick = onRequestMediaAccess,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    !mediaState.hasActiveSession -> SettingsSectionCard(
                        title = "No active media session",
                        subtitle = "Start playing music or video in any app to control it here."
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = theme.textSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }

                    else -> SettingsSectionCard(
                        title = mediaState.album.ifBlank { "Now Playing" },
                        subtitle = mediaState.packageName
                    ) {
                        val albumArtBitmap = remember(mediaState.albumArt) {
                            mediaState.albumArt?.asImageBitmap()
                        }
                        val artBorderBrush = remember(theme, mediaState.isPlaying) {
                            NexusTokens.glassBorderBrush(theme, accentTint = mediaState.isPlaying)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(NexusTokens.innerCardFill(theme))
                                .border(1.dp, artBorderBrush, RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (albumArtBitmap != null) {
                                Image(
                                    bitmap = albumArtBitmap,
                                    contentDescription = mediaState.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = theme.primary,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mediaState.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mediaState.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = theme.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (mediaState.durationMs > 0L) {
                            val progress = (mediaState.positionMs.toFloat() / mediaState.durationMs.toFloat())
                                .coerceIn(0f, 1f)
                            NexusSlider(
                                value = progress,
                                enabled = mediaState.canSeek,
                                onValueChange = { frac ->
                                    onSeekTo((frac * mediaState.durationMs).toLong())
                                },
                                contentDescriptionLabel = "Track progress"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatTimeMs(mediaState.positionMs), style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                                Text(formatTimeMs(mediaState.durationMs), style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onPrev, enabled = mediaState.canSkipPrevious || mediaState.hasActiveSession) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = theme.textPrimary, modifier = Modifier.size(32.dp))
                            }
                            FilledIconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.size(60.dp).clip(CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            IconButton(onClick = onNext, enabled = mediaState.canSkipNext || mediaState.hasActiveSession) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = theme.textPrimary, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
