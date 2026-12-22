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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.gemini.AuthenticationManager
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraSuccess
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.presentation.viewmodel.ApiConfigViewModel

@Composable
fun ApiKeyConfigScreen(
    viewModel: ApiConfigViewModel,
    onKeyChanged: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var inputKey by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AyraBgDeep)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AyraTextPrimary)
            }
            Text("Gemini API Key", style = MaterialTheme.typography.headlineMedium)
        }

        AyraCard {
            Text("Saved Key Status", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.maskedKey, color = if (state.hasKey) AyraAqua else AyraTextSecondary)
        }

        OutlinedTextField(
            value = inputKey,
            onValueChange = { inputKey = it },
            label = { Text("Enter / Update Gemini API Key") },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle visibility")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    viewModel.saveKey(inputKey) {
                        inputKey = ""
                        onKeyChanged()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AyraIris),
                modifier = Modifier.weight(1f)
            ) { Text("Save Key") }

            OutlinedButton(
                onClick = { viewModel.deleteKey(onKeyChanged) },
                enabled = state.hasKey,
                modifier = Modifier.weight(1f)
            ) { Text("Delete Key", color = AyraDanger) }
        }

        Button(
            onClick = { viewModel.testConnection() },
            enabled = state.hasKey && !state.isTesting,
            colors = ButtonDefaults.buttonColors(containerColor = AyraAqua),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isTesting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = AyraBgDeep, strokeWidth = 2.dp)
            } else {
                Text("Test Real API Connection & Verify Models", color = AyraBgDeep)
            }
        }

        if (state.statusMessage.isNotBlank()) {
            AyraCard(
                borderColor = when (state.isSuccess) {
                    true -> AyraSuccess
                    false -> AyraDanger
                    null -> AyraIris
                }
            ) {
                Text(state.statusMessage, color = AyraTextPrimary, style = MaterialTheme.typography.bodyMedium)
            }
        }

        AyraCard {
            Text("Client-Side Security Notice", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(AuthenticationManager.SECURITY_DISCLOSURE, style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
        }
    }
}
