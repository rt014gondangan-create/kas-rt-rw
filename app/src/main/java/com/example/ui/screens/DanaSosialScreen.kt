package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
fun DanaSosialScreen(
    uiState: KasUiState,
    onBack: () -> Unit,
    onRequestLogin: () -> Unit,
    onAddSocialFund: (
        isIncome: Boolean,
        personName: String,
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
                title = "Dana Sosial",
                subtitle = "Terhubung otomatis ke Buku Kas utama",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (isPengurus) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_sosial_fab")
                ) {
                    IconWithLabel()
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isPengurus) {
                item { ReadOnlyNoticeBanner(onLoginClick = onRequestLogin) }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = kasColors.infoContainer),
                    border = BorderStroke(1.dp, kasColors.info.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Saldo Khusus Dana Sosial", style = MaterialTheme.typography.labelLarge, color = kasColors.info)
                        Spacer(Modifier.height(4.dp))
                        Text(Formatters.rupiah(d.socialFundBalance), style = MaterialTheme.typography.displaySmall, color = kasColors.info)
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Total Sumbangan Masuk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.rupiah(d.socialFundIncome), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = kasColors.income)
                            }
                            Column {
                                Text("Total Santunan Disalurkan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(Formatters.rupiah(d.socialFundExpense), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = kasColors.expense)
                            }
                        }
                    }
                }
            }

            item {
                Text("Riwayat Dana Sosial & Santunan", style = MaterialTheme.typography.titleMedium)
            }

            if (uiState.socialTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.VolunteerActivism,
                        title = "Belum Ada Catatan",
                        subtitle = "Catat sumbangan sosial atau santunan warga."
                    )
                }
            } else {
                items(uiState.socialTransactions, key = { it.id }) { tx ->
                    TransactionRowCard(tx = tx, onClick = { onTransactionClick(tx) })
                }
            }
        }
    }

    if (showAddDialog) {
        var isIncome by remember { mutableStateOf(false) }
        var person by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var method by remember { mutableStateOf(PaymentMethod.TUNAI) }
        var desc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Catat Dana Sosial") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isIncome, onClick = { isIncome = true }, label = { Text("Sumbangan") })
                        FilterChip(selected = !isIncome, onClick = { isIncome = false }, label = { Text("Santunan") })
                    }
                    OutlinedTextField(
                        value = person,
                        onValueChange = { person = it },
                        label = { Text(if (isIncome) "Nama Donatur / Sumber" else "Nama Penerima Santunan") },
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
                        label = { Text("Keterangan") },
                        placeholder = { Text(if (isIncome) "Sumbangan bulanan" else "Santunan warga sakit / duka") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = Formatters.parseAmount(amountStr)
                    if (person.isNotBlank() && amt > 0L) {
                        onAddSocialFund(isIncome, person, amt, System.currentTimeMillis(), method, desc, null)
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

@Composable
private fun IconWithLabel() {
    androidx.compose.material3.Icon(Icons.Default.Add, contentDescription = "Catat Dana Sosial")
}
