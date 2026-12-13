package com.bmsoft.tajerlite.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.ui.components.ProIcon
import com.bmsoft.tajerlite.ui.components.formatMoney
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.ShareHelper
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class RecipientItem(
    val key: String,
    val name: String,
    val phone: String,
    val balance: Double,
    val dueDateText: String,
    val badgeText: String,
    val isCustomer: Boolean
)

private data class MessageTemplate(
    val title: String,
    val isDynamic: Boolean,
    val body: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkMessagingScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val assessments by vm.customerAssessments.collectAsStateWithLifecycle()
    val storeName by vm.storeName.collectAsStateWithLifecycle()
    val userName by vm.userName.collectAsStateWithLifecycle()
    val storePhone by vm.storePhone.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    val context = LocalContext.current

    var audienceMode by remember { mutableStateOf("due_soon") } // due_soon, overdue, debtors, all_customers, suppliers
    var isDynamicMode by remember { mutableStateOf(true) }
    var messageTemplate by remember(isEn) {
        mutableStateOf(
            if (isEn) {
                "Hello {الاسم},\nA friendly reminder that your balance ({الرصيد} {العملة}) at {المتجر} is due on {تاريخ_الاستحقاق}.\nContact: {هاتف_المتجر}"
            } else {
                "السلام عليكم {الاسم}،\nنود تذكيركم بأن موعد استحقاق رصيدكم ({الرصيد} {العملة}) لدى {المتجر} قد اقترب ({تاريخ_الاستحقاق}).\nللاستفسار: {هاتف_المتجر}"
            }
        )
    }

    val selectedMap = remember { mutableStateMapOf<String, Boolean>() }
    val sentMap = remember { mutableStateMapOf<String, Boolean>() }
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    val templates = remember(isEn) {
        if (isEn) {
            listOf(
                MessageTemplate(
                    "Pre-due Reminder (2-3d)",
                    true,
                    "Hello {الاسم},\nReminder: your balance ({الرصيد} {العملة}) at {المتجر} is due on {تاريخ_الاستحقاق}.\nThank you • {هاتف_المتجر}"
                ),
                MessageTemplate(
                    "Overdue Notice",
                    true,
                    "Dear {الاسم},\nYour due balance of {الرصيد} {العملة} ({تاريخ_الاستحقاق}) is overdue. Please settle within 48 hours.\n{المتجر}: {هاتف_المتجر}"
                ),
                MessageTemplate(
                    "Polite Balance Reminder",
                    true,
                    "Hello {الاسم},\nYour current balance with {المتجر} is {الرصيد} {العملة}.\nInquiry: {هاتف_المتجر}"
                ),
                MessageTemplate(
                    "Statement Reconciliation",
                    true,
                    "Hi {الاسم},\nFor monthly reconciliation, your current account balance at {المتجر} is {الرصيد} {العملة}. Please confirm."
                ),
                MessageTemplate(
                    "Appreciation (Uniform)",
                    false,
                    "Dear customer, thank you for choosing {المتجر}. Always happy to serve you on {هاتف_المتجر}."
                ),
                MessageTemplate(
                    "New Arrivals & Offers",
                    false,
                    "Valued customers, new stock & special offers are now available at {المتجر}! Contact us: {هاتف_المتجر}."
                )
            )
        } else {
            listOf(
                MessageTemplate(
                    "تذكير قبل الاستحقاق (2-3 أيام)",
                    true,
                    "السلام عليكم {الاسم}،\nنود تذكيركم بأن موعد استحقاق رصيدكم ({الرصيد} {العملة}) لدى {المتجر} بتاريخ {تاريخ_الاستحقاق}.\nشاكرين التزامكم • {هاتف_المتجر}"
                ),
                MessageTemplate(
                    "إنذار تأخر للمماطلين",
                    true,
                    "الأخ {الاسم} المحترم،\nتأخر سداد الرصيد المستحق وقدره {الرصيد} {العملة} عن الموعد المحدد ({تاريخ_الاستحقاق}). يرجى السداد خلال 48 ساعة تفادياً لإيقاف الآجل.\n{المتجر}: {هاتف_المتجر}"
                ),
                MessageTemplate(
                    "تذكير لطيف بالرصيد",
                    true,
                    "السلام عليكم {الاسم}،\nنود تذكيركم بأن الرصيد المستحق لديكم لدى {المتجر} هو: {الرصيد} {العملة}.\nللاستفسار: {هاتف_المتجر}"
                ),
                MessageTemplate(
                    "مطابقة كشف حساب",
                    true,
                    "مرحباً {الاسم}،\nلأغراض المطابقة الشهرية، رصيد حسابكم لدينا حالياً في {المتجر} هو {الرصيد} {العملة}. يرجى تأكيد المطابقة."
                ),
                MessageTemplate(
                    "شكر وتقدير (موحدة)",
                    false,
                    "عميلنا العزيز، نشكركم في {المتجر} على ثقتكم وتعاملكم المستمر معنا. يسعدنا دائماً خدمتكم على الرقم {هاتف_المتجر}."
                ),
                MessageTemplate(
                    "عروض وبضاعة جديدة (موحدة)",
                    false,
                    "عملاءنا الكرام، تتوفر لدينا في {المتجر} دفعة جديدة من البضائع بأسعار مميزة وعروض خاصة! تفضلوا بزيارتنا أو التواصل عبر: {هاتف_المتجر}."
                )
            )
        }
    }

    val dueSoonList = remember(assessments) { assessments.filter { it.isDueSoon } }
    val overdueList = remember(assessments) { assessments.filter { it.isOverdue } }

    val recipients = remember(customers, suppliers, assessments, dueSoonList, overdueList, audienceMode, isEn) {
        when (audienceMode) {
            "due_soon" -> dueSoonList
                .sortedBy { it.daysUntilDue ?: 99 }
                .map { a ->
                    val dueStr = a.nextDueDateMillis?.let { dateFmt.format(Date(it)) } ?: "-"
                    val badge = if (isEn) "${a.daysUntilDue ?: 0}d left" else "متبقي ${a.daysUntilDue ?: 0}ي"
                    RecipientItem("C_${a.customer.id}", a.customer.name, a.customer.phone, a.customer.balance, dueStr, badge, true)
                }
            "overdue" -> overdueList
                .sortedByDescending { it.overdueDays }
                .map { a ->
                    val dueStr = a.nextDueDateMillis?.let { dateFmt.format(Date(it)) } ?: "-"
                    val badge = if (isEn) "Overdue ${a.overdueDays}d" else "تأخر ${a.overdueDays}ي"
                    RecipientItem("C_${a.customer.id}", a.customer.name, a.customer.phone, a.customer.balance, dueStr, badge, true)
                }
            "debtors" -> assessments.filter { it.customer.balance > 0.0 }
                .sortedByDescending { it.customer.balance }
                .map { a ->
                    val dueStr = a.nextDueDateMillis?.let { dateFmt.format(Date(it)) } ?: "-"
                    val badge = if (isEn) a.tier.labelEn else a.tier.labelAr
                    RecipientItem("C_${a.customer.id}", a.customer.name, a.customer.phone, a.customer.balance, dueStr, badge, true)
                }
            "all_customers" -> assessments
                .sortedBy { it.customer.name }
                .map { a ->
                    val dueStr = a.nextDueDateMillis?.let { dateFmt.format(Date(it)) } ?: "-"
                    val badge = if (isEn) a.tier.labelEn else a.tier.labelAr
                    RecipientItem("C_${a.customer.id}", a.customer.name, a.customer.phone, a.customer.balance, dueStr, badge, true)
                }
            else -> suppliers
                .sortedByDescending { it.balance }
                .map { RecipientItem("S_${it.id}", it.name, it.phone, it.balance, "-", if (isEn) "Supplier" else "مورد", false) }
        }
    }

    fun formatMessageFor(item: RecipientItem?): String {
        val base = messageTemplate
        val storeContact = storePhone.ifBlank { "-" }
        val userLabel = userName.ifBlank { storeName }
        if (!isDynamicMode || item == null) {
            return base
                .replace("{المتجر}", storeName)
                .replace("{المستخدم}", userLabel)
                .replace("{هاتف_المتجر}", storeContact)
                .replace("{العملة}", currency)
        }
        val balFormatted = if (item.balance < -0.005) {
            val crLabel = if (isEn) "credit balance" else "رصيد دائن لكم"
            "${formatMoney(kotlin.math.abs(item.balance))} ($crLabel)"
        } else {
            formatMoney(item.balance)
        }
        return base
            .replace("{الاسم}", item.name)
            .replace("{الرصيد}", balFormatted)
            .replace("{العملة}", currency)
            .replace("{الهاتف}", item.phone)
            .replace("{تاريخ_الاستحقاق}", item.dueDateText)
            .replace("{المتجر}", storeName)
            .replace("{المستخدم}", userLabel)
            .replace("{هاتف_المتجر}", storeContact)
    }

    val activeRecipients = recipients.filter { selectedMap[it.key] ?: true }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(strings.bulkMessagingTitle, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("messaging_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .testTag("bulk_messaging_screen"),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = audienceMode == "due_soon",
                        onClick = { audienceMode = "due_soon" },
                        label = { Text(if (isEn) "Due 2-3d (${dueSoonList.size})" else "استحقاق 2-3 أيام (${dueSoonList.size})") }
                    )
                    FilterChip(
                        selected = audienceMode == "overdue",
                        onClick = { audienceMode = "overdue" },
                        label = { Text(if (isEn) "Overdue (${overdueList.size})" else "المماطلون المتأخرون (${overdueList.size})") }
                    )
                    FilterChip(
                        selected = audienceMode == "debtors",
                        onClick = { audienceMode = "debtors" },
                        label = { Text(if (isEn) "Debtors (${customers.count { it.balance > 0 }})" else "المدينون (${customers.count { it.balance > 0 }})") }
                    )
                    FilterChip(
                        selected = audienceMode == "all_customers",
                        onClick = { audienceMode = "all_customers" },
                        label = { Text(if (isEn) "All Customers (${customers.size})" else "كل العملاء (${customers.size})") }
                    )
                    FilterChip(
                        selected = audienceMode == "suppliers",
                        onClick = { audienceMode = "suppliers" },
                        label = { Text(if (isEn) "Suppliers (${suppliers.size})" else "الموردون (${suppliers.size})") }
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = isDynamicMode,
                                onClick = { isDynamicMode = true },
                                label = { Text(if (isEn) "Dynamic Message" else "رسالة متغيرة", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = !isDynamicMode,
                                onClick = { isDynamicMode = false },
                                label = { Text(if (isEn) "Uniform Message" else "رسالة موحدة", fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(if (isEn) "Templates & Alerts:" else "قوالب الرسائل والتنبيهات:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            templates.forEach { tpl ->
                                FilterChip(
                                    selected = messageTemplate == tpl.body,
                                    onClick = {
                                        messageTemplate = tpl.body
                                        isDynamicMode = tpl.isDynamic
                                    },
                                    label = { Text(tpl.title, fontSize = 11.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = messageTemplate,
                            onValueChange = { messageTemplate = it },
                            label = { Text(if (isEn) "Message Body" else "نص الرسالة") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (isDynamicMode) {
                            Text(
                                text = if (isEn) "Variables: {الاسم} • {الرصيد} • {العملة} • {تاريخ_الاستحقاق} • {المتجر} • {هاتف_المتجر}"
                                else "المتغيرات: {الاسم} • {الرصيد} • {العملة} • {تاريخ_الاستحقاق} • {المتجر} • {هاتف_المتجر}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val previewItem = recipients.firstOrNull()
                        if (previewItem != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(if (isEn) "Preview (${previewItem.name}):" else "معاينة (${previewItem.name}):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(formatMessageFor(previewItem), fontSize = 12.sp)
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val combined = activeRecipients.joinToString("\n\n---\n\n") { item ->
                                        "${item.name} (${item.phone.ifBlank { "-" }}):\n${formatMessageFor(item)}"
                                    }
                                    if (combined.isBlank()) {
                                        Toast.makeText(context, if (isEn) "No recipients selected" else "لا يوجد مستلمون محددون", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, combined)
                                        }
                                        context.startActivity(Intent.createChooser(intent, if (isEn) "Share Bulk Messages" else "مشاركة الرسائل الجماعية"))
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEn) "Share List" else "مشاركة القائمة", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val text = formatMessageFor(recipients.firstOrNull())
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("TajerMessage", text))
                                    Toast.makeText(context, if (isEn) "Message copied" else "تم نسخ نص الرسالة", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEn) "Copy Text" else "نسخ النص", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isEn) "Recipients (${activeRecipients.size}/${recipients.size})" else "قائمة المستلمين (${activeRecipients.size}/${recipients.size})",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row {
                        TextButton(onClick = { recipients.forEach { selectedMap[it.key] = true } }) {
                            Text(if (isEn) "Select All" else "تحديد الكل", fontSize = 12.sp)
                        }
                        TextButton(onClick = { recipients.forEach { selectedMap[it.key] = false } }) {
                            Text(if (isEn) "Clear" else "إلغاء الكل", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (recipients.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProIcon(resId = R.drawable.ic_pro_messages, contentDescription = null, size = 48.dp)
                            Text(if (isEn) "No recipients in this filter" else "لا يوجد مستلمون ضمن هذه الفئة حالياً", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(recipients, key = { it.key }) { item ->
                    val checked = selectedMap[item.key] ?: true
                    val wasSent = sentMap[item.key] == true
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selectedMap[item.key] = it }
                            )
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("(${item.badgeText})", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                                    if (wasSent) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = if (isEn) "Sent" else "تم الإرسال", tint = BrandGreen, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = "${item.phone.ifBlank { if (isEn) "No phone" else "بدون رقم" }} • ${formatMoney(kotlin.math.abs(item.balance), currency)} • ${if (isEn) "Due" else "استحقاق"}: ${item.dueDateText}",
                                    fontSize = 11.sp,
                                    color = if (item.balance > 0.005) BrandRed else BrandGreen
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        val msg = formatMessageFor(item)
                                        ShareHelper.sendWhatsAppText(context, item.phone, msg)
                                        sentMap[item.key] = true
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = if (isEn) "WhatsApp" else "واتساب", tint = BrandGreen)
                                }
                                IconButton(
                                    onClick = {
                                        val msg = formatMessageFor(item)
                                        val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                                            data = Uri.parse("smsto:${item.phone}")
                                            putExtra("sms_body", msg)
                                        }
                                        try {
                                            context.startActivity(smsIntent)
                                            sentMap[item.key] = true
                                        } catch (_: Exception) {
                                            Toast.makeText(context, if (isEn) "No SMS app available" else "لا يوجد تطبيق رسائل SMS متاح", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.Sms, contentDescription = "SMS", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
