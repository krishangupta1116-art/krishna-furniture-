package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.ReportSummary
import com.example.data.ShopProfile
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

object ExportUtils {

    private fun authority(context: Context): String = "${context.packageName}.fileprovider"

    /** Saves a picked Photo Picker Uri into internal files/images/ so it persists permanently. */
    fun saveImageUriLocally(context: Context, sourceUri: Uri): String? = runCatching {
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "item_${UUID.randomUUID().toString().take(8)}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        file.absolutePath
    }.getOrNull()

    /** Saves a camera thumbnail/full bitmap into internal files/images/. */
    fun saveBitmapLocally(context: Context, bitmap: Bitmap, prefix: String = "cam"): String? = runCatching {
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        file.absolutePath
    }.getOrNull()

    /** Generates a clean, traditional Indian furniture shop PDF bill without forcing GST. */
    fun generateBillPdf(
        context: Context,
        shop: ShopProfile,
        bill: BillEntity,
        items: List<BillItemEntity>
    ): File {
        val dir = File(context.filesDir, "bills").apply { mkdirs() }
        val safeNo = bill.billNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "Bill_$safeNo.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val c: Canvas = page.canvas

        val forestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#183A29") }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B88A2E") }
        val creamBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAF7F2") }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DDD5C8")
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6EFEA")
            textSize = 11f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5E6B64")
            textSize = 10.5f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C231F")
            textSize = 11f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C231F")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rightPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }

        // Header banner
        c.drawRect(0f, 0f, pageWidth.toFloat(), 118f, forestPaint)
        c.drawRect(0f, 114f, pageWidth.toFloat(), 118f, goldPaint)

        var textStartX = 36f
        if (shop.logoUri.isNotBlank()) {
            runCatching {
                val logoFile = File(shop.logoUri)
                if (logoFile.exists()) {
                    val bmp = BitmapFactory.decodeFile(logoFile.absolutePath)
                    if (bmp != null) {
                        val dst = RectF(32f, 24f, 96f, 88f)
                        c.drawBitmap(bmp, null, dst, null)
                        textStartX = 112f
                    }
                }
            }
        }

        c.drawText(shop.shopName.ifBlank { "Krishna Furniture" }, textStartX, 48f, titlePaint)
        c.drawText("${shop.address}${if (shop.city.isNotBlank()) ", ${shop.city}" else ""}", textStartX, 70f, headerSubPaint)
        c.drawText("Mob: ${shop.phone}   |   Prop: ${shop.ownerName}", textStartX, 88f, headerSubPaint)
        if (shop.enableGst && shop.gstNumber.isNotBlank()) {
            c.drawText("GSTIN: ${shop.gstNumber}", textStartX, 104f, headerSubPaint)
        }

        val invoiceBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F0DC")
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("BILL / INVOICE", pageWidth - 36f, 44f, invoiceBadgePaint)
        val headerRight = Paint(headerSubPaint).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("No: ${bill.billNumber}", pageWidth - 36f, 66f, headerRight)
        c.drawText(Formatters.formatDateTime(bill.createdAt), pageWidth - 36f, 84f, headerRight)

        var y = 148f
        // Customer box
        c.drawRoundRect(RectF(32f, y, pageWidth - 32f, y + 66f), 10f, 10f, creamBgPaint)
        c.drawText("BILL TO / ग्राहक विवरण", 48f, y + 20f, labelPaint)
        c.drawText(bill.customerName.ifBlank { "Walk-in Customer" }, 48f, y + 40f, boldPaint)
        c.drawText("Mobile: ${bill.customerPhone.ifBlank { "-" }}", 48f, y + 56f, bodyPaint)
        c.drawText("Payment: ${bill.paymentMode} (${bill.paymentStatus})", pageWidth - 48f, y + 40f, rightBoldPaint)
        if (bill.isCancelled) {
            val redPaint = Paint(rightBoldPaint).apply { color = Color.parseColor("#B9382C") }
            c.drawText("CANCELLED / रद्द", pageWidth - 48f, y + 56f, redPaint)
        }

        y += 92f
        // Table header
        c.drawRect(32f, y, pageWidth - 32f, y + 28f, forestPaint)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val thRight = Paint(thPaint).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("#", 44f, y + 18f, thPaint)
        c.drawText("Item / फर्नीचर विवरण", 72f, y + 18f, thPaint)
        c.drawText("Qty", 360f, y + 18f, thRight)
        c.drawText("Rate", 455f, y + 18f, thRight)
        c.drawText("Amount", pageWidth - 44f, y + 18f, thRight)

        y += 28f
        items.forEachIndexed { index, item ->
            val rowH = 34f
            if (index % 2 == 1) {
                c.drawRect(32f, y, pageWidth - 32f, y + rowH, creamBgPaint)
            }
            c.drawText("${index + 1}", 44f, y + 21f, bodyPaint)
            c.drawText(item.itemName.take(36), 72f, y + 18f, boldPaint)
            if (item.categoryName.isNotBlank()) {
                c.drawText(item.categoryName, 72f, y + 30f, labelPaint)
            }
            c.drawText("${item.quantity}", 360f, y + 21f, rightPaint)
            c.drawText(Formatters.formatRupee(item.unitSellingPrice), 455f, y + 21f, rightPaint)
            c.drawText(Formatters.formatRupee(item.lineTotal), pageWidth - 44f, y + 21f, rightBoldPaint)
            y += rowH
            c.drawLine(32f, y, pageWidth - 32f, y, dividerPaint)
        }

        // Totals section
        y += 20f
        fun drawSummaryRow(label: String, value: String, bold: Boolean = false, accentColor: Int? = null) {
            val lp = if (bold) boldPaint else labelPaint
            val vp = Paint(if (bold) rightBoldPaint else rightPaint).apply {
                if (accentColor != null) color = accentColor
            }
            c.drawText(label, 380f, y, lp)
            c.drawText(value, pageWidth - 44f, y, vp)
            y += 20f
        }

        drawSummaryRow("Subtotal:", Formatters.formatRupee(bill.subtotal))
        if (bill.discountAmount > 0) {
            drawSummaryRow("Discount / छूट:", "- ${Formatters.formatRupee(bill.discountAmount)}")
        }
        if (bill.gstAmount > 0) {
            drawSummaryRow("GST:", Formatters.formatRupee(bill.gstAmount))
        }
        c.drawLine(372f, y - 10f, pageWidth - 32f, y - 10f, forestPaint)
        y += 4f
        drawSummaryRow("Grand Total:", Formatters.formatRupee(bill.totalAmount), bold = true, accentColor = Color.parseColor("#183A29"))
        drawSummaryRow("Paid Amount:", Formatters.formatRupee(bill.paidAmount))
        if (bill.remainingBalance > 0) {
            drawSummaryRow("Balance Due:", Formatters.formatRupee(bill.remainingBalance), bold = true, accentColor = Color.parseColor("#B9382C"))
        }

        // Footer
        val footerY = pageHeight - 64f
        c.drawLine(32f, footerY - 18f, pageWidth - 32f, footerY - 18f, dividerPaint)
        val thankPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#183A29")
            textSize = 13f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        c.drawText("Thank you for visiting ${shop.shopName.ifBlank { "Krishna Furniture" }}!", pageWidth / 2f, footerY, thankPaint)
        val notePaint = Paint(labelPaint).apply { textAlign = Paint.Align.CENTER }
        c.drawText("कृष्णा फर्नीचर में पधारने के लिए धन्यवाद | Goods once sold can be exchanged per shop terms.", pageWidth / 2f, footerY + 18f, notePaint)

        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    /** Generates a clean Sales Analytics Report PDF (private owner report with profit). */
    fun generateReportPdf(
        context: Context,
        shop: ShopProfile,
        periodLabel: String,
        summary: ReportSummary
    ): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "Sales_Report_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        val forest = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#183A29") }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6EFEA"); textSize = 11f }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1C231F"); textSize = 11.5f }
        val bold = Paint(text).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val right = Paint(bold).apply { textAlign = Paint.Align.RIGHT }

        c.drawRect(0f, 0f, 595f, 92f, forest)
        c.drawText("${shop.shopName} — Sales Report", 32f, 40f, title)
        c.drawText("Period: $periodLabel  |  Generated: ${Formatters.formatDateTime(System.currentTimeMillis())}", 32f, 66f, sub)

        var y = 128f
        val rows = listOf(
            "Total Bills" to summary.totalBills.toString(),
            "Pieces Sold" to "${summary.totalPiecesSold} pcs",
            "Total Sales" to Formatters.formatRupee(summary.totalSales),
            "Total Discount" to Formatters.formatRupee(summary.totalDiscount),
            "Purchase Cost (Sold)" to Formatters.formatRupee(summary.totalPurchaseCost),
            "Est. Gross Profit (Private)" to Formatters.formatRupee(summary.grossProfit),
            "Outstanding Customer Balance" to Formatters.formatRupee(summary.outstandingBalance),
            "Best-Selling Category" to summary.bestCategory,
            "Best-Selling Item" to summary.bestItem,
            "Remaining Inventory" to "${summary.remainingStockPieces} pcs"
        )
        rows.forEach { (k, v) ->
            c.drawText(k, 36f, y, text)
            c.drawText(v, 559f, y, right)
            y += 24f
        }

        y += 16f
        c.drawText("Item-Wise Sales Breakdown", 36f, y, bold)
        y += 20f
        summary.itemBreakdown.take(18).forEach { entry ->
            c.drawText(entry.itemName.take(36), 36f, y, text)
            c.drawText("${entry.quantitySold} pcs  |  ${Formatters.formatRupee(entry.salesAmount)}", 559f, y, right)
            y += 20f
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    /** Generates an Excel-compatible CSV file for Sales Reports. */
    fun generateReportCsv(
        context: Context,
        periodLabel: String,
        summary: ReportSummary
    ): File {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "Sales_Report_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("Period,$periodLabel")
        sb.appendLine("Total Bills,${summary.totalBills}")
        sb.appendLine("Pieces Sold,${summary.totalPiecesSold}")
        sb.appendLine("Total Sales (INR),${summary.totalSales}")
        sb.appendLine("Total Discount (INR),${summary.totalDiscount}")
        sb.appendLine("Purchase Cost (INR),${summary.totalPurchaseCost}")
        sb.appendLine("Estimated Gross Profit (INR),${summary.grossProfit}")
        sb.appendLine("Outstanding Balance (INR),${summary.outstandingBalance}")
        sb.appendLine("Best Category,\"${summary.bestCategory}\"")
        sb.appendLine("Best Item,\"${summary.bestItem}\"")
        sb.appendLine()
        sb.appendLine("Item Name,Category,Quantity Sold,Sales Amount (INR),Est Profit (INR)")
        summary.itemBreakdown.forEach {
            sb.appendLine("\"${it.itemName.replace("\"", "'")}\",\"${it.categoryName}\",${it.quantitySold},${it.salesAmount},${it.profitAmount}")
        }
        file.writeText(sb.toString())
        return file
    }

    /** Shares a PDF/CSV/JSON file via Android Share Sheet (including WhatsApp). */
    fun shareFile(context: Context, file: File, mimeType: String, title: String, targetPackage: String? = null) {
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
        }
        val chooser = if (targetPackage != null) {
            intent
        } else {
            Intent.createChooser(intent, title)
        }
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            // Fallback to general share sheet if WhatsApp is not installed
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(fallback, title))
        }
    }

    /** Shares plain text (bill summary or design recommendation) via WhatsApp with safe fallback. */
    fun shareTextWhatsApp(context: Context, message: String, chooserTitle: String) {
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }
        runCatching {
            context.startActivity(waIntent)
        }.onFailure {
            val generic = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(generic, chooserTitle))
        }
    }

    /** Prints a generated PDF bill using Android's system PrintManager. */
    fun printPdf(context: Context, pdfFile: File, jobName: String) {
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
                if (destination == null) {
                    callback?.onWriteFailed("Destination null")
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                }.onFailure {
                    callback?.onWriteFailed(it.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
