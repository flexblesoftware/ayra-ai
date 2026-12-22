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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.domain.model.ModelVerificationStatus
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.components.AyraStatusPill
import com.ayrashahid.android.presentation.theme.AyraAmber
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraSuccess
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.presentation.viewmodel.ModelManagerViewModel

@Composable
fun ModelManagerScreen(
    viewModel: ModelManagerViewModel,
    onSelectionChanged: () -> Unit,
    onBack: () -> Unit
) {
    val models by viewModel.models.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val status by viewModel.status.collectAsState()
    val busy by viewModel.isBusy.collectAsState()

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
            Text("Model & Voice Manager", style = MaterialTheme.typography.headlineMedium)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { viewModel.verifyAll() },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = AyraIris),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "Checking /v1beta/models..." else "Verify Models Live") }

        Spacer(modifier = Modifier.height(6.dp))
        Text(status, style = MaterialTheme.typography.bodySmall, color = AyraAqua)

        Spacer(modifier = Modifier.height(10.dp))
        Text("Voice Selection (preview timbre; gender not assumed from name)", style = MaterialTheme.typography.labelMedium, color = AyraTextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            items(viewModel.voices) { v ->
                FilterChip(
                    selected = settings.selectedVoice == v.name,
                    onClick = {
                        viewModel.selectVoice(v.name)
                        onSelectionChanged()
                    },
                    label = { Text(v.name) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(models, key = { it.id }) { m ->
                val isSelected = settings.selectedModelId == m.id
                val color = when (m.status) {
                    ModelVerificationStatus.VERIFIED_BIDI.name -> AyraSuccess
                    ModelVerificationStatus.VERIFIED_REST.name -> AyraAqua
                    ModelVerificationStatus.UNVERIFIED.name -> AyraAmber
                    else -> AyraDanger
                }
                AyraCard(
                    borderColor = if (isSelected) AyraIris else color.copy(alpha = 0.4f),
                    modifier = Modifier.clickable {
                        viewModel.selectModel(m.id)
                        onSelectionChanged()
                    }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(m.id, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (isSelected) AyraStatusPill("ACTIVE", AyraIris)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    AyraStatusPill(
                        text = runCatching { ModelVerificationStatus.valueOf(m.status).label }.getOrDefault(m.status),
                        dotColor = color
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(m.description, style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(m.diagnosticMessage, style = MaterialTheme.typography.labelMedium, color = AyraTextSecondary)
                }
            }
        }
    }
}
