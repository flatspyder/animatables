package com.singleoriginapps.animatables.catalog.demos

import androidx.compose.runtime.Composable
import com.singleoriginapps.animatables.catalog.model.recipeSteps
import com.singleoriginapps.animatables.samples.EverydaySample

@Composable
internal fun DemoContent(
    id: String,
    step: Int,
    onStep: (Int) -> Unit,
    motion: Boolean,
    spinnerWavy: Boolean = false,
    spinnerDeterminate: Boolean = true,
    customSuccessIcon: Boolean = false,
) {
    when (id) {
        "FadeOverflowText" -> EverydaySample(id, step, onStep = onStep)
        "AnimatedFraction" -> EverydaySample(id, step, onStep = onStep)
        "WarningMark" -> EverydaySample(id, step, onStep = onStep)
        "StatusCheck" -> EverydaySample(id, step, onStep = onStep)
        "Shake" -> EverydaySample(id, step, onStep = onStep)
        "AiConversation" -> EverydaySample(id, step, onStep = onStep)
        "VoiceAssistant" -> EverydaySample(id, step, onStep = onStep)
        "UploadReport" -> EverydaySample(id, step, onStep = onStep)
        "RefreshInbox" -> EverydaySample(id, step, onStep = onStep)
        "AccountOverview" -> EverydaySample(id, step, onStep = onStep)
        "VoiceNote" -> EverydaySample(id, step, onStep = onStep)
        "StreamSummary" -> EverydaySample(id, step, onStep = onStep)
        "SaveDraft" -> EverydaySample(id, step, onStep = onStep)
        "TaskTimeline" -> EverydaySample(id, step, onStep = onStep)
        "LiveCaptionText" -> EverydaySample(id, step, onStep = onStep)
        "PlaybackWaveform" -> EverydaySample(id, step, onStep = onStep)
        "AnimatedStepIndicator" -> EverydaySample(id, step, onStep = onStep)
        "AnimatedPageIndicator" -> EverydaySample(id, step, onStep = onStep)
        "AnimatedNumber" -> EverydaySample(id, step, onStep = onStep)
        "AnimatedTimer" -> EverydaySample(id, step, onStep = onStep)
        "StaggeredContent" -> EverydaySample(id, step, onStep = onStep)
        "ExpandableText" -> EverydaySample(id, step, onStep = onStep)
        "RotatingText" -> EverydaySample(id, step, onStep = onStep)
        "SkeletonGroup" -> EverydaySample(id, step, onStep = onStep)
        "Skeleton" -> EverydaySample(id, step, onStep = onStep)
        "LoadingDots" -> EverydaySample(id, step, onStep = onStep)
        "ErrorMark" -> EverydaySample(id, step, onStep = onStep)
        // Feedback
        "async-action" -> AsyncActionDemo()
        "icon" -> IconDemo()
        "success" -> SuccessDemo(customSuccessIcon)
        "02" -> StatusDemo()
        "03" -> BadgeDemo()

        // Text
        "TextHighlight" -> TextHighlightDemo()
        "number" -> NumberDemo()
        "AnimatedCurrency" -> AnimatedCurrencyDemo()
        "AnimatedDelta" -> AnimatedDeltaDemo()
        "AnimatedSparkline" -> AnimatedSparklineDemo()
        "text-swap" -> TextSwapDemo()
        "reveal" -> RevealDemo()
        "shimmer" -> ShimmerDemo()

        // Activity
        "thinking" -> ThinkingDemo()
        "reasoning" -> ReasoningDemo()
        "streaming" -> StreamDemo()

        // Loading
        "spinner" -> SpinnerDemo(step, spinnerWavy, spinnerDeterminate, customSuccessIcon)
        "refresh" -> RefreshRecoveryDemo()
        "04" -> LoadingDemo()

        // Layout
        "01" -> ExpansionDemo()
        "06" -> ContentDemo()

        // Audio
        "waveform" -> AudioDemo("waveform", motion)
        "audio-icon" -> AudioDemo("icon", motion)
        "audio-ring" -> AudioDemo("ring", motion)

        else -> Unit
    }
}


internal fun actionFor(id: String, step: Int): String? {
    recipeSteps[id]?.let { return it[step % it.size] }
    return when (id) {
        "FadeOverflowText" -> "Toggle length"
        "AnimatedFraction" -> "Change fraction"
        "WarningMark" -> "Replay warning"
        "StatusCheck" -> listOf("Show success", "Show warning", "Show error", "Clear outcome")[step % 4]
        "Shake" -> "Reject code"
        "TaskTimeline" -> "Next stage"
        "LiveCaptionText" -> "Next word"
        "PlaybackWaveform" -> "Seek forward"
        "AnimatedStepIndicator" -> "Next step"
        "AnimatedPageIndicator" -> "Next page"
        "AnimatedNumber" -> "Change value"
        "AnimatedTimer" -> "Advance second"
        "StaggeredContent" -> "Toggle itinerary"
        "ExpandableText" -> "Toggle paragraph"
        "RotatingText" -> "Next phrase"
        "SkeletonGroup" -> "Toggle pulse"
        "Skeleton" -> "Toggle pulse"
        "LoadingDots" -> "Toggle activity"
        "ErrorMark" -> "Replay error"
        "spinner" -> "Toggle completion"
        else -> null
    }
}
