package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun PengurusLoginDialog(
    isCurrentlyPengurus: Boolean,
    treasurerEmailHint: String,
    onLoginPin: (String) -> Boolean,
    onLoginEmail: (String, String) -> Boolean,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    if (isCurrentlyPengurus) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Mode Pengurus Aktif") },
            text = {
                Text(
                    "Anda saat ini masuk sebagai Pengurus/Bendahara dan dapat menambah, mengubah, menghapus data, menyetujui pinjaman, serta mengekspor laporan.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onLogout()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("logout_pengurus_button")
                ) {
                    Text("Keluar ke Mode Warga")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Tetap Masuk") }
            }
        )
        return
    }

    var usePin by remember { mutableStateOf(true) }
    var pin by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = { Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Masuk Mode Pengurus") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = usePin,
                        onClick = {
                            usePin = true
                            errorMsg = null
                        },
                        label = { Text("PIN Cepat") },
                        modifier = Modifier.weight(1f).testTag("login_tab_pin")
                    )
                    FilterChip(
                        selected = !usePin,
                        onClick = {
                            usePin = false
                            errorMsg = null
                        },
                        label = { Text("Email & Sandi") },
                        modifier = Modifier.weight(1f).testTag("login_tab_email")
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (usePin) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= 8) pin = it.filter { c -> c.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("PIN Bendahara") },
                        placeholder = { Text("Default: 1234") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_input")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "PIN bawaan awal: 1234 (dapat diubah di Pengaturan)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            errorMsg = null
                        },
                        label = { Text("Email Pengurus") },
                        placeholder = { Text(treasurerEmailHint) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMsg = null
                        },
                        label = { Text("Kata Sandi") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Email bawaan: $treasurerEmailHint • Sandi: rt014kas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = if (usePin) {
                        onLoginPin(pin)
                    } else {
                        onLoginEmail(email, password)
                    }
                    if (ok) {
                        onDismiss()
                    } else {
                        errorMsg = if (usePin) "PIN salah. Coba lagi (default: 1234)."
                        else "Email atau kata sandi tidak cocok."
                    }
                },
                modifier = Modifier.testTag("confirm_login_button")
            ) {
                Text("Masuk")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
