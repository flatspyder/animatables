package com.singleoriginapps.animatables.samples

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.singleoriginapps.animatables.AsyncActionState

@Composable
internal fun SaveDraftSample(step: Int, onStep: (Int) -> Unit) {
    val states = listOf(
        AsyncActionState.Idle, AsyncActionState.Working,
        AsyncActionState.Error, AsyncActionState.Working,
        AsyncActionState.Success,
    )
    SaveDraft(
        states[step % states.size],
        onSave = { onStep(step + 1) },
        onCancel = { onStep(0) },
        onNewDraft = { onStep(0) },
    )
}

@Composable
internal fun StreamSummarySample(step: Int) {
    val stage = step % 3
    val ink = MaterialTheme.colorScheme.primary
    val summary = buildAnnotatedString {
        append("Your train leaves ")
        withStyle(SpanStyle(color = ink, fontWeight = FontWeight.Bold)) {
            append("Lisbon")
        }
        append(" at 09:30 from platform\u00a04.")
        append(" Arrival in Porto is at 12:20.")
    }
    val end = when (stage) {
        0 -> summary.text.indexOf(" at ")
        1 -> summary.text.indexOf(" Arrival")
        else -> summary.length
    }
    StreamSummary(
        summary.subSequence(0, end), stage == 2,
        tripId = step / 3L, reservedText = summary,
    )
}

@Composable
internal fun VoiceNoteSample(step: Int) {
    val stage = step % 4
    VoiceNote(
        seconds = 13L + stage.coerceAtMost(2),
        level = listOf(.2f, .9f, .45f, 0f)[stage],
        recording = stage != 3,
    )
}

@Composable
internal fun AccountOverviewSample(step: Int) {
    val stage = step % 3
    AccountOverview(
        listOf("$990.00", "$1,045.50", "$948.25")[stage],
        listOf(9, 10, 8)[stage],
    )
}

@Composable
internal fun RefreshInboxSample(step: Int, advance: () -> Unit) {
    val stage = step % 5
    val messages = buildList {
        if (stage == 4) add(Triple("Airways", "Boarding pass · Gate B12", "Now"))
        add(Triple("Trainline", "Travel receipt · Lisbon", "09:14"))
        add(Triple("Hotel Sol", "Check-in instructions", "Yesterday"))
    }
    RefreshInbox(
        unread = if (stage == 4) 3 else 2,
        messages = messages,
        refreshing = stage == 1 || stage == 3,
        error = if (stage == 2) "Couldn’t sync inbox" else null,
        lastSync = if (stage == 4) "Updated just now" else "Showing saved messages",
        onRetry = advance,
    )
}

@Composable
internal fun UploadReportSample(step: Int) {
    // A new upload starts at zero, without animating the old one backwards.
    key(step / 5) {
        UploadReport("Quarterly report.pdf", (step % 5) / 4f)
    }
}
