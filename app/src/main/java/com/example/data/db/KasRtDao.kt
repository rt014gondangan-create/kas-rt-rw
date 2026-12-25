package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KasRtDao {
    // Residents
    @Query("SELECT * FROM residents ORDER BY isActive DESC, houseBlock ASC, headName ASC")
    fun observeResidents(): Flow<List<ResidentEntity>>

    @Query("SELECT COUNT(*) FROM residents")
    suspend fun countResidents(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResident(resident: ResidentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResidents(residents: List<ResidentEntity>): List<Long>

    @Update
    suspend fun updateResident(resident: ResidentEntity)

    @Delete
    suspend fun deleteResident(resident: ResidentEntity)

    // Cash Transactions
    @Query("SELECT * FROM cash_transactions ORDER BY dateEpochMillis DESC, id DESC")
    fun observeTransactions(): Flow<List<CashTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: CashTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<CashTransactionEntity>): List<Long>

    @Update
    suspend fun updateTransaction(tx: CashTransactionEntity)

    @Query("DELETE FROM cash_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("SELECT * FROM cash_transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): CashTransactionEntity?

    // Iuran Wajib
    @Query("SELECT * FROM iuran_payments ORDER BY year DESC, month DESC")
    fun observeIuranPayments(): Flow<List<IuranPaymentEntity>>

    @Query("SELECT * FROM iuran_payments WHERE residentId = :residentId AND year = :year AND month = :month LIMIT 1")
    suspend fun getIuranPayment(residentId: Long, year: Int, month: Int): IuranPaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIuranPayment(payment: IuranPaymentEntity): Long

    @Query("DELETE FROM iuran_payments WHERE id = :id")
    suspend fun deleteIuranPaymentById(id: Long)

    // Loans
    @Query("SELECT * FROM loans ORDER BY loanDateMillis DESC, id DESC")
    fun observeLoans(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE id = :id LIMIT 1")
    suspend fun getLoanById(id: Long): LoanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: LoanEntity): Long

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Query("DELETE FROM loans WHERE id = :id")
    suspend fun deleteLoanById(id: Long)

    // Loan Payments
    @Query("SELECT * FROM loan_payments ORDER BY paidAtMillis DESC, id DESC")
    fun observeLoanPayments(): Flow<List<LoanPaymentEntity>>

    @Query("SELECT * FROM loan_payments WHERE loanId = :loanId ORDER BY installmentNumber ASC, paidAtMillis ASC")
    suspend fun getPaymentsForLoan(loanId: Long): List<LoanPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoanPayment(payment: LoanPaymentEntity): Long

    @Query("DELETE FROM loan_payments WHERE loanId = :loanId")
    suspend fun deleteLoanPaymentsByLoanId(loanId: Long)

    // Offline Sync Queue Management
    @Query("UPDATE cash_transactions SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markAllTransactionsSynced(): Int

    @Query("UPDATE iuran_payments SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markAllIuranSynced(): Int

    @Query("UPDATE loans SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markAllLoansSynced(): Int

    @Query("UPDATE loan_payments SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markAllLoanPaymentsSynced(): Int

    @Query("UPDATE residents SET syncStatus = 'SYNCED' WHERE syncStatus = 'PENDING'")
    suspend fun markAllResidentsSynced(): Int
}
