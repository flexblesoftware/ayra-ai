package com.ayrashahid.android.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.domain.model.OrbState
import com.ayrashahid.android.presentation.components.ConfirmActionDialog
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgCard
import com.ayrashahid.android.presentation.theme.AyraBgCardAlt
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraBorder
import com.ayrashahid.android.presentation.theme.AyraDanger
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraTextMuted
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.presentation.viewmodel.MainSessionController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConversationScreen(
    controller: MainSessionController,
    onBack: () -> Unit
) {
    val state by controller.uiState.collectAsState()
    val messages by controller.messages.collectAsState()
    val listState = rememberLazyListState()
    var text by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    state.pendingConfirmation?.let { req ->
        ConfirmActionDialog(req, { controller.confirmPendingAction() }, { controller.dismissPendingAction() })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AyraBgDeep)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AyraBgCard)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AyraTextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(state.activePersona?.name ?: "AYRA", style = MaterialTheme.typography.titleMedium)
                Text(state.agentActivity.ifBlank { state.orbState.label }, style = MaterialTheme.typography.labelMedium, color = AyraAqua)
            }
            if (state.isGenerating || state.orbState == OrbState.SPEAKING) {
                IconButton(onClick = { controller.interruptSpeaking() }) {
                    Icon(Icons.Default.StopCircle, contentDescription = "Interrupt / Stop", tint = AyraDanger)
                }
            }
        }

        if (messages.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Start talking or type a command — Python Brain & Room memory are active.", color = AyraTextSecondary, modifier = Modifier.padding(32.dp))
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(modifier = Modifier.height(6.dp)) }
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    when {
                                        msg.status == "error" -> AyraDanger.copy(alpha = 0.22f)
                                        isUser -> AyraIris.copy(alpha = 0.28f)
                                        else -> AyraBgCardAlt
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(msg.content, style = MaterialTheme.typography.bodyMedium, color = AyraTextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = (if (msg.isVoice) "Voice · " else "") + fmt.format(Date(msg.timestamp)),
                                style = MaterialTheme.typography.labelMedium,
                                color = AyraTextMuted
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(6.dp)) }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AyraBgCard)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Message AYRA...", color = AyraTextSecondary) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AyraIris,
                    unfocusedBorderColor = AyraBorder,
                    focusedTextColor = AyraTextPrimary,
                    unfocusedTextColor = AyraTextPrimary
                )
            )
            IconButton(
                onClick = {
                    val s = text
                    if (s.isNotBlank()) {
                        text = ""
                        controller.sendUserText(s)
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = AyraAqua)
            }
        }
    }
}
