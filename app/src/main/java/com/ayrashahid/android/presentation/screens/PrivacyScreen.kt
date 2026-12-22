package com.ayrashahid.android.presentation.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.gemini.AuthenticationManager
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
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
            Text("Privacy & Security", style = MaterialTheme.typography.headlineMedium)
        }

        AyraCard {
            Text("Local-First Memory", style = MaterialTheme.typography.titleMedium, color = AyraAqua)
            Spacer(modifier = Modifier.height(6.dp))
            Text("All memories, personas, conversation threads, and skill logs stay inside local Room SQLite storage with Android cloud backup disabled (`allowBackup=false`).", style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
        }

        AyraCard {
            Text("Gemini API Data Handling", style = MaterialTheme.typography.titleMedium, color = AyraAqua)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Cloud voice/chat turns are sent directly from your device to Google's Gemini API using your own API key. AYRA operates no intermediate backend server.", style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
        }

        AyraCard {
            Text("API Key Storage Caveat", style = MaterialTheme.typography.titleMedium, color = AyraAqua)
            Spacer(modifier = Modifier.height(6.dp))
            Text(AuthenticationManager.SECURITY_DISCLOSURE, style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
        }

        Button(
            onClick = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                runCatching { context.startActivity(intent) }
            },
            colors = ButtonDefaults.buttonColors(containerColor = AyraIris),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Manage Android App Permissions") }

        OutlinedButton(
            onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Notification Listener Access (Optional)") }
    }
}
