package com.singleoriginapps.animatables.catalog.model

internal val demos = listOf(
    Demo("AiConversation", "AI Conversation", "Follow a question through a streamed answer and a follow-up.", Collection.Recipes, "AiConversation"),
    Demo("VoiceAssistant", "Voice Assistant", "Follow a voice command from listening to a word-by-word response.", Collection.Recipes, "VoiceAssistant"),
    Demo("SaveDraft", "Save Draft", "Save a draft, recover from a connection failure and confirm success.", Collection.Recipes, "SaveDraft"),
    Demo("StreamSummary", "Stream Summary", "Stream a travel summary with inline emphasis and a loading indicator.", Collection.Recipes, "StreamSummary"),
    Demo("VoiceNote", "Voice Note", "Simulate a recording session with an audio meter, timer and pause state.", Collection.Recipes, "VoiceNote"),
    Demo("AccountOverview", "Account Overview", "Update a balance alongside the number of pending transfers.", Collection.Recipes, "AccountOverview"),
    Demo("RefreshInbox", "Refresh Inbox", "Keep cached messages visible through refresh, failure and retry.", Collection.Recipes, "RefreshInbox"),
    Demo("UploadReport", "Upload Report", "Show progress and completion for a file upload.", Collection.Recipes, "UploadReport"),
    Demo("FadeOverflowText", "Fade Overflow Text", "Fade the last visible line only when the label overflows.", Collection.Text, "FadeOverflowText"),
    Demo("AnimatedFraction", "Animated Fraction", "Roll each side of a fraction independently as counts change.", Collection.Numbers, "AnimatedFraction"),
    Demo("WarningMark", "Warning Mark", "Draw a warning with a rounded stem and a finishing dot.", Collection.Feedback, "WarningMark"),
    Demo("StatusCheck", "Status Check", "Change between success, warning and error in one stationary circle.", Collection.Feedback, "StatusCheck"),
    Demo("Shake", "Shake", "Shake a validation message and highlight it on each attempt.", Collection.Feedback, "Shake"),
    Demo("TaskTimeline", "Task Timeline", "Follow an export through failure and recovery.", Collection.Feedback, "TaskTimeline"),
    Demo("LiveCaptionText", "Live Caption Text", "Highlight the current spoken word.", Collection.Text, "LiveCaptionText"),
    Demo(
        "TextHighlight",
        "Text Highlight",
        "Sweep a marker highlight behind target words or ranges.",
        Collection.Text,
        "TextHighlight"
    ),
    Demo(
        "AnimatedCurrency",
        "Animated Currency",
        "Format and roll exact minor-unit amounts without float drift.",
        Collection.Numbers,
        "AnimatedCurrency"
    ),
    Demo(
        "AnimatedDelta",
        "Animated Delta",
        "Show positive, negative and neutral change with icon and color.",
        Collection.Numbers,
        "AnimatedDelta"
    ),
    Demo(
        "AnimatedSparkline",
        "Animated Sparkline",
        "Reveal and morph a compact trend line from caller samples.",
        Collection.Numbers,
        "AnimatedSparkline"
    ),
    Demo("PlaybackWaveform", "Playback Waveform", "Drag to seek within the sample.", Collection.Audio, "PlaybackWaveform"),
    Demo(
        "AnimatedStepIndicator",
        "Animated Step Indicator",
        "Track a position in a short sequence.",
        Collection.Layout,
        "AnimatedStepIndicator"
    ),
    Demo(
        "AnimatedPageIndicator",
        "Animated Page Indicator",
        "Track a position in a short sequence.",
        Collection.Layout,
        "AnimatedPageIndicator"
    ),
    Demo(
        "AnimatedNumber",
        "Animated Number",
        "Interpolate a metric between updates.",
        Collection.Numbers,
        "AnimatedNumber"
    ),
    Demo(
        "AnimatedTimer",
        "Animated Timer",
        "Roll through a minute boundary.",
        Collection.Numbers,
        "AnimatedTimer"
    ),
    Demo(
        "StaggeredContent",
        "Staggered Content",
        "Reveal an itinerary and hide it in reverse order.",
        Collection.Layout,
        "StaggeredContent"
    ),
    Demo(
        "ExpandableText",
        "Expandable Text",
        "Reveal the rest of a short note.",
        Collection.Text,
        "ExpandableText"
    ),
    Demo(
        "RotatingText",
        "Rotating Text",
        "Cycle through three short prompts.",
        Collection.Text,
        "RotatingText"
    ),
    Demo(
        "SkeletonGroup",
        "Skeleton Group",
        "A profile placeholder with a shared rhythm.",
        Collection.Layout,
        "SkeletonGroup"
    ),
    Demo(
        "Skeleton",
        "Skeleton",
        "Reserve space for a short title.",
        Collection.Layout,
        "Skeleton"
    ),
    Demo(
        "LoadingDots",
        "Loading Dots",
        "Three dots signal pending work.",
        Collection.Feedback,
        "LoadingDots"
    ),
    Demo(
        "ErrorMark",
        "Error Mark",
        "Draw the failure mark again.",
        Collection.Feedback,
        "ErrorMark"
    ),
    Demo(
        "async-action",
        "Action feedback",
        "Save, working, success and retry in one stable control.",
        Collection.Feedback,
        "AsyncActionButton"
    ),
    Demo(
        "refresh",
        "Refresh and recover",
        "Refresh saved places, simulate being offline, then retry without losing your selection.",
        Collection.Layout,
        "RefreshableContent"
    ),
    Demo(
        "waveform",
        "Audio waveform",
        "Anchored energy bands respond to speech attacks and pauses.",
        Collection.Audio,
        "AudioWaveform"
    ),
    Demo(
        "audio-icon",
        "Audio level icon",
        "Compact audio activity inside an existing control.",
        Collection.Audio,
        "AudioLevelIcon"
    ),
    Demo(
        "audio-ring",
        "Recording activity ring",
        "A reactive halo keeps the recording button in place.",
        Collection.Audio,
        "AudioActivityRing"
    ),
    Demo(
        "number",
        "Number pop-in",
        "Changed digits roll in stable place-value columns.",
        Collection.Numbers,
        "NumberPopIn"
    ),
    Demo(
        "text-swap",
        "Text states swap",
        "An outgoing blur hands over to a rising new label.",
        Collection.Text,
        "TextStateSwap"
    ),
    Demo(
        "icon",
        "Icon swap",
        "Two icons scale and resolve around a shared centre.",
        Collection.Feedback,
        "IconSwap"
    ),
    Demo(
        "success",
        "Success check",
        "A rising fade and focus resolve, followed by a drawn check.",
        Collection.Feedback,
        "SuccessCheck"
    ),
    Demo(
        "spinner",
        "Completion spinner",
        "Material progress becomes a check when the task completes.",
        Collection.Feedback,
        "CompletionSpinner"
    ),
    Demo(
        "reveal",
        "Texts reveal",
        "Lines arrive in a staggered upward sweep.",
        Collection.Text,
        "TextReveal"
    ),
    Demo(
        "shimmer",
        "Shimmer text",
        "A narrow highlight travels through the letterforms.",
        Collection.Text,
        "ShimmerText"
    ),
    Demo(
        "thinking",
        "Thinking states",
        "Shimmering activity labels change with the task.",
        Collection.Text,
        "ThinkingStates"
    ),
    Demo(
        "reasoning",
        "Reasoning stream",
        "Recent activity moves through a fading viewport.",
        Collection.Text,
        "ReasoningStream"
    ),
    Demo(
        "streaming",
        "Streaming text",
        "New words resolve while earlier words stay still.",
        Collection.Text,
        "StreamingText"
    ),
    Demo(
        "01",
        "Room to unfold",
        "Expansion that keeps its place.",
        Collection.Layout,
        "ExpandableCard"
    ),
    Demo(
        "02",
        "A change in status",
        "Short labels hand off without losing their place.",
        Collection.Feedback,
        "AnimatedStatusText"
    ),
    Demo(
        "03",
        "Little things add up",
        "Counts roll as the badge grows and shrinks.",
        Collection.Numbers,
        "AnimatedCountBadge"
    ),
    Demo(
        "04",
        "Worth the wait",
        "A structural placeholder, then the content.",
        Collection.Layout,
        "LoadingContent"
    ),
    Demo(
        "06",
        "One place, new content",
        "Related states share a single surface.",
        Collection.Layout,
        "MotionContent"
    ),
)

internal fun apiSnippetFor(
    id: String,
    wavy: Boolean = false,
    determinate: Boolean = true,
    customIcon: Boolean = false,
): String = recipeCode[id] ?: when (id) {
    "FadeOverflowText" -> "FadeOverflowText(title, Modifier.width(216.dp))"
    "AnimatedFraction" -> "AnimatedFraction(done, total, label = \"\$done of \$total tasks\")"
    "WarningMark" -> "WarningMark(label = \"Check details\", replayKey = attempt)"
    "StatusCheck" -> "StatusCheck(status, label = outcomeLabel)"
    "Shake" -> "Shake(attempt) {\n    Text(message, Modifier.highlightOnChange(attempt).padding(8.dp))\n}"
    "TaskTimeline" -> "TaskTimeline(tasks, taskKey = { it.name })"
    "LiveCaptionText" -> "LiveCaptionText(caption, spokenRange)"
    "TextHighlight" -> "TextHighlight(text = sentence, highlight = query)"
    "AnimatedCurrency" -> "AnimatedCurrency(minorUnits = 125050L, format = CurrencyFormat())"
    "AnimatedDelta" -> "AnimatedDelta(\n  text = \"4.2%\", direction = DeltaDirection.Positive,\n  prefix = \"+\", contentDescription = \"Up 4.2 percent\",\n)"
    "AnimatedSparkline" -> "AnimatedSparkline(\n  values = samples,\n  contentDescription = \"7-day trend, up 12 percent\",\n)"
    "PlaybackWaveform" -> "PlaybackWaveform(peaks, position, { position = it })"
    "AnimatedStepIndicator" -> "AnimatedStepIndicator(current = index, count = 5, label = positionLabel)"
    "AnimatedPageIndicator" -> "AnimatedPageIndicator(current = index, count = 5, label = positionLabel)"
    "AnimatedNumber" -> "AnimatedNumber(value = score)"
    "AnimatedTimer" -> "AnimatedTimer(seconds = elapsedSeconds)"
    "StaggeredContent" -> "StaggeredContent(count = stops.size, visible = expanded, staggerMillis = 75, animateExit = true) { index ->\n    Text(stops[index])\n}"
    "ExpandableText" -> "ExpandableText(note, expanded, { expanded = it })"
    "RotatingText" -> "RotatingText(listOf(\"Explore\", \"Create\", \"Share\"), index)"
    "SkeletonGroup" -> "SkeletonGroup {\n    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {\n        Skeleton(Modifier.width(180.dp))\n        Skeleton(Modifier.width(112.dp))\n    }\n}"
    "Skeleton" -> "Skeleton(Modifier.width(180.dp))"
    "LoadingDots" -> "LoadingDots(active = loading)"
    "ErrorMark" -> "ErrorMark(replayKey = attempt)"
    "async-action" -> "AsyncActionButton(\n  state = saveState, onClick = ::save,\n  widthPolicy = ActionButtonWidth.WidestLabel,\n  label = \"Save\", workingLabel = \"Saving\",\n  successLabel = \"Saved\", errorLabel = \"Retry\",\n)"
    "refresh" -> "RefreshableContent(\n  hasContent = items.isNotEmpty(), loading = loading,\n  error = error, onRetry = ::refresh,\n  placeholder = { Skeleton() }, empty = { EmptyState() },\n) { Collection(items) }"
    "waveform" -> "AudioWaveform(levels = sampledLevels, active = recording,\n  label = \"Recording\")"
    "audio-icon" -> "AudioLevelIcon(level = audioLevel, active = recording,\n  label = \"Recording\")"
    "audio-ring" -> "AudioActivityRing(level = audioLevel, active = recording) {\n  IconButton(onClick = ::toggleRecording) { MicIcon() }\n}"
    "number" -> "NumberPopIn(value = formattedValue,\n  replayKey = replay)"
    "text-swap" -> "TextStateSwap(text = status)"
    "icon" -> "IconSwap(targetState = expanded) {\n  state -> IconFor(state)\n}"
    "success" -> buildString {
        appendLine("SuccessCheck(")
        appendLine("    complete = saved,")
        appendLine("    replayKey = replay,")
        if (customIcon) appendLine("    successIcon = { Icon(verifiedIcon, null) },")
        append(")")
    }
    "spinner" -> buildString {
        appendLine("CompletionSpinner(")
        if (determinate) appendLine("    progress = { progress },")
        appendLine("    complete = complete,")
        appendLine("    style = CompletionSpinnerStyle." + (if (wavy) "Wavy," else "Standard,"))
        if (customIcon) appendLine("    successIcon = { Icon(verifiedIcon, null) },")
        append(")")
    }
    "reveal" -> "TextReveal(lines = lines,\n  replayKey = replay)"
    "shimmer" -> "ShimmerText(text = status,\n  active = running, replayKey = replay)"
    "thinking" -> "ThinkingStates(text = taskStatus,\n  active = running)"
    "reasoning" -> "ReasoningStream(entries = activityLog,\n  maxVisibleEntries = 2, active = running)"
    "streaming" -> "StreamingText(text = responseSoFar,\n  streamKey = responseId)"
    "01" -> "ExpandableCard(\n  expanded = expanded,\n  onExpandedChange = { expanded = it },\n  title = \"Details\",\n) { Text(\"More to discover\") }"
    "02" -> "AnimatedStatusText(text = status)"
    "03" -> "AnimatedCountBadge(count = unread)"
    "04" -> "LoadingContent(loading = loading,\n  placeholder = { Skeleton() },\n) { Profile() }"
    "06" -> "MotionContent(targetState = selected)\n  { item -> ItemContent(item) }"
    else -> error("Unknown demo: $id")
}
