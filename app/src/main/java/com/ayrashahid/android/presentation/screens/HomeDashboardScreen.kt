package com.ayrashahid.android.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Woman
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ayrashahid.android.domain.model.OrbState
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.components.AyraOrb
import com.ayrashahid.android.presentation.components.AyraStatusPill
import com.ayrashahid.android.presentation.components.ConfirmActionDialog
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgCard
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraBorder
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraRose
import com.ayrashahid.android.presentation.theme.AyraSuccess
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.presentation.viewmodel.MainSessionController

@Composable
fun HomeDashboardScreen(
    controller: MainSessionController,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPersonas: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSkills: () -> Unit
) {
    val context = LocalContext.current
    val state by controller.uiState.collectAsState()
    val amp by controller.orbAmplitude.collectAsState()
    var inputText by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.RECORD_AUDIO] == true) {
            controller.toggleVoiceSession()
        }
    }

    fun onOrbOrMicTapped() {
        if (state.isLiveSessionActive) {
            controller.toggleVoiceSession()
            return
        }
        val needs = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needs.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needs.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needs.isNotEmpty()) permLauncher.launch(needs.toTypedArray()) else controller.toggleVoiceSession()
    }

    state.pendingConfirmation?.let { req ->
        ConfirmActionDialog(
            action = req,
            onConfirm = { controller.confirmPendingAction() },
            onDismiss = { controller.dismissPendingAction() }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AyraBgDeep, AyraIris.copy(alpha = 0.08f), AyraBgDeep)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("AYRA AI", style = MaterialTheme.typography.headlineMedium)
                Text(state.activePersona?.name ?: "Ayra — Friendly", style = MaterialTheme.typography.bodySmall, color = AyraAqua)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = AyraTextPrimary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AyraStatusPill(
                text = if (state.hasApiKey) state.activeModelId else "No API Key",
                dotColor = if (state.isLiveSessionActive) AyraSuccess else if (state.hasApiKey) AyraIris else AyraDanger
            )
            AyraStatusPill(
                text = state.orbState.label,
                dotColor = when (state.orbState) {
                    OrbState.ERROR -> AyraDanger
                    OrbState.LISTENING, OrbState.SPEAKING -> AyraAqua
                    else -> AyraRose
                }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        AyraOrb(
            state = state.orbState,
            amplitude = amp,
            size = 240.dp,
            onClick = ::onOrbOrMicTapped
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(state.orbState.subtitle, style = MaterialTheme.typography.bodyMedium, color = AyraTextSecondary)
        if (state.agentActivity.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.agentActivity, style = MaterialTheme.typography.labelMedium, color = AyraAqua)
        } else {
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.statusBanner, style = MaterialTheme.typography.labelMedium, color = AyraTextSecondary)
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask AYRA or run a skill...", color = AyraTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AyraIris,
                    unfocusedBorderColor = AyraBorder,
                    focusedContainerColor = AyraBgCard,
                    unfocusedContainerColor = AyraBgCard,
                    focusedTextColor = AyraTextPrimary,
                    unfocusedTextColor = AyraTextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val toSend = inputText
                    if (toSend.isNotBlank()) {
                        inputText = ""
                        controller.sendUserText(toSend)
                        onOpenChat()
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = AyraAqua)
            }
            IconButton(onClick = ::onOrbOrMicTapped) {
                Icon(
                    if (state.isLiveSessionActive) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Voice toggle",
                    tint = if (state.isLiveSessionActive) AyraDanger else AyraIris
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Chat", Icons.AutoMirrored.Filled.Chat, Modifier.weight(1f), onOpenChat)
            QuickTile("Personas", Icons.Default.Woman, Modifier.weight(1f), onOpenPersonas)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Memory", Icons.Default.Psychology, Modifier.weight(1f), onOpenMemory)
            QuickTile("Skills", Icons.Default.Extension, Modifier.weight(1f), onOpenSkills)
        }
    }
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    AyraCard(modifier = modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = AyraAqua, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}
