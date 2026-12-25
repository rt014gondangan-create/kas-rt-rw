package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.CashTransactionEntity
import com.example.ui.DashboardSummary
import com.example.ui.KasUiState
import com.example.ui.MonthlyBarPoint
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ModeRolePill
import com.example.ui.components.OfflineSyncBanner
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters
import kotlin.math.max

@Composable
fun BerandaScreen(
    uiState: KasUiState,
    onModePillClick: () -> Unit,
    onSyncClick: () -> Unit,
    onOpenBukuKas: () -> Unit,
    onOpenIuran: () -> Unit,
    onOpenPinjaman: () -> Unit,
    onOpenDanaSosial: () -> Unit,
    onOpenPartisipasi: () -> Unit,
    onTransactionClick: (CashTransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val d = uiState.dashboard
    val kasColors = LocalKasColors.current
    val (_, curMonth) = Formatters.currentYearMonth()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.settings.rtName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Ringkasan Kas RT",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                ModeRolePill(
                    isPengurus = uiState.settings.isPengurusMode,
                    onClick = onModePillClick
                )
            }
        }

        // Offline / Sync Queue Banner
        item {
            OfflineSyncBanner(
                isOnline = uiState.isEffectivelyOnline,
                pendingCount = d.pendingSyncCount,
                onSyncClick = onSyncClick
            )
        }

        // Hero Balance Card
        item {
            HeroBalanceCard(dashboard = d)
        }

        // 2x2 Summary KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiSummaryCard(
                        title = "Iuran Wajib ${Formatters.monthNameShort(curMonth)}",
                        value = Formatters.rupiah(d.iuranThisMonth),
                        subtitle = "${d.iuranPaidCountThisMonth}/${d.activeResidentCount} KK Lunas",
                        icon = Icons.Default.CalendarMonth,
                        tint = MaterialTheme.colorScheme.primary,
                        tintBg = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenIuran,
                        modifier = Modifier.weight(1f).testTag("kpi_iuran_card")
                    )
                    KpiSummaryCard(
                        title = "Dana Sosial",
                        value = Formatters.rupiah(d.socialFundBalance),
                        subtitle = "Saldo khusus tersedia",
                        icon = Icons.Default.VolunteerActivism,
                        tint = kasColors.info,
                        tintBg = kasColors.infoContainer,
                        onClick = onOpenDanaSosial,
                        modifier = Modifier.weight(1f).testTag("kpi_sosial_card")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiSummaryCard(
                        title = "Uang Partisipasi",
                        value = Formatters.rupiah(d.participationBalance),
                        subtitle = "Masuk: ${Formatters.rupiahCompact(d.participationTotalIncome)}",
                        icon = Icons.Default.Groups,
                        tint = MaterialTheme.colorScheme.secondary,
                        tintBg = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = onOpenPartisipasi,
                        modifier = Modifier.weight(1f).testTag("kpi_partisipasi_card")
                    )
                    KpiSummaryCard(
                        title = "Simpan Pinjam",
                        value = Formatters.rupiah(d.outstandingLoanPrincipal),
                        subtitle = "Cicilan bln ini: ${Formatters.rupiahCompact(d.installmentsThisMonth)}",
                        icon = Icons.Default.Handshake,
                        tint = kasColors.warning,
                        tintBg = kasColors.warningContainer,
                        onClick = onOpenPinjaman,
                        modifier = Modifier.weight(1f).testTag("kpi_pinjaman_card")
                    )
                }
            }
        }

        // 6-Month Bar Chart
        item {
            MonthlyCashflowChartCard(bars = d.monthlyBars)
        }

        // Recent 5 Transactions header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "5 Transaksi Terbaru",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onOpenBukuKas,
                    modifier = Modifier.testTag("see_all_transactions_button")
                ) {
                    Text("Lihat Semua")
                }
            }
        }

        if (d.recentTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "Belum Ada Transaksi",
                    subtitle = "Masuk ke Mode Pengurus untuk mencatat transaksi pertama."
                )
            }
        } else {
            items(d.recentTransactions, key = { it.transaction.id }) { item ->
                TransactionRowCard(
                    tx = item.transaction,
                    runningBalance = null,
                    onClick = { onTransactionClick(item.transaction) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroBalanceCard(dashboard: DashboardSummary) {
    val kasColors = LocalKasColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(kasColors.heroGradientStart, kasColors.heroGradientEnd)
    )
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_balance_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .drawBehind {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = size.height * 0.65f,
                        center = Offset(size.width * 0.92f, size.height * 0.12f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.04f),
                        radius = size.height * 0.45f,
                        center = Offset(size.width * 0.08f, size.height * 0.95f)
                    )
                }
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "KAS RT SIAP PAKAI",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = kasColors.heroMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Transparan",
                            style = MaterialTheme.typography.labelSmall,
                            color = kasColors.heroOnSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = Formatters.rupiah(dashboard.liquidBalance),
                    style = MaterialTheme.typography.displaySmall,
                    color = kasColors.heroOnSurface
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dana Pinjaman Beredar",
                            style = MaterialTheme.typography.labelSmall,
                            color = kasColors.heroMuted
                        )
                        Text(
                            text = Formatters.rupiah(dashboard.outstandingLoanPrincipal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = kasColors.heroOnSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Total Kas + Pinjaman",
                            style = MaterialTheme.typography.labelSmall,
                            color = kasColors.heroMuted
                        )
                        Text(
                            text = Formatters.rupiah(dashboard.totalNetWorth),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = kasColors.heroOnSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.11f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, null, tint = kasColors.heroMuted, modifier = Modifier.size(14.dp))
                        }
                        Column {
                            Text("Masuk", style = MaterialTheme.typography.labelSmall, color = kasColors.heroMuted)
                            Text(
                                Formatters.rupiahCompact(dashboard.totalIncome),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = kasColors.heroOnSurface
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(14.dp))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Keluar", style = MaterialTheme.typography.labelSmall, color = kasColors.heroMuted)
                            Text(
                                Formatters.rupiahCompact(dashboard.totalExpense),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = kasColors.heroOnSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiSummaryCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    tintBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MonthlyCashflowChartCard(bars: List<MonthlyBarPoint>) {
    val kasColors = LocalKasColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val incomeBarColor = kasColors.income
    val expenseBarColor = kasColors.expense

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Arus Kas 6 Bulan Terakhir",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Perbandingan pemasukan & pengeluaran",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(label = "Pemasukan", color = incomeBarColor)
                LegendDot(label = "Pengeluaran", color = expenseBarColor)
            }
            Spacer(modifier = Modifier.height(16.dp))

            val maxVal = max(bars.maxOfOrNull { max(it.income, it.expense) } ?: 1L, 100_000L).toFloat()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Maks: ${Formatters.rupiahCompact(maxVal.toLong())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val h = size.height
                val w = size.width
                // Draw subtle horizontal guides
                listOf(0f, 0.5f, 1f).forEach { ratio ->
                    val y = h * ratio
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                if (bars.isNotEmpty()) {
                    val slotW = w / bars.size
                    val barW = (slotW * 0.28f).coerceAtMost(20.dp.toPx())
                    val gap = 4.dp.toPx()
                    bars.forEachIndexed { idx, pt ->
                        val centerX = slotW * idx + slotW / 2f
                        val incH = ((pt.income.toFloat() / maxVal) * (h - 6.dp.toPx())).coerceAtLeast(
                            if (pt.income > 0L) 6.dp.toPx() else 0f
                        )
                        val expH = ((pt.expense.toFloat() / maxVal) * (h - 6.dp.toPx())).coerceAtLeast(
                            if (pt.expense > 0L) 6.dp.toPx() else 0f
                        )
                        if (incH > 0f) {
                            drawRoundRect(
                                color = incomeBarColor,
                                topLeft = Offset(centerX - barW - gap / 2f, h - incH),
                                size = Size(barW, incH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                        if (expH > 0f) {
                            drawRoundRect(
                                color = expenseBarColor,
                                topLeft = Offset(centerX + gap / 2f, h - expH),
                                size = Size(barW, expH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
