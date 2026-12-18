package com.dilzx.hyrify.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.LocalClayPalette

/**
 * PRD §7.2: Guest action prompt with honest warning that local data
 * can be lost if the app is uninstalled or app data is cleared.
 */
@Composable
fun GuestLoginPromptDialog(
    actionLabel: String,
    onLogin: () -> Unit,
    onContinueGuest: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalClayPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Simpan ke Akun?",
                style = MaterialTheme.typography.titleMedium,
                color = p.text
            )
        },
        text = {
            Text(
                text = "Data $actionLabel ini akan disimpan di perangkat. Jika aplikasi dihapus atau data aplikasi dibersihkan, data lokal dapat hilang. Login untuk menyinkronkan dan mencadangkan pustaka.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textSecondary
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onContinueGuest) {
                    Text("Jangan Login", color = p.textSecondary)
                }
                Button(
                    onClick = onLogin,
                    colors = ButtonDefaults.buttonColors(containerColor = HyrifyPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Login")
                }
            }
        }
    )
}
