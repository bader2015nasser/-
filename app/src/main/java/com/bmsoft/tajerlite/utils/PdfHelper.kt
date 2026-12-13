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
import com.bmsoft.tajerlite.data.CardItem
import com.bmsoft.tajerlite.data.CardTransaction
import com.bmsoft.tajerlite.data.DailyEntry
import com.bmsoft.tajerlite.data.InvoiceSubmitResult
import com.bmsoft.tajerlite.data.JournalEntry
import com.bmsoft.tajerlite.data.Transaction
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PdfHelper {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

    private fun fmt(v: Double): String = String.format(Locale.US, "%,.2f", v)

    private fun saveDocument(context: Context, doc: PdfDocument, fileName: String): File {
        val file = File(context.cacheDir, fileName)
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun txLabel(tx: Transaction, isEn: Boolean): String = if (isEn) {
        when (tx.type) {
            "sale" -> "Sale: ${tx.productName ?: "-"} (x${tx.quantity})"
            "purchase" -> "Purchase: ${tx.productName ?: "-"} (x${tx.quantity})"
            "sale_return" -> "Sale Return: ${tx.productName ?: "-"} (x${tx.quantity})"
            "purchase_return" -> "Purchase Return: ${tx.productName ?: "-"} (x${tx.quantity})"
            "payment" -> "Receipt Voucher${if (tx.note.isNotBlank()) " (${tx.note})" else ""}"
            "supplier_payment" -> "Payment Voucher${if (tx.note.isNotBlank()) " (${tx.note})" else ""}"
            "customer_disbursement" -> "Customer Disbursement${if (tx.note.isNotBlank()) " (${tx.note})" else ""}"
            "adjustment" -> "Stocktake Adjustment: ${tx.productName ?: "-"}"
            else -> tx.type
        }
    } else {
        when (tx.type) {
            "sale" -> "بيع: ${tx.productName ?: "-"} (×${tx.quantity})"
            "purchase" -> "شراء: ${tx.productName ?: "-"} (×${tx.quantity})"
            "sale_return" -> "مرتجع بيع: ${tx.productName ?: "-"} (×${tx.quantity})"
            "purchase_return" -> "مرتجع شراء: ${tx.productName ?: "-"} (×${tx.quantity})"
            "payment" -> "سند قبض${if (tx.note.isNotBlank()) " (${tx.note})" else ""}"
            "supplier_payment" -> "سند صرف${if (tx.note.isNotBlank()) " (${tx.note})" else ""}"
            "customer_disbursement" -> "سند صرف لعميل${if (tx.note.isNotBlank()) " (${tx.note})" else ""}"
            "adjustment" -> "تسوية جرد: ${tx.productName ?: "-"}"
            else -> tx.type
        }
    }

    private fun payMethodLabel(method: String, isEn: Boolean): String = if (isEn) {
        when (method) {
            "credit" -> "Credit (On Account)"
            "jaib" -> "Jaib Wallet"
            "wallet" -> "Other Wallet"
            "transfer" -> "Bank Transfer / Cheque"
            else -> "Cash"
        }
    } else {
        when (method) {
            "credit" -> "آجل (للحساب)"
            "jaib" -> "محفظة جيب"
            "wallet" -> "محفظة أخرى"
            "transfer" -> "حوالة / شيك"
            else -> "نقدي"
        }
    }

    private fun drawSignatureBlock(
        canvas: Canvas,
        yStart: Float,
        leftLabel: String,
        rightLabel: String,
        labelPaint: TextPaint,
        linePaint: Paint,
        isEn: Boolean
    ) {
        var y = yStart
        canvas.drawLine(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y, linePaint)
        y += 18f
        val halfWidth = CONTENT_WIDTH / 2 - 12
        PdfThemeHelper.drawTextBlock(canvas, leftLabel, labelPaint, MARGIN.toFloat(), y, halfWidth, isEn)
        PdfThemeHelper.drawTextBlock(
            canvas,
            rightLabel,
            labelPaint,
            (MARGIN + CONTENT_WIDTH / 2 + 12).toFloat(),
            y,
            halfWidth,
            isEn
        )
        y += 42f
        canvas.drawLine(MARGIN.toFloat(), y, (MARGIN + 170).toFloat(), y, linePaint)
        canvas.drawLine((PAGE_WIDTH - MARGIN - 170).toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y, linePaint)
    }

    // 1. Official Receipt / Payment Voucher PDF
    fun generateVoucherPdf(
        context: Context,
        transaction: Transaction
    ): File {
        val palette = PdfThemeHelper.resolvePalette(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val primaryColor = Color.parseColor(palette.primaryHex)
        val accentColor = Color.parseColor(palette.accentHex)
        val softBg = Color.parseColor(palette.softBgHex)
        val currency = transaction.currency.ifBlank { AppPrefs.getCurrency(context) }
        val isReceipt = transaction.type == "payment"
        val userName = AppPrefs.getUserName(context)

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val framePaint = Paint().apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(22f, 22f, (PAGE_WIDTH - 22).toFloat(), (PAGE_HEIGHT - 22).toFloat()),
            12f,
            12f,
            framePaint
        )

        var y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)

        val badgeColor = if (isReceipt) Color.parseColor("#047857") else Color.parseColor("#B91C1C")
        val badgeSoftColor = if (isReceipt) Color.parseColor("#ECFDF5") else Color.parseColor("#FEF2F2")
        val badgePaint = Paint().apply { color = badgeSoftColor; style = Paint.Style.FILL; isAntiAlias = true }
        val badgeBorder = Paint().apply { color = badgeColor; style = Paint.Style.STROKE; strokeWidth = 1.4f; isAntiAlias = true }

        val titlePaint = TextPaint().apply {
            color = badgeColor
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val labelPaint = TextPaint().apply {
            color = primaryColor
            textSize = 12.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = TextPaint().apply {
            color = Color.BLACK
            textSize = 13f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 1.2f
            isAntiAlias = true
        }

        val bannerRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 46f)
        canvas.drawRoundRect(bannerRect, 10f, 10f, badgePaint)
        canvas.drawRoundRect(bannerRect, 10f, 10f, badgeBorder)

        val voucherTitle = when {
            isReceipt && isEn -> "OFFICIAL RECEIPT VOUCHER"
            isReceipt -> "سند قبض مالي معتمد (Receipt Voucher)"
            transaction.type == "customer_disbursement" && isEn -> "CUSTOMER DISBURSEMENT VOUCHER"
            transaction.type == "customer_disbursement" -> "سند صرف لعميل (Disbursement Voucher)"
            isEn -> "OFFICIAL PAYMENT VOUCHER"
            else -> "سند صرف مالي معتمد (Payment Voucher)"
        }
        PdfThemeHelper.drawTextBlock(canvas, voucherTitle, titlePaint, MARGIN + 10f, y + 12f, CONTENT_WIDTH - 20, isEn, Layout.Alignment.ALIGN_CENTER)
        y += 62f

        val dateFormat = SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US)
        val refNo = transaction.invoiceRef.ifBlank {
            "${if (isReceipt) "RV" else "PV"}-${transaction.id.coerceAtLeast(1)}"
        }

        val metaRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 54f)
        canvas.drawRoundRect(metaRect, 8f, 8f, Paint().apply { color = softBg; isAntiAlias = true })
        var metaY = y + 8f
        metaY += PdfThemeHelper.drawTextBlock(
            canvas,
            if (isEn) "Voucher Reference: $refNo" else "رقم السند المرجعي: $refNo",
            labelPaint, MARGIN + 10f, metaY, CONTENT_WIDTH - 20, isEn
        ) + 4f
        PdfThemeHelper.drawTextBlock(
            canvas,
            if (isEn) "Date & Time: ${dateFormat.format(Date(transaction.date))}" else "التاريخ والوقت: ${dateFormat.format(Date(transaction.date))}",
            bodyPaint, MARGIN + 10f, metaY, CONTENT_WIDTH - 20, isEn
        )
        y += 70f

        val amtRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 50f)
        canvas.drawRoundRect(amtRect, 8f, 8f, Paint().apply { color = softBg; isAntiAlias = true })
        canvas.drawRoundRect(amtRect, 8f, 8f, Paint().apply { color = accentColor; style = Paint.Style.STROKE; strokeWidth = 1.6f; isAntiAlias = true })
        val amtText = if (isEn) "Amount:  ${fmt(transaction.amount)}  $currency" else "المبلغ المعتمد:  ${fmt(transaction.amount)}  $currency"
        PdfThemeHelper.drawTextBlock(canvas, amtText, titlePaint, MARGIN + 12f, y + 13f, CONTENT_WIDTH - 24, isEn, Layout.Alignment.ALIGN_CENTER)
        y += 68f

        val partyLine = if (isEn) {
            val role = if (isReceipt) "Received From:" else "Paid To:"
            "$role  ${transaction.partyName}"
        } else {
            val role = if (isReceipt) "استلمنا من السيد/ة:" else "صرفنا إلى السيد/ة:"
            "$role  ${transaction.partyName}"
        }
        val payLine = if (isEn) {
            "Payment Method / Treasury:  ${payMethodLabel(transaction.paymentMethod, true)}"
        } else {
            "طريقة الدفع / الخزينة:  ${payMethodLabel(transaction.paymentMethod, false)}"
        }
        val noteLine = if (isEn) {
            "Description / Purpose:  ${transaction.note.ifBlank { if (isReceipt) "Account settlement payment" else "Expense / supplier payment" }}"
        } else {
            "وذلك مقابل / البيان:  ${transaction.note.ifBlank { if (isReceipt) "دفعة على الحساب" else "سداد / مصروف تشغيلي" }}"
        }

        y += PdfThemeHelper.drawTextBlock(canvas, partyLine, bodyPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 12f
        y += PdfThemeHelper.drawTextBlock(canvas, payLine, bodyPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 12f
        y += PdfThemeHelper.drawTextBlock(canvas, noteLine, bodyPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 32f

        val leftSig = if (isEn) "Recipient Signature:" else "توقيع المستلم:"
        val rightSig = if (isEn) {
            if (userName.isNotBlank()) "Accountant ($userName):" else "Accountant & Stamp:"
        } else {
            if (userName.isNotBlank()) "توقيع المحاسب ($userName):" else "توقيع المحاسب / الختم:"
        }
        drawSignatureBlock(canvas, y, leftSig, rightSig, labelPaint, linePaint, isEn)

        PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, 1)
        doc.finishPage(page)
        return saveDocument(context, doc, "voucher_${refNo.replace("[^\\w-]".toRegex(), "_")}.pdf")
    }

    // 2. Parties Directory PDF (Themed Bilingual CPA Table)
    fun generatePartiesDirectoryPdf(
        context: Context,
        title: String,
        parties: List<Triple<String, String, Double>>,
        currency: String
    ): File {
        val isEn = PdfThemeHelper.isEnglish(context)
        val rows = parties.mapIndexed { idx, (name, phone, balance) ->
            val balStatus = when {
                balance > 0.005 -> if (isEn) "${fmt(balance)} $currency Dr" else "${fmt(balance)} $currency عليه"
                balance < -0.005 -> if (isEn) "${fmt(abs(balance))} $currency Cr" else "${fmt(abs(balance))} $currency له"
                else -> "0.00 $currency"
            }
            TabularPdfRow(
                date = "#${idx + 1}",
                statement = name,
                movement = phone.ifBlank { "-" },
                balance = balStatus,
                isPositive = balance <= 0.0
            )
        }
        val netTotal = parties.sumOf { it.third }
        return OfficialReportsPdfHelper.generateTabularStatementPdf(
            context = context,
            title = title,
            subtitle = if (isEn) "Approved Accounts Directory & Balances" else "دليل الحسابات والأرصدة المعتمد",
            summaryLines = listOf(
                if (isEn) "Accounts Count: ${parties.size} | Net Balances Total: ${fmt(netTotal)} $currency"
                else "عدد الحسابات: ${parties.size} | صافي إجمالي الأرصدة: ${fmt(netTotal)} $currency"
            ),
            rows = rows,
            filePrefix = "parties_directory"
        )
    }

    // 3. Detailed Party Account Statement PDF (Themed Bilingual)
    fun generateStatementPdf(
        context: Context,
        partyName: String,
        balance: Double,
        transactions: List<Transaction>
    ): File {
        val currency = AppPrefs.getCurrency(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        fun txBalanceImpact(tx: Transaction): Double = when (tx.type) {
            "sale" -> if (tx.paymentMethod == "credit") tx.amount else 0.0
            "sale_return" -> if (tx.paymentMethod == "credit") -tx.amount else 0.0
            "payment" -> -tx.amount
            "customer_disbursement" -> tx.amount
            "purchase" -> if (tx.paymentMethod == "credit") tx.amount else 0.0
            "purchase_return" -> if (tx.paymentMethod == "credit") -tx.amount else 0.0
            "supplier_payment" -> -tx.amount
            else -> 0.0
        }

        val chrono = transactions.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
        val totalDelta = chrono.sumOf { txBalanceImpact(it) }
        var running = balance - totalDelta

        val rows = chrono.map { tx ->
            val impact = txBalanceImpact(tx)
            running += impact
            val txCurr = tx.currency.ifBlank { currency }
            val moveSign = when {
                impact > 0.005 -> "+"
                impact < -0.005 -> "-"
                else -> ""
            }
            val runTag = when {
                running < -0.005 -> "${fmt(abs(running))} ${if (isEn) "Cr" else "دائن"}"
                running > 0.005 -> "${fmt(running)} ${if (isEn) "Dr" else "مدين"}"
                else -> "0.00"
            }
            TabularPdfRow(
                date = dateFormat.format(Date(tx.date)),
                statement = "${txLabel(tx, isEn)}${tx.invoiceRef.takeIf { it.isNotBlank() }?.let { " [$it]" } ?: ""}",
                movement = "$moveSign${fmt(tx.amount)} $txCurr",
                balance = runTag,
                isPositive = impact <= 0.0
            )
        }

        val balText = if (balance < -0.005) {
            "${fmt(abs(balance))} $currency (${if (isEn) "Credit" else "رصيد دائن / له"})"
        } else if (balance > 0.005) {
            "${fmt(balance)} $currency (${if (isEn) "Debit Due" else "رصيد مستحق / عليه"})"
        } else {
            "0.00 $currency (${if (isEn) "Settled" else "مسدد"})"
        }

        val safeName = partyName.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").ifBlank { "party" }
        return OfficialReportsPdfHelper.generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Account Statement: $partyName" else "كشف حساب تفصيلي: $partyName",
            subtitle = if (isEn) "Current Balance: $balText" else "الرصيد الحالي: $balText",
            summaryLines = listOf(
                if (isEn) "Transactions Count: ${rows.size}" else "عدد الحركات: ${rows.size}"
            ),
            rows = rows,
            filePrefix = "statement_$safeName"
        )
    }

    // 4. General Operations Report PDF (Themed Bilingual CPA Table)
    fun generateGeneralReportPdf(
        context: Context,
        reportTitle: String,
        summaryLines: List<String>,
        transactions: List<Transaction>
    ): File {
        val defaultCurrency = AppPrefs.getCurrency(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.US)

        val rows = transactions.map { tx ->
            val curr = tx.currency.ifBlank { defaultCurrency }
            val refTag = tx.invoiceRef.takeIf { it.isNotBlank() }?.let { " [$it]" } ?: ""
            TabularPdfRow(
                date = dateFormat.format(Date(tx.date)),
                statement = "${txLabel(tx, isEn)} — ${tx.partyName}$refTag",
                movement = payMethodLabel(tx.paymentMethod, isEn),
                balance = "${fmt(tx.amount)} $curr",
                isPositive = tx.type in listOf("sale", "payment", "purchase_return")
            )
        }
        return OfficialReportsPdfHelper.generateTabularStatementPdf(
            context = context,
            title = reportTitle,
            subtitle = if (isEn) "Operations & Financial Ledger Summary" else "ملخص العمليات والتدفق المالي المعتمد",
            summaryLines = summaryLines,
            rows = rows,
            filePrefix = "general_report"
        )
    }

    internal data class MultiInvoiceSummaryLine(
        val text: String,
        val style: String // "normal", "title", "bold", "profit", "loss"
    )

    internal fun buildMultiInvoiceHeaderTitle(
        type: String,
        invoiceRef: String,
        isEn: Boolean,
        isManagementCopy: Boolean
    ): String {
        val invoiceTitle = if (isEn) {
            when (type) {
                "purchase" -> "PURCHASE INVOICE"
                "sale_return" -> "SALES RETURN CREDIT NOTE"
                "purchase_return" -> "PURCHASE RETURN DEBIT NOTE"
                else -> "SALES INVOICE"
            }
        } else {
            when (type) {
                "purchase" -> "فاتورة مشتريات رسمية"
                "sale_return" -> "إشعار مرتجع مبيعات"
                "purchase_return" -> "إشعار مرتجع مشتريات"
                else -> "فاتورة مبيعات معتمدة"
            }
        }
        val copyTag = if (isManagementCopy) {
            if (isEn) " • INTERNAL MANAGEMENT COPY" else " • نسخة الإدارة الداخلية"
        } else {
            if (isEn) " • CUSTOMER COPY" else " • نسخة العميل"
        }
        return "$invoiceTitle  •  $invoiceRef$copyTag"
    }

    internal fun buildMultiInvoiceSummaryLines(
        result: InvoiceSubmitResult,
        currency: String,
        isEn: Boolean,
        isManagementCopy: Boolean
    ): List<MultiInvoiceSummaryLine> {
        val summaryLines = mutableListOf<MultiInvoiceSummaryLine>()
        summaryLines += MultiInvoiceSummaryLine(
            if (isEn) "Subtotal: ${fmt(result.subtotal)} $currency" else "المجموع الفرعي: ${fmt(result.subtotal)} $currency",
            "normal"
        )
        if (result.discount > 0.0) {
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Discount: -${fmt(result.discount)} $currency" else "الخصم الممنوح: -${fmt(result.discount)} $currency",
                "normal"
            )
        }
        if (result.taxAmount > 0.0) {
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Tax (VAT): +${fmt(result.taxAmount)} $currency" else "الضريبة المضافة: +${fmt(result.taxAmount)} $currency",
                "normal"
            )
        }
        if (result.totalWeightTons > 0.0) {
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Total Weight: ${String.format(Locale.US, "%.2f", result.totalWeightTons)} Tons" else "إجمالي الوزن: ${String.format(Locale.US, "%.2f", result.totalWeightTons)} طن",
                "normal"
            )
        }
        summaryLines += MultiInvoiceSummaryLine(
            if (isEn) "Net Invoice Total: ${fmt(result.netTotal)} $currency" else "الصافي المستحق: ${fmt(result.netTotal)} $currency",
            "title"
        )
        if (result.paymentMethod == "credit" && result.paidNow > 0.0) {
            val remaining = (result.netTotal - result.paidNow).coerceAtLeast(0.0)
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Paid Now (${payMethodLabel(result.paidNowChannel, true)}): ${fmt(result.paidNow)} $currency" else "الدفعة المقدمة (${payMethodLabel(result.paidNowChannel, false)}): ${fmt(result.paidNow)} $currency",
                "normal"
            )
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Remaining On Account: ${fmt(remaining)} $currency" else "المتبقي على الحساب: ${fmt(remaining)} $currency",
                "bold"
            )
        }
        if (isManagementCopy) {
            val estCost = result.lines.sumOf { it.product.costPrice * it.quantity }
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Management — Est. Cost (COGS): ${fmt(estCost)} $currency" else "بيان الإدارة — إجمالي التكلفة: ${fmt(estCost)} $currency",
                "normal"
            )
            if (result.type == "sale") {
                val estProfit = result.netTotal - result.taxAmount - estCost
                summaryLines += MultiInvoiceSummaryLine(
                    if (isEn) "Management — Est. Net Profit: ${fmt(estProfit)} $currency" else "بيان الإدارة — صافي الربح التقديري: ${fmt(estProfit)} $currency",
                    if (estProfit >= 0.0) "profit" else "loss"
                )
            }
            if (result.belowCostLossTotal > 0.0) {
                summaryLines += MultiInvoiceSummaryLine(
                    if (isEn) "CPA Note — Below-Cost Variance: ${fmt(result.belowCostLossTotal)} $currency" else "إفصاح محاسبي — خسارة بيع دون التكلفة: ${fmt(result.belowCostLossTotal)} $currency",
                    "loss"
                )
            }
        }
        if (result.note.isNotBlank()) {
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Notes: ${result.note}" else "ملاحظات: ${result.note}",
                "normal"
            )
        }
        if (!isManagementCopy) {
            summaryLines += MultiInvoiceSummaryLine(
                if (isEn) "Thank you for your business!" else "شكراً لتعاملكم معنا • تسعدنا خدمتكم دائماً",
                "bold"
            )
        }
        return summaryLines
    }

    // 5. Multi-Item Invoice PDF (Themed Bilingual CPA Layout with Customer/Management Copy)
    fun generateMultiInvoicePdf(
        context: Context,
        result: InvoiceSubmitResult,
        isManagementCopy: Boolean = false
    ): File {
        val palette = PdfThemeHelper.resolvePalette(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val primaryColor = Color.parseColor(palette.primaryHex)
        val accentColor = Color.parseColor(palette.accentHex)
        val softBg = Color.parseColor(palette.softBgHex)
        val currency = result.currency.ifBlank { AppPrefs.getCurrency(context) }

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas

        val titlePaint = TextPaint().apply { color = primaryColor; textSize = 16.5f; isFakeBoldText = true; isAntiAlias = true }
        val boldPaint = TextPaint().apply { color = primaryColor; textSize = 11.5f; isFakeBoldText = true; isAntiAlias = true }
        val textPaint = TextPaint().apply { color = Color.BLACK; textSize = 10.5f; isAntiAlias = true }
        val thPaint = TextPaint().apply { color = Color.WHITE; textSize = 10f; isFakeBoldText = true; isAntiAlias = true }
        val lossPaint = TextPaint().apply { color = Color.parseColor("#B91C1C"); textSize = 10.5f; isFakeBoldText = true; isAntiAlias = true }
        val profitPaint = TextPaint().apply { color = Color.parseColor("#047857"); textSize = 10.5f; isFakeBoldText = true; isAntiAlias = true }
        val thBgPaint = Paint().apply { color = primaryColor; isAntiAlias = true }
        val zebraPaint = Paint().apply { color = softBg; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.parseColor("#D1D5DB"); strokeWidth = 1f; isAntiAlias = true }

        val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        val headerLine = buildMultiInvoiceHeaderTitle(result.type, result.invoiceRef, isEn, isManagementCopy)
        val partyTitle = if (isEn) {
            if (result.type == "purchase" || result.type == "purchase_return") "Supplier" else "Customer"
        } else {
            if (result.type == "purchase" || result.type == "purchase_return") "المورد" else "العميل"
        }

        // Column widths = 523 (CONTENT_WIDTH)
        val wIdx = 36
        val wName = 247
        val wQtyPrice = 125
        val wTotal = CONTENT_WIDTH - wIdx - wName - wQtyPrice

        fun drawItemsHeader(yStart: Float): Float {
            canvas.drawRect(MARGIN.toFloat(), yStart, (PAGE_WIDTH - MARGIN).toFloat(), yStart + 24f, thBgPaint)
            val cols = if (isEn) listOf("#", "Item Description", "Qty x Price", "Line Total") else listOf("#", "الصنف والبيان", "الكمية × السعر", "الإجمالي")
            val widths = listOf(wIdx, wName, wQtyPrice, wTotal)
            var x = MARGIN.toFloat()
            cols.forEachIndexed { idx, label ->
                PdfThemeHelper.drawTextBlock(canvas, label, thPaint, x + 4f, yStart + 5f, widths[idx] - 8, isEn)
                x += widths[idx]
            }
            return yStart + 26f
        }

        var y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)
        y += PdfThemeHelper.drawTextBlock(canvas, headerLine, titlePaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 6f

        val infoRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 54f)
        canvas.drawRoundRect(infoRect, 8f, 8f, zebraPaint)
        var iy = y + 7f
        iy += PdfThemeHelper.drawTextBlock(
            canvas,
            if (isEn) "Date: ${dateFormat.format(Date(result.date))}   |   Payment: ${payMethodLabel(result.paymentMethod, true)}"
            else "التاريخ: ${dateFormat.format(Date(result.date))}   |   الدفع: ${payMethodLabel(result.paymentMethod, false)}",
            textPaint, MARGIN + 10f, iy, CONTENT_WIDTH - 20, isEn
        ) + 4f
        PdfThemeHelper.drawTextBlock(
            canvas,
            "$partyTitle: ${result.partyName}",
            boldPaint, MARGIN + 10f, iy, CONTENT_WIDTH - 20, isEn
        )
        y += 64f
        y = drawItemsHeader(y)

        result.lines.forEachIndexed { idx, line ->
            if (y > PAGE_HEIGHT - 140) {
                PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)
                y = drawItemsHeader(y)
            }
            val nameHeight = StaticLayout.Builder.obtain(line.product.name, 0, line.product.name.length, textPaint, wName - 8)
                .setTextDirection(if (isEn) TextDirectionHeuristics.LTR else TextDirectionHeuristics.RTL)
                .build().height
            val rowH = maxOf(nameHeight + 8, 22).toFloat()
            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + rowH, zebraPaint)
            }
            val lineTotal = line.quantity * line.unitPrice
            var x = MARGIN.toFloat()
            PdfThemeHelper.drawTextBlock(canvas, "${idx + 1}", textPaint, x + 4f, y + 4f, wIdx - 8, true)
            x += wIdx
            PdfThemeHelper.drawTextBlock(canvas, line.product.name, textPaint, x + 4f, y + 4f, wName - 8, isEn)
            x += wName
            PdfThemeHelper.drawTextBlock(canvas, "${line.quantity} × ${fmt(line.unitPrice)}", textPaint, x + 4f, y + 4f, wQtyPrice - 8, true)
            x += wQtyPrice
            PdfThemeHelper.drawTextBlock(canvas, "${fmt(lineTotal)} $currency", textPaint, x + 4f, y + 4f, wTotal - 8, true)

            y += rowH
            canvas.drawLine(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y, linePaint)
        }

        if (y > PAGE_HEIGHT - 200) {
            PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)
        }

        y += 12f
        val summaryLines = buildMultiInvoiceSummaryLines(result, currency, isEn, isManagementCopy)

        val boxHeight = (summaryLines.size * 22f + 18f)
        val totalsRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + boxHeight)
        canvas.drawRoundRect(totalsRect, 8f, 8f, zebraPaint)
        canvas.drawRoundRect(totalsRect, 8f, 8f, Paint().apply { color = accentColor; style = Paint.Style.STROKE; strokeWidth = 1.4f; isAntiAlias = true })

        var sy = y + 10f
        summaryLines.forEach { item ->
            val p = when (item.style) {
                "title" -> titlePaint
                "bold" -> boldPaint
                "profit" -> profitPaint
                "loss" -> lossPaint
                else -> textPaint
            }
            sy += PdfThemeHelper.drawTextBlock(canvas, item.text, p, MARGIN + 12f, sy, CONTENT_WIDTH - 24, isEn) + 4f
        }
        y += boxHeight + 18f

        if (y < PAGE_HEIGHT - 120) {
            drawSignatureBlock(
                canvas,
                y,
                if (isEn) "Customer / Receiver:" else "توقيع العميل / المستلم:",
                if (isEn) "Authorized Signature:" else "توقيع المحاسب / الختم:",
                boldPaint,
                linePaint,
                isEn
            )
        }

        PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, pageNum)
        doc.finishPage(page)
        val safeRef = result.invoiceRef.replace("[^\\w-]".toRegex(), "_").ifBlank { "${result.date}" }
        val suffix = if (isManagementCopy) "_mgmt" else "_cust"
        return saveDocument(context, doc, "invoice_${safeRef}${suffix}.pdf")
    }

    // 6. Single Transaction Invoice / Adjustment Voucher PDF (Themed Bilingual)
    fun generateInvoicePdf(
        context: Context,
        transaction: Transaction,
        unitWeightTons: Double = 0.0,
        isManagementCopy: Boolean = false
    ): File {
        val palette = PdfThemeHelper.resolvePalette(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val primaryColor = Color.parseColor(palette.primaryHex)
        val accentColor = Color.parseColor(palette.accentHex)
        val softBg = Color.parseColor(palette.softBgHex)
        val currency = transaction.currency.ifBlank { AppPrefs.getCurrency(context) }

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = TextPaint().apply { color = primaryColor; textSize = 17.5f; isFakeBoldText = true; isAntiAlias = true }
        val boldPaint = TextPaint().apply { color = primaryColor; textSize = 12.5f; isFakeBoldText = true; isAntiAlias = true }
        val textPaint = TextPaint().apply { color = Color.BLACK; textSize = 13f; isAntiAlias = true }
        val lossPaint = TextPaint().apply { color = Color.parseColor("#B91C1C"); textSize = 12f; isFakeBoldText = true; isAntiAlias = true }
        val profitPaint = TextPaint().apply { color = Color.parseColor("#047857"); textSize = 12f; isFakeBoldText = true; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.parseColor("#D1D5DB"); strokeWidth = 1.2f; isAntiAlias = true }

        val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        val invoiceTitle = if (isEn) {
            when (transaction.type) {
                "purchase" -> "PURCHASE INVOICE"
                "sale_return" -> "SALES RETURN NOTE"
                "purchase_return" -> "PURCHASE RETURN NOTE"
                "adjustment" -> "STOCKTAKE ADJUSTMENT VOUCHER"
                else -> "SALES INVOICE"
            }
        } else {
            when (transaction.type) {
                "purchase" -> "فاتورة مشتريات"
                "sale_return" -> "إشعار مرتجع مبيعات"
                "purchase_return" -> "إشعار مرتجع مشتريات"
                "adjustment" -> "محضر تسوية جرد مخزني"
                else -> "فاتورة مبيعات"
            }
        }
        val copyTag = if (isManagementCopy) {
            if (isEn) " • MANAGEMENT COPY" else " • نسخة الإدارة"
        } else {
            ""
        }
        val partyTitle = if (isEn) {
            if (transaction.type == "purchase" || transaction.type == "purchase_return") "Supplier" else "Customer / Account"
        } else {
            if (transaction.type == "purchase" || transaction.type == "purchase_return") "المورد" else "العميل / الحساب"
        }

        var y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)
        val refSuffix = transaction.invoiceRef.takeIf { it.isNotBlank() }?.let { "  •  $it" } ?: ""
        y += PdfThemeHelper.drawTextBlock(canvas, "$invoiceTitle$refSuffix$copyTag", titlePaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 10f
        canvas.drawLine(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y, linePaint)
        y += 14f

        y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Date:" else "التاريخ:"} ${dateFormat.format(Date(transaction.date))}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
        y += PdfThemeHelper.drawTextBlock(canvas, "$partyTitle: ${transaction.partyName}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
        y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Item:" else "الصنف:"} ${transaction.productName ?: "-"}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
        y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Quantity:" else "الكمية:"} ${transaction.quantity}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
        if (transaction.unitPrice > 0.0) {
            y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Unit Price:" else "سعر الوحدة:"} ${fmt(transaction.unitPrice)} $currency", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
        }
        if (unitWeightTons > 0.0) {
            y += PdfThemeHelper.drawTextBlock(
                canvas,
                if (isEn) "Total Weight: ${String.format(Locale.US, "%.2f", unitWeightTons * transaction.quantity)} Tons"
                else "إجمالي الوزن: ${String.format(Locale.US, "%.2f", unitWeightTons * transaction.quantity)} طن",
                textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
            ) + 8f
        }
        y += PdfThemeHelper.drawTextBlock(
            canvas,
            "${if (isEn) "Payment Method:" else "طريقة الدفع:"} ${payMethodLabel(transaction.paymentMethod, isEn)}",
            textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
        ) + 14f

        val amtRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 48f)
        canvas.drawRoundRect(amtRect, 8f, 8f, Paint().apply { color = softBg; isAntiAlias = true })
        canvas.drawRoundRect(amtRect, 8f, 8f, Paint().apply { color = accentColor; style = Paint.Style.STROKE; strokeWidth = 1.5f; isAntiAlias = true })
        PdfThemeHelper.drawTextBlock(
            canvas,
            "${if (isEn) "Net Total:" else "الإجمالي النهائي:"} ${fmt(transaction.amount)} $currency",
            titlePaint, MARGIN + 10f, y + 12f, CONTENT_WIDTH - 20, isEn, Layout.Alignment.ALIGN_CENTER
        )
        y += 62f

        if (isManagementCopy) {
            if (transaction.costAmount > 0.0) {
                y += PdfThemeHelper.drawTextBlock(
                    canvas,
                    if (isEn) "Management — Cost (COGS): ${fmt(transaction.costAmount)} $currency"
                    else "بيان الإدارة — التكلفة: ${fmt(transaction.costAmount)} $currency",
                    textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
                ) + 6f
                if (transaction.type == "sale") {
                    val profit = transaction.amount - transaction.taxAmount - transaction.costAmount
                    y += PdfThemeHelper.drawTextBlock(
                        canvas,
                        if (isEn) "Management — Profit: ${fmt(profit)} $currency"
                        else "بيان الإدارة — صافي الربح: ${fmt(profit)} $currency",
                        if (profit >= 0.0) profitPaint else lossPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
                    ) + 8f
                }
            }
            if (transaction.belowCostLoss > 0.0) {
                y += PdfThemeHelper.drawTextBlock(
                    canvas,
                    if (isEn) "CPA Disclosure — Below-Cost Variance: ${fmt(transaction.belowCostLoss)} $currency"
                    else "إفصاح محاسبي — خسارة بيع دون التكلفة: ${fmt(transaction.belowCostLoss)} $currency",
                    lossPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
                ) + 10f
            }
        } else {
            y += PdfThemeHelper.drawTextBlock(
                canvas,
                if (isEn) "Thank you for your business!" else "شكراً لتعاملكم معنا • تسعدنا خدمتكم دائماً",
                boldPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
            ) + 8f
        }
        if (transaction.note.isNotBlank()) {
            y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Note:" else "ملاحظة:"} ${transaction.note}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 18f
        }

        drawSignatureBlock(
            canvas,
            y + 12f,
            if (isEn) "Recipient Signature:" else "توقيع المستلم:",
            if (isEn) "Authorized Accountant:" else "المحاسب / الختم:",
            boldPaint,
            linePaint,
            isEn
        )

        PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, 1)
        doc.finishPage(page)
        val suffix = if (isManagementCopy) "_mgmt" else "_cust"
        return saveDocument(context, doc, "invoice_${transaction.date}${suffix}.pdf")
    }

    // 7. Cards Stock Snapshot PDF (Bilingual Themed Table)
    fun generateCardsInventoryPdf(context: Context, cards: List<CardItem>): File {
        val currency = AppPrefs.getCurrency(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val rows = cards.map { c ->
            val cost = if (c.costPrice > 0.0) c.costPrice else c.price
            val lineCostVal = cost * c.quantity
            TabularPdfRow(
                date = "×${c.quantity}",
                statement = "${c.name} (${c.category.ifBlank { if (isEn) "General" else "عام" }})",
                movement = "${fmt(cost)} / ${fmt(c.price)}",
                balance = "${fmt(lineCostVal)} $currency",
                isPositive = c.quantity > c.minQuantity
            )
        }
        val totalQty = cards.sumOf { it.quantity }
        val totalCostVal = cards.sumOf { (if (it.costPrice > 0.0) it.costPrice else it.price) * it.quantity }
        val totalSaleVal = cards.sumOf { it.price * it.quantity }

        return OfficialReportsPdfHelper.generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Cards Vault Inventory Report" else "تقرير جرد صندوق الكروت المعتمد",
            subtitle = if (isEn) "Cost vs Sale Valuation Breakdown" else "تفصيل الكميات والتكلفة والقيمة البيعية للكروت",
            summaryLines = listOf(
                if (isEn) "Total Cards: $totalQty pcs | Cost Capital: ${fmt(totalCostVal)} $currency"
                else "إجمالي عدد الكروت: $totalQty كرت | رأس مال التكلفة: ${fmt(totalCostVal)} $currency",
                if (isEn) "Expected Sale Revenue: ${fmt(totalSaleVal)} $currency"
                else "القيمة البيعية المتوقعة: ${fmt(totalSaleVal)} $currency"
            ),
            rows = rows,
            filePrefix = "cards_inventory"
        )
    }

    internal fun buildCardsVaultReportData(
        cards: List<CardItem>,
        cardTransactions: List<CardTransaction>,
        currency: String,
        isEn: Boolean
    ): Pair<List<String>, List<TabularPdfRow>> {
        val fmtDate = SimpleDateFormat("MM/dd HH:mm", Locale.US)

        val totalQty = cards.sumOf { it.quantity }
        val totalCostCapital = cards.sumOf { (if (it.costPrice > 0.0) it.costPrice else it.price) * it.quantity }
        val totalSaleValuation = cards.sumOf { it.price * it.quantity }

        val salesTxs = cardTransactions.filter { it.type == "sale" }
        val purchaseTxs = cardTransactions.filter { it.type == "purchase" }
        val adjTxs = cardTransactions.filter { it.type == "adjustment" }

        val periodSales = salesTxs.sumOf { it.totalAmount }
        val periodCogs = salesTxs.sumOf { it.costTotal }
        val periodNetProfit = salesTxs.sumOf { it.profit }
        val periodPurchases = purchaseTxs.sumOf { it.totalAmount }

        val rows = mutableListOf<TabularPdfRow>()
        cards.forEach { c ->
            val effCost = if (c.costPrice > 0.0) c.costPrice else c.price
            rows += TabularPdfRow(
                date = "×${c.quantity}",
                statement = "${if (isEn) "[STOCK]" else "[رصيد]"} ${c.name} (${c.category.ifBlank { if (isEn) "General" else "عام" }})",
                movement = "${if (isEn) "C" else "ت"}:${fmt(effCost)} | ${if (isEn) "S" else "ب"}:${fmt(c.price)}",
                balance = "${fmt(effCost * c.quantity)} $currency",
                isPositive = c.quantity > c.minQuantity
            )
        }
        cardTransactions.sortedByDescending { it.date }.forEach { tx ->
            val curr = tx.currency.ifBlank { currency }
            val actionLabel = when (tx.type) {
                "sale" -> if (isEn) "Sale ×${tx.quantity}" else "بيع ×${tx.quantity}"
                "purchase" -> if (isEn) "Buy ×${tx.quantity}" else "شراء ×${tx.quantity}"
                else -> if (isEn) "Count ${tx.previousQty}→${tx.quantity}" else "جرد ${tx.previousQty}→${tx.quantity}"
            }
            val refStr = tx.invoiceRef.takeIf { it.isNotBlank() }?.let { " [$it]" } ?: ""
            val partyStr = tx.partyName.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
            val mov = when (tx.type) {
                "sale" -> "+${fmt(tx.totalAmount)} $curr"
                "purchase" -> "-${fmt(tx.totalAmount)} $curr"
                else -> "${if (tx.quantity - tx.previousQty >= 0) "+" else ""}${tx.quantity - tx.previousQty}"
            }
            val rightCol = when (tx.type) {
                "sale" -> if (isEn) "Profit: ${fmt(tx.profit)}" else "ربح: ${fmt(tx.profit)}"
                "purchase" -> if (isEn) "Cost: ${fmt(tx.unitCost)}" else "تكلفة: ${fmt(tx.unitCost)}"
                else -> "${if (tx.profit >= 0.0) "+" else ""}${fmt(tx.profit)} $curr"
            }
            rows += TabularPdfRow(
                date = fmtDate.format(Date(tx.date)),
                statement = "$actionLabel — ${tx.cardName}$partyStr$refStr",
                movement = mov,
                balance = rightCol,
                isPositive = when (tx.type) {
                    "sale" -> tx.profit >= 0.0
                    "purchase" -> false
                    else -> tx.quantity >= tx.previousQty
                }
            )
        }

        val summaryLines = listOf(
            if (isEn) "Stock On Hand: $totalQty pcs | Cost Capital: ${fmt(totalCostCapital)} $currency | Sale Value: ${fmt(totalSaleValuation)} $currency"
            else "رصيد الصندوق: $totalQty كرت | رأس المال بالتكلفة: ${fmt(totalCostCapital)} $currency | القيمة البيعية: ${fmt(totalSaleValuation)} $currency",
            if (isEn) "Purchases: ${fmt(periodPurchases)} $currency | Sales: ${fmt(periodSales)} $currency | COGS: ${fmt(periodCogs)} $currency"
            else "المشتريات: ${fmt(periodPurchases)} $currency | المبيعات: ${fmt(periodSales)} $currency | تكلفة المباع: ${fmt(periodCogs)} $currency",
            if (isEn) "Net Cards Profit: ${fmt(periodNetProfit)} $currency | Stocktake Counts: ${adjTxs.size}"
            else "صافي أرباح الكروت: ${fmt(periodNetProfit)} $currency | عمليات الجرد: ${adjTxs.size}"
        )
        return summaryLines to rows
    }

    // 8. Comprehensive Cards Vault Report (Inventory Valuation + Purchases, Sales, COGS & Profit Ledger)
    fun generateCardsVaultFullPdf(
        context: Context,
        cards: List<CardItem>,
        cardTransactions: List<CardTransaction>
    ): File {
        val currency = AppPrefs.getCurrency(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val (summaryLines, rows) = buildCardsVaultReportData(cards, cardTransactions, currency, isEn)

        return OfficialReportsPdfHelper.generateTabularStatementPdf(
            context = context,
            title = if (isEn) "Cards Vault, COGS & Profit Report" else "تقرير صندوق وجرد وأرباح الكروت المعتمد",
            subtitle = if (isEn) "Inventory Capital Valuation + Sales, Purchases & Stocktaking Ledger"
            else "تقييم رأس مال الكروت وسجل المبيعات والمشتريات والأرباح والتسويات",
            summaryLines = summaryLines,
            rows = rows,
            filePrefix = "cards_vault_report"
        )
    }

    // 9. Single Card Operation Invoice / Purchase / Stocktake Voucher PDF
    fun generateCardOperationInvoicePdf(
        context: Context,
        cardTx: CardTransaction
    ): File {
        val palette = PdfThemeHelper.resolvePalette(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val primaryColor = Color.parseColor(palette.primaryHex)
        val accentColor = Color.parseColor(palette.accentHex)
        val softBg = Color.parseColor(palette.softBgHex)
        val currency = cardTx.currency.ifBlank { AppPrefs.getCurrency(context) }

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = TextPaint().apply { color = primaryColor; textSize = 17f; isFakeBoldText = true; isAntiAlias = true }
        val boldPaint = TextPaint().apply { color = primaryColor; textSize = 12.5f; isFakeBoldText = true; isAntiAlias = true }
        val textPaint = TextPaint().apply { color = Color.BLACK; textSize = 13f; isAntiAlias = true }
        val posPaint = TextPaint().apply { color = Color.parseColor("#047857"); textSize = 13.5f; isFakeBoldText = true; isAntiAlias = true }
        val negPaint = TextPaint().apply { color = Color.parseColor("#B91C1C"); textSize = 13.5f; isFakeBoldText = true; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.parseColor("#D1D5DB"); strokeWidth = 1.2f; isAntiAlias = true }

        var y = PdfThemeHelper.drawOfficialHeader(context, canvas, MARGIN, PAGE_WIDTH, CONTENT_WIDTH)

        val opTitle = if (isEn) {
            when (cardTx.type) {
                "purchase" -> "CARDS PURCHASE & STOCK-IN VOUCHER"
                "sale" -> "CARDS SALES INVOICE"
                else -> "CARDS PHYSICAL STOCKTAKE VOUCHER"
            }
        } else {
            when (cardTx.type) {
                "purchase" -> "سند شراء وتوريد كروت للمخزون"
                "sale" -> "فاتورة بيع كروت معتمدة"
                else -> "محضر جرد وتسوية صندوق الكروت"
            }
        }
        val refNo = cardTx.invoiceRef.ifBlank { "CRD-${cardTx.id.coerceAtLeast(1)}" }
        y += PdfThemeHelper.drawTextBlock(canvas, "$opTitle  •  $refNo", titlePaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 10f
        canvas.drawLine(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y, linePaint)
        y += 14f

        val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Date:" else "التاريخ:"} ${dateFormat.format(Date(cardTx.date))}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
        y += PdfThemeHelper.drawTextBlock(
            canvas,
            "${if (isEn) "Card Category:" else "فئة الكرت:"} ${cardTx.cardName}${cardTx.category.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}",
            textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
        ) + 8f

        if (cardTx.type == "adjustment") {
            val delta = cardTx.quantity - cardTx.previousQty
            y += PdfThemeHelper.drawTextBlock(
                canvas,
                if (isEn) "Book Stock Before Count: ${cardTx.previousQty}  →  Physical Count: ${cardTx.quantity}"
                else "الرصيد الدفتري قبل الجرد: ${cardTx.previousQty}  ←  الجرد الفعلي: ${cardTx.quantity}",
                textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
            ) + 8f
            y += PdfThemeHelper.drawTextBlock(
                canvas,
                if (isEn) "Unit Cost Basis: ${fmt(cardTx.unitCost)} $currency"
                else "تكلفة الوحدة المعتمدة: ${fmt(cardTx.unitCost)} $currency",
                textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
            ) + 12f

            val varRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 48f)
            canvas.drawRoundRect(varRect, 8f, 8f, Paint().apply { color = softBg; isAntiAlias = true })
            canvas.drawRoundRect(varRect, 8f, 8f, Paint().apply { color = accentColor; style = Paint.Style.STROKE; strokeWidth = 1.5f; isAntiAlias = true })
            val varText = if (delta >= 0) {
                if (isEn) "Surplus Variance: +$delta pcs (+${fmt(cardTx.totalAmount)} $currency)"
                else "فائض جرد: +$delta كرت (+${fmt(cardTx.totalAmount)} $currency)"
            } else {
                if (isEn) "Shortage Variance: $delta pcs (-${fmt(cardTx.totalAmount)} $currency)"
                else "عجز جرد: $delta كرت (-${fmt(cardTx.totalAmount)} $currency)"
            }
            PdfThemeHelper.drawTextBlock(canvas, varText, if (delta >= 0) posPaint else negPaint, MARGIN + 10f, y + 13f, CONTENT_WIDTH - 20, isEn, Layout.Alignment.ALIGN_CENTER)
            y += 64f
        } else {
            val partyLabel = if (cardTx.type == "purchase") {
                if (isEn) "Supplier" else "المورد"
            } else {
                if (isEn) "Customer" else "العميل"
            }
            if (cardTx.partyName.isNotBlank()) {
                y += PdfThemeHelper.drawTextBlock(canvas, "$partyLabel: ${cardTx.partyName}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
            }
            y += PdfThemeHelper.drawTextBlock(
                canvas,
                "${if (isEn) "Payment Method:" else "طريقة الدفع:"} ${payMethodLabel(cardTx.paymentMethod, isEn)}",
                textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
            ) + 8f
            y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Quantity:" else "الكمية:"} ${cardTx.quantity}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 8f
            val unitRate = if (cardTx.type == "purchase") cardTx.unitCost else cardTx.unitPrice
            y += PdfThemeHelper.drawTextBlock(
                canvas,
                "${if (isEn) "Unit Rate:" else "سعر الكرت:"} ${fmt(unitRate)} $currency",
                textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
            ) + 12f

            val amtRect = RectF(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y + 50f)
            canvas.drawRoundRect(amtRect, 8f, 8f, Paint().apply { color = softBg; isAntiAlias = true })
            canvas.drawRoundRect(amtRect, 8f, 8f, Paint().apply { color = accentColor; style = Paint.Style.STROKE; strokeWidth = 1.5f; isAntiAlias = true })
            PdfThemeHelper.drawTextBlock(
                canvas,
                "${if (isEn) "Operation Total:" else "إجمالي العملية:"} ${fmt(cardTx.totalAmount)} $currency",
                titlePaint, MARGIN + 10f, y + 13f, CONTENT_WIDTH - 20, isEn, Layout.Alignment.ALIGN_CENTER
            )
            y += 66f

            if (cardTx.type == "sale") {
                y += PdfThemeHelper.drawTextBlock(
                    canvas,
                    if (isEn) "Cost of Cards Sold (COGS): ${fmt(cardTx.costTotal)} $currency"
                    else "تكلفة الكروت المباعة: ${fmt(cardTx.costTotal)} $currency",
                    textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
                ) + 6f
                y += PdfThemeHelper.drawTextBlock(
                    canvas,
                    if (isEn) "Net Profit / (Loss): ${fmt(cardTx.profit)} $currency"
                    else "صافي الربح / (الخسارة): ${fmt(cardTx.profit)} $currency",
                    if (cardTx.profit >= 0.0) posPaint else negPaint,
                    MARGIN.toFloat(), y, CONTENT_WIDTH, isEn
                ) + 12f
            }
        }

        if (cardTx.note.isNotBlank()) {
            y += PdfThemeHelper.drawTextBlock(canvas, "${if (isEn) "Note:" else "ملاحظة:"} ${cardTx.note}", textPaint, MARGIN.toFloat(), y, CONTENT_WIDTH, isEn) + 16f
        }

        drawSignatureBlock(
            canvas,
            y + 10f,
            if (isEn) "Recipient / Custodian:" else "توقيع المستلم / أمين الصندوق:",
            if (isEn) "Accountant / Manager:" else "توقيع المحاسب / المدير:",
            boldPaint,
            linePaint,
            isEn
        )

        PdfThemeHelper.drawOfficialFooter(context, canvas, MARGIN, PAGE_WIDTH, PAGE_HEIGHT, CONTENT_WIDTH, 1)
        doc.finishPage(page)
        return saveDocument(context, doc, "card_op_${refNo.replace("[^\\w-]".toRegex(), "_")}.pdf")
    }

    // 10. Daily Cash Treasury Summary PDF (Bilingual Themed)
    fun generateDailyCashReportPdf(
        context: Context,
        dateLabel: String,
        cashIn: Double,
        jaibIn: Double,
        walletIn: Double,
        expensesOut: Double,
        purchasesOut: Double,
        entries: List<DailyEntry>
    ): File {
        return OfficialReportsPdfHelper.generateCashExpensesPdf(
            context = context,
            dateLabel = dateLabel,
            cashIn = cashIn,
            jaibIn = jaibIn,
            walletIn = walletIn,
            expensesOut = expensesOut,
            purchasesOut = purchasesOut,
            entries = entries,
            cashTransactions = emptyList(),
            transferIn = 0.0
        )
    }

    internal fun buildJournalReportData(
        entries: List<JournalEntry>,
        defaultCurrency: String,
        isEn: Boolean
    ): Pair<List<String>, List<TabularPdfRow>> {
        val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        val totalDebitCredit = entries.sumOf { it.amount }

        val rows = entries.map { je ->
            val curr = je.currency.ifBlank { defaultCurrency }
            val refStr = if (je.invoiceRef.isNotBlank()) "[${je.invoiceRef}] " else ""
            val noteStr = if (je.note.isNotBlank()) " (${je.note})" else ""
            TabularPdfRow(
                date = dateFormat.format(Date(je.date)),
                statement = if (isEn) {
                    "${refStr}Dr: ${je.debitAccount}  →  Cr: ${je.creditAccount}$noteStr"
                } else {
                    "${refStr}من حـ/ ${je.debitAccount}  →  إلى حـ/ ${je.creditAccount}$noteStr"
                },
                movement = if (isEn) "Dr = Cr" else "مدين = دائن",
                balance = "${fmt(je.amount)} $curr",
                isPositive = true
            )
        }
        val summary = listOf(
            if (isEn) "Journal Entries: ${entries.size} | Total Dr = Cr: ${fmt(totalDebitCredit)} $defaultCurrency"
            else "عدد القيود: ${entries.size} | إجمالي المدين = إجمالي الدائن: ${fmt(totalDebitCredit)} $defaultCurrency"
        )
        return summary to rows
    }

    // 11. Balanced Double-Entry Journal Ledger PDF (Bilingual Themed CPA Table)
    fun generateJournalPdf(
        context: Context,
        entries: List<JournalEntry>
    ): File {
        val defaultCurrency = AppPrefs.getCurrency(context)
        val isEn = PdfThemeHelper.isEnglish(context)
        val (summaryLines, rows) = buildJournalReportData(entries, defaultCurrency, isEn)

        return OfficialReportsPdfHelper.generateTabularStatementPdf(
            context = context,
            title = if (isEn) "General Double-Entry Journal" else "دفتر اليومية العام والقيود المزدوجة",
            subtitle = if (isEn) "CPA Double-Entry Verification (Debits == Credits)" else "التحقق المحاسبي المزدوج (إجمالي المدين = إجمالي الدائن)",
            summaryLines = summaryLines,
            rows = rows,
            filePrefix = "double_entry_journal"
        )
    }
}
