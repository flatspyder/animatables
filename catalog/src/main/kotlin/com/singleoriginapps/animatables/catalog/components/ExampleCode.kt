package com.singleoriginapps.animatables.catalog.components

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.catalog.model.*

@Composable
internal fun ExampleCode(id: String, wavy: Boolean = false, determinate: Boolean = true, customIcon: Boolean = false) {
    var simulation by rememberSaveable(id) { mutableStateOf(false) }
    var imports by rememberSaveable(id) { mutableStateOf(false) }
    val sample = recipeSimulation[id]
    val code = buildString {
        if (imports) append(recipeImports[id]).append("\n\n")
        append(apiSnippetFor(id, wavy, determinate, customIcon))
        if (simulation && sample != null) append("\n\n").append(sample)
    }
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Use in Compose", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard.setPrimaryClip(ClipData.newPlainText("Kotlin example", code))
                if (Build.VERSION.SDK_INT < 33) {
                    Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Copy code") }
        }
        if (sample != null) {
            Text("Pass in your app’s state. The simulation uses sample data.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(imports, { imports = !imports }, label = { Text("Imports") })
                FilterChip(simulation, { simulation = !simulation }, label = { Text("Simulation") })
            }
        }
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
            SelectionContainer {
                Text(
                    code,
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(16.dp),
                    style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}
