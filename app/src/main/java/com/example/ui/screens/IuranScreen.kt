package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.IuranPaymentEntity
import com.example.data.db.PaymentMethod
import com.example.data.db.ResidentEntity
import com.example.data.db.SyncStatus
import com.example.ui.KasUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfflineSyncBanner
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters

private data class IuranCellTarget(
    val resident: ResidentEntity,
    val year: Int,
    val month: Int,
    val existing: IuranPaymentEntity?
)

@Composable
fun IuranScreen(
    uiState: KasUiState,
    onRequestLogin: () -> Unit,
    onSyncClick: () -> Unit,
    onMarkPaid: (ResidentEntity, Int, Int, String) -> Unit,
    onUnmarkPaid: (IuranPaymentEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPengurus = uiState.settings.isPengurusMode
    val kasColors = LocalKasColors.current
    val (curYear, curMonth) = remember { Formatters.currentYearMonth() }

    var selectedYear by remember { mutableIntStateOf(curYear) }
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Matriks 12 Bulan, 1 = Bulan Ini
    var selectedCell by remember { mutableStateOf<IuranCellTarget?>(null) }

    val activeResidents = remember(uiState.residents) { uiState.residents.filter { it.isActive } }
    val paymentMap = remember(uiState.iuranPayments, selectedYear) {
        uiState.iuranPayments
            .filter { it.year == selectedYear }
            .associateBy { "${it.residentId}_${it.month}" }
    }

    val totalYearCollected = remember(uiState.iuranPayments, selectedYear) {
        uiState.iuranPayments.filter { it.year == selectedYear }.sumOf { it.amount }
    }
    val curMonthPaidCount = remember(paymentMap, activeResidents, curMonth) {
        activeResidents.count { paymentMap.containsKey("${it.id}_$curMonth") }
    }
    val progress = if (activeResidents.isEmpty()) 0f else curMonthPaidCount.toFloat() / activeResidents.size.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Iuran Wajib Bulanan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tarif default ${Formatters.rupiah(uiState.settings.defaultIuranAmount)} / KK / bulan (otomatis masuk Buku Kas)",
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

        // Year & Summary Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { selectedYear-- }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Tahun sebelumnya")
                        }
                        Text(
                            text = "Tahun $selectedYear",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { selectedYear++ }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Tahun berikutnya")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                "Terkumpul $selectedYear",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                Formatters.rupiah(totalYearCollected),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Lunas ${Formatters.monthNameShort(curMonth)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "$curMonthPaidCount / ${activeResidents.size} KK",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = kasColors.income
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        // View toggle
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = viewMode == 0,
                    onClick = { viewMode = 0 },
                    label = { Text("Matriks 12 Bulan") },
                    modifier = Modifier.weight(1f).testTag("iuran_mode_matrix")
                )
                FilterChip(
                    selected = viewMode == 1,
                    onClick = { viewMode = 1 },
                    label = { Text("Tagihan ${Formatters.monthNameShort(curMonth)}") },
                    modifier = Modifier.weight(1f).testTag("iuran_mode_month")
                )
            }
        }

        if (activeResidents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.People,
                    title = "Belum Ada Data Warga",
                    subtitle = "Tambahkan KK di menu Lainnya → Data Warga."
                )
            }
        } else if (viewMode == 0) {
            // 12-Month Matrix Card
            item {
                val hScroll = rememberScrollState()
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Legend
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(kasColors.incomeContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, null, tint = kasColors.income, modifier = Modifier.size(10.dp))
                                }
                                Text("Lunas", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Text("Belum", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                text = "Geser samping →",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Matrix Table with sticky KK column
                        Row(modifier = Modifier.fillMaxWidth()) {
                            // Sticky Left Column: Nama KK
                            Column(modifier = Modifier.width(136.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        "Nama KK / Blok",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                activeResidents.forEachIndexed { idx, res ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .background(
                                                if (idx % 2 == 1) MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                                                else MaterialTheme.colorScheme.surface
                                            )
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Column {
                                            Text(
                                                text = res.headName,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = res.houseBlock,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }

                            // Scrollable 12 Months columns
                            Column(modifier = Modifier.horizontalScroll(hScroll)) {
                                Row(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                ) {
                                    (1..12).forEach { mo ->
                                        Box(
                                            modifier = Modifier
                                                .width(50.dp)
                                                .height(44.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = Formatters.monthNameShort(mo),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (mo == curMonth && selectedYear == curYear) FontWeight.Bold else FontWeight.Medium,
                                                color = if (mo == curMonth && selectedYear == curYear) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                                activeResidents.forEachIndexed { idx, res ->
                                    Row(
                                        modifier = Modifier
                                            .height(52.dp)
                                            .background(
                                                if (idx % 2 == 1) MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                                                else MaterialTheme.colorScheme.surface
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        (1..12).forEach { mo ->
                                            val pay = paymentMap["${res.id}_$mo"]
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 50.dp, height = 52.dp)
                                                    .clickable {
                                                        selectedCell = IuranCellTarget(res, selectedYear, mo, pay)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (pay != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(
                                                                if (pay.syncStatus == SyncStatus.PENDING) kasColors.warningContainer
                                                                else kasColors.incomeContainer
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "Lunas",
                                                            tint = if (pay.syncStatus == SyncStatus.PENDING) kasColors.warning else kasColors.income,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            "-",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Current month quick cards with thumb-friendly "Tandai Lunas"
            items(activeResidents, key = { it.id }) { res ->
                val pay = paymentMap["${res.id}_$curMonth"]
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.headName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${res.houseBlock} • ${Formatters.rupiah(uiState.settings.defaultIuranAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (pay != null) {
                            Surface(
                                onClick = { selectedCell = IuranCellTarget(res, selectedYear, curMonth, pay) },
                                shape = RoundedCornerShape(50),
                                color = if (pay.syncStatus == SyncStatus.PENDING) kasColors.warningContainer else kasColors.incomeContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Verified,
                                        null,
                                        tint = if (pay.syncStatus == SyncStatus.PENDING) kasColors.warning else kasColors.income,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        if (pay.syncStatus == SyncStatus.PENDING) "Sinkron..." else "Lunas",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (pay.syncStatus == SyncStatus.PENDING) kasColors.onWarningContainer else kasColors.income
                                    )
                                }
                            }
                        } else if (isPengurus) {
                            Button(
                                onClick = {
                                    onMarkPaid(res, selectedYear, curMonth, PaymentMethod.TUNAI)
                                },
                                modifier = Modifier.testTag("tandai_lunas_${res.id}")
                            ) {
                                Text("Tandai Lunas")
                            }
                        } else {
                            StatusBadge(
                                label = "Belum Lunas",
                                containerColor = kasColors.expenseContainer,
                                contentColor = kasColors.expense
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // Cell Detail / Quick Mark Paid Dialog
    selectedCell?.let { cell ->
        var payMethod by remember { mutableStateOf(PaymentMethod.TUNAI) }
        AlertDialog(
            onDismissRequest = { selectedCell = null },
            shape = RoundedCornerShape(22.dp),
            title = {
                Text("${cell.resident.headName}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Iuran Wajib ${Formatters.monthNameFull(cell.month)} ${cell.year}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (cell.existing != null) {
                        StatusBadge(
                            label = if (cell.existing.syncStatus == SyncStatus.PENDING) "Lunas (Menunggu Sinkron)" else "Lunas",
                            containerColor = kasColors.incomeContainer,
                            contentColor = kasColors.income,
                            icon = Icons.Default.Check
                        )
                        Text(
                            "Nominal: ${Formatters.rupiah(cell.existing.amount)}\nMetode: ${cell.existing.paymentMethod}\nTanggal bayar: ${Formatters.dateShort(cell.existing.paidAtMillis)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            "Status: Belum Lunas\nNominal: ${Formatters.rupiah(uiState.settings.defaultIuranAmount)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (isPengurus) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Metode Pembayaran:", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaymentMethod.all.forEach { m ->
                                    FilterChip(
                                        selected = payMethod == m,
                                        onClick = { payMethod = m },
                                        label = { Text(m) }
                                    )
                                }
                            }
                            Text(
                                "Menandai lunas akan otomatis menambah Saldo Kas RT di Buku Kas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (isPengurus) {
                    if (cell.existing == null) {
                        Button(
                            onClick = {
                                onMarkPaid(cell.resident, cell.year, cell.month, payMethod)
                                selectedCell = null
                            },
                            modifier = Modifier.testTag("confirm_mark_paid_button")
                        ) {
                            Text("Tandai Lunas")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                onUnmarkPaid(cell.existing, cell.resident.headName)
                                selectedCell = null
                            }
                        ) {
                            Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Batalkan")
                        }
                    }
                } else {
                    Button(onClick = { selectedCell = null }) { Text("Tutup") }
                }
            },
            dismissButton = {
                if (isPengurus) {
                    TextButton(onClick = { selectedCell = null }) { Text("Tutup") }
                }
            }
        )
    }
}
