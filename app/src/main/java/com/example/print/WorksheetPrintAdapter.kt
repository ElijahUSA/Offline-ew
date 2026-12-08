package com.example.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.CatalogueWork
import java.io.FileOutputStream
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil

object WorksheetSort {
    /**
     * Ordered by artist's catalogue number ascending;
     * works without a catalogue number follow, sorted by reference code.
     */
    fun sortForWorksheet(works: List<CatalogueWork>): List<CatalogueWork> =
        works.sortedWith(
            compareBy<CatalogueWork>(
                { it.catalogNumber == null },
                { it.catalogNumber ?: Int.MAX_VALUE },
                { it.referenceCode },
            ),
        )
}

fun launchOfflineWorksheetPrint(
    context: Context,
    works: List<CatalogueWork>,
    subtitleNote: String,
) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val sorted = WorksheetSort.sortForWorksheet(works)
    val attributes = PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.NA_LETTER.asLandscape())
        .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
        .setMinMargins(PrintAttributes.Margins(320, 320, 320, 320))
        .build()

    printManager.print(
        "Ejay_Weiss_Catalogue_Worksheet",
        WorksheetPrintAdapter(context.applicationContext, sorted, subtitleNote),
        attributes,
    )
}

/**
 * 100% offline native PDF PrintDocumentAdapter rendering the landscape Catalogue Worksheet
 * with embedded asset photographs and hand-write fill-in baselines.
 */
class WorksheetPrintAdapter(
    private val context: Context,
    private val works: List<CatalogueWork>,
    private val subtitleNote: String,
) : PrintDocumentAdapter() {

    private var printAttributes: PrintAttributes? = null
    private val rowsPerPage = 5
    private val totalPages: Int
        get() = maxOf(1, ceil(works.size.toDouble() / rowsPerPage).toInt())

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        printAttributes = newAttributes
        val info = PrintDocumentInfo.Builder("ejay-weiss-catalogue-worksheet.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(totalPages)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        val attrs = printAttributes ?: PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.NA_LETTER.asLandscape())
            .build()
        val pdfDocument = PrintedPdfDocument(context, attrs)

        try {
            val dateStr = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date())
            for (pageIndex in 0 until totalPages) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    pdfDocument.close()
                    return
                }
                if (!pageInRanges(pageIndex, pages)) continue

                val page = pdfDocument.startPage(pageIndex)
                val startIdx = pageIndex * rowsPerPage
                val endIdx = minOf(startIdx + rowsPerPage, works.size)
                val slice = works.subList(startIdx, endIdx)
                drawWorksheetPage(
                    canvas = page.canvas,
                    slice = slice,
                    pageNumber = pageIndex + 1,
                    totalPages = totalPages,
                    dateStr = dateStr,
                )
                pdfDocument.finishPage(page)
            }

            FileOutputStream(destination.fileDescriptor).use { out ->
                pdfDocument.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.localizedMessage ?: "Worksheet PDF generation failed")
        } finally {
            pdfDocument.close()
        }
    }

    private fun drawWorksheetPage(
        canvas: Canvas,
        slice: List<CatalogueWork>,
        pageNumber: Int,
        totalPages: Int,
        dateStr: String,
    ) {
        val pageWidth = canvas.width.toFloat()
        val pageHeight = canvas.height.toFloat()
        val margin = 28f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 8.5f
            typeface = Typeface.SERIF
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(236, 234, 229)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
        }
        val writeLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(65, 65, 65)
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.SERIF
        }
        val refPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 7f
            typeface = Typeface.MONOSPACE
        }

        // Header
        var y = margin + 12f
        canvas.drawText("EJAY WEISS — CATALOGUE WORKSHEET", margin, y, titlePaint)
        val pageLabel = "Page $pageNumber of $totalPages"
        val pageLabelWidth = subtitlePaint.measureText(pageLabel)
        canvas.drawText(pageLabel, pageWidth - margin - pageLabelWidth, y, subtitlePaint)

        y += 12f
        canvas.drawText(
            "$subtitleNote · Ordered by artist's catalogue #. Printed $dateStr.",
            margin,
            y,
            subtitlePaint,
        )
        y += 10f

        // Column widths proportional to original printable layout
        val colWeights = floatArrayOf(0.16f, 0.21f, 0.08f, 0.21f, 0.14f, 0.10f, 0.10f)
        val colHeaders = arrayOf("PHOTO", "NAME", "YEAR", "MEDIUM", "DIMENSIONS", "CATALOGUE #", "PRICE")
        val colWidths = FloatArray(colWeights.size) { contentWidth * colWeights[it] }
        val colLefts = FloatArray(colWeights.size)
        var cursorX = margin
        for (i in colWeights.indices) {
            colLefts[i] = cursorX
            cursorX += colWidths[i]
        }

        // Table header row
        val headerHeight = 18f
        canvas.drawRect(margin, y, margin + contentWidth, y + headerHeight, headerBgPaint)
        for (i in colHeaders.indices) {
            val left = colLefts[i]
            val right = left + colWidths[i]
            canvas.drawRect(left, y, right, y + headerHeight, borderPaint)
            canvas.drawText(colHeaders[i], left + 4f, y + 12f, thPaint)
        }
        y += headerHeight

        val availableHeight = pageHeight - margin - y
        val rowHeight = (availableHeight / rowsPerPage).coerceAtLeast(82f)

        for (work in slice) {
            // Draw outer cell borders
            for (i in colWidths.indices) {
                val left = colLefts[i]
                canvas.drawRect(left, y, left + colWidths[i], y + rowHeight, borderPaint)
            }

            // Col 0: Photo
            drawAssetPhoto(
                canvas = canvas,
                assetPath = work.photoAsset,
                bounds = RectF(
                    colLefts[0] + 4f,
                    y + 4f,
                    colLefts[0] + colWidths[0] - 4f,
                    y + rowHeight - 4f,
                ),
            )

            // Col 1: Name + Reference code & series + write-in line
            val nameLeft = colLefts[1] + 5f
            val nameWidth = (colWidths[1] - 10f).toInt().coerceAtLeast(20)
            val titleHeight = drawWrappedText(canvas, work.title, valuePaint, nameLeft, y + 5f, nameWidth, 2)
            val refMeta = buildString {
                append(work.referenceCode)
                if (work.series.isNotBlank()) append(" · ${work.series}")
            }
            drawWrappedText(canvas, refMeta, refPaint, nameLeft, y + 7f + titleHeight, nameWidth, 2)
            drawWriteLine(canvas, colLefts[1], colWidths[1], y + rowHeight - 10f, writeLinePaint)

            // Col 2..6: Known value above hand-write line
            drawWorksheetFieldCell(canvas, work.year?.toString().orEmpty(), colLefts[2], colWidths[2], y, rowHeight, valuePaint, writeLinePaint)
            drawWorksheetFieldCell(canvas, work.medium, colLefts[3], colWidths[3], y, rowHeight, valuePaint, writeLinePaint)
            drawWorksheetFieldCell(canvas, work.dimensions, colLefts[4], colWidths[4], y, rowHeight, valuePaint, writeLinePaint)
            drawWorksheetFieldCell(canvas, work.catalogNumber?.toString().orEmpty(), colLefts[5], colWidths[5], y, rowHeight, valuePaint, writeLinePaint)
            drawWorksheetFieldCell(canvas, work.formattedPrice().orEmpty(), colLefts[6], colWidths[6], y, rowHeight, valuePaint, writeLinePaint)

            y += rowHeight
        }
    }

    private fun drawWorksheetFieldCell(
        canvas: Canvas,
        value: String,
        left: Float,
        width: Float,
        top: Float,
        height: Float,
        textPaint: TextPaint,
        linePaint: Paint,
    ) {
        if (value.isNotBlank()) {
            drawWrappedText(
                canvas = canvas,
                text = value,
                paint = textPaint,
                x = left + 5f,
                y = top + 5f,
                maxWidth = (width - 10f).toInt().coerceAtLeast(20),
                maxLines = 4,
            )
        }
        drawWriteLine(canvas, left, width, top + height - 10f, linePaint)
    }

    private fun drawWriteLine(canvas: Canvas, left: Float, width: Float, lineY: Float, paint: Paint) {
        canvas.drawLine(left + 5f, lineY, left + width - 5f, lineY, paint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Int,
        maxLines: Int,
    ): Float {
        if (text.isBlank()) return 0f
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun drawAssetPhoto(canvas: Canvas, assetPath: String, bounds: RectF) {
        if (assetPath.isBlank()) return
        val bitmap = decodeScaledAssetBitmap(assetPath, targetPx = 220) ?: return
        try {
            val scale = minOf(bounds.width() / bitmap.width, bounds.height() / bitmap.height)
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val left = bounds.left + (bounds.width() - drawW) / 2f
            val top = bounds.top + (bounds.height() - drawH) / 2f
            val dest = RectF(left, top, left + drawW, top + drawH)
            canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), dest, null)
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeScaledAssetBitmap(assetPath: String, targetPx: Int): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > targetPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Exception) {
            null
        }
    }

    private fun pageInRanges(pageIndex: Int, ranges: Array<out PageRange>): Boolean =
        ranges.any { pageIndex in it.start..it.end }
}
