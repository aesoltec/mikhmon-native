package com.aesoltec.mikhmon.core.print

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.FileOutputStream

/** Table imprimable générique (rapports de ventes, journal utilisateur…). */
data class PrintTable(
    val title: String,
    val subtitle: String? = null,
    val columns: List<String>,
    /** Largeur relative de chaque colonne (même taille si vide). */
    val columnWidths: List<Float> = emptyList(),
    val rows: List<List<String>>,
    val footer: String? = null,
)

/** Rendu PDF A4 d'un tableau via le PrintManager Android. */
class TablePrintAdapter(private val table: PrintTable) : PrintDocumentAdapter() {

    private var pageCount = 1

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: PrintDocumentAdapter.LayoutResultCallback,
        extras: Bundle?,
    ) {
        pageCount = pages()
        val info = PrintDocumentInfo.Builder("mikhmon-report.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageCount)
            .build()
        callback.onLayoutFinished(info, true)
    }

    private fun pages(): Int = if (table.rows.isEmpty()) 1 else (table.rows.size + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: PrintDocumentAdapter.WriteResultCallback,
    ) {
        val document = PdfDocument()
        try {
            for (pageIndex in 0 until pageCount) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                drawPage(page.canvas, pageIndex)
                document.finishPage(page)
            }
            FileOutputStream(destination.fileDescriptor).use { document.writeTo(it) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        } finally {
            document.close()
        }
    }

    private val paint = Paint().apply { isAntiAlias = true; color = Color.BLACK }

    private fun drawPage(canvas: Canvas, pageIndex: Int) {
        val margin = 32f
        var y = margin + 16f
        if (pageIndex == 0) {
            paint.textSize = 16f; paint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(table.title, margin, y, paint)
            y += 16f
            table.subtitle?.let {
                paint.textSize = 9f; paint.typeface = Typeface.DEFAULT
                canvas.drawText(it, margin, y, paint)
                y += 12f
            }
        } else {
            paint.textSize = 10f; paint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText("${table.title} · page ${pageIndex + 1}", margin, y, paint)
            y += 14f
        }

        val usable = PAGE_WIDTH - 2 * margin
        val widths = normalizedWidths()
        val xs = FloatArray(table.columns.size)
        var cursor = margin
        table.columns.indices.forEach { index ->
            xs[index] = cursor
            cursor += usable * widths[index]
        }

        paint.typeface = Typeface.DEFAULT_BOLD; paint.textSize = 8.5f
        table.columns.forEachIndexed { index, column ->
            canvas.drawText(clip(column, usable * widths[index] - 4f), xs[index], y, paint)
        }
        y += 4f
        paint.typeface = Typeface.DEFAULT
        canvas.drawLine(margin, y, PAGE_WIDTH - margin, y, paint)
        y += 12f

        paint.textSize = 8.5f
        val start = pageIndex * ROWS_PER_PAGE
        table.rows.drop(start).take(ROWS_PER_PAGE).forEach { row ->
            row.forEachIndexed { index, value ->
                if (index < xs.size) canvas.drawText(clip(value, usable * widths[index] - 4f), xs[index], y, paint)
            }
            y += 13f
        }

        if (pageIndex == pageCount - 1 && !table.footer.isNullOrBlank()) {
            y += 8f
            canvas.drawLine(margin, y - 10f, PAGE_WIDTH - margin, y - 10f, paint)
            paint.typeface = Typeface.DEFAULT_BOLD; paint.textSize = 10f
            canvas.drawText(table.footer, margin, y, paint)
        }
    }

    private fun normalizedWidths(): List<Float> {
        val widths = if (table.columnWidths.size == table.columns.size) table.columnWidths else List(table.columns.size) { 1f }
        val total = widths.sum().takeIf { it > 0f } ?: 1f
        return widths.map { it / total }
    }

    /** Tronque une valeur trop longue pour sa colonne. */
    private fun clip(value: String, maxWidth: Float): String {
        if (paint.measureText(value) <= maxWidth) return value
        var text = value
        while (text.length > 1 && paint.measureText("$text…") > maxWidth) text = text.dropLast(1)
        return "$text…"
    }

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val ROWS_PER_PAGE = 48
    }
}

/** Ouvre la boîte de dialogue d'impression Android pour un tableau. */
fun printTable(context: Context, table: PrintTable) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    printManager.print(
        "Mikhmon · ${table.title}",
        TablePrintAdapter(table),
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("mikhmon", "Mikhmon PDF", 300, 300))
            .build(),
    )
}
