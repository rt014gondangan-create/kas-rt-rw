package com.example.data

import com.example.data.db.CashTransactionEntity
import com.example.data.db.IuranPaymentEntity
import com.example.data.db.KasRtDao
import com.example.data.db.LoanEntity
import com.example.data.db.LoanPaymentEntity
import com.example.data.db.LoanStatus
import com.example.data.db.ResidentEntity
import com.example.data.db.SyncStatus
import com.example.data.db.TxCategory
import com.example.data.db.TxType
import kotlinx.coroutines.flow.Flow
import kotlin.math.max
import kotlin.math.roundToLong

class KasRtRepository(private val dao: KasRtDao) {
    val residents: Flow<List<ResidentEntity>> = dao.observeResidents()
    val transactions: Flow<List<CashTransactionEntity>> = dao.observeTransactions()
    val iuranPayments: Flow<List<IuranPaymentEntity>> = dao.observeIuranPayments()
    val loans: Flow<List<LoanEntity>> = dao.observeLoans()
    val loanPayments: Flow<List<LoanPaymentEntity>> = dao.observeLoanPayments()

    suspend fun ensureSeeded(defaultIuran: Long) {
        SeedData.seedIfEmpty(dao, defaultIuran)
    }

    private fun statusFor(isOnline: Boolean): String =
        if (isOnline) SyncStatus.SYNCED else SyncStatus.PENDING

    suspend fun syncAllPending(): Int {
        var count = 0
        count += dao.markAllTransactionsSynced()
        count += dao.markAllIuranSynced()
        count += dao.markAllLoansSynced()
        count += dao.markAllLoanPaymentsSynced()
        count += dao.markAllResidentsSynced()
        return count
    }

    // --- Residents ---
    suspend fun saveResident(resident: ResidentEntity, isOnline: Boolean) {
        val updated = resident.copy(syncStatus = statusFor(isOnline))
        if (updated.id == 0L) {
            dao.insertResident(updated)
        } else {
            dao.updateResident(updated)
        }
    }

    suspend fun deleteResident(resident: ResidentEntity) {
        dao.deleteResident(resident)
    }

    // --- Cash Transactions ---
    suspend fun addTransaction(tx: CashTransactionEntity, isOnline: Boolean): Long {
        return dao.insertTransaction(tx.copy(syncStatus = statusFor(isOnline)))
    }

    suspend fun updateTransaction(tx: CashTransactionEntity, isOnline: Boolean) {
        dao.updateTransaction(tx.copy(syncStatus = statusFor(isOnline)))
    }

    suspend fun deleteTransaction(tx: CashTransactionEntity) {
        if (tx.referenceType == "IURAN" && tx.referenceId != null) {
            dao.deleteIuranPaymentById(tx.referenceId)
        }
        dao.deleteTransactionById(tx.id)
    }

    // --- Iuran Wajib (auto-links to Buku Kas) ---
    suspend fun markIuranPaid(
        resident: ResidentEntity,
        year: Int,
        month: Int,
        amount: Long,
        paymentMethod: String,
        recordedBy: String,
        monthName: String,
        isOnline: Boolean
    ) {
        val existing = dao.getIuranPayment(resident.id, year, month)
        if (existing != null) return

        val now = System.currentTimeMillis()
        val status = statusFor(isOnline)
        val txId = dao.insertTransaction(
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.IURAN_WAJIB,
                amount = amount,
                dateEpochMillis = now,
                paymentMethod = paymentMethod,
                description = "Iuran wajib ${resident.headName} ($monthName $year)",
                recordedBy = recordedBy,
                personName = resident.headName,
                referenceType = "IURAN",
                syncStatus = status,
                createdAt = now
            )
        )
        val payId = dao.insertIuranPayment(
            IuranPaymentEntity(
                residentId = resident.id,
                year = year,
                month = month,
                amount = amount,
                paidAtMillis = now,
                paymentMethod = paymentMethod,
                transactionId = txId,
                syncStatus = status
            )
        )
        val savedTx = dao.getTransactionById(txId)
        if (savedTx != null) {
            dao.updateTransaction(savedTx.copy(referenceId = payId))
        }
    }

    suspend fun unmarkIuranPaid(payment: IuranPaymentEntity) {
        payment.transactionId?.let { dao.deleteTransactionById(it) }
        dao.deleteIuranPaymentById(payment.id)
    }

    // --- Dana Sosial (auto-links to Buku Kas) ---
    suspend fun addSocialFundTransaction(
        isIncome: Boolean,
        personName: String,
        amount: Long,
        dateEpochMillis: Long,
        paymentMethod: String,
        description: String,
        recordedBy: String,
        receiptPath: String?,
        isOnline: Boolean
    ) {
        val descPrefix = if (isIncome) "Sumbangan sosial: $personName" else "Santunan: $personName"
        val finalDesc = if (description.isBlank()) descPrefix else "$descPrefix - ${description.trim()}"
        dao.insertTransaction(
            CashTransactionEntity(
                type = if (isIncome) TxType.INCOME else TxType.EXPENSE,
                category = TxCategory.DANA_SOSIAL,
                amount = amount,
                dateEpochMillis = dateEpochMillis,
                paymentMethod = paymentMethod,
                description = finalDesc,
                recordedBy = recordedBy,
                personName = personName.trim(),
                receiptPath = receiptPath,
                referenceType = "SOSIAL",
                syncStatus = statusFor(isOnline)
            )
        )
    }

    // --- Uang Partisipasi (auto-links to Buku Kas) ---
    suspend fun addParticipationTransaction(
        isIncome: Boolean,
        personOrSource: String,
        eventTag: String,
        amount: Long,
        dateEpochMillis: Long,
        paymentMethod: String,
        description: String,
        recordedBy: String,
        receiptPath: String?,
        isOnline: Boolean
    ) {
        val cleanEvent = eventTag.trim().ifBlank { "Kegiatan Umum RT" }
        val finalDesc = description.trim().ifBlank {
            if (isIncome) "Partisipasi $cleanEvent dari $personOrSource"
            else "Pengeluaran kegiatan $cleanEvent ($personOrSource)"
        }
        dao.insertTransaction(
            CashTransactionEntity(
                type = if (isIncome) TxType.INCOME else TxType.EXPENSE,
                category = TxCategory.UANG_PARTISIPASI,
                amount = amount,
                dateEpochMillis = dateEpochMillis,
                paymentMethod = paymentMethod,
                description = finalDesc,
                recordedBy = recordedBy,
                personName = personOrSource.trim(),
                eventTag = cleanEvent,
                receiptPath = receiptPath,
                referenceType = "PARTISIPASI",
                syncStatus = statusFor(isOnline)
            )
        )
    }

    // --- Simpan Pinjam (auto-links disbursement & installments to Buku Kas) ---
    suspend fun createLoan(
        residentId: Long?,
        borrowerName: String,
        principalAmount: Long,
        interestRatePercent: Double,
        tenorMonths: Int,
        loanDateMillis: Long,
        paymentMethod: String,
        notes: String,
        recordedBy: String,
        disburseImmediately: Boolean,
        isOnline: Boolean
    ) {
        val status = statusFor(isOnline)
        val loanStatus = if (disburseImmediately) LoanStatus.ACTIVE else LoanStatus.PENDING_APPROVAL
        val txId = if (disburseImmediately) {
            dao.insertTransaction(
                CashTransactionEntity(
                    type = TxType.EXPENSE,
                    category = TxCategory.PENCAIRAN_PINJAMAN,
                    amount = principalAmount,
                    dateEpochMillis = loanDateMillis,
                    paymentMethod = paymentMethod,
                    description = "Pencairan pinjaman warga: ${borrowerName.trim()} (tenor $tenorMonths bln)",
                    recordedBy = recordedBy,
                    personName = borrowerName.trim(),
                    referenceType = "LOAN_DISBURSE",
                    syncStatus = status
                )
            )
        } else null

        val loanId = dao.insertLoan(
            LoanEntity(
                residentId = residentId,
                borrowerName = borrowerName.trim(),
                principalAmount = principalAmount,
                interestRatePercent = interestRatePercent,
                tenorMonths = tenorMonths.coerceAtLeast(1),
                loanDateMillis = loanDateMillis,
                status = loanStatus,
                notes = notes.trim(),
                disbursementTransactionId = txId,
                syncStatus = status
            )
        )
        if (txId != null) {
            dao.getTransactionById(txId)?.let {
                dao.updateTransaction(it.copy(referenceId = loanId))
            }
        }
    }

    suspend fun approveAndDisburseLoan(
        loan: LoanEntity,
        paymentMethod: String,
        recordedBy: String,
        isOnline: Boolean
    ) {
        if (loan.status != LoanStatus.PENDING_APPROVAL) return
        val status = statusFor(isOnline)
        val txId = dao.insertTransaction(
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.PENCAIRAN_PINJAMAN,
                amount = loan.principalAmount,
                dateEpochMillis = System.currentTimeMillis(),
                paymentMethod = paymentMethod,
                description = "Pencairan pinjaman warga: ${loan.borrowerName} (tenor ${loan.tenorMonths} bln)",
                recordedBy = recordedBy,
                personName = loan.borrowerName,
                referenceType = "LOAN_DISBURSE",
                referenceId = loan.id,
                syncStatus = status
            )
        )
        dao.updateLoan(
            loan.copy(
                status = LoanStatus.ACTIVE,
                disbursementTransactionId = txId,
                syncStatus = status
            )
        )
    }

    suspend fun recordLoanPayment(
        loan: LoanEntity,
        principalPaid: Long,
        interestPaid: Long,
        paidAtMillis: Long,
        paymentMethod: String,
        notes: String,
        recordedBy: String,
        isOnline: Boolean
    ) {
        val existingPayments = dao.getPaymentsForLoan(loan.id)
        val totalPrincipalPaidSoFar = existingPayments.sumOf { it.principalPaid }
        val remainingBefore = max(0L, loan.principalAmount - totalPrincipalPaidSoFar)
        val effectivePrincipal = principalPaid.coerceIn(0L, remainingBefore)
        val effectiveInterest = interestPaid.coerceAtLeast(0L)
        val totalPaid = effectivePrincipal + effectiveInterest
        if (totalPaid <= 0L) return

        val installmentNumber = existingPayments.size + 1
        val status = statusFor(isOnline)

        val desc = if (effectiveInterest > 0L) {
            "Cicilan #$installmentNumber ${loan.borrowerName} (Pokok Rp${formatPlain(effectivePrincipal)} + Jasa Rp${formatPlain(effectiveInterest)})"
        } else {
            "Cicilan #$installmentNumber ${loan.borrowerName} (Pokok Rp${formatPlain(effectivePrincipal)})"
        }

        val txId = dao.insertTransaction(
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.ANGSURAN_PINJAMAN,
                amount = totalPaid,
                dateEpochMillis = paidAtMillis,
                paymentMethod = paymentMethod,
                description = desc,
                recordedBy = recordedBy,
                personName = loan.borrowerName,
                referenceType = "LOAN_PAYMENT",
                referenceId = loan.id,
                syncStatus = status
            )
        )

        dao.insertLoanPayment(
            LoanPaymentEntity(
                loanId = loan.id,
                installmentNumber = installmentNumber,
                principalPaid = effectivePrincipal,
                interestPaid = effectiveInterest,
                totalPaid = totalPaid,
                paidAtMillis = paidAtMillis,
                paymentMethod = paymentMethod,
                notes = notes.trim(),
                transactionId = txId,
                syncStatus = status
            )
        )

        val remainingAfter = max(0L, remainingBefore - effectivePrincipal)
        if (remainingAfter == 0L) {
            dao.updateLoan(loan.copy(status = LoanStatus.LUNAS, syncStatus = status))
        }
    }

    suspend fun deleteLoan(loan: LoanEntity) {
        val payments = dao.getPaymentsForLoan(loan.id)
        payments.forEach { it.transactionId?.let { txId -> dao.deleteTransactionById(txId) } }
        dao.deleteLoanPaymentsByLoanId(loan.id)
        loan.disbursementTransactionId?.let { dao.deleteTransactionById(it) }
        dao.deleteLoanById(loan.id)
    }

    private fun formatPlain(amount: Long): String {
        return "%,d".format(amount).replace(',', '.')
    }

    companion object {
        fun monthlyPrincipal(loan: LoanEntity): Long {
            if (loan.tenorMonths <= 0) return loan.principalAmount
            return (loan.principalAmount.toDouble() / loan.tenorMonths.toDouble()).roundToLong()
        }

        fun monthlyInterest(loan: LoanEntity): Long {
            if (loan.interestRatePercent <= 0.0) return 0L
            return (loan.principalAmount * (loan.interestRatePercent / 100.0)).roundToLong()
        }
    }
}
