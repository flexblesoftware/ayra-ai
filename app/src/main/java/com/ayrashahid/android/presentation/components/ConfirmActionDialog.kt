package com.ayrashahid.android.presentation.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.ayrashahid.android.domain.model.NativeActionRequestDto
import com.ayrashahid.android.presentation.theme.AyraAmber
import com.ayrashahid.android.presentation.theme.AyraBgCard
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraTextPrimary
import com.ayrashahid.android.presentation.theme.AyraTextSecondary

@Composable
fun ConfirmActionDialog(
    action: NativeActionRequestDto,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AyraBgCard,
        title = {
            Text(
                text = "Confirm Action (${action.riskLevel.uppercase()} Risk)",
                color = if (action.riskLevel.equals("high", true)) AyraAmber else AyraTextPrimary
            )
        },
        text = {
            Text(
                text = action.confirmationPrompt.ifBlank { "Allow AYRA to run ${action.action}?" },
                color = AyraTextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = AyraIris)
            ) {
                Text("Allow")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AyraTextSecondary)
            }
        }
    )
}
