package com.singleoriginapps.animatables.catalog.demos

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.AnimatablesMotion
import com.singleoriginapps.animatables.AnimatedCurrency
import com.singleoriginapps.animatables.AnimatedDelta
import com.singleoriginapps.animatables.AnimatedSparkline
import com.singleoriginapps.animatables.CurrencyFormat
import com.singleoriginapps.animatables.CurrencyNegativeStyle
import com.singleoriginapps.animatables.CurrencySymbolPlacement
import com.singleoriginapps.animatables.DeltaDirection
import com.singleoriginapps.animatables.TextHighlight
import com.singleoriginapps.animatables.catalog.CatalogTheme
import com.singleoriginapps.animatables.catalog.components.DemoActions
import com.singleoriginapps.animatables.catalog.components.DemoColumn

@Composable
internal fun TextHighlightDemo() {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var replay by rememberSaveable { mutableIntStateOf(0) }
    var highlighted by rememberSaveable { mutableStateOf(true) }
    val sentence = "Take the morning express to Kyoto and walk beside the quiet canal."
    val queries = listOf("morning express", "Kyoto", "quiet canal")
    DemoColumn {
        TextHighlight(
            text = sentence,
            highlight = queries[index],
            modifier = Modifier.fillMaxWidth(),
            highlighted = highlighted,
            replayKey = replay,
            style = MaterialTheme.typography.titleMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(highlighted, { highlighted = it })
            Text("Show marker highlight", style = MaterialTheme.typography.labelMedium)
        }
        DemoActions(
            "Next phrase",
            {
                highlighted = true
                index = (index + 1) % queries.size
            },
            {
                highlighted = true
                replay++
            },
        )
    }
}

@Composable
internal fun AnimatedCurrencyDemo() {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var replay by rememberSaveable { mutableIntStateOf(0) }
    var formatIndex by rememberSaveable { mutableIntStateOf(0) }
    val amounts = listOf(124900L, 125050L, -4275L, 1000000L, 0L)
    val formats = listOf(
        "USD ($1,250.50)" to CurrencyFormat(),
        "EUR (1 250,50 €)" to CurrencyFormat(
            symbol = "€",
            symbolPlacement = CurrencySymbolPlacement.Suffix,
            symbolSeparator = "\u00A0",
            decimalSeparator = ',',
            groupingSeparator = '\u202F',
            negativeStyle = CurrencyNegativeStyle.SignBeforeSymbol,
        ),
        "Accounting (($42.75))" to CurrencyFormat(
            negativeStyle = CurrencyNegativeStyle.AccountingParentheses,
        ),
    )
    val (formatLabel, format) = formats[formatIndex]
    DemoColumn {
        AnimatedCurrency(
            minorUnits = amounts[index],
            modifier = Modifier.fillMaxWidth(),
            format = format,
            replayKey = replay,
            style = MaterialTheme.typography.displaySmall,
        )
        Text(formatLabel, style = MaterialTheme.typography.bodySmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilledTonalButton(onClick = { index = (index + 1) % amounts.size }) {
                Text("Change amount")
            }
            OutlinedButton(onClick = { formatIndex = (formatIndex + 1) % formats.size }) {
                Text("Switch locale")
            }
            OutlinedButton(onClick = { replay++ }) {
                Text("Replay")
            }
        }
    }
}

@Composable
internal fun AnimatedDeltaDemo() {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var showContainer by rememberSaveable { mutableStateOf(true) }
    val states = listOf(
        Triple("4.2%", DeltaDirection.Positive, "Up 4.2 percent"),
        Triple("1.8%", DeltaDirection.Negative, "Down 1.8 percent"),
        Triple("0.0%", DeltaDirection.Neutral, "Unchanged at 0.0 percent"),
        Triple("12.6%", DeltaDirection.Positive, "Up 12.6 percent"),
    )
    val (value, direction, description) = states[index]
    val prefix = when (direction) {
        DeltaDirection.Positive -> "+"
        DeltaDirection.Negative -> "−"
        DeltaDirection.Neutral -> null
    }
    DemoColumn {
        AnimatedDelta(
            text = value,
            direction = direction,
            contentDescription = description,
            prefix = prefix,
            showContainer = showContainer,
            style = MaterialTheme.typography.titleMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(showContainer, { showContainer = it })
            Text("Pill container", style = MaterialTheme.typography.labelMedium)
        }
        FilledTonalButton(onClick = { index = (index + 1) % states.size }) {
            Text("Next delta")
        }
    }
}

@Composable
internal fun AnimatedSparklineDemo() {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var replay by rememberSaveable { mutableIntStateOf(0) }
    var showArea by rememberSaveable { mutableStateOf(true) }
    var spring by rememberSaveable { mutableStateOf(true) }
    val series = listOf(
        listOf(12f, 15f, 13f, 19f, 22f, 20f, 28f, 31f) to "7-day activity trending upward",
        listOf(34f, 30f, 31f, 26f, 22f, 24f, 18f, 16f) to "7-day activity trending downward",
        listOf(18f, 21f, 19f, 24f, 20f, 23f, 21f, 22f) to "7-day activity holding steady",
    )
    val (values, description) = series[index]
    DemoColumn {
        AnimatedSparkline(
            values = values,
            contentDescription = description,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            showAreaFill = showArea,
            animationSpec = if (spring) MotionScheme.expressive().defaultSpatialSpec() else tween(650),
            replayKey = replay,
        )
        FlowRow {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(showArea, { showArea = it })
                Text("Area fill", style = MaterialTheme.typography.labelMedium)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(spring, { spring = it })
                Text("Spring motion", style = MaterialTheme.typography.labelMedium)
            }
        }
        DemoActions(
            "Change trend",
            { index = (index + 1) % series.size },
            { replay++ },
        )
    }
}

@Preview(name = "Data Demos", widthDp = 412, heightDp = 900, showBackground = true)
@Composable
private fun DataDemosPreview() {
    CatalogTheme {
        AnimatablesMotion(false) {
            Surface {
                Column(
                    Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    TextHighlightDemo()
                    AnimatedCurrencyDemo()
                    AnimatedDeltaDemo()
                    AnimatedSparklineDemo()
                }
            }
        }
    }
}
