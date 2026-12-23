package com.aesoltec.mikhmon.core.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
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
import com.aesoltec.mikhmon.R
import com.aesoltec.mikhmon.data.model.VoucherData
import com.aesoltec.mikhmon.data.model.VoucherTemplateConfig
import com.aesoltec.mikhmon.data.model.VoucherTemplateKind
import java.io.FileOutputStream

/**
 * Rendu et impression des vouchers sur Android via un PDF (PrintManager).
 * Reprend les trois gabarits Mikhmon : standard, small et thermal.
 */
class VoucherPrintAdapter(
    private val context: Context,
    private val vouchers: List<VoucherData>,
    private val kind: VoucherTemplateKind,
    private val template: VoucherTemplateConfig = VoucherTemplateConfig.defaults(kind),
    private val logoBitmap: Bitmap? = null,
) : PrintDocumentAdapter() {

    private val logo: Bitmap? by lazy {
        logoBitmap ?: runCatching { android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.mikhmon_logo) }.getOrNull()
    }
    private val qrCache = mutableMapOf<String, Bitmap?>()

    private val cardWidth = when (kind) {
        VoucherTemplateKind.DEFAULT -> 220f
        VoucherTemplateKind.SMALL -> 160f
        VoucherTemplateKind.THERMAL -> 180f
    }
    private val cardHeight = when (kind) {
        VoucherTemplateKind.DEFAULT -> 132f
        VoucherTemplateKind.SMALL -> 82f
        VoucherTemplateKind.THERMAL -> 240f
    }
    private val columns = when (kind) {
        VoucherTemplateKind.DEFAULT -> 2
        VoucherTemplateKind.SMALL -> 3
        VoucherTemplateKind.THERMAL -> 1
    }

    private fun perPage(): Int {
        val margin = 20f
        val gap = 8f
        val rows = ((PAGE_HEIGHT - 2 * margin) / (cardHeight + gap)).toInt().coerceAtLeast(1)
        return columns * rows
    }

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: PrintDocumentAdapter.LayoutResultCallback,
        extras: Bundle?,
    ) {
        val info = PrintDocumentInfo.Builder("mikhmon-vouchers.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageCount())
            .build()
        callback.onLayoutFinished(info, true)
    }

    private fun pageCount(): Int = if (vouchers.isEmpty()) 0 else (vouchers.size + perPage() - 1) / perPage()

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: PrintDocumentAdapter.WriteResultCallback,
    ) {
        val document = PdfDocument()
        try {
            val margin = 20f
            val gap = 8f
            var index = 0
            var pageNumber = 0
            while (index < vouchers.size) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber + 1).create()
                val page = document.startPage(pageInfo)
                drawPage(page.canvas, vouchers.drop(index).take(perPage()), margin, gap)
                document.finishPage(page)
                index += perPage()
                pageNumber++
            }
            FileOutputStream(destination.fileDescriptor).use { document.writeTo(it) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        } finally {
            document.close()
        }
    }

    private fun drawPage(canvas: Canvas, pageVouchers: List<VoucherData>, margin: Float, gap: Float) {
        val rows = ((PAGE_HEIGHT - 2 * margin) / (cardHeight + gap)).toInt().coerceAtLeast(1)
        pageVouchers.forEachIndexed { i, voucher ->
            val col = i % columns
            val row = (i / columns) % rows
            val x = margin + col * (cardWidth + gap)
            val y = margin + row * (cardHeight + gap)
            drawVoucher(canvas, x, y, voucher)
        }
    }

    private fun drawVoucher(canvas: Canvas, x: Float, y: Float, voucher: VoucherData) {
        canvas.save()
        canvas.clipRect(x, y, x + cardWidth, y + cardHeight)
        val border = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = Color.BLACK }
        canvas.drawRect(x, y, x + cardWidth, y + cardHeight, border)

        val padding = 5f
        var cursorY = y + padding + 8f
        val innerWidth = cardWidth - padding * 2

        // En-tête : logo + nom du hotspot + numéro
        var headerX = x + padding
        if (template.showLogo) {
            logo?.let {
                val height = 14f
                val width = (it.width.toFloat() / it.height * height).coerceAtMost(30f)
                canvas.drawBitmap(it, null, Rect(headerX.toInt(), (cursorY - 10).toInt(), (headerX + width).toInt(), (cursorY + 4).toInt()), Paint())
                headerX += width + 4f
            }
        }
        val headerLabel = buildString {
            append(voucher.hotspotName)
            if (template.showNumber) append(" [${voucher.number}]")
        }
        text(canvas, headerLabel, headerX, cursorY, 10f, bold = true)
        if (template.headerText.isNotBlank()) {
            cursorY += 8f
            text(canvas, template.headerText, x + padding, cursorY, 6.5f)
        }
        cursorY += 4f
        canvas.drawLine(x + padding, cursorY, x + cardWidth - padding, cursorY, border)
        cursorY += 10f

        // Corps : identifiants
        val qr = if (voucher.qrRequested && template.showQr) {
            qrCache.getOrPut(voucher.qrPayload) { QrCode.bitmap(voucher.qrPayload) }
        } else null
        val qrSize = when (kind) {
            VoucherTemplateKind.DEFAULT -> 46f
            VoucherTemplateKind.SMALL -> 32f
            VoucherTemplateKind.THERMAL -> 90f
        }
        val bodyWidth = if (qr != null) innerWidth - qrSize - 6f else innerWidth

        if (voucher.userMode == "vc") {
            if (template.showBrandLine) {
                text(canvas, "Par AESOLTEC AFRIQUE", x + padding, cursorY, 7f, center = true, width = bodyWidth)
                cursorY += 9f
            }
            boxed(canvas, voucher.username, x + padding, cursorY, bodyWidth, 18f, 13f, border)
            cursorY += 22f
        } else {
            val labelY = cursorY
            if (kind == VoucherTemplateKind.SMALL) {
                text(canvas, "ID", x + padding, labelY, 7f)
                text(canvas, "Mot de passe", x + padding + bodyWidth / 2, labelY, 7f)
                cursorY += 3f
                boxed(canvas, voucher.username, x + padding, cursorY, bodyWidth / 2 - 2, 16f, 11f, border)
                boxed(canvas, voucher.password, x + padding + bodyWidth / 2, cursorY, bodyWidth / 2 - 2, 16f, 11f, border)
                cursorY += 20f
            } else {
                text(canvas, "Username", x + padding, labelY, 7f)
                text(canvas, "Password", x + padding + bodyWidth / 2, labelY, 7f)
                cursorY += 3f
                boxed(canvas, voucher.username, x + padding, cursorY, bodyWidth / 2 - 2, 18f, 12f, border)
                boxed(canvas, voucher.password, x + padding + bodyWidth / 2, cursorY, bodyWidth / 2 - 2, 18f, 12f, border)
                cursorY += 22f
            }
        }

        qr?.let {
            val left = x + cardWidth - padding - qrSize
            val top = y + 22f
            canvas.drawBitmap(it, null, Rect(left.toInt(), top.toInt(), (left + qrSize).toInt(), (top + qrSize).toInt()), Paint())
        }

        // Pied : validité, durée, données, prix
        cursorY = y + cardHeight - (if (kind == VoucherTemplateKind.SMALL) 20f else 30f)
        canvas.drawLine(x + padding, cursorY - 8f, x + cardWidth - padding, cursorY - 8f, border)
        val limits = listOfNotNull(
            voucher.validity.takeIf { template.showValidity && it.isNotBlank() },
            voucher.timeLimit.takeIf { template.showTimeLimit && it.isNotBlank() },
            voucher.dataLimit.takeIf { template.showDataLimit && it.isNotBlank() },
            voucher.price.takeIf { template.showPrice && it.isNotBlank() },
        ).joinToString(" ")
        text(canvas, limits, x + padding, cursorY, 9.5f, bold = true)
        cursorY += 11f
        if (template.showLoginUrl && voucher.dnsName.isNotBlank()) {
            text(canvas, "Login: http://${voucher.dnsName}", x + padding, cursorY, 7.5f, bold = true)
        }
        val footer = listOfNotNull(
            template.footerText.takeIf { it.isNotBlank() },
            voucher.comment.takeIf { template.showComment && it.isNotBlank() },
            voucher.profile.takeIf { template.showProfile && it.isNotBlank() },
        ).joinToString(" · ")
        if (footer.isNotBlank()) {
            cursorY += 8f
            text(canvas, footer, x + padding, cursorY, 6.5f)
        }
        canvas.restore()
    }

    private val textPaint = Paint().apply {
        isAntiAlias = true
        color = Color.BLACK
        typeface = Typeface.DEFAULT
    }

    private fun text(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        size: Float,
        bold: Boolean = false,
        center: Boolean = false,
        width: Float? = null,
    ) {
        textPaint.textSize = size
        textPaint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textPaint.textAlign = if (center && width != null) Paint.Align.CENTER else Paint.Align.LEFT
        val drawX = if (center && width != null) x + width / 2 else x
        canvas.drawText(value, drawX, y, textPaint)
    }

    private fun boxed(canvas: Canvas, value: String, x: Float, y: Float, width: Float, height: Float, textSize: Float, border: Paint) {
        canvas.drawRect(x, y - height + 4f, x + width, y + 4f, border)
        text(canvas, value, x + 3f, y, textSize, bold = true)
    }

    private companion object {
        // A4 portrait en points (1/72 pouce).
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
    }
}

/** Lance la boîte de dialogue d'impression Android pour une série de vouchers. */
fun printVouchers(
    context: Context,
    vouchers: List<VoucherData>,
    kind: VoucherTemplateKind,
    template: VoucherTemplateConfig = VoucherTemplateConfig.defaults(kind),
    logoBitmap: Bitmap? = null,
) {
    if (vouchers.isEmpty()) return
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val jobName = "Mikhmon · ${kind.label} (${vouchers.size})"
    printManager.print(
        jobName,
        VoucherPrintAdapter(context, vouchers, kind, template, logoBitmap),
        PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("mikhmon", "Mikhmon PDF", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build(),
    )
}
