package com.ayrashahid.android.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.components.AyraStatusPill
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgCard
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.presentation.viewmodel.MemoryCentreViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val categories = listOf("All", "Preferences", "Projects", "Instructions", "Important Facts", "Decisions", "Tasks")

@Composable
fun MemoryCentreScreen(viewModel: MemoryCentreViewModel, onBack: () -> Unit) {
    val allMemories by viewModel.memories.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("All") }
    var showAdd by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val filtered = remember(allMemories, query, selectedCat) {
        allMemories.filter { m ->
            val catOk = selectedCat == "All" || m.category.equals(selectedCat, ignoreCase = true)
            val qOk = query.isBlank() || m.content.contains(query, ignoreCase = true) || m.keywordsCsv.contains(query, ignoreCase = true)
            catOk && qOk
        }
    }

    if (showAdd) {
        var newContent by remember { mutableStateOf("") }
        var newCat by remember { mutableStateOf("Preferences") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = AyraBgCard,
            title = { Text("Add Offline Memory", color = AyraTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newCat, onValueChange = { newCat = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = newContent, onValueChange = { newContent = it }, label = { Text("Memory Content") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addMemory(newCat, newContent)
                    showAdd = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = AyraBgCard,
            title = { Text("Clear All Memories?", color = AyraDanger) },
            text = { Text("This permanently deletes all ${allMemories.size} local Room memory entries.", color = AyraTextSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearAll(); showClearConfirm = false }) { Text("Clear All", color = AyraDanger) }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = AyraBgDeep,
        floatingActionButton = {
            FloatingActionButton(containerColor = AyraAqua, onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add memory", tint = AyraBgDeep)
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AyraTextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Memory Centre", style = MaterialTheme.typography.headlineMedium)
                    Text("100% offline Room storage · ${allMemories.size} items", style = MaterialTheme.typography.bodySmall, color = AyraAqua)
                }
                IconButton(onClick = { showClearConfirm = true }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear all", tint = AyraDanger)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Auto-extract memories (Python)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = settings.autoExtractMemory, onCheckedChange = { viewModel.setAutoExtract(it) })
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search offline memories...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                items(categories) { c ->
                    FilterChip(selected = selectedCat == c, onClick = { selectedCat = c }, label = { Text(c) })
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { m ->
                    AyraCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            AyraStatusPill(m.category, AyraIris)
                            IconButton(onClick = { viewModel.deleteMemory(m) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = AyraDanger)
                            }
                        }
                        Text(m.content, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Saved ${fmt.format(Date(m.createdAt))} · ${m.source}", style = MaterialTheme.typography.labelMedium, color = AyraTextSecondary)
                    }
                }
            }
        }
    }
}
