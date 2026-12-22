package com.ayrashahid.android.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.core.di.AppContainer
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgCard
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.python_engine.PythonEngineState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenApiKey: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val pyState by container.pythonRuntime.state.collectAsState()
    val memCount by container.memoryRepository.observeCount().collectAsState(initial = 0)
    val scope = rememberCoroutineScope()
    var confirmWipe by remember { mutableStateOf(false) }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            containerColor = AyraBgCard,
            title = { Text("Clear Conversations?", color = AyraDanger) },
            text = { Text("All local conversation history will be permanently deleted.", color = AyraTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { container.conversationRepository.clearAll() }
                    confirmWipe = false
                }) { Text("Delete", color = AyraDanger) }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancel") } }
        )
    }

    val pyText = when (val s = pyState) {
        is PythonEngineState.Ready -> "Running · Python ${s.pythonVersion} (${s.skillsCount} skills)"
        is PythonEngineState.Starting -> "Starting Chaquopy runtime..."
        is PythonEngineState.Failed -> "Error: ${s.errorMessage}"
        PythonEngineState.Uninitialized -> "Not started yet"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AyraBgDeep)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AyraTextPrimary)
            }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        SectionLabel("AI Configuration")
        SettingRow("Gemini API Key", "Android Keystore encrypted key & live test", onOpenApiKey)
        SettingRow("Model & Voice Manager", "Verify requested Live IDs & select voice", onOpenModels)

        SectionLabel("Personality")
        SettingRow("Female Persona Studio", "Manage 8 built-in or custom female personas", onOpenPersonas)

        SectionLabel("Intelligence")
        AyraCard {
            Text("Embedded Python Engine (Chaquopy)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(pyText, style = MaterialTheme.typography.bodySmall, color = AyraAqua)
        }
        SettingRow("Skills Centre", "Enable/disable tools & view execution logs", onOpenSkills)

        SectionLabel("Offline Memory")
        SettingRow("Memory Centre", "$memCount local memory item(s) stored in Room", onOpenMemory)

        SectionLabel("Application")
        SettingRow("Privacy, Permissions & Security", "Local-first policy & Keystore notice", onOpenPrivacy)
        SettingRow("Clear Conversation History", "Delete all chat threads stored locally") { confirmWipe = true }
        AyraCard {
            Text("About AYRA AI", style = MaterialTheme.typography.titleMedium)
            Text("Version 1.0.0 · Package com.ayrashahid.android · MIT License", style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = AyraAqua, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
}

@Composable
private fun SettingRow(title: String, subtitle: String, onClick: () -> Unit) {
    AyraCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AyraTextSecondary)
        }
    }
}
