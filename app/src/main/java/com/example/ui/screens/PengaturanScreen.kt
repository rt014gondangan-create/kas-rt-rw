package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.ui.KasUiState
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.SubScreenTopBar
import com.example.util.Formatters

@Composable
fun PengaturanScreen(
    uiState: KasUiState,
    onBack: () -> Unit,
    onRequestLogin: () -> Unit,
    onSaveSettings: (
        rtName: String,
        treasurerName: String,
        treasurerEmail: String,
        defaultIuranAmount: Long,
        defaultInterestPercent: Double,
        newPin: String,
        newPassword: String
    ) -> Unit,
    onToggleSimulateOffline: (Boolean) -> Unit,
    onSyncNow: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = uiState.settings
    val isPengurus = s.isPengurusMode

    var rtName by remember(s.rtName) { mutableStateOf(s.rtName) }
    var treasurerName by remember(s.treasurerName) { mutableStateOf(s.treasurerName) }
    var treasurerEmail by remember(s.treasurerEmail) { mutableStateOf(s.treasurerEmail) }
    var iuranStr by remember(s.defaultIuranAmount) { mutableStateOf(s.defaultIuranAmount.toString()) }
    var interestStr by remember(s.defaultLoanInterestPercent) { mutableStateOf(s.defaultLoanInterestPercent.toString()) }
    var newPin by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Pengaturan",
                subtitle = "Profil RT, tarif default & antrean offline",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!isPengurus) {
                item { ReadOnlyNoticeBanner(onLoginClick = onRequestLogin) }
            }

            // Offline & Sync Testing Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Penyimpanan Offline & Sinkronisasi", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Semua catatan disimpan lokal di perangkat (SQLite/Room). Saat offline, input baru diberi penanda \"Menunggu Sinkron\" dan otomatis disinkronkan saat koneksi aktif.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Simulasikan Mode Offline", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Untuk mencoba antrean \"Menunggu Sinkron\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = s.simulateOfflineMode,
                                onCheckedChange = onToggleSimulateOffline,
                                modifier = Modifier.testTag("simulate_offline_switch")
                            )
                        }
                        OutlinedButton(
                            onClick = onSyncNow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudSync, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sinkronkan Sekarang (${uiState.dashboard.pendingSyncCount} pending)")
                        }
                    }
                }
            }

            // RT Profile & Defaults
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Profil & Tarif Default", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = rtName,
                            onValueChange = { rtName = it },
                            label = { Text("Nama RT / RW / Dusun") },
                            enabled = isPengurus,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = treasurerName,
                            onValueChange = { treasurerName = it },
                            label = { Text("Nama Bendahara") },
                            enabled = isPengurus,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = treasurerEmail,
                            onValueChange = { treasurerEmail = it },
                            label = { Text("Email Pengurus") },
                            enabled = isPengurus,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = iuranStr,
                                onValueChange = { iuranStr = Formatters.formatDigitsOnly(it) },
                                label = { Text("Iuran Wajib (Rp)") },
                                enabled = isPengurus,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = interestStr,
                                onValueChange = { interestStr = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Jasa %/bln") },
                                enabled = isPengurus,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (isPengurus) {
                            Spacer(Modifier.height(4.dp))
                            Text("Keamanan Mode Pengurus (opsional)", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { if (it.length <= 8) newPin = it.filter { c -> c.isDigit() } },
                                label = { Text("Ganti PIN Baru (min 4 angka)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("Ganti Sandi Email Baru") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveSettings(
                                        rtName,
                                        treasurerName,
                                        treasurerEmail,
                                        Formatters.parseAmount(iuranStr).coerceAtLeast(0L),
                                        interestStr.toDoubleOrNull() ?: 0.0,
                                        newPin,
                                        newPassword
                                    )
                                    newPin = ""
                                    newPassword = ""
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_settings_button")
                            ) {
                                Icon(Icons.Default.Save, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Simpan Pengaturan")
                            }
                        }
                    }
                }
            }
        }
    }
}
