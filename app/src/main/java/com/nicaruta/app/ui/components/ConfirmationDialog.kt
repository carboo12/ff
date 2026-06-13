package com.nicaruta.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.nicaruta.app.ui.theme.*

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmButtonColor: Color = NicaNavyPrimary,
    confirmTestTag: String = "confirm_button",
    cancelTestTag: String = "cancel_button"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = title, color = DarkText)
        },
        text = {
            Text(text = message, color = DarkText)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = confirmButtonColor),
                modifier = Modifier.testTag(confirmTestTag)
            ) {
                Text(text = confirmText, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(cancelTestTag)
            ) {
                Text(text = cancelText, color = MutedText)
            }
        },
        containerColor = NicaNavyCard
    )
}
