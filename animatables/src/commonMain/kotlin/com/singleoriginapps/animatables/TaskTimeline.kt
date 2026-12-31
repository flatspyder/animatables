package com.singleoriginapps.animatables

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** State of a caller-owned task. */
public enum class TaskStatus { Pending, Active, Complete, Failed }

/** A short task name and its localized status description. */
public data class TimelineTask(val name: String, val status: TaskStatus, val description: String)

/**
 * A compact timeline for the actual stages of a task.
 *
 * Pass a short ordered list with localized descriptions. No step advances automatically.
 */
@Composable
public fun TaskTimeline(tasks: List<TimelineTask>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tasks.forEachIndexed { index, task ->
            Row(Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(32.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                    when (task.status) {
                        TaskStatus.Pending -> Text((index + 1).toString())
                        TaskStatus.Active -> LoadingDots(Modifier.width(26.dp), label = null)
                        TaskStatus.Complete -> SuccessCheck(true, Modifier.size(28.dp))
                        TaskStatus.Failed -> ErrorMark(Modifier.size(28.dp))
                    }
                }
                Column {
                    Text(task.name, style = MaterialTheme.typography.titleSmall)
                    Text(task.description, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
