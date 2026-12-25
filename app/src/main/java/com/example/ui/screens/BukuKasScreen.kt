package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.db.CashTransactionEntity
import com.example.data.db.PaymentMethod
import com.example.data.db.SyncStatus
import com.example.data.db.TxCategory
import com.example.data.db.TxType
import com.example.ui.KasUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfflineSyncBanner
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters
import com.example.util.ReceiptImageHelper
import java.io.File
import java.util.Calendar

@Composable
fun BukuKasScreen(
    uiState: KasUiState,
    onRequestLogin: () -> Unit,
    onSyncClick: () -> Unit,
    onSaveTransaction: (
        existing: CashTransactionEntity?,
        type: String,
        category: String,
        amount: Long,
        dateEpochMillis: Long,
        paymentMethod: String,
        description: String,
        personName: String,
        eventTag: String,
        receiptPath: String?,
        recordedBy: String
    ) -> Unit,
    onDeleteTransaction: (CashTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPengurus = uiState.settings.isPengurusMode
    val kasColors = LocalKasColors.current
    val (initYear, initMonth) = remember { Formatters.currentYearMonth() }

    var selectedYear by remember { mutableIntStateOf(initYear) }
    var selectedMonth by remember { mutableIntStateOf(0) } // 0 = Semua bulan
    var selectedCategory by remember { mutableStateOf("Semua") }
    var searchQuery by remember { mutableStateOf("") }

    var showFormDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<CashTransactionEntity?>(null) }
    var detailTx by remember { mutableStateOf<CashTransactionEntity?>(null) }
    var previewReceiptPath by remember { mutableStateOf<String?>(null) }

    val filtered = remember(uiState.allTransactions, selectedYear, selectedMonth, selectedCategory, searchQuery) {
        uiState.allTransactions.filter { row ->
            val (y, m) = Formatters.yearMonthOf(row.transaction.dateEpochMillis)
            val yearOk = y == selectedYear
            val monthOk = selectedMonth == 0 || m == selectedMonth
            val catOk = selectedCategory == "Semua" || row.transaction.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val queryOk = q.isEmpty() ||
                row.transaction.description.lowercase().contains(q) ||
                row.transaction.category.lowercase().contains(q) ||
                row.transaction.personName.orEmpty().lowercase().contains(q)
            yearOk && monthOk && catOk && queryOk
        }
    }

    val filteredIncome = filtered.filter { it.transaction.type == TxType.INCOME }.sumOf { it.transaction.amount }
    val filteredExpense = filtered.filter { it.transaction.type == TxType.EXPENSE }.sumOf { it.transaction.amount }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (isPengurus) {
                FloatingActionButton(
                    onClick = {
                        editingTx = null
                        showFormDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_transaction_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Catat Transaksi Baru")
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
                        text = "Buku Kas Umum",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Saldo berjalan otomatis untuk setiap baris transaksi",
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

            // Year & Month Period Selector + Totals Strip
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { selectedYear-- }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Tahun sebelumnya")
                            }
                            Text(
                                text = if (selectedMonth == 0) "Tahun $selectedYear"
                                else "${Formatters.monthNameFull(selectedMonth)} $selectedYear",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(onClick = { selectedYear++ }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Tahun berikutnya")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedMonth == 0,
                                onClick = { selectedMonth = 0 },
                                label = { Text("Semua") }
                            )
                            (1..12).forEach { mo ->
                                FilterChip(
                                    selected = selectedMonth == mo,
                                    onClick = { selectedMonth = mo },
                                    label = { Text(Formatters.monthNameShort(mo)) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Masuk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.rupiah(filteredIncome),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = kasColors.income
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Keluar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.rupiah(filteredExpense),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = kasColors.expense
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Selisih", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    Formatters.rupiah(filteredIncome - filteredExpense),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Search + Category Filter
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari keterangan, warga, kategori...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("bukukas_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("Semua") + TxCategory.all).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.ReceiptLong,
                        title = "Tidak Ada Transaksi",
                        subtitle = "Ubah filter periode/kategori atau catat transaksi baru.",
                        actionLabel = if (isPengurus) "Catat Transaksi" else null,
                        onAction = if (isPengurus) {
                            {
                                editingTx = null
                                showFormDialog = true
                            }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.transaction.id }) { row ->
                    TransactionRowCard(
                        tx = row.transaction,
                        runningBalance = row.runningBalance,
                        onClick = { detailTx = row.transaction }
                    )
                }
            }
        }
    }

    // Detail Dialog
    detailTx?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            isPengurus = isPengurus,
            onViewReceipt = { path -> previewReceiptPath = path },
            onEdit = {
                detailTx = null
                editingTx = tx
                showFormDialog = true
            },
            onDelete = {
                onDeleteTransaction(tx)
                detailTx = null
            },
            onDismiss = { detailTx = null }
        )
    }

    if (showFormDialog) {
        TransactionFormDialog(
            existing = editingTx,
            defaultRecorder = "${uiState.settings.treasurerName} (Bendahara)",
            onSave = { type, category, amount, dateMillis, method, desc, person, eventTag, receiptPath, recorder ->
                onSaveTransaction(
                    editingTx, type, category, amount, dateMillis, method, desc, person, eventTag, receiptPath, recorder
                )
                showFormDialog = false
                editingTx = null
            },
            onDismiss = {
                showFormDialog = false
                editingTx = null
            }
        )
    }

    previewReceiptPath?.let { path ->
        ReceiptPreviewDialog(imagePath = path, onDismiss = { previewReceiptPath = null })
    }
}

@Composable
private fun TransactionDetailDialog(
    tx: CashTransactionEntity,
    isPengurus: Boolean,
    onViewReceipt: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val kasColors = LocalKasColors.current
    val isIncome = tx.type == TxType.INCOME
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isIncome) "Detail Pemasukan" else "Detail Pengeluaran", modifier = Modifier.weight(1f))
                if (tx.syncStatus == SyncStatus.PENDING) {
                    StatusBadge("Menunggu Sinkron", kasColors.warningContainer, kasColors.onWarningContainer)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = Formatters.rupiah(tx.amount),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isIncome) kasColors.income else kasColors.expense
                )
                DetailRow("Kategori", tx.category)
                DetailRow("Tanggal", Formatters.dateShort(tx.dateEpochMillis))
                DetailRow("Metode", tx.paymentMethod)
                if (!tx.personName.isNullOrBlank()) DetailRow("Pihak/Warga", tx.personName)
                if (!tx.eventTag.isNullOrBlank()) DetailRow("Kegiatan", tx.eventTag)
                DetailRow("Keterangan", tx.description)
                DetailRow("Dicatat oleh", tx.recordedBy)

                if (!tx.receiptPath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Foto Nota:", style = MaterialTheme.typography.labelMedium)
                    AsyncImage(
                        model = File(tx.receiptPath),
                        contentDescription = "Lihat foto nota",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onViewReceipt(tx.receiptPath) }
                    )
                }
                if (confirmDelete) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(color = kasColors.expenseContainer, shape = RoundedCornerShape(10.dp)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "Yakin ingin menghapus transaksi ini?",
                                style = MaterialTheme.typography.labelLarge,
                                color = kasColors.expense
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
                                Button(
                                    onClick = onDelete,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) { Text("Hapus") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isPengurus && !confirmDelete) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus")
                    }
                    Button(onClick = onEdit) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ubah")
                    }
                }
            } else {
                Button(onClick = onDismiss) { Text("Tutup") }
            }
        },
        dismissButton = {
            if (isPengurus && !confirmDelete) {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun TransactionFormDialog(
    existing: CashTransactionEntity?,
    defaultRecorder: String,
    onSave: (
        type: String,
        category: String,
        amount: Long,
        dateMillis: Long,
        paymentMethod: String,
        description: String,
        personName: String,
        eventTag: String,
        receiptPath: String?,
        recordedBy: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(existing?.type ?: TxType.INCOME) }
    var category by remember { mutableStateOf(existing?.category ?: TxCategory.OPERASIONAL_RT) }
    var amountStr by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var dateMillis by remember { mutableLongStateOf(existing?.dateEpochMillis ?: System.currentTimeMillis()) }
    var method by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.TUNAI) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var personName by remember { mutableStateOf(existing?.personName ?: "") }
    var eventTag by remember { mutableStateOf(existing?.eventTag ?: "") }
    var recordedBy by remember { mutableStateOf(existing?.recordedBy ?: defaultRecorder) }
    var receiptPath by remember { mutableStateOf(existing?.receiptPath) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val availableCats = if (type == TxType.INCOME) TxCategory.incomeCategories else TxCategory.expenseCategories
    if (category !in availableCats) category = availableCats.first()

    // Zero-permission Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            receiptPath = ReceiptImageHelper.compressAndSave(context, uri)
        }
    }

    // Standard camera preview capture (zero storage/camera permission needed!)
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            receiptPath = ReceiptImageHelper.compressBitmapAndSave(context, bitmap)
        }
    }

    fun pickDate() {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                cal.set(y, m, d, 9, 0, 0)
                dateMillis = cal.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) "Catat Transaksi Kas" else "Ubah Transaksi",
                    style = MaterialTheme.typography.headlineSmall
                )

                // Type Toggle
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TxType.INCOME,
                        onClick = { type = TxType.INCOME },
                        label = { Text("Pemasukan") },
                        modifier = Modifier.weight(1f).testTag("tx_type_income")
                    )
                    FilterChip(
                        selected = type == TxType.EXPENSE,
                        onClick = { type = TxType.EXPENSE },
                        label = { Text("Pengeluaran") },
                        modifier = Modifier.weight(1f).testTag("tx_type_expense")
                    )
                }

                // Category chips
                Text("Kategori", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCats.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = Formatters.formatDigitsOnly(it); errorMsg = null },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )

                OutlinedButton(
                    onClick = ::pickDate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tanggal: ${Formatters.dateShort(dateMillis)}")
                }

                // Method
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    value = description,
                    onValueChange = { description = it; errorMsg = null },
                    label = { Text("Keterangan") },
                    placeholder = { Text("Contoh: Bayar listrik pos ronda") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("tx_desc_input")
                )

                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text("Nama Warga / Sumber / Penerima (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (category == TxCategory.UANG_PARTISIPASI) {
                    OutlinedTextField(
                        value = eventTag,
                        onValueChange = { eventTag = it },
                        label = { Text("Nama Kegiatan") },
                        placeholder = { Text("Contoh: Perbaikan Saluran Air") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = recordedBy,
                    onValueChange = { recordedBy = it },
                    label = { Text("Nama Pencatat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Receipt Photo Picker + Camera
                Text("Foto Nota (otomatis dikompres)", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { cameraPreviewLauncher.launch(null) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddAPhoto, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kamera")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Galeri")
                    }
                }
                if (!receiptPath.isNullOrBlank()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = File(receiptPath!!),
                            contentDescription = "Nota terpilih",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        IconButton(
                            onClick = { receiptPath = null },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Hapus foto nota")
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Batal") }
                    Button(
                        onClick = {
                            val amt = Formatters.parseAmount(amountStr)
                            if (amt <= 0L) {
                                errorMsg = "Nominal harus lebih dari Rp 0."
                                return@Button
                            }
                            if (description.isBlank()) {
                                errorMsg = "Keterangan wajib diisi."
                                return@Button
                            }
                            onSave(
                                type, category, amt, dateMillis, method,
                                description, personName, eventTag, receiptPath, recordedBy
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("save_transaction_button")
                    ) { Text("Simpan") }
                }
            }
        }
    }
}
