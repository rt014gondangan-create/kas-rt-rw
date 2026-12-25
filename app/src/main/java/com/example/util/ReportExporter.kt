package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.db.CashTransactionEntity
import com.example.data.db.TxType
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ReportExporter {
    fun generatePdfReport(
        context: Context,
        rtName: String,
        treasurerName: String,
        periodTitle: String,
        transactions: List<CashTransactionEntity>,
        totalIncome: Long,
        totalExpense: Long,
        liquidBalance: Long,
        outstandingLoans: Long
    ): File {
        val pdf = PdfDocument()
        val pageWidth = 595 // A4 width in pt
        val pageHeight = 842 // A4 height in pt
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val headerBgPaint = Paint().apply { color = Color.parseColor("#14532D") }
        val lightBgPaint = Paint().apply { color = Color.parseColor("#F0F7F2") }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCFCE7")
            textSize = 11f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F1F15")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 9.5f
        }
        val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#15803D")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B91C1C")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val smallMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }

        val sorted = transactions.sortedWith(compareBy({ it.dateEpochMillis }, { it.id }))
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin

        // Header banner
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 72f, 8f, 8f, headerBgPaint)
        canvas.drawText("LAPORAN KEUANGAN KAS RT/RW", margin + 16f, y + 28f, titlePaint)
        canvas.drawText("$rtName  •  Periode: $periodTitle", margin + 16f, y + 48f, subtitlePaint)
        canvas.drawText(
            "Dicetak: ${Formatters.dateShort(System.currentTimeMillis())}  •  Bendahara: $treasurerName",
            margin + 16f,
            y + 62f,
            subtitlePaint
        )
        y += 88f

        // Summary box
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 64f, 6f, 6f, lightBgPaint)
        val colW = contentWidth / 4f
        val labels = listOf("Total Pemasukan", "Total Pengeluaran", "Saldo Kas Siap Pakai", "Pinjaman Beredar")
        val values = listOf(
            Formatters.rupiah(totalIncome),
            Formatters.rupiah(totalExpense),
            Formatters.rupiah(liquidBalance),
            Formatters.rupiah(outstandingLoans)
        )
        for (i in 0..3) {
            val x = margin + 12f + i * colW
            canvas.drawText(labels[i], x, y + 22f, smallMuted)
            val valPaint = when (i) {
                0 -> incomePaint
                1 -> expensePaint
                else -> headingPaint
            }
            canvas.drawText(values[i], x, y + 44f, valPaint)
        }
        y += 82f

        // Table header
        fun drawTableHeader() {
            canvas.drawRect(margin, y, pageWidth - margin, y + 22f, headerBgPaint)
            val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Tanggal", margin + 6f, y + 14f, hp)
            canvas.drawText("Kategori", margin + 72f, y + 14f, hp)
            canvas.drawText("Keterangan", margin + 168f, y + 14f, hp)
            canvas.drawText("Metode", margin + 355f, y + 14f, hp)
            canvas.drawText("Nominal", margin + 412f, y + 14f, hp)
            y += 22f
        }

        drawTableHeader()

        sorted.forEachIndexed { idx, tx ->
            if (y > pageHeight - 60f) {
                canvas.drawText("Halaman $pageNum", pageWidth - margin - 52f, pageHeight - 20f, smallMuted)
                pdf.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = margin
                drawTableHeader()
            }

            if (idx % 2 == 1) {
                canvas.drawRect(margin, y, pageWidth - margin, y + 20f, lightBgPaint)
            }
            canvas.drawText(Formatters.dateCompact(tx.dateEpochMillis), margin + 6f, y + 13.5f, textPaint)
            canvas.drawText(tx.category.take(18), margin + 72f, y + 13.5f, textPaint)
            canvas.drawText(tx.description.take(34), margin + 168f, y + 13.5f, textPaint)
            canvas.drawText(tx.paymentMethod, margin + 355f, y + 13.5f, textPaint)
            val isInc = tx.type == TxType.INCOME
            val amtText = (if (isInc) "+" else "-") + Formatters.rupiah(tx.amount)
            canvas.drawText(amtText, margin + 412f, y + 13.5f, if (isInc) incomePaint else expensePaint)
            canvas.drawLine(margin, y + 20f, pageWidth - margin, y + 20f, linePaint)
            y += 20f
        }

        if (sorted.isEmpty()) {
            canvas.drawText("Belum ada transaksi pada periode ini.", margin + 12f, y + 20f, smallMuted)
        }

        canvas.drawText("Halaman $pageNum  •  Dokumen transparan otomatis dari Kas RT/RW", margin, pageHeight - 20f, smallMuted)
        pdf.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = periodTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val outFile = File(dir, "laporan_kas_rt_${safeName}.pdf")
        FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
        pdf.close()
        return outFile
    }

    fun generateCsvReport(
        context: Context,
        periodTitle: String,
        transactions: List<CashTransactionEntity>
    ): File {
        val sb = StringBuilder()
        // UTF-8 BOM so Excel opens Indonesian characters cleanly
        sb.append('\uFEFF')
        sb.appendLine("Tanggal,Jenis,Kategori,Nominal (Rp),Metode,Pihak/Warga,Kegiatan,Keterangan,Pencatat,Status Sinkron,Saldo Berjalan (Rp)")
        var running = 0L
        transactions.sortedWith(compareBy({ it.dateEpochMillis }, { it.id })).forEach { tx ->
            running += if (tx.type == TxType.INCOME) tx.amount else -tx.amount
            val typeLabel = if (tx.type == TxType.INCOME) "Pemasukan" else "Pengeluaran"
            val syncLabel = if (tx.syncStatus == "PENDING") "Menunggu Sinkron" else "Tersinkron"
            sb.appendLine(
                listOf(
                    Formatters.dateShort(tx.dateEpochMillis),
                    typeLabel,
                    tx.category,
                    tx.amount.toString(),
                    tx.paymentMethod,
                    tx.personName.orEmpty(),
                    tx.eventTag.orEmpty(),
                    tx.description,
                    tx.recordedBy,
                    syncLabel,
                    running.toString()
                ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
            )
        }
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = periodTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val outFile = File(dir, "laporan_kas_rt_${safeName}.csv")
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        return outFile
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: android.os.ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination?.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
