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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.CashTransactionEntity
import com.example.data.db.PaymentMethod
import com.example.ui.KasUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters

@Composable
fun UangPartisipasiScreen(
    uiState: KasUiState,
    onBack: () -> Unit,
    onRequestLogin: () -> Unit,
    onAddParticipation: (
        isIncome: Boolean,
        sourceName: String,
        eventTag: String,
        amount: Long,
        dateEpochMillis: Long,
        paymentMethod: String,
        description: String,
        receiptPath: String?
    ) -> Unit,
    onTransactionClick: (CashTransactionEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val kasColors = LocalKasColors.current
    val isPengurus = uiState.settings.isPengurusMode
    val d = uiState.dashboard
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Uang Partisipasi",
                subtitle = "Rekap dana sukarela & pemakaian per kegiatan",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (isPengurus) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_partisipasi_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Catat Uang Partisipasi")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isPengurus) {
                item { ReadOnlyNoticeBanner(onLoginClick = onRequestLogin) }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Sisa Uang Partisipasi", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.height(4.dp))
                        Text(Formatters.rupiah(d.participationBalance), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Masuk: ${Formatters.rupiah(d.participationTotalIncome)}", style = MaterialTheme.typography.labelLarge, color = kasColors.income)
                            Text("Dipakai: ${Formatters.rupiah(d.participationTotalExpense)}", style = MaterialTheme.typography.labelLarge, color = kasColors.expense)
                        }
                    }
                }
            }

            if (uiState.participationRecaps.isNotEmpty()) {
                item {
                    Text("Rekap per Kegiatan", style = MaterialTheme.typography.titleMedium)
                }
                items(uiState.participationRecaps, key = { it.eventName }) { recap ->
                    val usageRatio = if (recap.totalIncome <= 0L) 0f
                    else (recap.totalExpense.toFloat() / recap.totalIncome.toFloat()).coerceIn(0f, 1f)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(recap.eventName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    "Sisa ${Formatters.rupiah(recap.balance)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Masuk: ${Formatters.rupiah(recap.totalIncome)}", style = MaterialTheme.typography.bodySmall, color = kasColors.income)
                                Text("Terpakai: ${Formatters.rupiah(recap.totalExpense)}", style = MaterialTheme.typography.bodySmall, color = kasColors.expense)
                            }
                            LinearProgressIndicator(
                                progress = { usageRatio },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text("Riwayat Transaksi Partisipasi", style = MaterialTheme.typography.titleMedium)
            }

            if (uiState.participationTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = "Belum Ada Data Partisipasi",
                        subtitle = "Tambahkan dana sukarela atau kegiatan RT."
                    )
                }
            } else {
                items(uiState.participationTransactions, key = { it.id }) { tx ->
                    TransactionRowCard(tx = tx, onClick = { onTransactionClick(tx) })
                }
            }
        }
    }

    if (showAddDialog) {
        var isIncome by remember { mutableStateOf(true) }
        var eventTag by remember { mutableStateOf("") }
        var source by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.TUNAI) }
        var desc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Catat Uang Partisipasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text("Pemasukan") })
                        FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text("Pemakaian") })
                    }
                    OutlinedTextField(
                        value = eventTag,
                        onValueChange = { eventTag = it },
                        label = { Text("Tujuan / Nama Kegiatan") },
                        placeholder = { Text("Misal: Pengecatan Gapura") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text(if (isIncome) "Nama Penyumbang / Sumber" else "Toko / Penerima") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = Formatters.formatDigitsOnly(it) },
                        label = { Text("Nominal (Rp)") },
                        prefix = { Text("Rp ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.all.forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Keterangan (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = Formatters.parseAmount(amountStr)
                    if (eventTag.isNotBlank() && source.isNotBlank() && amt > 0L) {
                        onAddParticipation(isIncome, source, eventTag, amt, System.currentTimeMillis(), method, desc, null)
                        showAddDialog = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Batal") }
            }
        )
    }
}
