package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncStatus {
    const val SYNCED = "SYNCED"
    const val PENDING = "PENDING"
}

object TxType {
    const val INCOME = "INCOME"
    const val EXPENSE = "EXPENSE"
}

object TxCategory {
    const val IURAN_WAJIB = "Iuran Wajib"
    const val DANA_SOSIAL = "Dana Sosial"
    const val UANG_PARTISIPASI = "Uang Partisipasi"
    const val ANGSURAN_PINJAMAN = "Angsuran Pinjaman"
    const val PENCAIRAN_PINJAMAN = "Pencairan Pinjaman"
    const val OPERASIONAL_RT = "Operasional RT"
    const val LAIN_LAIN = "Lain-lain"

    val all = listOf(
        IURAN_WAJIB,
        DANA_SOSIAL,
        UANG_PARTISIPASI,
        ANGSURAN_PINJAMAN,
        PENCAIRAN_PINJAMAN,
        OPERASIONAL_RT,
        LAIN_LAIN
    )

    val incomeCategories = listOf(
        IURAN_WAJIB,
        DANA_SOSIAL,
        UANG_PARTISIPASI,
        ANGSURAN_PINJAMAN,
        LAIN_LAIN
    )

    val expenseCategories = listOf(
        DANA_SOSIAL,
        UANG_PARTISIPASI,
        PENCAIRAN_PINJAMAN,
        OPERASIONAL_RT,
        LAIN_LAIN
    )
}

object PaymentMethod {
    const val TUNAI = "Tunai"
    const val TRANSFER = "Transfer"
    val all = listOf(TUNAI, TRANSFER)
}

object LoanStatus {
    const val ACTIVE = "ACTIVE"
    const val LUNAS = "LUNAS"
    const val PENDING_APPROVAL = "PENDING_APPROVAL"
}

@Entity(tableName = "residents")
data class ResidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val headName: String,
    val houseBlock: String,
    val whatsapp: String,
    val isActive: Boolean = true,
    val syncStatus: String = SyncStatus.SYNCED,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cash_transactions")
data class CashTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // INCOME or EXPENSE
    val category: String,
    val amount: Long,
    val dateEpochMillis: Long,
    val paymentMethod: String,
    val description: String,
    val recordedBy: String,
    val receiptPath: String? = null,
    val eventTag: String? = null,
    val personName: String? = null,
    val referenceType: String? = null,
    val referenceId: Long? = null,
    val syncStatus: String = SyncStatus.SYNCED,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "iuran_payments",
    indices = [Index(value = ["residentId", "year", "month"], unique = true)]
)
data class IuranPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val residentId: Long,
    val year: Int,
    val month: Int,
    val amount: Long,
    val paidAtMillis: Long,
    val paymentMethod: String = PaymentMethod.TUNAI,
    val transactionId: Long? = null,
    val syncStatus: String = SyncStatus.SYNCED
)

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val residentId: Long? = null,
    val borrowerName: String,
    val principalAmount: Long,
    val interestRatePercent: Double = 0.0, // flat % per month
    val tenorMonths: Int,
    val loanDateMillis: Long,
    val status: String = LoanStatus.ACTIVE,
    val notes: String = "",
    val disbursementTransactionId: Long? = null,
    val syncStatus: String = SyncStatus.SYNCED,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loan_payments",
    indices = [Index(value = ["loanId"])]
)
data class LoanPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val loanId: Long,
    val installmentNumber: Int,
    val principalPaid: Long,
    val interestPaid: Long,
    val totalPaid: Long,
    val paidAtMillis: Long,
    val paymentMethod: String = PaymentMethod.TUNAI,
    val notes: String = "",
    val transactionId: Long? = null,
    val syncStatus: String = SyncStatus.SYNCED
)
