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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.components.AyraStatusPill
import com.ayrashahid.android.presentation.theme.AyraAmber
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraSuccess
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.presentation.viewmodel.SkillsCentreViewModel

@Composable
fun SkillsCentreScreen(viewModel: SkillsCentreViewModel, onBack: () -> Unit) {
    val skills by viewModel.skills.collectAsState()
    val logs by viewModel.logs.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AyraBgDeep)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AyraTextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Skills Centre", style = MaterialTheme.typography.headlineMedium)
                Text("Managed by Python SkillRegistry & ToolRouter", style = MaterialTheme.typography.bodySmall, color = AyraAqua)
            }
            IconButton(onClick = { viewModel.refreshFromPython() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Sync from Python", tint = AyraAqua)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(skills, key = { it.skillId }) { s ->
                val riskColor = when (s.riskLevel.lowercase()) {
                    "high" -> AyraDanger
                    "medium" -> AyraAmber
                    else -> AyraSuccess
                }
                AyraCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(s.description, style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
                        }
                        Switch(checked = s.enabled, onCheckedChange = { viewModel.toggleSkill(s.skillId, it) })
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AyraStatusPill("RISK: ${s.riskLevel.uppercase()}", riskColor)
                        if (s.requiresConfirmation) AyraStatusPill("CONFIRM REQUIRED", AyraAmber)
                    }
                }
            }

            if (logs.isNotEmpty()) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("RECENT EXECUTION LOGS", style = MaterialTheme.typography.labelMedium, color = AyraAqua)
                        TextButton(onClick = { viewModel.clearLogs() }) { Text("Clear", color = AyraDanger) }
                    }
                }
                items(logs.take(15), key = { it.id }) { l ->
                    AyraCard {
                        Text("${l.skillId} · ${l.status.uppercase()}", style = MaterialTheme.typography.labelMedium, color = if (l.status == "success") AyraSuccess else AyraDanger)
                        Text(l.detail, style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
                    }
                }
            }
        }
    }
}
