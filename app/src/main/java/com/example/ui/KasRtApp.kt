package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.CashTransactionEntity
import com.example.data.db.TxType
import com.example.ui.components.PengurusLoginDialog
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.screens.BerandaScreen
import com.example.ui.screens.BukuKasScreen
import com.example.ui.screens.DanaSosialScreen
import com.example.ui.screens.DataWargaScreen
import com.example.ui.screens.IuranScreen
import com.example.ui.screens.LainnyaHubScreen
import com.example.ui.screens.LaporanScreen
import com.example.ui.screens.PengaturanScreen
import com.example.ui.screens.SimpanPinjamScreen
import com.example.ui.screens.UangPartisipasiScreen
import com.example.ui.theme.LocalKasColors
import com.example.util.Formatters
import kotlinx.coroutines.launch

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    BERANDA("Beranda", Icons.Filled.Home, Icons.Outlined.Home, "nav_beranda"),
    BUKU_KAS("Buku Kas", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "nav_buku_kas"),
    IURAN("Iuran", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_iuran"),
    PINJAMAN("Pinjaman", Icons.Filled.Handshake, Icons.Outlined.Handshake, "nav_pinjaman"),
    LAINNYA("Lainnya", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_lainnya")
}

enum class LainnyaRoute {
    HUB,
    DANA_SOSIAL,
    PARTISIPASI,
    DATA_WARGA,
    LAPORAN,
    PENGATURAN
}

@Composable
fun KasRtApp(viewModel: KasRtViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(MainTab.BERANDA) }
    var lainnyaRoute by remember { mutableStateOf(LainnyaRoute.HUB) }
    var showLoginDialog by remember { mutableStateOf(false) }
    var quickTxDetail by remember { mutableStateOf<CashTransactionEntity?>(null) }
    var previewReceiptPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val openSubRoute: (LainnyaRoute) -> Unit = { route ->
        currentTab = MainTab.LAINNYA
        lainnyaRoute = route
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            currentTab = tab
                            if (tab == MainTab.LAINNYA && selected) {
                                lainnyaRoute = LainnyaRoute.HUB
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainTab.BERANDA -> BerandaScreen(
                    uiState = uiState,
                    onModePillClick = { showLoginDialog = true },
                    onSyncClick = { viewModel.triggerManualSync() },
                    onOpenBukuKas = { currentTab = MainTab.BUKU_KAS },
                    onOpenIuran = { currentTab = MainTab.IURAN },
                    onOpenPinjaman = { currentTab = MainTab.PINJAMAN },
                    onOpenDanaSosial = { openSubRoute(LainnyaRoute.DANA_SOSIAL) },
                    onOpenPartisipasi = { openSubRoute(LainnyaRoute.PARTISIPASI) },
                    onTransactionClick = { quickTxDetail = it }
                )

                MainTab.BUKU_KAS -> BukuKasScreen(
                    uiState = uiState,
                    onRequestLogin = { showLoginDialog = true },
                    onSyncClick = { viewModel.triggerManualSync() },
                    onSaveTransaction = { existing, type, cat, amt, date, method, desc, person, eventTag, receipt, recorder ->
                        viewModel.saveTransaction(
                            existing, type, cat, amt, date, method, desc, person, eventTag, receipt, recorder
                        )
                    },
                    onDeleteTransaction = { viewModel.deleteTransaction(it) }
                )

                MainTab.IURAN -> IuranScreen(
                    uiState = uiState,
                    onRequestLogin = { showLoginDialog = true },
                    onSyncClick = { viewModel.triggerManualSync() },
                    onMarkPaid = { res, year, month, method ->
                        viewModel.markIuranPaid(res, year, month, method)
                    },
                    onUnmarkPaid = { pay, name -> viewModel.unmarkIuranPaid(pay, name) }
                )

                MainTab.PINJAMAN -> SimpanPinjamScreen(
                    uiState = uiState,
                    onRequestLogin = { showLoginDialog = true },
                    onSyncClick = { viewModel.triggerManualSync() },
                    onCreateLoan = { rId, name, prin, interest, tenor, date, method, notes, disburse ->
                        viewModel.createLoan(rId, name, prin, interest, tenor, date, method, notes, disburse)
                    },
                    onApproveLoan = { loan, method -> viewModel.approveLoan(loan, method) },
                    onRecordPayment = { loan, prin, interest, date, method, notes ->
                        viewModel.recordLoanPayment(loan, prin, interest, date, method, notes)
                    },
                    onDeleteLoan = { viewModel.deleteLoan(it) }
                )

                MainTab.LAINNYA -> when (lainnyaRoute) {
                    LainnyaRoute.HUB -> LainnyaHubScreen(
                        uiState = uiState,
                        onOpenDanaSosial = { lainnyaRoute = LainnyaRoute.DANA_SOSIAL },
                        onOpenPartisipasi = { lainnyaRoute = LainnyaRoute.PARTISIPASI },
                        onOpenDataWarga = { lainnyaRoute = LainnyaRoute.DATA_WARGA },
                        onOpenLaporan = { lainnyaRoute = LainnyaRoute.LAPORAN },
                        onOpenPengaturan = { lainnyaRoute = LainnyaRoute.PENGATURAN },
                        onModeCardClick = { showLoginDialog = true },
                        onSyncClick = { viewModel.triggerManualSync() }
                    )

                    LainnyaRoute.DANA_SOSIAL -> DanaSosialScreen(
                        uiState = uiState,
                        onBack = { lainnyaRoute = LainnyaRoute.HUB },
                        onRequestLogin = { showLoginDialog = true },
                        onAddSocialFund = { isInc, person, amt, date, method, desc, receipt ->
                            viewModel.addSocialFund(isInc, person, amt, date, method, desc, receipt)
                        },
                        onTransactionClick = { quickTxDetail = it }
                    )

                    LainnyaRoute.PARTISIPASI -> UangPartisipasiScreen(
                        uiState = uiState,
                        onBack = { lainnyaRoute = LainnyaRoute.HUB },
                        onRequestLogin = { showLoginDialog = true },
                        onAddParticipation = { isInc, source, event, amt, date, method, desc, receipt ->
                            viewModel.addParticipation(isInc, source, event, amt, date, method, desc, receipt)
                        },
                        onTransactionClick = { quickTxDetail = it }
                    )

                    LainnyaRoute.DATA_WARGA -> DataWargaScreen(
                        uiState = uiState,
                        onBack = { lainnyaRoute = LainnyaRoute.HUB },
                        onRequestLogin = { showLoginDialog = true },
                        onSaveResident = { existing, name, block, wa, active ->
                            viewModel.saveResident(existing, name, block, wa, active)
                        },
                        onDeleteResident = { viewModel.deleteResident(it) }
                    )

                    LainnyaRoute.LAPORAN -> LaporanScreen(
                        uiState = uiState,
                        onBack = { lainnyaRoute = LainnyaRoute.HUB },
                        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                    )

                    LainnyaRoute.PENGATURAN -> PengaturanScreen(
                        uiState = uiState,
                        onBack = { lainnyaRoute = LainnyaRoute.HUB },
                        onRequestLogin = { showLoginDialog = true },
                        onSaveSettings = { rt, name, email, iuran, interest, pin, pass ->
                            viewModel.updateSettings(rt, name, email, iuran, interest, pin, pass)
                        },
                        onToggleSimulateOffline = { viewModel.setSimulateOffline(it) },
                        onSyncNow = { viewModel.triggerManualSync() }
                    )
                }
            }
        }
    }

    if (showLoginDialog) {
        PengurusLoginDialog(
            isCurrentlyPengurus = uiState.settings.isPengurusMode,
            treasurerEmailHint = uiState.settings.treasurerEmail,
            onLoginPin = { viewModel.loginWithPin(it) },
            onLoginEmail = { email, pass -> viewModel.loginWithEmailPassword(email, pass) },
            onLogout = { viewModel.logoutPengurus() },
            onDismiss = { showLoginDialog = false }
        )
    }

    quickTxDetail?.let { tx ->
        val kasColors = LocalKasColors.current
        val isInc = tx.type == TxType.INCOME
        AlertDialog(
            onDismissRequest = { quickTxDetail = null },
            shape = RoundedCornerShape(22.dp),
            title = { Text(tx.category) },
            text = {
                Column {
                    Text(
                        Formatters.rupiah(tx.amount),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isInc) kasColors.income else kasColors.expense
                    )
                    Text("${Formatters.dateShort(tx.dateEpochMillis)} • ${tx.paymentMethod}", style = MaterialTheme.typography.bodySmall)
                    Text(tx.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                    if (!tx.personName.isNullOrBlank()) {
                        Text("Pihak: ${tx.personName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                    Text("Pencatat: ${tx.recordedBy}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            },
            confirmButton = {
                Button(onClick = {
                    quickTxDetail = null
                    currentTab = MainTab.BUKU_KAS
                }) {
                    Text("Buka Buku Kas")
                }
            },
            dismissButton = {
                if (!tx.receiptPath.isNullOrBlank()) {
                    TextButton(onClick = {
                        previewReceiptPath = tx.receiptPath
                        quickTxDetail = null
                    }) { Text("Lihat Nota") }
                } else {
                    TextButton(onClick = { quickTxDetail = null }) { Text("Tutup") }
                }
            }
        )
    }

    previewReceiptPath?.let { path ->
        ReceiptPreviewDialog(imagePath = path, onDismiss = { previewReceiptPath = null })
    }
}
