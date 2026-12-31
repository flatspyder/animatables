package com.singleoriginapps.animatables.samples

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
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
    subject: String,
    refreshing: Boolean,
    failed: Boolean,
    lastSync: String,
    onRetry: () -> Unit,
) {
    val failure = "Couldn’t sync inbox"
    val type = MaterialTheme.typography
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val messages = @Composable {
        Column(Modifier.fillMaxWidth()) {
            Text("Inbox", style = type.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "$unread unread messages",
                style = type.bodyMedium, color = muted,
            )
            Spacer(Modifier.height(12.dp))
            Text(subject, style = type.bodyLarge)
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
        // Reserve the wrapped error, retry target and spacing.
        Column {
            Box(contentAlignment = Alignment.BottomStart) {
                Text(
                    failure,
                    Modifier.padding(bottom = 64.dp)
                        .alpha(0f).clearAndSetSemantics {},
                    style = type.bodyMedium,
                )
                if (!refreshing && !failed) {
                    Text(
                        lastSync,
                        Modifier.padding(bottom = 24.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        style = type.bodyMedium, color = muted,
                    )
                }
            }
            Box(Modifier.alpha(0f).clearAndSetSemantics {}) {
                messages()
            }
        }
        RefreshableContent(
            // Keep the notice spring from resizing the measured space.
            modifier = Modifier.matchParentSize().wrapContentHeight(Alignment.Bottom, unbounded = true),
            hasContent = true,
            loading = refreshing,
            error = if (failed) failure else null,
            onRetry = onRetry,
            placeholder = {}, empty = {},
        ) {
            messages()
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
