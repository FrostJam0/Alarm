package com.alarm.app.presentation.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alarm.app.presentation.theme.HairlineBorderActive
import com.alarm.app.presentation.theme.ObsidianSurface
import com.alarm.app.presentation.theme.ObsidianSurfaceElevated

/**
 * Metacognitive confirmation dialog shown when disabling or deleting an enabled alarm
 * inside the backup protection window.
 *
 * The prompt text is rendered inside a standard non-selectable [Text] so it cannot be copied
 * directly from the dialog, and validation is strictly case-sensitive.
 */
@Composable
fun MetacognitiveGuardDialog(
    challenge: PendingGuardChallenge,
    onConfirm: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var typedText by remember(challenge.sentence) { mutableStateOf("") }
    val target = challenge.sentence
    val exactMatch = typedText == target
    val matchedPrefix = typedText.commonPrefixWith(target).length
    val hasDiverged = typedText.isNotEmpty() && !target.startsWith(typedText)
    val progress = (matchedPrefix.toFloat() / target.length.coerceAtLeast(1)).coerceIn(0f, 1f)

    val actionVerb = when (challenge.action) {
        is GuardedAction.ToggleAlarmOff -> "disable this backup alarm"
        is GuardedAction.DeleteAlarm -> "delete this active backup alarm"
        is GuardedAction.ToggleGroupOff -> "disable this group's active backup alarms"
    }

    val contextReason = buildString {
        if (challenge.gapMinutes != null) {
            append("${challenge.gapMinutes} min after ")
            append(challenge.referenceLabel ?: "preceding alarm")
        } else {
            append("Inside backup protection window")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Column {
                Text(
                    text = "Pause & Reflect",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = contextReason,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Type the exact sentence below (case-sensitive) to $actionVerb:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = ObsidianSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineBorderActive),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = target,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (hasDiverged) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = HairlineBorderActive
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    label = { Text("Type sentence exactly") },
                    isError = hasDiverged,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    exactMatch -> "Exact match"
                                    hasDiverged -> "Mismatch — check casing and punctuation"
                                    else -> "Case-sensitive"
                                }
                            )
                            Text("${typedText.length}/${target.length}")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(typedText) },
                enabled = exactMatch
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Keep Alarm On")
            }
        }
    )
}
