package com.singleoriginapps.animatables.samples

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.*

@Composable
internal fun SaveDraft(step: Int) {
    var stage by remember(step) { mutableIntStateOf(step % 5) }
    val states = listOf(AsyncActionState.Idle, AsyncActionState.Working, AsyncActionState.Error,
        AsyncActionState.Working, AsyncActionState.Success)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AsyncActionButton(states[stage], { stage = (stage + 1) % states.size },
            label = "Save draft", widthPolicy = ActionButtonWidth.WidestLabel)
        AnimatedStatusText(listOf("Local changes", "Saving…", "Offline. Draft kept locally.",
            "Trying again…", "All changes saved")[stage])
    }
}

@Composable
internal fun StreamSummary(step: Int) {
    val stage = step % 3
    val ink = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Trip summary", style = MaterialTheme.typography.titleMedium)
        StreamingText(buildAnnotatedString {
            append("Your train leaves ")
            withStyle(SpanStyle(color = ink, fontWeight = FontWeight.Bold)) { append("Lisbon") }
            if (stage >= 1) append(" at 09:30 from platform 4.")
            if (stage >= 2) append(" Arrival in Porto is at 12:20.")
        }, streamKey = step / 3)
        if (stage < 2) LoadingDots() else Text("Summary complete")
    }
}

@Composable
internal fun VoiceNote(step: Int) {
    val stage = step % 4
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AudioLevelIcon(listOf(.2f, .9f, .45f, 0f)[stage], stage != 3, Modifier.size(48.dp))
        AnimatedTimer(13L + stage)
        AnimatedStatusText(if (stage == 3) "Recording paused" else "Recording")
    }
}

@Composable
internal fun AccountOverview(step: Int) {
    val stage = step % 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Available balance", style = MaterialTheme.typography.labelLarge)
        NumberPopIn(listOf("$990.00", "$1,045.50", "$948.25")[stage],
            style = MaterialTheme.typography.headlineLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pending transfers")
            AnimatedCountBadge(listOf(9, 10, 8)[stage])
        }
    }
}

@Composable
internal fun RefreshInbox(step: Int) {
    var stage by remember(step) { mutableIntStateOf(step % 4) }
    RefreshableContent(
        hasContent = true, loading = stage == 1,
        error = if (stage == 2) "Couldn’t sync inbox" else null,
        onRetry = { stage = 3 },
        placeholder = { Skeleton() }, empty = { Text("No messages") }
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("Inbox", style = MaterialTheme.typography.titleLarge)
            AnimatedStatusText(if (stage == 3) "3 unread messages" else "2 unread messages")
            Text("Travel receipt · Lisbon")
        }
    }
}

@Composable
internal fun UploadReport(step: Int) {
    val target = (step % 5) / 4f
    val progress by animateMetricAsState(target)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            CompletionSpinner(progress = { progress }, modifier = Modifier.size(88.dp))
            if (progress < 1f) {
                Text("${(progress * 100).toInt()}%", Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Quarterly report.pdf", style = MaterialTheme.typography.titleMedium)
            AnimatedStatusText(if (progress >= 1f) "Uploaded" else "Uploading")
        }
    }
}
