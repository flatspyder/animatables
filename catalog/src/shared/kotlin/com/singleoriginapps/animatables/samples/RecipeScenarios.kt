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

@Composable
internal fun AiConversationSample(step: Int) {
    val stage = step % 4
    val outbound = step / 4 % 2 == 0
    val answer = if (outbound) {
        "Take the 09:30 express. You’ll reach Porto at 12:20."
    } else {
        "There’s a 17:45 return train. It arrives in Lisbon at 20:35."
    }
    val end = when (stage) {
        0 -> 0
        1 -> answer.indexOf('.') + 1
        2 -> answer.lastIndexOf(' ')
        else -> answer.length
    }
    AiConversation(
        prompt = if (outbound) "When can I get to Porto?" else "And the return trip?",
        reply = answer.take(end),
        turnId = step / 4L,
        complete = stage == 3,
        waitingLabel = if (outbound) "Checking departures" else "Checking return trains",
        reservedReply = answer,
    )
}

@Composable
internal fun VoiceAssistantSample(step: Int) {
    val stage = step % 7
    val reply = "Alarm set for seven"
    val speaking = stage in 2..5
    VoiceAssistant(
        status = when (stage) {
            0 -> "Listening"
            1 -> "Setting alarm"
            6 -> "Done"
            else -> "Speaking"
        },
        caption = if (stage < 2) "Wake me at seven" else reply,
        spokenWord = if (speaking) Regex("\\S+").findAll(reply).elementAt(stage - 2).range else null,
        level = listOf(.68f, 0f, .82f, .54f, .28f, .94f, 0f)[stage],
        audioActive = stage == 0 || speaking,
        processing = stage == 1,
    )
}
