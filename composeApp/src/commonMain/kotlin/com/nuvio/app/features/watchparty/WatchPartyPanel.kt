package com.nuvio.app.features.watchparty

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.player.PlayerDialogButton
import com.nuvio.app.features.player.PlayerPanelHeader
import com.nuvio.app.features.player.PlayerSidePanel
import kotlin.math.roundToInt

/**
 * Watch Party drawer styled directly with Nuvio's PlayerSidePanel chrome so it feels
 * completely native inside the player without overlapping the TopEnd Lock/Close toolbar.
 */
@Composable
internal fun WatchPartyPanel(
    state: WatchPartyUiState,
    title: String,
    profileName: String,
    streamLabel: String,
    currentPositionMs: Long,
    onCatchUpSeek: (Long) -> Unit,
    onClosePanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    var joinCodeInput by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }

    PlayerSidePanel(
        visible = state.isPanelOpen,
        onDismiss = onClosePanel,
        width = 360.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PlayerPanelHeader(title = "Watch Party") {
                IconButton(onClick = onClosePanel, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Watch Party",
                        tint = tokens.colors.textSecondary,
                    )
                }
            }

            val session = state.session
            if (session == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.colors.surfaceCard)
                        .border(1.dp, tokens.colors.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tokens.colors.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = tokens.colors.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = "Start a synced room or enter a friend's invite code to watch together.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.colors.textSecondary,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.colors.accent)
                        .clickable {
                            WatchPartyRepository.createRoom(
                                title = title,
                                hostName = profileName,
                                streamLabel = streamLabel,
                                currentPositionMs = currentPositionMs,
                            )
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Start Watch Party",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.colors.onAccent,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Join existing room",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.colors.textMuted,
                )
                OutlinedTextField(
                    value = joinCodeInput,
                    onValueChange = { joinCodeInput = it.uppercase().take(8) },
                    placeholder = { Text("Enter 6-character code") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.colors.accent,
                        unfocusedBorderColor = tokens.colors.borderDefault,
                        focusedTextColor = tokens.colors.textPrimary,
                        unfocusedTextColor = tokens.colors.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                PlayerDialogButton(
                    label = "Join Room",
                    enabled = joinCodeInput.isNotBlank(),
                    onClick = {
                        WatchPartyRepository.joinRoom(
                            roomCode = joinCodeInput,
                            participantName = profileName,
                            title = title,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                // Active session summary card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.colors.surfaceCard)
                        .border(1.dp, tokens.colors.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "ROOM CODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.colors.textMuted,
                                letterSpacing = 0.8.sp,
                            )
                            Text(
                                text = session.roomCode,
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.accent,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.sp,
                            )
                        }
                        val inSync = state.driftMs <= 3_500L
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (inSync) tokens.colors.success.copy(alpha = 0.16f)
                                    else tokens.colors.warning.copy(alpha = 0.18f),
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = if (inSync) tokens.colors.success else tokens.colors.warning,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (session.isHost) {
                                    "Host"
                                } else if (inSync) {
                                    "Synced"
                                } else {
                                    "${(state.driftMs / 1000f).roundToInt()}s drift"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (inSync) tokens.colors.success else tokens.colors.warning,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Text(
                        text = "Stream: ${session.hostStreamLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Watching: ${session.participants.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (!session.isHost) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Auto-sync playback",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.colors.textPrimary,
                            )
                            Switch(
                                checked = state.autoSyncEnabled,
                                onCheckedChange = { WatchPartyRepository.setAutoSyncEnabled(it) },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!session.isHost && state.driftMs > 2_000L) {
                            PlayerDialogButton(
                                label = "Catch Up",
                                onClick = { onCatchUpSeek(session.hostPositionMs) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.colors.danger.copy(alpha = 0.14f))
                                .clickable { WatchPartyRepository.leaveRoom() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Leave",
                                color = tokens.colors.danger,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // Live room chat
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.03f))
                        .border(1.dp, tokens.colors.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.chatMessages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.colors.accent,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.colors.textPrimary,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Message...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tokens.colors.accent,
                            unfocusedBorderColor = tokens.colors.borderDefault,
                            focusedTextColor = tokens.colors.textPrimary,
                            unfocusedTextColor = tokens.colors.textPrimary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (chatInput.isNotBlank()) {
                                WatchPartyRepository.sendChatMessage(profileName, chatInput)
                                chatInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tokens.colors.accent),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send",
                            tint = tokens.colors.onAccent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}
