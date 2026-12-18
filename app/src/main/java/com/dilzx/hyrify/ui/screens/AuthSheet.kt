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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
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

        // Mode switcher pills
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isRegister) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama", color = p.textSecondary) },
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
                label = { Text("Password", color = p.textSecondary) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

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
                enabled = !isLoading && email.isNotBlank() && password.length >= 6 && (!isRegister || name.isNotBlank()),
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
            text = "Login bersifat opsional. Tanpa login, kamu tetap bisa streaming lagu dan memakai mode tamu.",
            style = MaterialTheme.typography.bodySmall,
            color = p.textSecondary
        )
    }
}
