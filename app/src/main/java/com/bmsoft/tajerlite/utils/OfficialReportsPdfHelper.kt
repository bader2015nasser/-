package com.bmsoft.tajerlite.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.ContextCompat
import com.bmsoft.tajerlite.data.CustomerAssessment
import com.example.R
import com.bmsoft.tajerlite.data.DailyEntry
import com.bmsoft.tajerlite.data.InventoryBatch
import com.bmsoft.tajerlite.data.Product
import com.bmsoft.tajerlite.data.Supplier
import com.bmsoft.tajerlite.data.Transaction
import com.bmsoft.tajerlite.data.TrialBalanceSummary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class PdfThemePalette(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val primaryHex: String,
    val accentHex: String,
    val softBgHex: String,
    val headerTextHex: String = "#FFFFFF"
)

val PDF_COLOR_THEMES = listOf(
    PdfThemePalette("royal", "أزرق ملكي وذهبي", "Royal Blue & Gold", "#0A3B8A", "#D4AF37", "#EEF3FB"),
    PdfThemePalette("emerald", "زمردي احترافي", "Emerald Pro", "#05694E", "#10B981", "#ECFDF5"),
    PdfThemePalette("slate", "رمادي داكن وسماوي", "Dark Slate & Sky", "#1E293B", "#38BDF8", "#F1F5F9"),
    PdfThemePalette("burgundy", "عنابي وذهبي", "Burgundy & Amber", "#881337", "#F59E0B", "#FFF1F2"),
    PdfThemePalette("teal", "فيروزي حديث", "Modern Teal", "#0F766E", "#14B8A6", "#F0FDFA"),
    PdfThemePalette("classic_bw", "كلاسيكي أسود وأبيض", "Classic Monochrome", "#111827", "#4B5563", "#F3F4F6")
)

data class TabularPdfRow(
    val date: String,
    val statement: String,
    val movement: String,
    val balance: String,
    val isPositive: Boolean? = null
)

object PdfThemeHelper {
    fun resolvePalette(context: Context): PdfThemePalette {
        val key = AppPrefs.getPdfColorTheme(context)
        return PDF_COLOR_THEMES.find { it.key == key } ?: PDF_COLOR_THEMES.first()
    }

    fun isEnglish(context: Context): Boolean = AppPrefs.getLanguage(context) == "en"

    fun drawTextBlock(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        xStart: Float,
        yPos: Float,
        width: Int,
        isEn: Boolean,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Int {
        val safeWidth = width.coerceAtLeast(24)
        val sl = StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(align)
            .setTextDirection(if (isEn) TextDirectionHeuristics.LTR else TextDirectionHeuristics.RTL)
            .build()
        canvas.save()
        canvas.translate(xStart, yPos)
        sl.draw(canvas)
        canvas.restore()
        return sl.height
    }

    fun drawOfficialHeader(
        context: Context,
        canvas: Canvas,
        margin: Int,
        pageWidth: Int,
        contentWidth: Int
    ): Float {
        val palette = resolvePalette(context)
        val pdfStyle = AppPrefs.getPdfStyle(context)
        val isEn = isEnglish(context)
        val storeName = AppPrefs.getStoreName(context)
        val userName = AppPrefs.getUserName(context)
        val storePhone = AppPrefs.getStorePhone(context)
        val secondaryPhone = AppPrefs.getSecondaryPhone(context)
        val storeEmail = AppPrefs.getStoreEmail(context)
        val storeAddress = AppPrefs.getStoreAddress(context)

        val primaryColor = Color.parseColor(palette.primaryHex)
        val accentColor = Color.parseColor(palette.accentHex)
        val softBgColor = Color.parseColor(palette.softBgHex)
        val nowStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date())

        val appBrand = if (isEn) "Tajer Lite  •  BM-SOFT®" else "تاجر لايت  •  BM-SOFT®"
        val userText = if (userName.isNotBlank()) {
            if (isEn) "Prepared by: $userName" else "المسؤول: $userName"
        } else ""
        val phones = listOfNotNull(
            storePhone.takeIf { it.isNotBlank() },
            secondaryPhone.takeIf { it.isNotBlank() }
        ).joinToString(" / ")
        val contactLine = listOfNotNull(
            phones.takeIf { it.isNotBlank() },
            storeAddress.takeIf { it.isNotBlank() },
            storeEmail.takeIf { it.isNotBlank() },
            if (isEn) "Printed: $nowStr" else "تاريخ الطباعة: $nowStr"
        ).joinToString(" • ")

        val logoSize = 42
        val logoDrawable = runCatching { ContextCompat.getDrawable(context, R.drawable.ic_pro_store) }.getOrNull()
        val logoStartX = if (isEn) margin + 10f else (pageWidth - margin - 10 - logoSize).toFloat()
        val textOffsetX = if (logoDrawable != null && isEn) margin + logoSize + 18f else margin + 10f
        val textBoxWidth = if (logoDrawable != null) contentWidth - logoSize - 32 else contentWidth - 20

        fun drawLogoBadge(topY: Float, bgColor: Int) {
            if (logoDrawable == null) return
            val badgeRect = RectF(logoStartX, topY, logoStartX + logoSize, topY + logoSize)
            canvas.drawRoundRect(badgeRect, 10f, 10f, Paint().apply { color = bgColor; isAntiAlias = true })
            canvas.drawRoundRect(badgeRect, 10f, 10f, Paint().apply {
                color = accentColor
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
                isAntiAlias = true
            })
            val inset = 6
            logoDrawable.setBounds(
                (logoStartX + inset).toInt(),
                (topY + inset).toInt(),
                (logoStartX + logoSize - inset).toInt(),
                (topY + logoSize - inset).toInt()
            )
            logoDrawable.draw(canvas)
        }

        var y = 26f
        when (pdfStyle) {
            "modern" -> {
                val bannerPaint = Paint().apply { color = primaryColor; isAntiAlias = true }
                canvas.drawRoundRect(
                    RectF(margin.toFloat(), y, (pageWidth - margin).toFloat(), y + 66f),
                    10f, 10f, bannerPaint
                )
                drawLogoBadge(y + 12f, Color.WHITE)
                val titlePaint = TextPaint().apply {
                    color = Color.WHITE
                    textSize = 15.5f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val subPaint = TextPaint().apply {
                    color = accentColor
                    textSize = 10f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val metaPaint = TextPaint().apply {
                    color = Color.parseColor("#E5E7EB")
                    textSize = 9.5f
                    isAntiAlias = true
                }
                val h1 = drawTextBlock(
                    canvas,
                    listOfNotNull(storeName, userText.takeIf { it.isNotBlank() }).joinToString("  —  "),
                    titlePaint, textOffsetX, y + 8f, textBoxWidth, isEn
                )
                val h2 = drawTextBlock(
                    canvas,
                    appBrand,
                    subPaint, textOffsetX, y + 10f + h1, textBoxWidth, isEn
                )
                drawTextBlock(
                    canvas,
                    contactLine,
                    metaPaint, textOffsetX, y + 12f + h1 + h2, textBoxWidth, isEn
                )
                y += 76f
            }
            "minimal" -> {
                val minTextX = if (logoDrawable != null && isEn) margin + logoSize + 10f else margin.toFloat()
                val minTextW = if (logoDrawable != null) contentWidth - logoSize - 14 else contentWidth
                if (logoDrawable != null) {
                    val minLogoX = if (isEn) margin.toFloat() else (pageWidth - margin - logoSize).toFloat()
                    val badgeRect = RectF(minLogoX, y, minLogoX + logoSize, y + logoSize)
                    canvas.drawRoundRect(badgeRect, 10f, 10f, Paint().apply { color = softBgColor; isAntiAlias = true })
                    val inset = 6
                    logoDrawable.setBounds(
                        (minLogoX + inset).toInt(),
                        (y + inset).toInt(),
                        (minLogoX + logoSize - inset).toInt(),
                        (y + logoSize - inset).toInt()
                    )
                    logoDrawable.draw(canvas)
                }
                val titlePaint = TextPaint().apply {
                    color = primaryColor
                    textSize = 16f
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                val metaPaint = TextPaint().apply {
                    color = Color.DKGRAY
                    textSize = 9.5f
                    isAntiAlias = true
                }
                val h1 = drawTextBlock(canvas, "$storeName  |  $appBrand", titlePaint, minTextX, y, minTextW, isEn)
                val sub = listOfNotNull(userText.takeIf { it.isNotBlank() }, contactLine).joinToString(" • ")
                val h2 = drawTextBlock(canvas, sub, metaPaint, minTextX, y + h1 + 2f, minTextW, isEn)
                y += maxOf(h1 + h2 + 8f, if (logoDrawable != null) logoSize + 8f else 0f)
                val linePaint = Paint().apply { color = primaryColor; strokeWidth = 1.5f; isAntiAlias = true }
                canvas.drawLine(margin.toFloat(), y, (pageWidth - margin).toFloat(), y, linePaint)
                y += 10f
            }
            else -> { // classic
                val bgPaint = Paint().apply { color = softBgColor; isAntiAlias = true }
                val borderPaint = Paint().apply { color = accentColor; setStyle(Paint.Style.STROKE); strokeWidth = 1.8f; isAntiAlias = true }
                val rect = RectF(margin.toFloat(), y, (pageWidth - margin).toFloat(), y + 60f)
                canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
                drawLogoBadge(y + 9f, Color.WHITE)

                val titlePaint = TextPaint().apply { color = primaryColor; textSize = 15.5f; isFakeBoldText = true; isAntiAlias = true }
                val metaPaint = TextPaint().apply { color = Color.DKGRAY; textSize = 9.5f; isAntiAlias = true }
                val headerTop = listOfNotNull(storeName, appBrand, userText.takeIf { it.isNotBlank() }).joinToString("  •  ")
                val h1 = drawTextBlock(canvas, headerTop, titlePaint, textOffsetX, y + 8f, textBoxWidth, isEn)
                drawTextBlock(canvas, contactLine, metaPaint, textOffsetX, y + 12f + h1, textBoxWidth, isEn)
                y += 70f
            }
        }
        return y
    }

    fun drawOfficialFooter(
        context: Context,
        canvas: Canvas,
        margin: Int,
        pageWidth: Int,
        pageHeight: Int,
        contentWidth: Int,
        pageNum: Int
    ) {
        val palette = resolvePalette(context)
        val isEn = isEnglish(context)
        val storeName = AppPrefs.getStoreName(context)
        val userName = AppPrefs.getUserName(context)
        val phone = AppPrefs.getStorePhone(context)

        val linePaint = Paint().apply {
            color = Color.parseColor(palette.accentHex)
            strokeWidth = 1f
            isAntiAlias = true
        }
        val footerPaint = TextPaint().apply {
            color = Color.GRAY
            textSize = 9f
            isAntiAlias = true
        }
        val yLine = (pageHeight - 40).toFloat()
        canvas.drawLine(margin.toFloat(), yLine, (pageWidth - margin).toFloat(), yLine, linePaint)

        val text = listOfNotNull(
            storeName,
            "Tajer Lite (BM-SOFT®)",
            userName.takeIf { it.isNotBlank() },
            phone.takeIf { it.isNotBlank() },
            if (isEn) "Page $pageNum" else "صفحة $pageNum"
        ).joinToString("  |  ")
        drawTextBlock(canvas, text, footerPaint, margin.toFloat(), yLine + 5f, contentWidth, isEn, Layout.Alignment.ALIGN_CENTER)
    }
}

object OfficialReportsPdfHelper {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 34
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

    private fun savePdf(context: Context, doc: PdfDocument, prefix: String): File {
        val file = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateTabularStatementPdf(
        context: Context,
        title: String,
        subtitle: String,
        summaryLines: List<String>,
        rows: List<TabularPdfRow>,
        filePrefix: String = "statement"
    ): File {
        val palette = PdfThemeHelper.resolvePalette(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val primaryColor = Color.parseColor(palette.primaryHex)
        val softBg = Color.parseColor(palette.softBgHex)

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        var pageNum = 1
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = TextPaint().apply { color = primaryColor; textSize = 15.5f; isFakeBoldText = true; isAntiAlias = true }
        val subPaint = TextPaint().apply { color = Color.DKGRAY; textSize = 10.5f; isAntiAlias = true }
        val thPaint = TextPaint().apply { color = Color.WHITE; textSize = 10f; isFakeBoldText = true; isAntiAlias = true }
        val cellPaint = TextPaint().apply { color = Color.BLACK; textSize = 9.5f; isAntiAlias = true }
        val posPaint = TextPaint().apply { color = Color.parseColor("#047857"); textSize = 9.5f; isFakeBoldText = true; isAntiAlias = true }
        val negPaint = TextPaint().apply { color = Color.parseColor("#B91C1C"); textSize = 9.5f; isFakeBoldText = true; isAntiAlias = true }
        val thBgPaint = Paint().apply { color = primaryColor; isAntiAlias = true }
        val zebraPaint = Paint().apply { color = softBg; isAntiAlias = true }
        val borderPaint = Paint().apply { color = Color.parseColor("#D1D5DB"); strokeWidth = 0.8f; isAntiAlias = true }

        // Column widths summing to CONTENT_WIDTH (527)
        val wDate = 74
        val wStatement = 223
        val wMove = 115
        val wBal = CONTENT_WIDTH - wDate - wStatement - wMove

        fun drawTableHeader(yStart: Float): Float {
            canvas.drawRect(MARGIN.toFloat(), yStart, (PAGE_WIDTH - MARGIN).toFloat(), yStart + 24f, thBgPaint)
            val cols = if (isEn) {
                listOf("Date", "Statement", "Movement", "Balance")
            } else {
                listOf("التاريخ", "البيان", "الحركة", "الرصيد")
            }
            var x = MARGIN.toFloat()
            val widths = listOf(wDate, wStatement, wMove, wBal)
            cols.forEachIndexed { idx, label ->
                PdfThemeHelper.drawTextBlock(canvas, label, thPaint, x + 4f, yStart + 5f, widths[idx] - 8, isEn)
                x += widths[idx]
            }
            return yStart + 26f
        }

        var y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)
        y += PdfThemeHelper.drawTextBlock(canvas, title, titlePaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 4f
        if (subtitle.isNotBlank()) {
            y += PdfThemeHelper.drawTextBlock(canvas, subtitle, subPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 4f
        }
        summaryLines.forEach { s ->
            y += PdfThemeHelper.drawTextBlock(canvas, "• $s", subPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 2f
        }
        y += 8f
        y = drawTableHeader(y)

        if (rows.isEmpty()) {
            PdfThemeHelper.drawTextBlock(
                canvas,
                if (isEn) "No matching records found." else "لا توجد سجلات مطابقة.",
                subPaint, MARGIN.toFloat(), y + 10f, CONTENT_WIDTH, isEn
            )
        } else {
            rows.forEachIndexed { idx, row ->
                if (y > PAGE_HEIGHT - 80) {
                    PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(pageInfo)
                    canvas = page.canvas
                    y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)
                    y = drawTableHeader(y)
                }

                val hStmt = StaticLayout.Builder.obtain(row.statement, 0, row.statement.length, cellPaint, wStatement - 8)
                    .setTextDirection(if (isEn) TextDirectionHeuristics.LTR else TextDirectionHeuristics.RTL)
                    .build().height
                val rowHeight = maxOf(hStmt + 8, 22).toFloat()

                if (idx % 2 == 1) {
                    canvas.drawRect(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + rowHeight, zebraPaint)
                }
                val movePaint = when (row.isPositive) {
                    true -> posPaint
                    false -> negPaint
                    null -> cellPaint
                }
                var x = MARGIN.toFloat()
                PdfThemeHelper.drawTextBlock(canvas, row.date, cellPaint, x + 4f, y + 4f, wDate - 8, true)
                x += wDate
                PdfThemeHelper.drawTextBlock(canvas, row.statement, cellPaint, x + 4f, y + 4f, wStatement - 8, isEn)
                x += wStatement
                PdfThemeHelper.drawTextBlock(canvas, row.movement, movePaint, x + 4f, y + 4f, wMove - 8, isEn)
                x += wMove
                PdfThemeHelper.drawTextBlock(canvas, row.balance, cellPaint, x + 4f, y + 4f, wBal - 8, isEn)

                y += rowHeight
                canvas.drawLine(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y, borderPaint)
            }
        }

        PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, pageNum)
        doc.finishPage(page)
        return savePdf(context, doc, filePrefix)
    }

    // 1. Balanced Trial Balance Report
    fun generateTrialBalancePdf(context: Context, summary: TrialBalanceSummary): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val curr = AppPrefs.getCurrency(context)
        val rows = summary.rows.map { r ->
            TabularPdfRow(
                date = "GL",
                statement = r.accountName,
                movement = "${fmt(r.totalDebit)} / ${fmt(r.totalCredit)}",
                balance = if (r.netDebit > 0.005) {
                    if (isEn) "${fmt(r.netDebit)} Dr" else "${fmt(r.netDebit)} مدين"
                } else if (r.netCredit > 0.005) {
                    if (isEn) "${fmt(r.netCredit)} Cr" else "${fmt(r.netCredit)} دائن"
                } else "0.00",
                isPositive = r.netDebit >= r.netCredit
            )
        }
        val statusText = if (summary.isBalanced) {
            if (isEn) "Status: BALANCED (Debits == Credits)" else "الحالة: متوازن محاسبياً 100% (المدين = الدائن)"
        } else {
            if (isEn) "Status: OUT OF BALANCE" else "الحالة: يوجد فرق"
        }
        return generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Approved General Trial Balance" else "ميزان المراجعة العام المتوازن المعتمد",
            subtitle = statusText,
            summaryLines = listOf(
                if (isEn) "Total Debits: ${fmt(summary.totalDebits)} $curr | Total Credits: ${fmt(summary.totalCredits)} $curr"
                else "إجمالي الحركات المدينة: ${fmt(summary.totalDebits)} $curr | إجمالي الحركات الدائنة: ${fmt(summary.totalCredits)} $curr",
                if (isEn) "Net Debit Balances: ${fmt(summary.totalNetDebits)} $curr | Net Credit Balances: ${fmt(summary.totalNetCredits)} $curr"
                else "الأرصدة المدينة الصافية: ${fmt(summary.totalNetDebits)} $curr | الأرصدة الدائنة الصافية: ${fmt(summary.totalNetCredits)} $curr"
            ),
            rows = rows,
            filePrefix = "trial_balance"
        )
    }

    // 2. Inventory Movement, Valuation & COGS (IAS 2)
    fun generateInventoryValuationPdf(
        context: Context,
        products: List<Product>,
        transactions: List<Transaction>,
        valuationMethod: String
    ): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val curr = AppPrefs.getCurrency(context)
        val salesByProd = transactions.filter { it.type == "sale" && it.productId != null }.groupBy { it.productId!! }
        val rows = products.map { p ->
            val pSales = salesByProd[p.id].orEmpty()
            val soldQty = pSales.sumOf { it.quantity }
            val cogs = pSales.sumOf { if (it.costAmount > 0.0) it.costAmount else p.costPrice * it.quantity }
            val loss = pSales.sumOf { it.belowCostLoss }
            val valCost = p.quantity * p.costPrice
            TabularPdfRow(
                date = "Qty:${p.quantity}",
                statement = if (isEn) "${p.name} (Sold: $soldQty)" else "${p.name} (مباع: $soldQty)",
                movement = "COGS: ${fmt(cogs)}" + if (loss > 0.0) " (-${fmt(loss)})" else "",
                balance = "${fmt(valCost)} $curr",
                isPositive = loss <= 0.0
            )
        }
        val totalStockValue = products.sumOf { it.quantity * it.costPrice }
        val totalCogs = transactions.filter { it.type == "sale" }.sumOf { it.costAmount }
        val totalLoss = transactions.filter { it.type == "sale" }.sumOf { it.belowCostLoss }
        return generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Inventory Valuation & COGS Report (IAS 2)" else "تقرير حركة وتقييم الأصناف وتكلفة المبيعات (IAS 2)",
            subtitle = if (isEn) "Valuation Policy: $valuationMethod" else "سياسة تقييم المخزون المطبقة: $valuationMethod",
            summaryLines = listOf(
                if (isEn) "Items Count: ${products.size} | Total Cost Value: ${fmt(totalStockValue)} $curr"
                else "عدد الأصناف: ${products.size} | قيمة المخزون بالتكلفة: ${fmt(totalStockValue)} $curr",
                if (isEn) "Total COGS: ${fmt(totalCogs)} $curr | Below-Cost Losses: ${fmt(totalLoss)} $curr"
                else "إجمالي تكلفة البضاعة المباعة: ${fmt(totalCogs)} $curr | خسائر البيع دون التكلفة: ${fmt(totalLoss)} $curr"
            ),
            rows = rows,
            filePrefix = "inventory_valuation"
        )
    }

    // 3. Batch Expiry Report
    fun generateBatchExpiryPdf(
        context: Context,
        batches: List<InventoryBatch>,
        alertDays: Int
    ): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val curr = AppPrefs.getCurrency(context)
        val now = System.currentTimeMillis()
        val fmtDate = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        val active = batches.filter { it.remainingQty > 0 }.sortedBy { it.expiryDate ?: Long.MAX_VALUE }
        val rows = active.map { b ->
            val exp = b.expiryDate
            val daysLeft = exp?.let { ((it - now) / 86_400_000L).toInt() }
            val status = when {
                daysLeft == null -> if (isEn) "No Expiry" else "بدون تاريخ"
                daysLeft <= 0 -> if (isEn) "EXPIRED" else "منتهي الصلاحية"
                daysLeft <= alertDays -> if (isEn) "Soon ($daysLeft d)" else "قريب ($daysLeft يوم)"
                else -> if (isEn) "Valid ($daysLeft d)" else "صالح ($daysLeft يوم)"
            }
            TabularPdfRow(
                date = exp?.let { fmtDate.format(Date(it)) } ?: "-",
                statement = "${b.productName} [${b.invoiceRef.ifBlank { "OPEN" }}]",
                movement = "${b.remainingQty} × ${fmt(b.unitCost)}",
                balance = status,
                isPositive = daysLeft == null || daysLeft > alertDays
            )
        }
        return generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Inventory Batch Expiry Report" else "تقرير صلاحية دفعات المخزون",
            subtitle = if (isEn) "Alert Window: $alertDays days" else "نطاق التنبيه قبل الانتهاء: $alertDays يوم",
            summaryLines = listOf(
                if (isEn) "Active Batches: ${active.size} | Total Value: ${fmt(active.sumOf { it.remainingQty * it.unitCost })} $curr"
                else "الدفعات النشطة: ${active.size} | القيمة الإجمالية: ${fmt(active.sumOf { it.remainingQty * it.unitCost })} $curr"
            ),
            rows = rows,
            filePrefix = "batch_expiry"
        )
    }

    // 4. Customer Item-Level Withdrawals
    fun generateCustomerWithdrawalsPdf(
        context: Context,
        customerName: String,
        customerTxs: List<Transaction>
    ): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val curr = AppPrefs.getCurrency(context)
        val grouped = customerTxs.filter { it.type == "sale" && !it.productName.isNullOrBlank() }
            .groupBy { it.productName!! }
        val rows = grouped.map { (prodName, txs) ->
            val qty = txs.sumOf { it.quantity }
            val totalAmt = txs.sumOf { it.amount }
            val avgPrice = if (qty > 0) totalAmt / qty else 0.0
            TabularPdfRow(
                date = "×$qty",
                statement = prodName,
                movement = "${txs.size}x | @${fmt(avgPrice)}",
                balance = "${fmt(totalAmt)} $curr",
                isPositive = true
            )
        }
        return generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Customer Item Withdrawals: $customerName" else "تقرير سحبيات العميل على مستوى الصنف: $customerName",
            subtitle = if (isEn) "Aggregated quantities & values per product" else "تجميع الكميات والقيم المسحوبة لكل صنف",
            summaryLines = listOf(
                if (isEn) "Distinct Items: ${rows.size} | Total Sales: ${fmt(customerTxs.filter { it.type == "sale" }.sumOf { it.amount })} $curr"
                else "عدد الأصناف المسحوبة: ${rows.size} | إجمالي المسحوبات: ${fmt(customerTxs.filter { it.type == "sale" }.sumOf { it.amount })} $curr"
            ),
            rows = rows,
            filePrefix = "customer_withdrawals"
        )
    }

    // 5. Customer Classification & Commitment Report
    fun generateCustomerClassificationPdf(
        context: Context,
        assessments: List<CustomerAssessment>
    ): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val curr = AppPrefs.getCurrency(context)
        val rows = assessments.sortedByDescending { it.customer.balance }.map { a ->
            val tierText = if (isEn) a.tier.labelEn else a.tier.labelAr
            val stars = "★".repeat(a.stars)
            val delayStr = if (a.overdueDays > 0) {
                if (isEn) " (${a.overdueDays}d late)" else " (تأخر ${a.overdueDays}ي)"
            } else ""
            TabularPdfRow(
                date = stars,
                statement = "${a.customer.name} — $tierText$delayStr",
                movement = "${fmt(a.totalPurchases)} $curr",
                balance = "${fmt(a.customer.balance)} $curr",
                isPositive = a.overdueDays == 0
            )
        }
        return generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Customer Classification & Commitment Report" else "تقرير التزام وتصنيف العملاء",
            subtitle = if (isEn) "Golden, Committed, Delayed, Inactive & Blocked tiers" else "التقييم الآلي واليدوي لالتزام العملاء بالسداد والحد الائتماني",
            summaryLines = listOf(
                if (isEn) "Total Customers: ${assessments.size} | Overdue Customers: ${assessments.count { it.isOverdue }}"
                else "إجمالي العملاء: ${assessments.size} | العملاء المتأخرون: ${assessments.count { it.isOverdue }}"
            ),
            rows = rows,
            filePrefix = "customer_classification"
        )
    }

    // 6. Suppliers, Credit Purchases & Payments Report
    fun generateSuppliersPayablesPdf(
        context: Context,
        suppliers: List<Supplier>,
        transactions: List<Transaction>
    ): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val curr = AppPrefs.getCurrency(context)
        val rows = suppliers.sortedByDescending { it.balance }.map { s ->
            val sTxs = transactions.filter { it.partyId == s.id }
            val creditPurch = sTxs.filter { it.type == "purchase" && it.paymentMethod == "credit" }.sumOf { it.amount }
            val paid = sTxs.filter { it.type == "supplier_payment" }.sumOf { it.amount }
            TabularPdfRow(
                date = s.phone.ifBlank { "-" },
                statement = s.name,
                movement = "+${fmt(creditPurch)} / -${fmt(paid)}",
                balance = "${fmt(s.balance)} $curr",
                isPositive = s.balance <= 0.0
            )
        }
        return generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Suppliers, Credit Purchases & Payments Report" else "تقرير الموردين والمشتريات الآجلة ومسدداتهم",
            subtitle = if (isEn) "Payables aging & settlements overview" else "ملخص المديونيات للموردين وإجمالي المشتريات والمسددات",
            summaryLines = listOf(
                if (isEn) "Total Suppliers: ${suppliers.size} | Total Payables: ${fmt(suppliers.filter { it.balance > 0 }.sumOf { it.balance })} $curr"
                else "عدد الموردين: ${suppliers.size} | إجمالي المستحق للموردين: ${fmt(suppliers.filter { it.balance > 0 }.sumOf { it.balance })} $curr"
            ),
            rows = rows,
            filePrefix = "suppliers_payables"
        )
    }

    // 7. Cash Expenses & Daily Income/Outcome Report
    fun generateCashExpensesPdf(
        context: Context,
        dateLabel: String,
        cashIn: Double,
        jaibIn: Double,
        walletIn: Double,
        expensesOut: Double,
        purchasesOut: Double,
        entries: List<DailyEntry>,
        cashTransactions: List<Transaction>,
        transferIn: Double = 0.0
    ): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val curr = AppPrefs.getCurrency(context)
        val fmtDate = SimpleDateFormat("MM/dd", Locale.US)

        val combinedRows = mutableListOf<TabularPdfRow>()
        cashTransactions.sortedByDescending { it.date }.forEach { tx ->
            val isIn = tx.type in listOf("sale", "payment", "purchase_return")
            combinedRows.add(
                TabularPdfRow(
                    date = fmtDate.format(Date(tx.date)),
                    statement = "${tx.partyName}${tx.note.takeIf { it.isNotBlank() }?.let { " - $it" } ?: ""}",
                    movement = "${if (isIn) "+" else "-"}${fmt(tx.amount)}",
                    balance = tx.paymentMethod,
                    isPositive = isIn
                )
            )
        }
        entries.sortedByDescending { it.date }.forEach { e ->
            val isIn = e.category in listOf("cash_in", "jaib_in", "wallet_in", "transfer_in")
            combinedRows.add(
                TabularPdfRow(
                    date = fmtDate.format(Date(e.date)),
                    statement = e.note.ifBlank { e.category },
                    movement = "${if (isIn) "+" else "-"}${fmt(e.amount)}",
                    balance = e.category,
                    isPositive = isIn
                )
            )
        }

        val totalIn = cashIn + jaibIn + walletIn + transferIn
        val totalOut = expensesOut + purchasesOut
        val transferPart = if (transferIn > 0.0) {
            if (isEn) " + Transfer ${fmt(transferIn)}" else " + حوالات ${fmt(transferIn)}"
        } else ""
        return generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Cash Expenses & Income Report ($dateLabel)" else "تقرير المصروفات النقدية والدخل والخرج ($dateLabel)",
            subtitle = if (isEn) "Cash + Jaib + Wallets + Transfers vs Expenses & Purchases" else "تحليل الدخل (نقد + جيب + محافظ + حوالات) مقابل المصاريف والمشتريات",
            summaryLines = listOf(
                if (isEn) "Income: Cash ${fmt(cashIn)} + Jaib ${fmt(jaibIn)} + Wallets ${fmt(walletIn)}$transferPart = ${fmt(totalIn)} $curr"
                else "الدخل: نقد ${fmt(cashIn)} + جيب ${fmt(jaibIn)} + محافظ ${fmt(walletIn)}$transferPart = ${fmt(totalIn)} $curr",
                if (isEn) "Expenses: ${fmt(expensesOut)} | Purchases: ${fmt(purchasesOut)} | Total Out: ${fmt(totalOut)} | Net: ${fmt(totalIn - totalOut)} $curr"
                else "المصاريف: ${fmt(expensesOut)} | المشتريات: ${fmt(purchasesOut)} | إجمالي الخرج: ${fmt(totalOut)} | الصافي: ${fmt(totalIn - totalOut)} $curr"
            ),
            rows = combinedRows,
            filePrefix = "cash_expenses"
        )
    }

    private fun fmt(v: Double): String = String.format(Locale.US, "%,.2f", abs(v) * if (v < 0) -1 else 1)
}
