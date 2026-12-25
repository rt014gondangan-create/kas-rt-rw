package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ResidentEntity::class,
        CashTransactionEntity::class,
        IuranPaymentEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KasRtDatabase : RoomDatabase() {
    abstract fun kasRtDao(): KasRtDao

    companion object {
        @Volatile
        private var INSTANCE: KasRtDatabase? = null

        fun getInstance(context: Context): KasRtDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KasRtDatabase::class.java,
                    "kas_rt_rw_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
