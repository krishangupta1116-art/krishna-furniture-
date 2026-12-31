package com.example.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.FurnitureItemEntity
import com.example.data.ReportSummary
import com.example.data.ShopProfile
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max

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

    /**
     * Decodes a bundled "res:..." drawable or local file path downsampled safely for PDF rendering.
     */
    private fun decodeImageBitmap(context: Context, uri: String, maxSize: Int = 520): Bitmap? = runCatching {
        when {
            uri.startsWith("res:") || uri.isBlank() -> {
                val resId = when (uri) {
                    "res:img_hero_showroom" -> R.drawable.img_hero_showroom
                    "res:img_cat_almirah" -> R.drawable.img_cat_almirah
                    "res:img_cat_sofa" -> R.drawable.img_cat_sofa
                    "res:img_cat_bed" -> R.drawable.img_cat_bed
                    "res:ic_kf_logo_fg" -> R.drawable.ic_kf_logo_fg
                    else -> R.drawable.img_hero_showroom
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, resId, bounds)
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSize, maxSize)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeResource(context.resources, resId, opts)
            }
            uri.startsWith("content://") || uri.startsWith("file://") -> {
                val parsed = Uri.parse(uri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(parsed)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                }
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSize, maxSize)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(parsed)?.use { input ->
                    BitmapFactory.decodeStream(input, null, opts)
                }
            }
            else -> {
                val file = File(uri)
                if (!file.exists()) return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSize, maxSize)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }
        }
    }.getOrNull()

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    /**
     * Draws a bitmap center-cropped inside dst rect.
     */
    private fun drawCenterCropBitmap(canvas: Canvas, bmp: Bitmap, dst: RectF, paint: Paint) {
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val dw = dst.width()
        val dh = dst.height()
        if (bw <= 0f || bh <= 0f || dw <= 0f || dh <= 0f) return
        val scale = max(dw / bw, dh / bh)
        val srcW = (dw / scale).toInt().coerceAtLeast(1)
        val srcH = (dh / scale).toInt().coerceAtLeast(1)
        val srcLeft = ((bw - srcW) / 2f).toInt().coerceAtLeast(0)
        val srcTop = ((bh - srcH) / 2f).toInt().coerceAtLeast(0)
        val src = Rect(
            srcLeft,
            srcTop,
            (srcLeft + srcW).coerceAtMost(bmp.width),
            (srcTop + srcH).coerceAtMost(bmp.height)
        )
        canvas.drawBitmap(bmp, src, dst, paint)
    }

    /**
     * Generates a CUSTOMER-SAFE category catalog PDF.
     *
     * STRICT PRIVACY GUARANTEE: Renders ONLY:
     *  - Shop header (name, city, phone) & category title
     *  - For each item: Large Photo + Selling Price (₹) ONLY
     *
     * Strictly EXCLUDES: item name, description, minSellingPrice, purchasePrice,
     * availableQty, minStockAlert, supplier, brand, modelCode, stock status, and margins.
     */
    fun generateCustomerCategoryCatalogPdf(
        context: Context,
        shop: ShopProfile,
        categoryTitle: String,
        items: List<FurnitureItemEntity>,
        isHindi: Boolean
    ): File {
        val dir = File(context.filesDir, "catalogs").apply { mkdirs() }
        val safeName = categoryTitle
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "Category" }
        val file = File(dir, "Catalog_${safeName}_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val marginX = 28f
        val colGap = 16f
        val rowGap = 16f
        val cols = 2
        val rowsPerPage = 3
        val perPage = cols * rowsPerPage
        val totalPages = ceil(items.size / perPage.toDouble()).toInt().coerceAtLeast(1)

        val forestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#183A29") }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B88A2E") }
        val pageBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAF7F2") }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3DDD2")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val imagePlaceholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E7EFEA") }
        val pricePillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EEF4F0") }
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 21f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6EFEA")
            textSize = 10.5f
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F0DC")
            textSize = 12f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#183A29")
            textSize = 17f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5E6B64")
            textSize = 9.5f
        }
        val footerRightPaint = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }

        val cardWidth = (pageWidth - (marginX * 2f) - colGap) / cols
        val shopName = shop.shopName.ifBlank { "Krishna Furniture" }

        for (pageIndex in 0 until totalPages) {
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create())
            val c = page.canvas

            // Soft cream background
            c.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), pageBgPaint)

            val headerHeight = if (pageIndex == 0) 92f else 56f
            c.drawRect(0f, 0f, pageWidth.toFloat(), headerHeight, forestPaint)
            c.drawRect(0f, headerHeight - 4f, pageWidth.toFloat(), headerHeight, goldPaint)

            if (pageIndex == 0) {
                c.drawText(shopName, marginX, 38f, titlePaint)
                val locationPhone = listOf(shop.city, shop.phone.takeIf { it.isNotBlank() }?.let { "Mob: $it" })
                    .filterNotNull()
                    .filter { it.isNotBlank() }
                    .joinToString("  •  ")
                if (locationPhone.isNotBlank()) {
                    c.drawText(locationPhone, marginX, 60f, subtitlePaint)
                }
                val catLabel = if (isHindi) "$categoryTitle — कैटलॉग" else "$categoryTitle — Catalog"
                c.drawText(catLabel, pageWidth - marginX, 38f, badgePaint)
                val countLabel = if (isHindi) "${items.size} फोटो" else "${items.size} Photos"
                val rightSub = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
                c.drawText(countLabel, pageWidth - marginX, 60f, rightSub)
            } else {
                val smallTitle = Paint(titlePaint).apply { textSize = 15f }
                c.drawText("$shopName — $categoryTitle", marginX, 34f, smallTitle)
                val rightSub = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
                c.drawText("${pageIndex + 1} / $totalPages", pageWidth - marginX, 34f, rightSub)
            }

            val gridTop = headerHeight + 18f
            val footerTop = pageHeight - 40f
            val availableHeight = footerTop - gridTop
            val cardHeight = (availableHeight - (rowGap * (rowsPerPage - 1))) / rowsPerPage
            val priceBandHeight = 46f
            val photoBottomOffset = priceBandHeight + 6f

            val pageItems = items.drop(pageIndex * perPage).take(perPage)
            pageItems.forEachIndexed { idx, item ->
                val row = idx / cols
                val col = idx % cols
                val left = marginX + col * (cardWidth + colGap)
                val top = gridTop + row * (cardHeight + rowGap)
                val cardRect = RectF(left, top, left + cardWidth, top + cardHeight)

                // Card background + border
                c.drawRoundRect(cardRect, 14f, 14f, cardPaint)
                c.drawRoundRect(cardRect, 14f, 14f, cardBorderPaint)

                // Photo area ONLY (large crisp rounded photo)
                val imgInset = 8f
                val imgRect = RectF(
                    left + imgInset,
                    top + imgInset,
                    left + cardWidth - imgInset,
                    top + cardHeight - photoBottomOffset
                )
                val imgPath = Path().apply {
                    addRoundRect(imgRect, 10f, 10f, Path.Direction.CW)
                }
                c.save()
                c.clipPath(imgPath)
                c.drawRect(imgRect, imagePlaceholderPaint)
                val bmp = decodeImageBitmap(context, item.primaryImageUri, maxSize = 600)
                if (bmp != null) {
                    drawCenterCropBitmap(c, bmp, imgRect, bitmapPaint)
                    bmp.recycle()
                }
                c.restore()

                // Selling Price Pill ONLY — NO name, NO description, NO min price, NO purchase price, NO stock
                val pillRect = RectF(
                    left + 14f,
                    top + cardHeight - priceBandHeight,
                    left + cardWidth - 14f,
                    top + cardHeight - 10f
                )
                c.drawRoundRect(pillRect, 10f, 10f, pricePillPaint)
                val priceBaselineY = pillRect.centerY() - ((pricePaint.descent() + pricePaint.ascent()) / 2f)
                c.drawText(Formatters.formatRupee(item.sellingPrice), pillRect.centerX(), priceBaselineY, pricePaint)
            }

            // Footer
            val footerText = listOf(shopName, shop.phone).filter { it.isNotBlank() }.joinToString("  |  ")
            c.drawText(footerText, marginX, pageHeight - 16f, footerPaint)
            c.drawText(
                "${pageIndex + 1} / $totalPages",
                pageWidth - marginX,
                pageHeight - 16f,
                footerRightPaint
            )

            pdf.finishPage(page)
        }

        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        return file
    }

    private fun findActivity(context: Context): Activity? {
        var cur: Context? = context
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return null
    }

    /** Formats Indian phone numbers for WhatsApp (digits only, prepends 91 for 10-digit numbers). */
    fun normalizeWhatsAppNumber(rawPhone: String): String? {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 10) return null
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    /** Finds installed WhatsApp or WhatsApp Business package name. */
    private fun findWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
            val installed = runCatching {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            }.getOrNull() ?: runCatching {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }.getOrNull()
            if (installed != null) return pkg
        }
        return null
    }

    /** Builds a clean plain-text bill summary for direct WhatsApp messaging. */
    fun buildBillSummaryText(shop: ShopProfile, bill: BillEntity, items: List<BillItemEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("*${shop.shopName.ifBlank { "Krishna Furniture" }}*")
        if (shop.city.isNotBlank() || shop.phone.isNotBlank()) {
            sb.appendLine("${shop.city} ${if (shop.phone.isNotBlank()) "| ${shop.phone}" else ""}".trim())
        }
        sb.appendLine("------------------------")
        sb.appendLine("Bill No: ${bill.billNumber}")
        sb.appendLine("Date: ${Formatters.formatDateTime(bill.createdAt)}")
        sb.appendLine("Customer: ${bill.customerName}")
        if (items.isNotEmpty()) {
            sb.appendLine("------------------------")
            items.forEachIndexed { idx, item ->
                sb.appendLine("${idx + 1}. ${item.itemName} x${item.quantity} = ${Formatters.formatRupee(item.lineTotal)}")
            }
        }
        sb.appendLine("------------------------")
        if (bill.discountAmount > 0) {
            sb.appendLine("Discount: -${Formatters.formatRupee(bill.discountAmount)}")
        }
        if (bill.gstAmount > 0) {
            sb.appendLine("GST: ${Formatters.formatRupee(bill.gstAmount)}")
        }
        sb.appendLine("*Total: ${Formatters.formatRupee(bill.totalAmount)}*")
        sb.appendLine("Paid: ${Formatters.formatRupee(bill.paidAmount)} (${bill.paymentMode})")
        if (bill.remainingBalance > 0.01) {
            sb.appendLine("*Balance Due: ${Formatters.formatRupee(bill.remainingBalance)}*")
        }
        sb.appendLine("------------------------")
        sb.append("धन्यवाद! / Thank you for shopping with us.")
        return sb.toString()
    }

    /**
     * Shares a Bill PDF directly to the customer's exact WhatsApp number (`bill.customerPhone`).
     * Falls back cleanly to `https://wa.me/<number>` or standard PDF chooser if needed.
     */
    fun shareBillPdfDirectToWhatsApp(
        context: Context,
        shop: ShopProfile,
        bill: BillEntity,
        items: List<BillItemEntity>,
        pdfFile: File
    ) {
        val launchCtx = findActivity(context) ?: context
        val waNumber = normalizeWhatsAppNumber(bill.customerPhone)
        val waPkg = findWhatsAppPackage(context)
        val summary = buildBillSummaryText(shop, bill, items)
        val uri = FileProvider.getUriForFile(context, authority(context), pdfFile)

        // 1. Best path: open exact WhatsApp chat with PDF attached via jid
        if (waNumber != null && waPkg != null) {
            val directPdfIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, summary)
                putExtra(Intent.EXTRA_SUBJECT, "Bill ${bill.billNumber}")
                putExtra("jid", "$waNumber@s.whatsapp.net")
                clipData = ClipData.newRawUri("Bill ${bill.billNumber}", uri)
                setPackage(waPkg)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.grantUriPermission(waPkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                launchCtx.startActivity(directPdfIntent)
                return
            }.onFailure { err ->
                Log.w("ExportUtils", "Direct WhatsApp PDF jid share failed, falling back to wa.me", err)
            }
        }

        // 2. Reliable direct-number fallback: opens exact customer chat on WhatsApp with bill summary
        if (waNumber != null) {
            val waMeUri = Uri.parse("https://wa.me/$waNumber?text=${Uri.encode(summary)}")
            val waMeIntent = Intent(Intent.ACTION_VIEW, waMeUri).apply {
                if (waPkg != null) setPackage(waPkg)
                if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                launchCtx.startActivity(waMeIntent)
                return
            }.onFailure {
                val browserWaMe = Intent(Intent.ACTION_VIEW, waMeUri).apply {
                    if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    launchCtx.startActivity(browserWaMe)
                    return
                }
            }
        } else {
            Toast.makeText(
                context,
                "इस बिल में सही मोबाइल नंबर नहीं है — WhatsApp चुनें",
                Toast.LENGTH_SHORT
            ).show()
        }

        // 3. Final fallback: share PDF via WhatsApp (if installed) or Android Share Sheet
        shareFile(context, pdfFile, "application/pdf", "Bill ${bill.billNumber}", waPkg)
    }

    /** Shares a PDF/CSV/JSON file via Android Share Sheet (including WhatsApp) safely across Android versions. */
    fun shareFile(context: Context, file: File, mimeType: String, title: String, targetPackage: String? = null) {
        if (!file.exists() || file.length() <= 0L) {
            Toast.makeText(context, "फाइल तैयार नहीं हो सकी", Toast.LENGTH_LONG).show()
            return
        }
        val launchCtx = findActivity(context) ?: context
        val uri = runCatching {
            FileProvider.getUriForFile(context, authority(context), file)
        }.getOrElse { err ->
            Log.e("ExportUtils", "FileProvider URI failed for ${file.absolutePath}", err)
            Toast.makeText(context, "Share error: ${err.localizedMessage ?: "FileProvider"}", Toast.LENGTH_LONG).show()
            return
        }

        fun buildSendIntent(pkg: String?): Intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (pkg != null) setPackage(pkg)
            if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val resolvedPkg = if (targetPackage == "com.whatsapp") {
            findWhatsAppPackage(context)
        } else {
            targetPackage
        }

        // Grant read URI permission to all matching share targets explicitly
        runCatching {
            val probe = buildSendIntent(null)
            val targets = context.packageManager.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
            targets.forEach { info ->
                context.grantUriPermission(info.activityInfo.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val started = if (resolvedPkg != null) {
            runCatching {
                context.grantUriPermission(resolvedPkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                launchCtx.startActivity(buildSendIntent(resolvedPkg))
                true
            }.getOrDefault(false)
        } else {
            false
        }

        if (!started) {
            runCatching {
                val chooser = Intent.createChooser(buildSendIntent(null), title).apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                launchCtx.startActivity(chooser)
            }.onFailure { err ->
                Log.e("ExportUtils", "Share sheet failed to start", err)
                Toast.makeText(context, "कोई शेयर ऐप उपलब्ध नहीं मिला: ${err.localizedMessage ?: ""}", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Shares plain text (bill summary or design recommendation) via WhatsApp with safe fallback. */
    fun shareTextWhatsApp(context: Context, message: String, chooserTitle: String) {
        val launchCtx = findActivity(context) ?: context
        val waPkg = findWhatsAppPackage(context)
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            if (waPkg != null) setPackage(waPkg)
            if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            launchCtx.startActivity(waIntent)
        }.onFailure {
            val generic = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchCtx.startActivity(Intent.createChooser(generic, chooserTitle))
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
