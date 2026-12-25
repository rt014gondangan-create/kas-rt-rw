package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.LoanEntity
import com.example.data.db.LoanStatus
import com.example.data.db.PaymentMethod
import com.example.data.db.ResidentEntity
import com.example.data.db.SyncStatus
import com.example.ui.KasUiState
import com.example.ui.LoanSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfflineSyncBanner
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun SimpanPinjamScreen(
    uiState: KasUiState,
    onRequestLogin: () -> Unit,
    onSyncClick: () -> Unit,
    onCreateLoan: (
        residentId: Long?,
        borrowerName: String,
        principalAmount: Long,
        interestRatePercent: Double,
        tenorMonths: Int,
        loanDateMillis: Long,
        paymentMethod: String,
        notes: String,
        disburseImmediately: Boolean
    ) -> Unit,
    onApproveLoan: (LoanEntity, String) -> Unit,
    onRecordPayment: (
        loan: LoanEntity,
        principalPaid: Long,
        interestPaid: Long,
        paidAtMillis: Long,
        paymentMethod: String,
        notes: String
    ) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPengurus = uiState.settings.isPengurusMode
    val kasColors = LocalKasColors.current
    var statusFilter by remember { mutableStateOf("ALL") }
    var showNewLoanDialog by remember { mutableStateOf(false) }
    var detailLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var payTargetLoan by remember { mutableStateOf<LoanSummary?>(null) }

    val filteredLoans = remember(uiState.loanSummaries, statusFilter) {
        if (statusFilter == "ALL") uiState.loanSummaries
        else uiState.loanSummaries.filter { it.loan.status == statusFilter }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isPengurus) {
                FloatingActionButton(
                    onClick = { showNewLoanDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_loan_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah Pinjaman Baru")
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
            item {
                Column {
                    Text(
                        text = "Simpan Pinjam Warga",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pencairan & angsuran terhubung otomatis ke Saldo Kas RT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OfflineSyncBanner(
                    isOnline = uiState.isEffectivelyOnline,
                    pendingCount = uiState.dashboard.pendingSyncCount,
                    onSyncClick = onSyncClick
                )
            }

            if (!isPengurus) {
                item { ReadOnlyNoticeBanner(onLoginClick = onRequestLogin) }
            }

            // Summary card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Pokok Beredar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                            Text(
                                Formatters.rupiah(uiState.dashboard.outstandingLoanPrincipal),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "${uiState.dashboard.activeLoanCount} pinjaman aktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(
                                "Cicilan Bulan Ini",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                            Text(
                                Formatters.rupiah(uiState.dashboard.installmentsThisMonth),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Jasa default: ${uiState.settings.defaultLoanInterestPercent}%/bln",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "Semua",
                        LoanStatus.ACTIVE to "Aktif",
                        LoanStatus.PENDING_APPROVAL to "Menunggu",
                        LoanStatus.LUNAS to "Lunas"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filteredLoans.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Handshake,
                        title = "Belum Ada Pinjaman",
                        subtitle = "Data simpan pinjam warga akan tampil di sini.",
                        actionLabel = if (isPengurus) "Tambah Pinjaman" else null,
                        onAction = if (isPengurus) { { showNewLoanDialog = true } } else null
                    )
                }
            } else {
                items(filteredLoans, key = { it.loan.id }) { summary ->
                    LoanCard(
                        summary = summary,
                        isPengurus = isPengurus,
                        onOpenDetail = { detailLoan = summary },
                        onRecordInstallment = { payTargetLoan = summary },
                        onApprove = { onApproveLoan(summary.loan, PaymentMethod.TUNAI) }
                    )
                }
            }
        }
    }

    if (showNewLoanDialog) {
        NewLoanDialog(
            residents = uiState.residents.filter { it.isActive },
            defaultInterest = uiState.settings.defaultLoanInterestPercent,
            onSave = { rId, name, principal, interest, tenor, method, notes, disburseNow ->
                onCreateLoan(
                    rId, name, principal, interest, tenor,
                    System.currentTimeMillis(), method, notes, disburseNow
                )
                showNewLoanDialog = false
            },
            onDismiss = { showNewLoanDialog = false }
        )
    }

    detailLoan?.let { current ->
        // Re-resolve latest reactive version
        val latest = uiState.loanSummaries.find { it.loan.id == current.loan.id } ?: current
        LoanDetailDialog(
            summary = latest,
            isPengurus = isPengurus,
            onRecordInstallment = {
                detailLoan = null
                payTargetLoan = latest
            },
            onApprove = {
                onApproveLoan(latest.loan, PaymentMethod.TUNAI)
                detailLoan = null
            },
            onDelete = {
                onDeleteLoan(latest.loan)
                detailLoan = null
            },
            onDismiss = { detailLoan = null }
        )
    }

    payTargetLoan?.let { target ->
        val latest = uiState.loanSummaries.find { it.loan.id == target.loan.id } ?: target
        RecordInstallmentDialog(
            summary = latest,
            onSave = { principal, interest, method, notes ->
                onRecordPayment(
                    latest.loan, principal, interest, System.currentTimeMillis(), method, notes
                )
                payTargetLoan = null
            },
            onDismiss = { payTargetLoan = null }
        )
    }
}

@Composable
private fun LoanCard(
    summary: LoanSummary,
    isPengurus: Boolean,
    onOpenDetail: () -> Unit,
    onRecordInstallment: () -> Unit,
    onApprove: () -> Unit
) {
    val kasColors = LocalKasColors.current
    val loan = summary.loan
    val progress = if (loan.principalAmount <= 0L) 1f
    else (summary.principalPaid.toFloat() / loan.principalAmount.toFloat()).coerceIn(0f, 1f)

    val (badgeLabel, badgeBg, badgeFg) = when (loan.status) {
        LoanStatus.LUNAS -> Triple("Lunas", kasColors.incomeContainer, kasColors.income)
        LoanStatus.PENDING_APPROVAL -> Triple("Menunggu", kasColors.infoContainer, kasColors.info)
        else -> Triple("Aktif", kasColors.warningContainer, kasColors.onWarningContainer)
    }

    Card(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(loan.borrowerName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${Formatters.dateShort(loan.loanDateMillis)} • Tenor ${loan.tenorMonths} bln • Jasa ${loan.interestRatePercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(badgeLabel, badgeBg, badgeFg)
            }

            if (loan.syncStatus == SyncStatus.PENDING) {
                StatusBadge("Menunggu Sinkron", kasColors.warningContainer, kasColors.onWarningContainer)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Pinjaman Pokok", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Formatters.rupiah(loan.principalAmount), style = MaterialTheme.typography.titleSmall)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Sisa Hutang", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        Formatters.rupiah(summary.remainingPrincipal),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.remainingPrincipal == 0L) kasColors.income else MaterialTheme.colorScheme.error
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (loan.status == LoanStatus.LUNAS) kasColors.income else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            if (isPengurus) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDetail,
                        modifier = Modifier.weight(1f)
                    ) { Text("Jadwal") }
                    if (loan.status == LoanStatus.ACTIVE) {
                        Button(
                            onClick = onRecordInstallment,
                            modifier = Modifier.weight(1.3f).testTag("catat_cicilan_${loan.id}")
                        ) {
                            Icon(Icons.Default.Payments, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Catat Cicilan")
                        }
                    } else if (loan.status == LoanStatus.PENDING_APPROVAL) {
                        Button(
                            onClick = onApprove,
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Setujui")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanDetailDialog(
    summary: LoanSummary,
    isPengurus: Boolean,
    onRecordInstallment: () -> Unit,
    onApprove: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val kasColors = LocalKasColors.current
    val loan = summary.loan
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Detail Pinjaman", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${loan.borrowerName} • ${loan.notes.ifBlank { "Pinjaman warga RT" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pokok: ${Formatters.rupiah(loan.principalAmount)}", style = MaterialTheme.typography.titleSmall)
                        Text("Sisa Pokok: ${Formatters.rupiah(summary.remainingPrincipal)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Jasa: ${loan.interestRatePercent}% / bulan (${Formatters.rupiah(summary.monthlyInterestDue)}/bln)", style = MaterialTheme.typography.bodySmall)
                        Text("Total Jasa Terkumpul: ${Formatters.rupiah(summary.interestPaid)}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Text("Jadwal Angsuran Otomatis (${loan.tenorMonths} bulan)", style = MaterialTheme.typography.titleSmall)
                val baseCal = Calendar.getInstance().apply { timeInMillis = loan.loanDateMillis }
                for (no in 1..loan.tenorMonths) {
                    val dueCal = (baseCal.clone() as Calendar).apply { add(Calendar.MONTH, no) }
                    val paid = summary.payments.find { it.installmentNumber == no }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (paid != null) kasColors.incomeContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.background
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Angsuran #$no", style = MaterialTheme.typography.labelLarge)
                            Text(
                                if (paid != null) "Dibayar ${Formatters.dateShort(paid.paidAtMillis)}"
                                else "Jatuh tempo ${Formatters.dateShort(dueCal.timeInMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val showPrin = paid?.principalPaid ?: summary.monthlyPrincipalDue
                            val showInt = paid?.interestPaid ?: summary.monthlyInterestDue
                            Text(
                                Formatters.rupiah(showPrin + showInt),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (paid != null) kasColors.income else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Pokok ${Formatters.rupiahCompact(showPrin)} + Jasa ${Formatters.rupiahCompact(showInt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (confirmDelete) {
                    HorizontalDivider()
                    Text("Hapus pinjaman beserta transaksi terkait di Buku Kas?", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmDelete = false }) { Text("Batal") }
                        Button(
                            onClick = onDelete,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("Ya, Hapus") }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isPengurus && !confirmDelete) {
                        OutlinedButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Tutup") }
                    if (isPengurus && loan.status == LoanStatus.ACTIVE) {
                        Button(onClick = onRecordInstallment, modifier = Modifier.weight(1.3f)) {
                            Text("Catat Cicilan")
                        }
                    } else if (isPengurus && loan.status == LoanStatus.PENDING_APPROVAL) {
                        Button(onClick = onApprove, modifier = Modifier.weight(1.3f)) {
                            Text("Setujui")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewLoanDialog(
    residents: List<ResidentEntity>,
    defaultInterest: Double,
    onSave: (
        residentId: Long?,
        borrowerName: String,
        principal: Long,
        interest: Double,
        tenor: Int,
        method: String,
        notes: String,
        disburseNow: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedResident by remember { mutableStateOf<ResidentEntity?>(residents.firstOrNull()) }
    var borrowerName by remember { mutableStateOf(residents.firstOrNull()?.headName ?: "") }
    var principalStr by remember { mutableStateOf("500000") }
    var interestStr by remember { mutableStateOf(defaultInterest.toString()) }
    var tenorStr by remember { mutableStateOf("5") }
    var method by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var notes by remember { mutableStateOf("") }
    var disburseNow by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Catat Pinjaman Baru", style = MaterialTheme.typography.headlineSmall)

                if (residents.isNotEmpty()) {
                    Text("Pilih Warga Cepat", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        residents.forEach { res ->
                            FilterChip(
                                selected = selectedResident?.id == res.id,
                                onClick = {
                                    selectedResident = res
                                    borrowerName = res.headName
                                },
                                label = { Text(res.headName.split(" ").firstOrNull() ?: res.headName) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = borrowerName,
                    onValueChange = { borrowerName = it; errorMsg = null },
                    label = { Text("Nama Peminjam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principalStr,
                    onValueChange = { principalStr = Formatters.formatDigitsOnly(it); errorMsg = null },
                    label = { Text("Pokok Pinjaman (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = interestStr,
                        onValueChange = { interestStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Jasa %/bln") },
                        placeholder = { Text("0 = tanpa jasa") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenorStr,
                        onValueChange = { tenorStr = Formatters.formatDigitsOnly(it) },
                        label = { Text("Tenor (bln)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.all.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Keperluan / Catatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = disburseNow, onCheckedChange = { disburseNow = it })
                    Text("Cairkan sekarang (langsung mengurangi Kas Siap Pakai)", style = MaterialTheme.typography.bodySmall)
                }
                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Batal") }
                    Button(
                        onClick = {
                            val prin = Formatters.parseAmount(principalStr)
                            val tenor = tenorStr.toIntOrNull() ?: 0
                            val interest = interestStr.toDoubleOrNull() ?: 0.0
                            if (borrowerName.isBlank() || prin <= 0L || tenor <= 0) {
                                errorMsg = "Lengkapi nama peminjam, pokok (>0), dan tenor (>0 bulan)."
                                return@Button
                            }
                            onSave(
                                selectedResident?.takeIf { it.headName == borrowerName }?.id,
                                borrowerName, prin, interest, tenor, method, notes, disburseNow
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Simpan") }
                }
            }
        }
    }
}

@Composable
private fun RecordInstallmentDialog(
    summary: LoanSummary,
    onSave: (principal: Long, interest: Long, method: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultPrin = summary.monthlyPrincipalDue.coerceAtMost(summary.remainingPrincipal)
    val defaultInt = summary.monthlyInterestDue
    var prinStr by remember { mutableStateOf(defaultPrin.toString()) }
    var intStr by remember { mutableStateOf(defaultInt.toString()) }
    var method by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var notes by remember { mutableStateOf("Angsuran ke-${summary.payments.size + 1}") }

    val total = Formatters.parseAmount(prinStr) + Formatters.parseAmount(intStr)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Catat Cicilan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${summary.loan.borrowerName}\nSisa pokok saat ini: ${Formatters.rupiah(summary.remainingPrincipal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = prinStr,
                    onValueChange = { prinStr = Formatters.formatDigitsOnly(it) },
                    label = { Text("Bayar Pokok (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = intStr,
                    onValueChange = { intStr = Formatters.formatDigitsOnly(it) },
                    label = { Text("Bayar Jasa (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Total Masuk Buku Kas: ${Formatters.rupiah(total)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.all.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = Formatters.parseAmount(prinStr)
                    val i = Formatters.parseAmount(intStr)
                    if (p + i > 0L) onSave(p, i, method, notes)
                },
                modifier = Modifier.testTag("confirm_installment_button")
            ) {
                Text("Simpan Cicilan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
