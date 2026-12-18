package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.example.config.Config
import com.example.ui.theme.ClayButton
import com.example.ui.theme.ClayCard
import com.example.ui.theme.ClayChip
import com.example.ui.theme.ClayIconButton
import com.example.ui.theme.HyrifyError
import com.example.ui.theme.HyrifySuccess
import com.example.ui.theme.LocalHyrifyClayPalette
import com.example.ui.theme.hyrifyAtmosphericBackdrop
import com.example.ui.viewmodel.AuthUiState
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    authState: AuthUiState,
    onBack: () -> Unit,
    onLoginEmail: (String, String) -> Unit,
    onRegisterEmail: (String, String, String) -> Unit,
    onRequestOtp: (String) -> Unit,
    onVerifyOtp: (String, String) -> Unit,
    onGoogleToken: (idToken: String, displayName: String, email: String, avatarUrl: String?) -> Unit,
    onGoogleError: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val clay = LocalHyrifyClayPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf("Masuk") } // Masuk, Daftar, OTP
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) } // Mandatory unchecked by default

    LaunchedEffect(authState.pendingOtpEmail) {
        val pending = authState.pendingOtpEmail
        if (!pending.isNullOrBlank()) {
            email = pending
            mode = "OTP"
        }
    }

    val passwordMeetsMinLength = PasswordValidation.hasMinLength(password)
    val emailLooksValid = email.contains("@") && email.contains(".")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .hyrifyAtmosphericBackdrop(clay)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("auth_screen")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ClayIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Akun Hyrify", style = MaterialTheme.typography.headlineSmall, color = clay.textPrimary)
                Text("Opsional — hanya diperlukan untuk sinkronisasi awan", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Masuk", "Daftar", "OTP").forEach { tab ->
                ClayChip(
                    label = tab,
                    selected = mode == tab,
                    onClick = { mode = tab },
                    modifier = Modifier.testTag("auth_mode_${tab.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ClayCard(cornerRadius = 24.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (authState.isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = clay.primary)
                }

                if (mode == "Daftar") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Tampilan") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_name_input")
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input")
                )

                if (mode == "Masuk" || mode == "Daftar") {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Kata Sandi") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Tampilkan sandi"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    // Real-time 8-character password validation indicator turning green
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("password_validation_row")
                    ) {
                        Icon(
                            imageVector = if (passwordMeetsMinLength) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (passwordMeetsMinLength) HyrifySuccess else clay.textSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (passwordMeetsMinLength) {
                                "Minimal 8 karakter terpenuhi (${password.length} karakter)"
                            } else {
                                "Minimal 8 karakter (${password.length}/8)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (passwordMeetsMinLength) HyrifySuccess else clay.textSecondary,
                            fontWeight = if (passwordMeetsMinLength) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                } else {
                    ClayButton(
                        text = if (authState.otpCountdownSec > 0) {
                            "Kirim Ulang OTP (${authState.otpCountdownSec}d)"
                        } else {
                            "Kirim Kode OTP ke Email"
                        },
                        enabled = emailLooksValid && authState.otpCountdownSec == 0 && !authState.isLoading,
                        isSecondary = true,
                        onClick = { onRequestOtp(email) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_request_otp_button")
                    )
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it.take(8) },
                        label = { Text("Kode OTP (6 digit)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_otp_input")
                    )
                }

                // Mandatory unchecked ToS & Privacy checkbox for registration
                if (mode == "Daftar" || (mode == "OTP" && authState.pendingOtpEmail == null)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { termsAccepted = !termsAccepted }
                            .testTag("auth_terms_row")
                    ) {
                        Checkbox(
                            checked = termsAccepted,
                            onCheckedChange = { termsAccepted = it },
                            colors = CheckboxDefaults.colors(checkedColor = clay.primary),
                            modifier = Modifier.testTag("auth_terms_checkbox")
                        )
                        Text(
                            text = "Saya menyetujui Syarat & Ketentuan serta Kebijakan Privasi Hyrify.",
                            style = MaterialTheme.typography.bodySmall,
                            color = clay.textSecondary
                        )
                    }
                }

                authState.error?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = HyrifyError
                    )
                }

                authState.message?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = HyrifySuccess
                    )
                }

                val submitEnabled = when (mode) {
                    "Masuk" -> emailLooksValid && passwordMeetsMinLength && !authState.isLoading
                    "Daftar" -> name.isNotBlank() && emailLooksValid && passwordMeetsMinLength && termsAccepted && !authState.isLoading
                    else -> emailLooksValid && otpCode.length >= 4 && (termsAccepted || authState.pendingOtpEmail != null) && !authState.isLoading
                }

                ClayButton(
                    text = when (mode) {
                        "Masuk" -> "Masuk dengan Email"
                        "Daftar" -> "Daftar Akun"
                        else -> "Verifikasi OTP"
                    },
                    icon = when (mode) {
                        "Masuk" -> Icons.Rounded.Email
                        "Daftar" -> Icons.Rounded.PersonAdd
                        else -> Icons.Rounded.Lock
                    },
                    enabled = submitEnabled,
                    onClick = {
                        when (mode) {
                            "Masuk" -> onLoginEmail(email, password)
                            "Daftar" -> onRegisterEmail(name, email, password)
                            else -> onVerifyOtp(email, otpCode)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_submit_button")
                )

                ClayButton(
                    text = "Lanjutkan dengan Google",
                    leadingContent = { GoogleLogoBadge(modifier = Modifier.size(18.dp)) },
                    isSecondary = true,
                    onClick = {
                        if (Config.GOOGLE_WEB_CLIENT_ID.isBlank()) {
                            onGoogleError("Google Web Client ID belum dikonfigurasi pada build ini. Gunakan Mode Tamu atau Login Email/OTP.")
                        } else {
                            scope.launch {
                                runCatching {
                                    val cm = CredentialManager.create(context)
                                    val googleOption = GetSignInWithGoogleOption.Builder(Config.GOOGLE_WEB_CLIENT_ID).build()
                                    val req = GetCredentialRequest.Builder().addCredentialOption(googleOption).build()
                                    val result = cm.getCredential(context, req)
                                    val cred = GoogleIdTokenCredential.createFrom(result.credential.data)
                                    onGoogleToken(
                                        cred.idToken,
                                        cred.displayName ?: cred.id,
                                        cred.id,
                                        cred.profilePictureUri?.toString()
                                    )
                                }.onFailure { err ->
                                    onGoogleError("Google Sign-In dibatalkan atau gagal: ${err.localizedMessage}")
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_google_button")
                )

                TextButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Tetap Gunakan Mode Tamu")
                }
            }
        }
    }
}

object PasswordValidation {
    fun hasMinLength(password: String): Boolean = password.length >= 8
}

@Composable
private fun GoogleLogoBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.22f
        val r = (size.minDimension - stroke) / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 80f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 100f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -40f,
            sweepAngle = 80f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(cx, cy),
            end = Offset(cx + r, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}
