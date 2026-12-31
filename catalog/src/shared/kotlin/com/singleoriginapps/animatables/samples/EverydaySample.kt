package com.singleoriginapps.animatables.samples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.AnimatedNumber
import com.singleoriginapps.animatables.AnimatedPageIndicator
import com.singleoriginapps.animatables.AnimatedStepIndicator
import com.singleoriginapps.animatables.AnimatedTimer
import com.singleoriginapps.animatables.PlaybackWaveform
import com.singleoriginapps.animatables.LiveCaptionText
import com.singleoriginapps.animatables.TaskTimeline
import com.singleoriginapps.animatables.TimelineTask
import com.singleoriginapps.animatables.TaskStatus
import com.singleoriginapps.animatables.ErrorMark
import com.singleoriginapps.animatables.ExpandableText
import com.singleoriginapps.animatables.LoadingDots
import com.singleoriginapps.animatables.RotatingText
import com.singleoriginapps.animatables.Skeleton
import com.singleoriginapps.animatables.SkeletonGroup
import com.singleoriginapps.animatables.StaggeredContent

@Composable
internal fun EverydaySample(id: String, step: Int, replay: Int = 0, count: Int = 5) {
    when (id) {
        "UploadReport" -> UploadReport(step)
        "RefreshInbox" -> RefreshInbox(step)
        "AccountOverview" -> AccountOverview(step)
        "VoiceNote" -> VoiceNote(step)
        "StreamSummary" -> StreamSummary(step)
        "SaveDraft" -> SaveDraft(step)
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
            TaskTimeline(tasks)
        }
        "LiveCaptionText" -> {
            val caption = "Meet me by the river"
            val words = Regex("\\S+").findAll(caption).toList()
            LiveCaptionText(caption, words[step % words.size].range)
        }
        "PlaybackWaveform" -> {
            var position by remember(step) { mutableStateOf((step % 5 + 1) / 5f) }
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
        "RotatingText" -> RotatingText(listOf("Explore", "Create", "Share"), step, style = MaterialTheme.typography.headlineMedium)
        "ExpandableText" -> {
            var expanded by remember(step) { mutableStateOf(step % 2 == 1) }
            ExpandableText(
                "Follow the river past the old mill and cross the footbridge. " +
                    "A narrow path winds through the pines to a quiet overlook above the valley.",
                expanded, { expanded = it }, Modifier.width(280.dp)
            )
        }
        "StaggeredContent" -> StaggeredContent(count = 3, replayKey = step + replay) {
            Text(listOf("09:00   Coffee", "10:30   Museum", "12:00   Lunch")[it], Modifier.padding(4.dp))
        }
        "AnimatedTimer" -> AnimatedTimer(58L + step)
        "AnimatedNumber" -> AnimatedNumber(if (step % 2 == 0) 125f else 840f, style = MaterialTheme.typography.displayMedium)
        "AnimatedPageIndicator" -> AnimatedPageIndicator(step % count, count, "Page ${step % count + 1} of $count")
        "AnimatedStepIndicator" -> AnimatedStepIndicator(step % count, count, "Step ${step % count + 1} of $count")
    }
}

@Composable
internal fun EverydayCard(id: String, action: String) {
    var step by remember(id) { mutableIntStateOf(0) }
    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        EverydaySample(id, step)
        TextButton(onClick = { step++ }) { Text(action) }
    }
}
