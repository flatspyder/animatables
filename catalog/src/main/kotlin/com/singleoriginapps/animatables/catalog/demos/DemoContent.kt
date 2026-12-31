package com.singleoriginapps.animatables.catalog.demos

import androidx.compose.runtime.Composable
import com.singleoriginapps.animatables.samples.EverydayCard

@Composable
internal fun DemoContent(
    id: String,
    spinnerStep: Int = 0,
    spinnerWavy: Boolean = false,
    spinnerDeterminate: Boolean = true,
    customSuccessIcon: Boolean = false,
) {
    when (id) {
        "UploadReport" -> EverydayCard(id, "Advance upload")
        "RefreshInbox" -> EverydayCard(id, "Next sync state")
        "AccountOverview" -> EverydayCard(id, "Update account")
        "VoiceNote" -> EverydayCard(id, "Advance recording")
        "StreamSummary" -> EverydayCard(id, "Append text")
        "SaveDraft" -> EverydayCard(id, "Next state")
        "TaskTimeline" -> EverydayCard(id, "Next stage")
        "LiveCaptionText" -> EverydayCard(id, "Next word")
        "PlaybackWaveform" -> EverydayCard(id, "Seek forward")
        "AnimatedStepIndicator" -> EverydayCard(id, "Next step")
        "AnimatedPageIndicator" -> EverydayCard(id, "Next page")
        "AnimatedNumber" -> EverydayCard(id, "Change value")
        "AnimatedTimer" -> EverydayCard(id, "Advance second")
        "StaggeredContent" -> EverydayCard(id, "Replay entrance")
        "ExpandableText" -> EverydayCard(id, "Toggle paragraph")
        "RotatingText" -> EverydayCard(id, "Next phrase")
        "SkeletonGroup" -> EverydayCard(id, "Toggle pulse")
        "Skeleton" -> EverydayCard(id, "Toggle pulse")
        "LoadingDots" -> EverydayCard(id, "Toggle activity")
        "ErrorMark" -> EverydayCard(id, "Replay error")
        // Feedback
        "async-action" -> AsyncActionDemo()
        "icon" -> IconDemo()
        "success" -> SuccessDemo(customSuccessIcon)
        "02" -> StatusDemo()
        "03" -> BadgeDemo()

        // Text
        "number" -> NumberDemo()
        "text-swap" -> TextSwapDemo()
        "reveal" -> RevealDemo()
        "shimmer" -> ShimmerDemo()

        // Activity
        "thinking" -> ThinkingDemo()
        "reasoning" -> ReasoningDemo()
        "streaming" -> StreamDemo()

        // Loading
        "spinner" -> SpinnerDemo(spinnerStep, spinnerWavy, spinnerDeterminate, customSuccessIcon)
        "refresh" -> RefreshRecoveryDemo()
        "04" -> LoadingDemo()

        // Layout
        "01" -> ExpansionDemo()
        "06" -> ContentDemo()

        // Audio
        "waveform" -> AudioDemo("waveform")
        "audio-icon" -> AudioDemo("icon")
        "audio-ring" -> AudioDemo("ring")

        else -> Unit
    }
}
