package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.KasRtRepository
import com.example.data.db.CashTransactionEntity
import com.example.data.db.IuranPaymentEntity
import com.example.data.db.LoanEntity
import com.example.data.db.LoanPaymentEntity
import com.example.data.db.LoanStatus
import com.example.data.db.PaymentMethod
import com.example.data.db.ResidentEntity
import com.example.data.db.SyncStatus
import com.example.data.db.TxCategory
import com.example.data.db.TxType
import com.example.data.network.NetworkMonitor
import com.example.data.prefs.AppSettings
import com.example.data.prefs.SettingsRepository
import com.example.data.prefs.sha256
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.max

data class TransactionWithBalance(
    val transaction: CashTransactionEntity,
    val runningBalance: Long
)

data class MonthlyBarPoint(
    val year: Int,
    val month: Int,
    val label: String,
    val income: Long,
    val expense: Long
)

data class ParticipationEventRecap(
    val eventName: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val balance: Long,
    val entryCount: Int
)

data class LoanSummary(
    val loan: LoanEntity,
    val payments: List<LoanPaymentEntity>,
    val principalPaid: Long,
    val interestPaid: Long,
    val remainingPrincipal: Long,
    val monthlyPrincipalDue: Long,
    val monthlyInterestDue: Long
)

data class DashboardSummary(
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val liquidBalance: Long = 0L, // Kas siap pakai
    val outstandingLoanPrincipal: Long = 0L, // Pokok simpan pinjam beredar
    val totalNetWorth: Long = 0L, // Kas siap pakai + pokok beredar
    val iuranThisMonth: Long = 0L,
    val iuranPaidCountThisMonth: Int = 0,
    val activeResidentCount: Int = 0,
    val socialFundBalance: Long = 0L,
    val socialFundIncome: Long = 0L,
    val socialFundExpense: Long = 0L,
    val participationTotalIncome: Long = 0L,
    val participationTotalExpense: Long = 0L,
    val participationBalance: Long = 0L,
    val installmentsThisMonth: Long = 0L,
    val activeLoanCount: Int = 0,
    val pendingApprovalLoanCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val monthlyBars: List<MonthlyBarPoint> = emptyList(),
    val recentTransactions: List<TransactionWithBalance> = emptyList()
)

data class KasUiState(
    val isLoading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val isDeviceOnline: Boolean = true,
    val isEffectivelyOnline: Boolean = true,
    val residents: List<ResidentEntity> = emptyList(),
    val allTransactions: List<TransactionWithBalance> = emptyList(),
    val iuranPayments: List<IuranPaymentEntity> = emptyList(),
    val loanSummaries: List<LoanSummary> = emptyList(),
    val participationRecaps: List<ParticipationEventRecap> = emptyList(),
    val socialTransactions: List<CashTransactionEntity> = emptyList(),
    val participationTransactions: List<CashTransactionEntity> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary()
)

private data class RawDataBundle(
    val residents: List<ResidentEntity>,
    val transactions: List<CashTransactionEntity>,
    val iuranPayments: List<IuranPaymentEntity>,
    val loans: List<LoanEntity>,
    val loanPayments: List<LoanPaymentEntity>
)

class KasRtViewModel(
    private val repository: KasRtRepository,
    private val settingsRepository: SettingsRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    private val rawDataFlow = combine(
        repository.residents,
        repository.transactions,
        repository.iuranPayments,
        repository.loans,
        repository.loanPayments
    ) { residents, txs, iuran, loans, loanPays ->
        RawDataBundle(residents, txs, iuran, loans, loanPays)
    }

    val uiState: StateFlow<KasUiState> = combine(
        rawDataFlow,
        settingsRepository.settingsFlow,
        networkMonitor.isOnlineFlow
    ) { raw, settings, deviceOnline ->
        val effectivelyOnline = deviceOnline && !settings.simulateOfflineMode
        computeUiState(raw, settings, deviceOnline, effectivelyOnline)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KasUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            repository.ensureSeeded(s.defaultIuranAmount)
        }
        // Auto-sync queued offline records when connectivity is restored
        viewModelScope.launch {
            combine(
                networkMonitor.isOnlineFlow,
                settingsRepository.settingsFlow
            ) { online, s -> online && !s.simulateOfflineMode }.collect { online ->
                if (online) {
                    val synced = repository.syncAllPending()
                    if (synced > 0) {
                        settingsRepository.setLastSync(System.currentTimeMillis())
                        _toastMessage.tryEmit("$synced catatan tersinkron otomatis")
                    }
                }
            }
        }
    }

    private fun computeUiState(
        raw: RawDataBundle,
        settings: AppSettings,
        deviceOnline: Boolean,
        effectivelyOnline: Boolean
    ): KasUiState {
        // Compute running balance chronologically
        val ascending = raw.transactions.sortedWith(compareBy({ it.dateEpochMillis }, { it.id }))
        var running = 0L
        val withBalanceAsc = ascending.map { tx ->
            running += if (tx.type == TxType.INCOME) tx.amount else -tx.amount
            TransactionWithBalance(tx, running)
        }
        val withBalanceDesc = withBalanceAsc.reversed()

        val totalIncome = raw.transactions.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val totalExpense = raw.transactions.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val liquidBalance = totalIncome - totalExpense

        val (curYear, curMonth) = Formatters.currentYearMonth()

        val iuranThisMonth = raw.transactions.filter {
            it.type == TxType.INCOME &&
                it.category == TxCategory.IURAN_WAJIB &&
                Formatters.yearMonthOf(it.dateEpochMillis) == (curYear to curMonth)
        }.sumOf { it.amount }

        val activeResidents = raw.residents.filter { it.isActive }
        val paidResidentIdsThisMonth = raw.iuranPayments
            .filter { it.year == curYear && it.month == curMonth }
            .map { it.residentId }
            .toSet()
        val iuranPaidCount = activeResidents.count { it.id in paidResidentIdsThisMonth }

        // Dana Sosial
        val socialTxs = raw.transactions.filter { it.category == TxCategory.DANA_SOSIAL }
        val socialIn = socialTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val socialOut = socialTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val socialBalance = socialIn - socialOut

        // Uang Partisipasi
        val partTxs = raw.transactions.filter { it.category == TxCategory.UANG_PARTISIPASI }
        val partIn = partTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount }
        val partOut = partTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
        val partBalance = partIn - partOut
        val partRecaps = partTxs
            .groupBy { it.eventTag?.takeIf { tag -> tag.isNotBlank() } ?: "Kegiatan Umum RT" }
            .map { (eventName, list) ->
                val eIn = list.filter { it.type == TxType.INCOME }.sumOf { it.amount }
                val eOut = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
                ParticipationEventRecap(
                    eventName = eventName,
                    totalIncome = eIn,
                    totalExpense = eOut,
                    balance = eIn - eOut,
                    entryCount = list.size
                )
            }
            .sortedByDescending { it.totalIncome }

        // Simpan Pinjam
        val paymentsByLoan = raw.loanPayments.groupBy { it.loanId }
        val loanSummaries = raw.loans.map { loan ->
            val pays = (paymentsByLoan[loan.id] ?: emptyList()).sortedBy { it.installmentNumber }
            val prinPaid = pays.sumOf { it.principalPaid }
            val intPaid = pays.sumOf { it.interestPaid }
            val remaining = if (loan.status == LoanStatus.PENDING_APPROVAL) {
                loan.principalAmount
            } else {
                max(0L, loan.principalAmount - prinPaid)
            }
            LoanSummary(
                loan = loan,
                payments = pays,
                principalPaid = prinPaid,
                interestPaid = intPaid,
                remainingPrincipal = remaining,
                monthlyPrincipalDue = KasRtRepository.monthlyPrincipal(loan),
                monthlyInterestDue = KasRtRepository.monthlyInterest(loan)
            )
        }

        val activeLoanSummaries = loanSummaries.filter { it.loan.status == LoanStatus.ACTIVE }
        val outstandingPrincipal = activeLoanSummaries.sumOf { it.remainingPrincipal }
        val pendingApprovalCount = loanSummaries.count { it.loan.status == LoanStatus.PENDING_APPROVAL }
        val installmentsThisMonth = raw.loanPayments.filter {
            Formatters.yearMonthOf(it.paidAtMillis) == (curYear to curMonth)
        }.sumOf { it.totalPaid }

        // 6-month bar chart
        val bars = (5 downTo 0).map { back ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -back)
            }
            val yr = cal.get(Calendar.YEAR)
            val mo = cal.get(Calendar.MONTH) + 1
            val monthTxs = raw.transactions.filter {
                Formatters.yearMonthOf(it.dateEpochMillis) == (yr to mo)
            }
            MonthlyBarPoint(
                year = yr,
                month = mo,
                label = Formatters.monthNameShort(mo),
                income = monthTxs.filter { it.type == TxType.INCOME }.sumOf { it.amount },
                expense = monthTxs.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }
            )
        }

        // Offline sync queue count
        val pendingCount =
            raw.transactions.count { it.syncStatus == SyncStatus.PENDING } +
                raw.iuranPayments.count { it.syncStatus == SyncStatus.PENDING } +
                raw.loans.count { it.syncStatus == SyncStatus.PENDING } +
                raw.loanPayments.count { it.syncStatus == SyncStatus.PENDING } +
                raw.residents.count { it.syncStatus == SyncStatus.PENDING }

        val dashboard = DashboardSummary(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            liquidBalance = liquidBalance,
            outstandingLoanPrincipal = outstandingPrincipal,
            totalNetWorth = liquidBalance + outstandingPrincipal,
            iuranThisMonth = iuranThisMonth,
            iuranPaidCountThisMonth = iuranPaidCount,
            activeResidentCount = activeResidents.size,
            socialFundBalance = socialBalance,
            socialFundIncome = socialIn,
            socialFundExpense = socialOut,
            participationTotalIncome = partIn,
            participationTotalExpense = partOut,
            participationBalance = partBalance,
            installmentsThisMonth = installmentsThisMonth,
            activeLoanCount = activeLoanSummaries.size,
            pendingApprovalLoanCount = pendingApprovalCount,
            pendingSyncCount = pendingCount,
            monthlyBars = bars,
            recentTransactions = withBalanceDesc.take(5)
        )

        return KasUiState(
            isLoading = false,
            settings = settings,
            isDeviceOnline = deviceOnline,
            isEffectivelyOnline = effectivelyOnline,
            residents = raw.residents,
            allTransactions = withBalanceDesc,
            iuranPayments = raw.iuranPayments,
            loanSummaries = loanSummaries,
            participationRecaps = partRecaps,
            socialTransactions = socialTxs,
            participationTransactions = partTxs,
            dashboard = dashboard
        )
    }

    private fun recorderLabel(): String {
        val name = uiState.value.settings.treasurerName.ifBlank { "Bendahara" }
        return "$name (Bendahara)"
    }

    // --- Auth / Mode Pengurus ---
    fun loginWithPin(pin: String): Boolean {
        val ok = sha256(pin.trim()) == uiState.value.settings.pinHash
        if (ok) {
            viewModelScope.launch {
                settingsRepository.setPengurusMode(true)
                _toastMessage.tryEmit("Mode Pengurus aktif")
            }
        }
        return ok
    }

    fun loginWithEmailPassword(email: String, password: String): Boolean {
        val s = uiState.value.settings
        val ok = email.trim().equals(s.treasurerEmail.trim(), ignoreCase = true) &&
            sha256(password) == s.passwordHash
        if (ok) {
            viewModelScope.launch {
                settingsRepository.setPengurusMode(true)
                _toastMessage.tryEmit("Selamat datang, ${s.treasurerName}")
            }
        }
        return ok
    }

    fun logoutPengurus() {
        viewModelScope.launch {
            settingsRepository.setPengurusMode(false)
            _toastMessage.tryEmit("Kembali ke Mode Warga (hanya lihat)")
        }
    }

    // --- Offline Queue & Sync ---
    fun setSimulateOffline(offline: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSimulateOffline(offline)
            _toastMessage.tryEmit(
                if (offline) "Mode Offline diuji: input baru masuk antrean"
                else "Koneksi aktif kembali"
            )
        }
    }

    fun triggerManualSync() {
        if (!uiState.value.isEffectivelyOnline) {
            _toastMessage.tryEmit("Masih offline. Matikan mode offline atau cek koneksi internet.")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            val count = repository.syncAllPending()
            settingsRepository.setLastSync(System.currentTimeMillis())
            _isSyncing.value = false
            _toastMessage.tryEmit(
                if (count > 0) "$count data berhasil disinkronkan"
                else "Semua data sudah tersinkron"
            )
        }
    }

    // --- Settings ---
    fun updateSettings(
        rtName: String,
        treasurerName: String,
        treasurerEmail: String,
        defaultIuranAmount: Long,
        defaultInterestPercent: Double,
        newPin: String,
        newPassword: String
    ) {
        viewModelScope.launch {
            settingsRepository.updateProfileAndDefaults(
                rtName = rtName,
                treasurerName = treasurerName,
                treasurerEmail = treasurerEmail,
                defaultIuranAmount = defaultIuranAmount,
                defaultLoanInterestPercent = defaultInterestPercent
            )
            if (newPin.length >= 4) settingsRepository.updatePin(newPin)
            if (newPassword.length >= 4) settingsRepository.updatePassword(newPassword)
            _toastMessage.tryEmit("Pengaturan disimpan")
        }
    }

    // --- Transactions ---
    fun saveTransaction(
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
    ) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            if (existing == null) {
                repository.addTransaction(
                    CashTransactionEntity(
                        type = type,
                        category = category,
                        amount = amount,
                        dateEpochMillis = dateEpochMillis,
                        paymentMethod = paymentMethod,
                        description = description.trim(),
                        recordedBy = recordedBy.trim().ifBlank { recorderLabel() },
                        personName = personName.trim().ifBlank { null },
                        eventTag = eventTag.trim().ifBlank { null },
                        receiptPath = receiptPath
                    ),
                    isOnline = online
                )
            } else {
                repository.updateTransaction(
                    existing.copy(
                        type = type,
                        category = category,
                        amount = amount,
                        dateEpochMillis = dateEpochMillis,
                        paymentMethod = paymentMethod,
                        description = description.trim(),
                        recordedBy = recordedBy.trim().ifBlank { recorderLabel() },
                        personName = personName.trim().ifBlank { null },
                        eventTag = eventTag.trim().ifBlank { null },
                        receiptPath = receiptPath
                    ),
                    isOnline = online
                )
            }
            _toastMessage.tryEmit(
                if (online) "Transaksi disimpan ke Buku Kas"
                else "Disimpan di perangkat (Menunggu Sinkron)"
            )
        }
    }

    fun deleteTransaction(tx: CashTransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _toastMessage.tryEmit("Transaksi dihapus")
        }
    }

    // --- Iuran Wajib ---
    fun markIuranPaid(resident: ResidentEntity, year: Int, month: Int, paymentMethod: String = PaymentMethod.TUNAI) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            val amount = uiState.value.settings.defaultIuranAmount
            repository.markIuranPaid(
                resident = resident,
                year = year,
                month = month,
                amount = amount,
                paymentMethod = paymentMethod,
                recordedBy = recorderLabel(),
                monthName = Formatters.monthNameShort(month),
                isOnline = online
            )
            _toastMessage.tryEmit(
                if (online) "Iuran ${resident.headName} Lunas & masuk Buku Kas"
                else "Ditandai Lunas (Menunggu Sinkron)"
            )
        }
    }

    fun unmarkIuranPaid(payment: IuranPaymentEntity, residentName: String) {
        viewModelScope.launch {
            repository.unmarkIuranPaid(payment)
            _toastMessage.tryEmit("Status iuran $residentName dibatalkan")
        }
    }

    // --- Dana Sosial ---
    fun addSocialFund(
        isIncome: Boolean,
        personName: String,
        amount: Long,
        dateEpochMillis: Long,
        paymentMethod: String,
        description: String,
        receiptPath: String?
    ) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            repository.addSocialFundTransaction(
                isIncome = isIncome,
                personName = personName,
                amount = amount,
                dateEpochMillis = dateEpochMillis,
                paymentMethod = paymentMethod,
                description = description,
                recordedBy = recorderLabel(),
                receiptPath = receiptPath,
                isOnline = online
            )
            _toastMessage.tryEmit(
                if (online) (if (isIncome) "Sumbangan dicatat" else "Santunan dicatat")
                else "Disimpan offline (Menunggu Sinkron)"
            )
        }
    }

    // --- Uang Partisipasi ---
    fun addParticipation(
        isIncome: Boolean,
        sourceName: String,
        eventTag: String,
        amount: Long,
        dateEpochMillis: Long,
        paymentMethod: String,
        description: String,
        receiptPath: String?
    ) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            repository.addParticipationTransaction(
                isIncome = isIncome,
                personOrSource = sourceName,
                eventTag = eventTag,
                amount = amount,
                dateEpochMillis = dateEpochMillis,
                paymentMethod = paymentMethod,
                description = description,
                recordedBy = recorderLabel(),
                receiptPath = receiptPath,
                isOnline = online
            )
            _toastMessage.tryEmit(
                if (online) "Dana partisipasi dicatat ke Buku Kas"
                else "Disimpan offline (Menunggu Sinkron)"
            )
        }
    }

    // --- Simpan Pinjam ---
    fun createLoan(
        residentId: Long?,
        borrowerName: String,
        principalAmount: Long,
        interestRatePercent: Double,
        tenorMonths: Int,
        loanDateMillis: Long,
        paymentMethod: String,
        notes: String,
        disburseImmediately: Boolean
    ) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            repository.createLoan(
                residentId = residentId,
                borrowerName = borrowerName,
                principalAmount = principalAmount,
                interestRatePercent = interestRatePercent,
                tenorMonths = tenorMonths,
                loanDateMillis = loanDateMillis,
                paymentMethod = paymentMethod,
                notes = notes,
                recordedBy = recorderLabel(),
                disburseImmediately = disburseImmediately,
                isOnline = online
            )
            _toastMessage.tryEmit(
                when {
                    !online -> "Pinjaman disimpan offline (Menunggu Sinkron)"
                    disburseImmediately -> "Pinjaman dicairkan & tercatat di Buku Kas"
                    else -> "Pengajuan pinjaman disimpan (Menunggu Persetujuan)"
                }
            )
        }
    }

    fun approveLoan(loan: LoanEntity, paymentMethod: String = PaymentMethod.TUNAI) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            repository.approveAndDisburseLoan(loan, paymentMethod, recorderLabel(), online)
            _toastMessage.tryEmit("Pinjaman ${loan.borrowerName} disetujui & dicairkan")
        }
    }

    fun recordLoanPayment(
        loan: LoanEntity,
        principalPaid: Long,
        interestPaid: Long,
        paidAtMillis: Long,
        paymentMethod: String,
        notes: String
    ) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            repository.recordLoanPayment(
                loan = loan,
                principalPaid = principalPaid,
                interestPaid = interestPaid,
                paidAtMillis = paidAtMillis,
                paymentMethod = paymentMethod,
                notes = notes,
                recordedBy = recorderLabel(),
                isOnline = online
            )
            _toastMessage.tryEmit(
                if (online) "Cicilan tercatat & saldo kas bertambah"
                else "Cicilan disimpan offline (Menunggu Sinkron)"
            )
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoan(loan)
            _toastMessage.tryEmit("Data pinjaman dihapus")
        }
    }

    // --- Residents ---
    fun saveResident(existing: ResidentEntity?, headName: String, houseBlock: String, whatsapp: String, isActive: Boolean) {
        viewModelScope.launch {
            val online = uiState.value.isEffectivelyOnline
            val entity = existing?.copy(
                headName = headName.trim(),
                houseBlock = houseBlock.trim(),
                whatsapp = whatsapp.trim(),
                isActive = isActive
            ) ?: ResidentEntity(
                headName = headName.trim(),
                houseBlock = houseBlock.trim(),
                whatsapp = whatsapp.trim(),
                isActive = isActive
            )
            repository.saveResident(entity, online)
            _toastMessage.tryEmit(if (existing == null) "Warga ditambahkan" else "Data warga diperbarui")
        }
    }

    fun deleteResident(resident: ResidentEntity) {
        viewModelScope.launch {
            repository.deleteResident(resident)
            _toastMessage.tryEmit("Data warga dihapus")
        }
    }
}

class KasRtViewModelFactory(
    private val repository: KasRtRepository,
    private val settingsRepository: SettingsRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return KasRtViewModel(repository, settingsRepository, networkMonitor) as T
    }
}
