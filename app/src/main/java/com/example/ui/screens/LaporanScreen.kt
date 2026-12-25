package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.TxType
import com.example.ui.KasUiState
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters
import com.example.util.ReportExporter

@Composable
fun LaporanScreen(
    uiState: KasUiState,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val kasColors = LocalKasColors.current
    val (curYear, curMonth) = remember { Formatters.currentYearMonth() }

    var isAnnual by remember { mutableIntStateOf(0) } // 0 = Bulanan, 1 = Tahunan
    var selectedYear by remember { mutableIntStateOf(curYear) }
    var selectedMonth by remember { mutableIntStateOf(curMonth) }

    val periodTitle = if (isAnnual == 1) "Tahun $selectedYear"
    else "${Formatters.monthNameFull(selectedMonth)} $selectedYear"

    val periodTxs = remember(uiState.allTransactions, isAnnual, selectedYear, selectedMonth) {
        uiState.allTransactions.map { it.transaction }.filter { tx ->
            val (y, m) = Formatters.yearMonthOf(tx.dateEpochMillis)
            if (isAnnual == 1) y == selectedYear else (y == selectedYear && m == selectedMonth)
        }
    }
    val totalIn = periodTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val totalOut = periodTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

    val byCategory = remember(periodTxs) {
        periodTxs.groupBy { it.category }.map { (cat, list) ->
            Triple(
                cat,
                list.filter { it.type == TxType.INCOME }.sumOf { it.amount },
                list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
            )
        }.sortedByDescending { it.second + it.third }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Laporan & Ekspor",
                subtitle = "Cetak PDF atau ekspor CSV / Excel",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isAnnual == 0,
                        onClick = { isAnnual = 0 },
                        label = { Text("Laporan Bulanan") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isAnnual == 1,
                        onClick = { isAnnual = 1 },
                        label = { Text("Laporan Tahunan") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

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
                            Text(periodTitle, style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { selectedYear++ }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Tahun berikutnya")
                            }
                        }
                        if (isAnnual == 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (1..12).forEach { mo ->
                                    FilterChip(
                                        selected = selectedMonth == mo,
                                        onClick = { selectedMonth = mo },
                                        label = { Text(Formatters.monthNameShort(mo)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ringkasan $periodTitle", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Pemasukan", style = MaterialTheme.typography.bodyMedium)
                            Text(Formatters.rupiah(totalIn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = kasColors.income)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Pengeluaran", style = MaterialTheme.typography.bodyMedium)
                            Text(Formatters.rupiah(totalOut), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = kasColors.expense)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Surplus / Defisit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(Formatters.rupiah(totalIn - totalOut), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${periodTxs.size} transaksi tercatat • Saldo kas saat ini ${Formatters.rupiah(uiState.dashboard.liquidBalance)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Export Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val file = ReportExporter.generatePdfReport(
                                context = context,
                                rtName = uiState.settings.rtName,
                                treasurerName = uiState.settings.treasurerName,
                                periodTitle = periodTitle,
                                transactions = periodTxs,
                                totalIncome = totalIn,
                                totalExpense = totalOut,
                                liquidBalance = uiState.dashboard.liquidBalance,
                                outstandingLoans = uiState.dashboard.outstandingLoanPrincipal
                            )
                            ReportExporter.printPdfFile(context, file, "Laporan Kas RT - $periodTitle")
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("print_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cetak / Simpan sebagai PDF")
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val file = ReportExporter.generatePdfReport(
                                    context = context,
                                    rtName = uiState.settings.rtName,
                                    treasurerName = uiState.settings.treasurerName,
                                    periodTitle = periodTitle,
                                    transactions = periodTxs,
                                    totalIncome = totalIn,
                                    totalExpense = totalOut,
                                    liquidBalance = uiState.dashboard.liquidBalance,
                                    outstandingLoans = uiState.dashboard.outstandingLoanPrincipal
                                )
                                ReportExporter.shareFile(context, file, "application/pdf", "Bagikan Laporan PDF")
                                onNotify("Laporan PDF siap dibagikan")
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = ReportExporter.generateCsvReport(context, periodTitle, periodTxs)
                                ReportExporter.shareFile(context, file, "text/csv", "Ekspor CSV / Excel")
                                onNotify("File CSV siap dibuka di Excel")
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button")
                        ) {
                            Icon(Icons.Default.TableView, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor CSV")
                        }
                    }
                }
            }

            if (byCategory.isNotEmpty()) {
                item {
                    Text("Rincian per Kategori", style = MaterialTheme.typography.titleMedium)
                }
                items(byCategory, key = { it.first }) { (cat, catIn, catOut) ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(cat, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                if (catIn > 0L) Text("+${Formatters.rupiah(catIn)}", style = MaterialTheme.typography.bodySmall, color = kasColors.income, fontWeight = FontWeight.Bold)
                                if (catOut > 0L) Text("-${Formatters.rupiah(catOut)}", style = MaterialTheme.typography.bodySmall, color = kasColors.expense, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
