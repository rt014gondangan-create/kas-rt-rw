package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.ResidentEntity
import com.example.ui.KasUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.LocalKasColors

@Composable
fun DataWargaScreen(
    uiState: KasUiState,
    onBack: () -> Unit,
    onRequestLogin: () -> Unit,
    onSaveResident: (ResidentEntity?, String, String, String, Boolean) -> Unit,
    onDeleteResident: (ResidentEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isPengurus = uiState.settings.isPengurusMode
    val kasColors = LocalKasColors.current

    var editingResident by remember { mutableStateOf<ResidentEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Data Warga",
                subtitle = "${uiState.residents.count { it.isActive }} KK aktif dari ${uiState.residents.size} terdaftar",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (isPengurus) {
                FloatingActionButton(
                    onClick = {
                        editingResident = null
                        showForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_warga_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Warga")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isPengurus) {
                item { ReadOnlyNoticeBanner(onLoginClick = onRequestLogin) }
            }

            if (uiState.residents.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.People,
                        title = "Belum Ada Warga",
                        subtitle = "Tambahkan kepala keluarga RT/RW."
                    )
                }
            } else {
                items(uiState.residents, key = { it.id }) { res ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = res.headName.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.headName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${res.houseBlock} • ${res.whatsapp}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusBadge(
                                    label = if (res.isActive) "Aktif" else "Nonaktif",
                                    containerColor = if (res.isActive) kasColors.incomeContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (res.isActive) kasColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    val normalized = res.whatsapp.filter { it.isDigit() }
                                        .let { if (it.startsWith("0")) "62${it.drop(1)}" else it }
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$normalized"))
                                        )
                                    } catch (_: Exception) {
                                        // No browser/WA handler
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = "Hubungi WhatsApp", tint = kasColors.income)
                            }
                            if (isPengurus) {
                                IconButton(
                                    onClick = {
                                        editingResident = res
                                        showForm = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Ubah data warga")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        val existing = editingResident
        var name by remember { mutableStateOf(existing?.headName ?: "") }
        var block by remember { mutableStateOf(existing?.houseBlock ?: "") }
        var wa by remember { mutableStateOf(existing?.whatsapp ?: "") }
        var active by remember { mutableStateOf(existing?.isActive ?: true) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text(if (existing == null) "Tambah Warga / KK" else "Ubah Data Warga") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Kepala Keluarga (KK)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = block,
                        onValueChange = { block = it },
                        label = { Text("Nomor Rumah / Blok") },
                        placeholder = { Text("Blok A-05") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wa,
                        onValueChange = { wa = it.filter { c -> c.isDigit() || c == '+' } },
                        label = { Text("Nomor WhatsApp") },
                        placeholder = { Text("0812xxxxxxxx") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Status Warga Aktif", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (existing != null) {
                        OutlinedButton(onClick = {
                            onDeleteResident(existing)
                            showForm = false
                        }) {
                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                        }
                    }
                    Button(onClick = {
                        if (name.isNotBlank() && block.isNotBlank()) {
                            onSaveResident(existing, name, block, wa, active)
                            showForm = false
                        }
                    }) { Text("Simpan") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text("Batal") }
            }
        )
    }
}
