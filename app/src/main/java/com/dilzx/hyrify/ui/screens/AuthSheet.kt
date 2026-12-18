package com.dilzx.hyrify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.clayPill
import com.dilzx.hyrify.ui.theme.claySurface

@Composable
fun AuthSheet(
    isLoading: Boolean,
    errorMessage: String?,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (name: String, email: String, password: String) -> Unit,
    onClose: () -> Unit
) {
    val p = LocalClayPalette.current
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }

    val minLengthOk = password.length >= 8
    val confirmOk = !isRegister || (confirmPassword.isNotEmpty() && confirmPassword == password)
    val canSubmit = !isLoading &&
        email.contains("@") &&
        minLengthOk &&
        confirmOk &&
        (!isRegister || (name.isNotBlank() && termsAccepted))

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = p.surface,
        unfocusedContainerColor = p.surface,
        focusedBorderColor = HyrifyPrimary,
        unfocusedBorderColor = p.divider,
        focusedTextColor = p.text,
        unfocusedTextColor = p.text
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = p.text)
            }
            Text(
                text = if (isRegister) "Daftar Akun Hyrify" else "Masuk ke Hyrify",
                style = MaterialTheme.typography.headlineSmall,
                color = p.text
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(false to "Masuk", true to "Daftar").forEach { (reg, label) ->
                val selected = isRegister == reg
                Box(
                    modifier = Modifier
                        .clayPill(isSelected = selected)
                        .clickable { isRegister = reg }
                        .padding(horizontal = 20.dp, vertical = 9.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else p.text)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 22.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isRegister) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama tampilan", color = p.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email", color = p.textSecondary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (min. 8 karakter)", color = p.textSecondary) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Real-time password indicator (PRD §7.4)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (minLengthOk) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (minLengthOk) Color(0xFF2ECC71) else p.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Minimal 8 karakter",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (minLengthOk) Color(0xFF2ECC71) else p.textSecondary
                )
            }

            if (isRegister) {
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Konfirmasi password", color = p.textSecondary) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    isError = confirmPassword.isNotEmpty() && !confirmOk,
                    modifier = Modifier.fillMaxWidth()
                )

                // Unchecked by default per PRD §7.7
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { termsAccepted = !termsAccepted }
                ) {
                    Checkbox(
                        checked = termsAccepted,
                        onCheckedChange = { termsAccepted = it },
                        colors = CheckboxDefaults.colors(checkedColor = HyrifyPrimary)
                    )
                    Text(
                        text = "Saya menyetujui Ketentuan Layanan & Kebijakan Privasi Hyrify.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    if (isRegister) onRegister(name.trim(), email.trim(), password)
                    else onLogin(email.trim(), password)
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = HyrifyPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                } else {
                    Text(if (isRegister) "Buat Akun" else "Masuk")
                }
            }
        }

        Text(
            text = "Login bersifat opsional. Tanpa login, kamu tetap bisa streaming lagu dan menyimpan data secara lokal di perangkat.",
            style = MaterialTheme.typography.bodySmall,
            color = p.textSecondary
        )
    }
}
