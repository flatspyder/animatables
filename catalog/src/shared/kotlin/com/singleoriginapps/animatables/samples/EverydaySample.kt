package com.singleoriginapps.animatables.samples

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.*

@Composable
internal fun EverydaySample(id: String, step: Int, replay: Int = 0, count: Int = 5, onStep: (Int) -> Unit) {
    val advance = { onStep(step + 1) }
    when (id) {
        "AiConversation" -> AiConversationSample(step)
        "VoiceAssistant" -> VoiceAssistantSample(step)
        "FadeOverflowText" -> FadeOverflowText(
            if (step % 2 == 0) "Midnight train to the northern coast" else "Midnight train",
            Modifier.width(216.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        "AnimatedFraction" -> {
            val (done, total) = listOf(9 to 12, 10 to 12, 10 to 15, 15 to 15)[step % 4]
            AnimatedFraction(done, total, style = MaterialTheme.typography.displaySmall, label = "$done of $total tasks")
        }
        "WarningMark" -> WarningMark(replayKey = step + replay)
        "StatusCheck" -> {
            val outcome = CheckStatus.entries.getOrNull(step % (CheckStatus.entries.size + 1) - 1)
            StatusCheck(outcome, Modifier.size(64.dp), replayKey = replay)
        }
        "Shake" -> {
            val source = remember { MutableInteractionSource() }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Shake(step) {
                    Text(
                        "Check your code",
                        Modifier.highlightOnChange(step).padding(8.dp),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                FilledTonalButton(onClick = advance, modifier = Modifier.pressScale(source), interactionSource = source) {
                    Text("Try again")
                }
            }
        }
        "UploadReport" -> UploadReportSample(step)
        "RefreshInbox" -> RefreshInboxSample(step, advance)
        "AccountOverview" -> AccountOverviewSample(step)
        "VoiceNote" -> VoiceNoteSample(step)
        "StreamSummary" -> StreamSummarySample(step)
        "SaveDraft" -> SaveDraftSample(step, onStep)
        "TaskTimeline" -> {
            val stage = step % 5
            val tasks = listOf("Prepare report", "Upload files", "Notify team").mapIndexed { i, name ->
                val status = when {
                    stage == 2 && i == 1 -> TaskStatus.Failed
                    i < listOf(0, 1, 1, 2, 3)[stage] -> TaskStatus.Complete
                    (stage < 2 && i == stage) || (stage == 3 && i == 2) -> TaskStatus.Active
                    else -> TaskStatus.Pending
                }
                TimelineTask(name, status, status.name)
            }
            TaskTimeline(tasks, taskKey = { it.name })
        }
        "LiveCaptionText" -> {
            val caption = "Meet me by the river"
            val words = Regex("\\S+").findAll(caption).toList()
            LiveCaptionText(caption, words[step % words.size].range)
        }
        "PlaybackWaveform" -> {
            var position by rememberSaveable(step) { mutableFloatStateOf((step % 5 + 1) / 5f) }
            val peaks = remember { List(128) { SpeechSamples.level(it) } }
            PlaybackWaveform(peaks, position, { position = it })
        }
        "ErrorMark" -> ErrorMark(replayKey = step + replay)
        "LoadingDots" -> LoadingDots(active = step % 2 == 0)
        "Skeleton" -> Skeleton(Modifier.width(180.dp), active = step % 2 == 0)
        "SkeletonGroup" -> SkeletonGroup(active = step % 2 == 0) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Skeleton(Modifier.width(180.dp))
                Skeleton(Modifier.width(112.dp))
            }
        }
        "RotatingText" -> RotatingText(listOf("Explore", "Create", "Share"), step, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium)
        "ExpandableText" -> {
            ExpandableText(
                "Follow the river past the old mill and cross the footbridge. " +
                    "A narrow path winds through the pines to a quiet overlook above the valley.",
                step % 2 == 1, { advance() }, Modifier.width(280.dp)
            )
        }
        "StaggeredContent" -> Column(Modifier.heightIn(min = 148.dp)) {
            val stops = listOf("09:00   Coffee", "10:30   Museum", "12:00   Lunch")
            Text("Saturday in Porto", style = MaterialTheme.typography.titleMedium)
            StaggeredContent(
                count = stops.size,
                visible = step % 2 == 0,
                replayKey = replay,
                staggerMillis = 75,
                animateExit = true,
            ) { Text(stops[it], Modifier.padding(4.dp)) }
        }
        "AnimatedTimer" -> AnimatedTimer(58L + step)
        "AnimatedNumber" -> AnimatedNumber(if (step % 2 == 0) 125f else 840f, style = MaterialTheme.typography.displayMedium)
        "AnimatedPageIndicator" -> AnimatedPageIndicator(step % count, count, "Page ${step % count + 1} of $count")
        "AnimatedStepIndicator" -> AnimatedStepIndicator(step % count, count, "Step ${step % count + 1} of $count")
    }
}
