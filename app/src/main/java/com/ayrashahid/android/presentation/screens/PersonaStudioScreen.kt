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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.ayrashahid.android.domain.model.PersonaConfig
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.components.AyraStatusPill
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgCard
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraBorder
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.presentation.viewmodel.PersonaStudioViewModel
import java.util.UUID

@Composable
fun PersonaStudioScreen(
    viewModel: PersonaStudioViewModel,
    onPersonaChanged: () -> Unit,
    onBack: () -> Unit
) {
    val personas by viewModel.personas.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var editing by remember { mutableStateOf<PersonaConfig?>(null) }

    editing?.let { current ->
        PersonaEditDialog(
            persona = current,
            onSave = { updated ->
                viewModel.savePersona(updated)
                editing = null
                onPersonaChanged()
            },
            onDismiss = { editing = null }
        )
    }

    Scaffold(
        containerColor = AyraBgDeep,
        floatingActionButton = {
            FloatingActionButton(
                containerColor = AyraIris,
                onClick = {
                    editing = PersonaConfig(
                        id = "custom_${UUID.randomUUID().toString().take(8)}",
                        name = "New Female Persona",
                        description = "Custom female companion persona.",
                        traits = listOf("warm", "helpful", "playful"),
                        behaviorInstructions = "Maintain a warm, supportive female voice in English or Hinglish.",
                        speakingStyle = "Natural female style",
                        isCustom = true,
                        gender = "female"
                    )
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Persona", tint = AyraBgDeep)
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AyraTextPrimary)
                }
                Column {
                    Text("Female Persona Studio", style = MaterialTheme.typography.headlineMedium)
                    Text("Female-only personas · shapes live system instructions", style = MaterialTheme.typography.bodySmall, color = AyraAqua)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(personas, key = { it.id }) { p ->
                    val selected = p.id == settings.selectedPersonaId
                    AyraCard(
                        borderColor = if (selected) AyraIris else AyraBorder,
                        modifier = Modifier.clickable {
                            viewModel.selectPersona(p.id)
                            onPersonaChanged()
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            if (selected) AyraStatusPill("ACTIVE", AyraAqua)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Voice: ${p.voiceName} · Lang: ${p.language} · Style: ${p.responseLength}", style = MaterialTheme.typography.labelMedium, color = AyraIris)
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { editing = p }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit persona", tint = AyraTextSecondary)
                            }
                            IconButton(onClick = { viewModel.duplicate(p) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate persona", tint = AyraTextSecondary)
                            }
                            if (p.isCustom) {
                                IconButton(onClick = { viewModel.deleteCustom(p.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete persona", tint = AyraDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonaEditDialog(
    persona: PersonaConfig,
    onSave: (PersonaConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(persona.name) }
    var instructions by remember { mutableStateOf(persona.behaviorInstructions) }
    var style by remember { mutableStateOf(persona.speakingStyle) }
    var lang by remember { mutableStateOf(persona.language) }
    var voice by remember { mutableStateOf(persona.voiceName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyraBgCard,
        title = { Text("Edit Female Persona", color = AyraTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Behavior Instructions") }, minLines = 2)
                OutlinedTextField(value = style, onValueChange = { style = it }, label = { Text("Speaking Style") }, singleLine = true)
                OutlinedTextField(value = lang, onValueChange = { lang = it }, label = { Text("Language (e.g. en-IN, hi-IN)") }, singleLine = true)
                OutlinedTextField(value = voice, onValueChange = { voice = it }, label = { Text("Voice Name") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(persona.copy(name = name, behaviorInstructions = instructions, speakingStyle = style, language = lang, voiceName = voice, gender = "female"))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
