package com.singleoriginapps.animatables

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Initial loading, empty/error recovery and refresh feedback that retains existing content.
 *
 * [hasContent] describes usable caller-owned data, independently of [loading] and [error]. When
 * true, [content] stays in the same composition while refresh starts, fails or retries, preserving
 * its local state, scroll and focus. Keep the previous data in the caller until a replacement is
 * available. A loading notice takes precedence over an old error during retry. Set error to null
 * after recovery; this component neither caches data nor clears errors automatically.
 *
 * Without content, [LoadingContent]'s delayed static [placeholder] and minimum visible hold apply.
 * After loading, display [empty] or the localized [error] in a tonal Material banner with an
 * optional inline retry button. Existing content receives a compact inline status or recovery
 * banner above [content]; it is never replaced by a refresh skeleton, and occupies no vertical
 * space when idle. [onRetry] owns retry work. Localize all labels and error strings for the host
 * app. Fast theme motion hands off the notice; disabled motion retains all text/actions with a
 * static partial refresh indicator.
 */
@Composable
public fun RefreshableContent(
    hasContent: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
    error: String? = null,
    onRetry: (() -> Unit)? = null,
    loadingLabel: String = "Loading",
    refreshingLabel: String = "Refreshing",
    retryLabel: String = "Retry",
    placeholder: @Composable () -> Unit,
    empty: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    LoadingContent(
        loading = loading && !hasContent,
        modifier = modifier,
        loadingDescription = loadingLabel,
        placeholder = placeholder,
    ) {
        Column(Modifier.fillMaxWidth()) {
            // Place notices before content so a full-height scrolling body cannot hide recovery.
            if (hasContent) {
                MotionContent(
                    targetState = if (loading) RefreshNotice.Loading else error?.let(RefreshNotice::Error),
                    modifier = Modifier.fillMaxWidth(),
                ) { notice ->
                    when (notice) {
                        RefreshNotice.Loading -> RefreshingNotice(
                            label = refreshingLabel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                        )

                        is RefreshNotice.Error -> RecoveryNotice(
                            message = notice.message,
                            retryLabel = retryLabel,
                            onRetry = if (!loading && error != null) onRetry else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                        )

                        null -> Unit
                    }
                }
            }
            // Keep this branch independent of refresh/error so nested state and focus survive.
            if (hasContent) content()
            else if (loading) Text(loadingLabel, style = MaterialTheme.typography.bodyMedium)
            else if (error != null) RecoveryNotice(error, retryLabel, onRetry)
            else empty()
        }
    }
}

private sealed interface RefreshNotice {
    data object Loading : RefreshNotice
    data class Error(val message: String) : RefreshNotice
}

@Composable
private fun RefreshingNotice(
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        },
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
            val indicator = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {}
            val trackColor = colors.primary.copy(alpha = 0.16f)
            if (rememberMotionEnabled()) {
                LinearProgressIndicator(
                    modifier = indicator,
                    color = colors.primary,
                    trackColor = trackColor,
                )
            } else {
                LinearProgressIndicator(
                    progress = { .25f },
                    modifier = indicator,
                    color = colors.primary,
                    trackColor = trackColor,
                )
            }
        }
    }
}

@Composable
private fun RecoveryNotice(
    message: String,
    retryLabel: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.24f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 14.dp,
                    end = if (onRetry != null) 6.dp else 14.dp,
                    top = if (onRetry != null) 6.dp else 12.dp,
                    bottom = if (onRetry != null) 6.dp else 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = MaterialSymbols.Error,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.onErrorContainer,
            )
            Text(
                text = message,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onErrorContainer,
            )
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = colors.onErrorContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(retryLabel)
                }
            }
        }
    }
}
