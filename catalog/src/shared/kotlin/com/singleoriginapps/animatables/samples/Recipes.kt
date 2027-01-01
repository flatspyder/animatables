package com.singleoriginapps.animatables.samples

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.*

@Composable
internal fun SaveDraft(
    state: AsyncActionState,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onNewDraft: () -> Unit,
) {
    val hint = when (state) {
        AsyncActionState.Error -> "Offline. Draft kept locally."
        AsyncActionState.Success -> "Saved · All changes synced"
        AsyncActionState.Working -> "Saving your draft…"
        else -> "Draft stored on this device"
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AsyncActionButton(
            state = state,
            onClick = when (state) {
                AsyncActionState.Working -> onCancel
                AsyncActionState.Success -> onNewDraft
                else -> onSave
            },
            label = "Save draft",
            workingLabel = "Cancel save",
            errorLabel = "Retry save",
            successLabel = "New draft",
            widthPolicy = ActionButtonWidth.WidestLabel,
        )
        Box(contentAlignment = Alignment.TopCenter) {
            val style = MaterialTheme.typography.bodyMedium
            Text(
                "Draft stored on this device",
                Modifier.alpha(0f).clearAndSetSemantics {},
                style = style,
            )
            Text(
                hint, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                textAlign = TextAlign.Center,
                style = style,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun StreamSummary(
    summary: AnnotatedString,
    complete: Boolean,
    tripId: Long,
    reservedText: AnnotatedString = summary,
) {
    val type = MaterialTheme.typography
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Trip summary", style = type.titleMedium)
        Box(Modifier.fillMaxWidth()) {
            // A known final paragraph can reserve its wrapped height.
            if (reservedText != summary) {
                Text(
                    reservedText,
                    Modifier.alpha(0f).clearAndSetSemantics {},
                    style = type.bodyLarge,
                )
            }
            StreamingText(
                summary, Modifier.fillMaxWidth(),
                streamKey = tripId,
            )
        }
        Box {
            // Reserve the longer status at the same measure as the label beside the dots.
            Text(
                "Summary complete",
                Modifier.padding(end = 48.dp).alpha(0f).clearAndSetSemantics {},
                style = type.bodyMedium,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (complete) "Summary complete" else "Writing summary",
                    Modifier.weight(1f, fill = false),
                    style = type.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!complete) LoadingDots(label = null)
            }
        }
    }
}

@Composable
internal fun VoiceNote(seconds: Long, level: Float, recording: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AudioLevelIcon(
            level, recording, Modifier.size(48.dp),
            label = null,
        )
        Spacer(Modifier.height(8.dp))
        AnimatedTimer(seconds)
        Spacer(Modifier.height(4.dp))
        Text(
            if (recording) "Recording" else "Paused",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun AccountOverview(balance: String, pending: Int) {
    val type = MaterialTheme.typography
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            "Available balance", style = type.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BoxWithConstraints {
            val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val style = when {
                maxWidth < 148.dp * scale -> type.titleMedium
                maxWidth < 180.dp * scale -> type.headlineSmall
                else -> type.headlineLarge
            }
            NumberPopIn(
                balance,
                Modifier.fillMaxWidth(),
                style = style,
                anchor = NumberFlowAnchor.Start,
            )
        }
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Pending transfers",
                Modifier.weight(1f, fill = false),
                style = type.bodyMedium,
            )
            AnimatedCountBadge(pending)
        }
    }
}

@Composable
internal fun RefreshInbox(
    unread: Int,
    messages: List<Triple<String, String, String>>,
    refreshing: Boolean,
    error: String?,
    lastSync: String,
    onRetry: () -> Unit,
    title: String = "Inbox",
    unreadLabel: String = "$unread unread",
    refreshingLabel: String = "Refreshing",
    retryLabel: String = "Retry",
    emptyLabel: String = "No messages yet",
) {
    val type = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    val cardColor = if (colors.surface.luminance() > 0.5f) {
        colors.surfaceContainerLowest
    } else {
        colors.surfaceContainer
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false),
                    style = type.titleLarge,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (unread > 0) {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                    ) {
                        Text(
                            text = unreadLabel,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = type.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                text = lastSync,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = type.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        RefreshableContent(
            hasContent = messages.isNotEmpty(),
            loading = refreshing,
            error = error,
            onRetry = onRetry,
            refreshingLabel = refreshingLabel,
            retryLabel = retryLabel,
            placeholder = {},
            empty = {
                Text(
                    text = emptyLabel,
                    style = type.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            },
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = cardColor,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    messages.forEachIndexed { index, (sender, subject, time) ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = colors.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier
                                    .padding(top = 6.dp)
                                    .size(8.dp)
                                    .background(
                                        if (index < unread) colors.primary else Color.Transparent,
                                        CircleShape,
                                    )
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = sender,
                                        modifier = Modifier.weight(1f),
                                        style = type.labelLarge,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = time,
                                        style = type.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = subject,
                                    style = type.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun UploadReport(fileName: String, fraction: Float) {
    val progress by animateMetricAsState(fraction)
    val type = MaterialTheme.typography
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            CompletionSpinner(
                progress = { progress },
                modifier = Modifier.size(88.dp),
                label = "Uploading", completeLabel = "Uploaded",
            )
            if (progress < 1f) {
                Text(
                    "${(progress * 100).toInt()}%",
                    Modifier.clearAndSetSemantics {},
                    style = type.titleMedium,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(fileName, textAlign = TextAlign.Center, style = type.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            if (fraction >= 1f) "Uploaded" else "Uploading",
            style = type.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun AiConversation(
    prompt: String,
    reply: String,
    turnId: Long,
    complete: Boolean,
    waitingLabel: String = "Checking departures",
    writingLabel: String = "Replying",
    doneLabel: String = "Reply complete",
    reservedReply: String = reply,
) {
    val messageStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content)
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.align(Alignment.End),
            shape = MaterialTheme.shapes.large,
            color = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
        ) {
            Text(prompt, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = messageStyle)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Keep both the icon slot and label origin fixed across differently sized labels.
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                if (complete) {
                    SuccessCheck(true, Modifier.size(20.dp).clearAndSetSemantics {})
                } else {
                    LoadingDots(Modifier.width(28.dp), label = null)
                }
            }
            ThinkingStates(
                text = when {
                    complete -> doneLabel
                    reply.isEmpty() -> waitingLabel
                    else -> writingLabel
                },
                fromStart = true,
                modifier = Modifier.weight(1f),
                active = !complete && reply.isEmpty(),
                replayKey = turnId,
            )
        }
        Box(Modifier.fillMaxWidth()) {
            // A known sample response can reserve space. Live replies grow with the stream.
            if (reservedReply != reply) {
                Text(reservedReply, Modifier.alpha(0f).clearAndSetSemantics {}, style = messageStyle)
            }
            StreamingText(reply, Modifier.fillMaxWidth(), streamKey = turnId, style = messageStyle)
        }
    }
}

@Composable
internal fun VoiceAssistant(
    status: String,
    caption: String,
    spokenWord: IntRange?,
    level: Float,
    audioActive: Boolean,
    processing: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AudioActivityRing(level, active = audioActive, modifier = Modifier.breathe(active = processing)) {
            Surface(
                shape = CircleShape,
                color = colors.primary,
                contentColor = colors.onPrimary,
            ) {
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    if (processing) {
                        LoadingDots(Modifier.width(32.dp), color = colors.onPrimary, label = null)
                    } else {
                        AudioLevelIcon(level, audioActive, Modifier.size(32.dp), label = null)
                    }
                }
            }
        }
        AnimatedStatusText(status)
        LiveCaptionText(
            caption, spokenWord,
            style = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
        )
    }
}
