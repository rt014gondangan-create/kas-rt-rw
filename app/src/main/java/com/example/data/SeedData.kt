package com.example.data

import com.example.data.db.CashTransactionEntity
import com.example.data.db.IuranPaymentEntity
import com.example.data.db.KasRtDao
import com.example.data.db.LoanEntity
import com.example.data.db.LoanPaymentEntity
import com.example.data.db.LoanStatus
import com.example.data.db.PaymentMethod
import com.example.data.db.ResidentEntity
import com.example.data.db.SyncStatus
import com.example.data.db.TxCategory
import com.example.data.db.TxType
import java.util.Calendar

object SeedData {
    private fun dateMillis(year: Int, month1Based: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1Based - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun shiftMonth(baseYear: Int, baseMonth1: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, baseYear)
            set(Calendar.MONTH, baseMonth1 - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    suspend fun seedIfEmpty(dao: KasRtDao, defaultIuran: Long = 5_000L) {
        if (dao.countResidents() > 0) return

        val nowCal = Calendar.getInstance()
        val curYear = nowCal.get(Calendar.YEAR)
        val curMonth = nowCal.get(Calendar.MONTH) + 1
        val curDay = nowCal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(5)
        val recorder = "Siti Rahmawati (Bendahara)"

        // 10 KK warga desa
        val residentSpecs = listOf(
            Triple("H. Budi Santoso", "Blok A-01", "081234567001"),
            Triple("Supriyadi", "Blok A-02", "081234567002"),
            Triple("Ibu Sri Wahyuni", "Blok A-03", "081234567003"),
            Triple("Agus Setiawan", "Blok A-04", "081234567004"),
            Triple("Siti Rahmawati", "Blok B-01", "081234567005"),
            Triple("M. Rizki Pratama", "Blok B-02", "081234567006"),
            Triple("Hendra Gunawan", "Blok B-03", "081234567007"),
            Triple("Dewi Lestari", "Blok C-01", "081234567008"),
            Triple("Yusuf Hidayat", "Blok C-02", "081234567009"),
            Triple("Rina Marlina", "Blok C-03", "081234567010")
        )
        val residents = residentSpecs.mapIndexed { idx, (name, block, wa) ->
            ResidentEntity(
                headName = name,
                houseBlock = block,
                whatsapp = wa,
                isActive = true,
                syncStatus = SyncStatus.SYNCED,
                createdAt = dateMillis(curYear, 1, idx + 1)
            )
        }
        val residentIds = dao.insertResidents(residents)

        // Seed modal awal kas RT 6 bulan lalu
        val (y5, m5) = shiftMonth(curYear, curMonth, -5)
        dao.insertTransaction(
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.LAIN_LAIN,
                amount = 2_450_000L,
                dateEpochMillis = dateMillis(y5, m5, 1),
                paymentMethod = PaymentMethod.TRANSFER,
                description = "Saldo awal pindahan buku kas periode sebelumnya",
                recordedBy = recorder,
                personName = "Kas RT Sebelumnya",
                syncStatus = SyncStatus.SYNCED
            )
        )

        // Seed Iuran Wajib 6 bulan terakhir (semua KK sebagian besar lunas, beberapa belum lunas bulan ini)
        val monthsBack = listOf(-5, -4, -3, -2, -1, 0)
        monthsBack.forEach { delta ->
            val (yr, mo) = shiftMonth(curYear, curMonth, delta)
            val paidCount = when (delta) {
                0 -> 7 // 7 dari 10 KK sudah lunas bulan ini
                -1 -> 9
                else -> 10
            }
            for (i in 0 until paidCount) {
                val rId = residentIds[i]
                val rName = residents[i].headName
                val day = (i + 2).coerceAtMost(if (delta == 0) curDay else 20)
                val txDate = dateMillis(yr, mo, day)
                val method = if (i % 3 == 0) PaymentMethod.TRANSFER else PaymentMethod.TUNAI
                val txId = dao.insertTransaction(
                    CashTransactionEntity(
                        type = TxType.INCOME,
                        category = TxCategory.IURAN_WAJIB,
                        amount = defaultIuran,
                        dateEpochMillis = txDate,
                        paymentMethod = method,
                        description = "Iuran wajib $rName (${monthLabel(mo)} $yr)",
                        recordedBy = recorder,
                        personName = rName,
                        referenceType = "IURAN",
                        syncStatus = SyncStatus.SYNCED
                    )
                )
                dao.insertIuranPayment(
                    IuranPaymentEntity(
                        residentId = rId,
                        year = yr,
                        month = mo,
                        amount = defaultIuran,
                        paidAtMillis = txDate,
                        paymentMethod = method,
                        transactionId = txId,
                        syncStatus = SyncStatus.SYNCED
                    )
                )
            }
        }

        // Seed Operasional RT 6 bulan terakhir supaya grafik 6 bulan tampak jelas & realistis
        val (y4, m4) = shiftMonth(curYear, curMonth, -4)
        val (y3, m3) = shiftMonth(curYear, curMonth, -3)
        val (y2, m2) = shiftMonth(curYear, curMonth, -2)
        val (y1, m1) = shiftMonth(curYear, curMonth, -1)

        val generalTxs = listOf(
            // Bulan -5
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.DANA_SOSIAL,
                amount = 400_000L,
                dateEpochMillis = dateMillis(y5, m5, 8),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Kolekte dana sosial warga & donatur",
                recordedBy = recorder,
                personName = "Kolektif Warga RT",
                referenceType = "SOSIAL"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.OPERASIONAL_RT,
                amount = 145_000L,
                dateEpochMillis = dateMillis(y5, m5, 18),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Bayar listrik pos ronda & lampu jalan",
                recordedBy = recorder,
                personName = "PLN / Token Listrik"
            ),
            // Bulan -4
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.UANG_PARTISIPASI,
                amount = 850_000L,
                dateEpochMillis = dateMillis(y4, m4, 6),
                paymentMethod = PaymentMethod.TRANSFER,
                description = "Donasi warga untuk perbaikan saluran air Blok B",
                recordedBy = recorder,
                personName = "H. Budi Santoso & Warga",
                eventTag = "Perbaikan Saluran Air",
                referenceType = "PARTISIPASI"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.UANG_PARTISIPASI,
                amount = 620_000L,
                dateEpochMillis = dateMillis(y4, m4, 15),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Pembelian semen, pasir & pipa paralon saluran Blok B",
                recordedBy = recorder,
                personName = "TB. Sumber Rejeki",
                eventTag = "Perbaikan Saluran Air",
                referenceType = "PARTISIPASI"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.OPERASIONAL_RT,
                amount = 120_000L,
                dateEpochMillis = dateMillis(y4, m4, 24),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Konsumsi kerja bakti bersih lingkungan",
                recordedBy = recorder,
                personName = "Warung Bu Tini"
            ),
            // Bulan -3
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.DANA_SOSIAL,
                amount = 350_000L,
                dateEpochMillis = dateMillis(y3, m3, 10),
                paymentMethod = PaymentMethod.TRANSFER,
                description = "Sumbangan dana sosial Bapak Hendra Gunawan",
                recordedBy = recorder,
                personName = "Hendra Gunawan",
                referenceType = "SOSIAL"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.DANA_SOSIAL,
                amount = 200_000L,
                dateEpochMillis = dateMillis(y3, m3, 21),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Santunan warga sakit (Ibu Sri Wahyuni)",
                recordedBy = recorder,
                personName = "Ibu Sri Wahyuni",
                referenceType = "SOSIAL"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.OPERASIONAL_RT,
                amount = 165_000L,
                dateEpochMillis = dateMillis(y3, m3, 25),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Token listrik pos kamling & ATK surat RT",
                recordedBy = recorder,
                personName = "PLN & Fotokopi"
            ),
            // Bulan -2
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.UANG_PARTISIPASI,
                amount = 1_250_000L,
                dateEpochMillis = dateMillis(y2, m2, 5),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Partisipasi sukarela peringatan HUT RI & jalan sehat",
                recordedBy = recorder,
                personName = "Partisipasi Warga & Sponsor",
                eventTag = "Kerja Bakti & Peringatan Desa",
                referenceType = "PARTISIPASI"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.UANG_PARTISIPASI,
                amount = 980_000L,
                dateEpochMillis = dateMillis(y2, m2, 17),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Doorprize, tenda & konsumsi kegiatan warga",
                recordedBy = recorder,
                personName = "Panitia Kegiatan RT",
                eventTag = "Kerja Bakti & Peringatan Desa",
                referenceType = "PARTISIPASI"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.OPERASIONAL_RT,
                amount = 110_000L,
                dateEpochMillis = dateMillis(y2, m2, 26),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Iuran kebersihan sampah lingkungan",
                recordedBy = recorder,
                personName = "Petugas Kebersihan"
            ),
            // Bulan -1
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.DANA_SOSIAL,
                amount = 300_000L,
                dateEpochMillis = dateMillis(y1, m1, 9),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Jimpitan & sumbangan sosial bulanan",
                recordedBy = recorder,
                personName = "Kolektif Warga RT",
                referenceType = "SOSIAL"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.OPERASIONAL_RT,
                amount = 150_000L,
                dateEpochMillis = dateMillis(y1, m1, 20),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Listrik pos ronda & penggantian bohlam gang B",
                recordedBy = recorder,
                personName = "Toko Listrik Jaya"
            ),
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.UANG_PARTISIPASI,
                amount = 450_000L,
                dateEpochMillis = dateMillis(y1, m1, 22),
                paymentMethod = PaymentMethod.TRANSFER,
                description = "Partisipasi pengecatan gapura dusun",
                recordedBy = recorder,
                personName = "Agus Setiawan & Warga",
                eventTag = "Pengecatan Gapura Dusun",
                referenceType = "PARTISIPASI"
            ),
            // Bulan ini
            CashTransactionEntity(
                type = TxType.INCOME,
                category = TxCategory.DANA_SOSIAL,
                amount = 250_000L,
                dateEpochMillis = dateMillis(curYear, curMonth, (curDay - 3).coerceAtLeast(1)),
                paymentMethod = PaymentMethod.TRANSFER,
                description = "Sumbangan dana sosial Bapak Yusuf Hidayat",
                recordedBy = recorder,
                personName = "Yusuf Hidayat",
                referenceType = "SOSIAL"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.OPERASIONAL_RT,
                amount = 135_000L,
                dateEpochMillis = dateMillis(curYear, curMonth, (curDay - 2).coerceAtLeast(1)),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Pembelian buku kas, tinta stempel & token pos ronda",
                recordedBy = recorder,
                personName = "Koperasi Desa"
            ),
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.DANA_SOSIAL,
                amount = 150_000L,
                dateEpochMillis = dateMillis(curYear, curMonth, (curDay - 1).coerceAtLeast(1)),
                paymentMethod = PaymentMethod.TUNAI,
                description = "Tali asih kelahiran putra keluarga Rina Marlina",
                recordedBy = recorder,
                personName = "Rina Marlina",
                referenceType = "SOSIAL"
            )
        )
        dao.insertTransactions(generalTxs)

        // Seed 3 Simpan Pinjam (1 Lunas, 1 Aktif, 1 Menunggu Persetujuan / Baru)
        // Pinjaman 1: Supriyadi - Rp 600.000, jasa 1%/bln, tenor 3 bln (LUNAS)
        val loan1Date = dateMillis(y4, m4, 5)
        val loan1DisbTx = dao.insertTransaction(
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.PENCAIRAN_PINJAMAN,
                amount = 600_000L,
                dateEpochMillis = loan1Date,
                paymentMethod = PaymentMethod.TUNAI,
                description = "Pencairan pinjaman warga: Supriyadi (tenor 3 bln)",
                recordedBy = recorder,
                personName = "Supriyadi",
                referenceType = "LOAN_DISBURSE"
            )
        )
        val loan1Id = dao.insertLoan(
            LoanEntity(
                residentId = residentIds[1],
                borrowerName = "Supriyadi",
                principalAmount = 600_000L,
                interestRatePercent = 1.0,
                tenorMonths = 3,
                loanDateMillis = loan1Date,
                status = LoanStatus.LUNAS,
                notes = "Modal warung sembako kecil",
                disbursementTransactionId = loan1DisbTx
            )
        )
        val loan1PayMonths = listOf(-3 to 1, -2 to 2, -1 to 3)
        loan1PayMonths.forEach { (delta, instNo) ->
            val (py, pm) = shiftMonth(curYear, curMonth, delta)
            val pDate = dateMillis(py, pm, 10)
            val txId = dao.insertTransaction(
                CashTransactionEntity(
                    type = TxType.INCOME,
                    category = TxCategory.ANGSURAN_PINJAMAN,
                    amount = 206_000L,
                    dateEpochMillis = pDate,
                    paymentMethod = PaymentMethod.TUNAI,
                    description = "Cicilan #$instNo Supriyadi (Pokok Rp200.000 + Jasa Rp6.000)",
                    recordedBy = recorder,
                    personName = "Supriyadi",
                    referenceType = "LOAN_PAYMENT",
                    referenceId = loan1Id
                )
            )
            dao.insertLoanPayment(
                LoanPaymentEntity(
                    loanId = loan1Id,
                    installmentNumber = instNo,
                    principalPaid = 200_000L,
                    interestPaid = 6_000L,
                    totalPaid = 206_000L,
                    paidAtMillis = pDate,
                    paymentMethod = PaymentMethod.TUNAI,
                    notes = "Angsuran ke-$instNo",
                    transactionId = txId
                )
            )
        }

        // Pinjaman 2: Agus Setiawan - Rp 1.000.000, jasa 1%/bln, tenor 5 bln (AKTIF, sudah cicil 2x)
        val loan2Date = dateMillis(y2, m2, 8)
        val loan2DisbTx = dao.insertTransaction(
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.PENCAIRAN_PINJAMAN,
                amount = 1_000_000L,
                dateEpochMillis = loan2Date,
                paymentMethod = PaymentMethod.TRANSFER,
                description = "Pencairan pinjaman warga: Agus Setiawan (tenor 5 bln)",
                recordedBy = recorder,
                personName = "Agus Setiawan",
                referenceType = "LOAN_DISBURSE"
            )
        )
        val loan2Id = dao.insertLoan(
            LoanEntity(
                residentId = residentIds[3],
                borrowerName = "Agus Setiawan",
                principalAmount = 1_000_000L,
                interestRatePercent = 1.0,
                tenorMonths = 5,
                loanDateMillis = loan2Date,
                status = LoanStatus.ACTIVE,
                notes = "Biaya servis motor & kebutuhan sekolah anak",
                disbursementTransactionId = loan2DisbTx
            )
        )
        val loan2PayMonths = listOf(-1 to 1, 0 to 2)
        loan2PayMonths.forEach { (delta, instNo) ->
            val (py, pm) = shiftMonth(curYear, curMonth, delta)
            val pDay = if (delta == 0) (curDay - 1).coerceAtLeast(1) else 12
            val pDate = dateMillis(py, pm, pDay)
            val txId = dao.insertTransaction(
                CashTransactionEntity(
                    type = TxType.INCOME,
                    category = TxCategory.ANGSURAN_PINJAMAN,
                    amount = 210_000L,
                    dateEpochMillis = pDate,
                    paymentMethod = PaymentMethod.TUNAI,
                    description = "Cicilan #$instNo Agus Setiawan (Pokok Rp200.000 + Jasa Rp10.000)",
                    recordedBy = recorder,
                    personName = "Agus Setiawan",
                    referenceType = "LOAN_PAYMENT",
                    referenceId = loan2Id
                )
            )
            dao.insertLoanPayment(
                LoanPaymentEntity(
                    loanId = loan2Id,
                    installmentNumber = instNo,
                    principalPaid = 200_000L,
                    interestPaid = 10_000L,
                    totalPaid = 210_000L,
                    paidAtMillis = pDate,
                    paymentMethod = PaymentMethod.TUNAI,
                    notes = "Angsuran ke-$instNo",
                    transactionId = txId
                )
            )
        }

        // Pinjaman 3: Dewi Lestari - Rp 500.000, jasa 0%, tenor 5 bln (AKTIF, baru dicairkan bulan ini)
        val loan3Date = dateMillis(curYear, curMonth, 2)
        val loan3DisbTx = dao.insertTransaction(
            CashTransactionEntity(
                type = TxType.EXPENSE,
                category = TxCategory.PENCAIRAN_PINJAMAN,
                amount = 500_000L,
                dateEpochMillis = loan3Date,
                paymentMethod = PaymentMethod.TUNAI,
                description = "Pencairan pinjaman sosial 0%: Dewi Lestari (tenor 5 bln)",
                recordedBy = recorder,
                personName = "Dewi Lestari",
                referenceType = "LOAN_DISBURSE"
            )
        )
        dao.insertLoan(
            LoanEntity(
                residentId = residentIds[7],
                borrowerName = "Dewi Lestari",
                principalAmount = 500_000L,
                interestRatePercent = 0.0,
                tenorMonths = 5,
                loanDateMillis = loan3Date,
                status = LoanStatus.ACTIVE,
                notes = "Pinjaman tanpa jasa (0%) untuk kebutuhan mendesak",
                disbursementTransactionId = loan3DisbTx
            )
        )
    }

    private fun monthLabel(month1: Int): String {
        val names = listOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
        )
        return names.getOrElse(month1 - 1) { "Jan" }
    }
}
