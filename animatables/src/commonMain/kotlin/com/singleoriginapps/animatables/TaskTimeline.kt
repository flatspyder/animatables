package com.singleoriginapps.animatables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** State of a caller-owned task in a [TaskTimeline]. */
public enum class TaskStatus { Pending, Active, Complete, Failed }

/**
 * A single stage in a [TaskTimeline] with its caller-localized [name], current [status],
 * and caller-localized status [description].
 */
@Immutable
public class TimelineTask(
    public val name: String,
    public val status: TaskStatus,
    public val description: String,
) {
    /** Returns a copy of this task with the specified fields replaced. */
    public fun copy(
        name: String = this.name,
        status: TaskStatus = this.status,
        description: String = this.description,
    ): TimelineTask = TimelineTask(name = name, status = status, description = description)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TimelineTask) return false
        return name == other.name && status == other.status && description == other.description
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + status.hashCode()
        result = 31 * result + description.hashCode()
        return result
    }

    override fun toString(): String =
        "TimelineTask(name=$name, status=$status, description=$description)"
}

/**
 * A compact timeline for the actual stages of a caller-owned task.
 *
 * Pass a short ordered list of [tasks] with localized names and status descriptions. No step
 * advances automatically. Pending stages display the string returned by [stepLabel] for their
 * zero-based index (defaulting to one-based ASCII numerals; supply a localized formatter when
 * needed). By default each row merges its [TimelineTask.name] and [TimelineTask.description]
 * for accessibility services; supply [taskContentDescription] to provide a custom localized
 * announcement that includes step index or status context.
 */
@Composable
public fun TaskTimeline(
    tasks: List<TimelineTask>,
    modifier: Modifier = Modifier,
    stepLabel: (Int) -> String = { (it + 1).toString() },
    taskContentDescription: ((index: Int, task: TimelineTask) -> String)? = null,
) {
    TimelineRows(tasks, modifier, stepLabel, taskContentDescription, null)
}

/**
 * Tracks task identity through insertions and reordering. Use this overload when the list can
 * change shape. Return a unique, stable ID from [taskKey] that stays the same across status
 * changes. The original overload uses the row index for fixed sequences.
 */
@Composable
public fun TaskTimeline(
    tasks: List<TimelineTask>,
    taskKey: (TimelineTask) -> Any,
    modifier: Modifier = Modifier,
    stepLabel: (Int) -> String = { (it + 1).toString() },
    taskContentDescription: ((index: Int, task: TimelineTask) -> String)? = null,
) {
    TimelineRows(tasks, modifier, stepLabel, taskContentDescription, taskKey)
}

@Composable
private fun TimelineRows(
    tasks: List<TimelineTask>,
    modifier: Modifier,
    stepLabel: (Int) -> String,
    taskContentDescription: ((Int, TimelineTask) -> String)?,
    taskKey: ((TimelineTask) -> Any)?,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tasks.forEachIndexed { index, task ->
            key(taskKey?.invoke(task) ?: index) {
                TimelineRow(index, task, stepLabel, taskContentDescription)
            }
        }
    }
}

@Composable
private fun TimelineRow(
    index: Int,
    task: TimelineTask,
    stepLabel: (Int) -> String,
    taskContentDescription: ((Int, TimelineTask) -> String)?,
) {
    val colors = MaterialTheme.colorScheme
    val rowSemantics = if (taskContentDescription != null) {
        Modifier.clearAndSetSemantics {
            contentDescription = taskContentDescription(index, task)
        }
    } else {
        Modifier.semantics(mergeDescendants = true) {}
    }
    Row(
        modifier = rowSemantics,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(32.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            StatusIndicator(
                status = when (task.status) {
                    TaskStatus.Complete -> CheckStatus.Success
                    TaskStatus.Failed -> CheckStatus.Error
                    else -> null
                },
                modifier = Modifier.size(28.dp),
                label = task.description,
            ) { fraction ->
                Box(Modifier.align(Alignment.Center).graphicsLayer { alpha = 1f - fraction() }) {
                    when (task.status) {
                        TaskStatus.Pending -> Text(
                            text = stepLabel(index),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant,
                        )
                        TaskStatus.Active -> LoadingDots(Modifier.width(26.dp), label = null)
                        else -> Unit
                    }
                }
            }
        }
        Column {
            Text(task.name, style = MaterialTheme.typography.titleSmall)
            Text(
                text = task.description,
                style = MaterialTheme.typography.bodySmall,
                color = if (task.status == TaskStatus.Failed) colors.error else colors.onSurfaceVariant,
            )
        }
    }
}
