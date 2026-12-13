package com.bmsoft.tajerlite.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGoldContainer
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings

private data class GuideStep(
    val number: Int,
    val titleAr: String,
    val descAr: String,
    val tipAr: String,
    val titleEn: String,
    val descEn: String,
    val tipEn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish
    var expandedStep by remember { mutableIntStateOf(1) }

    val steps = remember {
        listOf(
            GuideStep(
                number = 1,
                titleAr = "إضافة الأصناف والمخزون",
                descAr = "ابدأ بتعريف منتجاتك مع سعر التكلفة وسعر البيع والرصيد الافتتاحي وحد التنبيه الأدنى وتاريخ الصلاحية، كما يمكنك الاستيراد السريع من Excel.",
                tipAr = "نصيحة ذهبية: ضبط سعر التكلفة والحد الأدنى بدقة يفعّل حساب الربح الآلي وتنبيهات النفاد مبكراً.",
                titleEn = "Add Products & Stock",
                descEn = "Define products with cost price, selling price, opening stock, min threshold, and expiry date, or import from Excel.",
                tipEn = "Golden Tip: Accurate cost prices enable precise IAS 2 COGS and margin protection."
            ),
            GuideStep(
                number = 2,
                titleAr = "إدارة العملاء والموردين",
                descAr = "أضف عملاءك مع السقف التأميني ومدة السداد بالأيام، ومورديك لمتابعة المشتريات الآجلة. يصنف النظام التزام العملاء آلياً بالنجوم.",
                tipAr = "نصيحة ذهبية: فعّل تذكير الواتساب قبل الاستحقاق بـ 2-3 أيام لرفع نسبة التحصيل وتقليل الديون المتأخرة.",
                titleEn = "Manage Customers & Suppliers",
                descEn = "Register customers with credit limits and payment terms, plus suppliers. Customer tiers & stars update automatically.",
                tipEn = "Golden Tip: Use 2–3 day pre-due WhatsApp reminders to improve timely collections."
            ),
            GuideStep(
                number = 3,
                titleAr = "إصدار الفواتير",
                descAr = "أصدر فواتير بيع أو شراء أو مرتجع نقداً أو بمحفظة جيب أو آجلاً (مع دفعة مقدمة). يدعم النظام البيع النقدي المباشر بدون تسجيل عميل وتعديل الفاتورة لاحقاً.",
                tipAr = "نصيحة ذهبية: اختر سياسة تقييم المخزون (WAC أو FIFO أو FEFO) من الإعدادات حسب طبيعة بضاعتك.",
                titleEn = "Issue Invoices",
                descEn = "Create sale, purchase, or return invoices via Cash, Jaib, Wallets, or Credit (with down payment), including walk-in cash sales.",
                tipEn = "Golden Tip: Choose WAC, FIFO, or FEFO in Settings to match your inventory turnover."
            ),
            GuideStep(
                number = 4,
                titleAr = "الجرد الفعلي",
                descAr = "طابق الكميات الفعلية في الرفوف والمخزن مع الرصيد الدفتري، وكذلك جرد صندوق الكروت المنفصل، ليقوم النظام بتسوية الفروقات بقيد مزدوج متوازن.",
                tipAr = "نصيحة ذهبية: راجع دفعات الصلاحية قبل كل جرد للتخلص من الأصناف القريبة من الانتهاء أولاً (FEFO).",
                titleEn = "Physical Stocktaking",
                descEn = "Reconcile physical shelf counts and the separate Cards Vault against book balances with automatic balanced journal entries.",
                tipEn = "Golden Tip: Review batch expiries during stocktaking to prioritize near-expiry stock."
            ),
            GuideStep(
                number = 5,
                titleAr = "التقارير المحاسبية",
                descAr = "اطبع وعاين 7 تقارير مالية رسمية معتمدة: ميزان المراجعة المتوازن، حركة وتقييم الأصناف، صلاحية الدفعات، سحبيات العميل، التزام العملاء، الموردين، والدخل والخرج اليومي.",
                tipAr = "نصيحة ذهبية: احفظ نسخة احتياطية على Google Drive أو الإيميل نهاية كل أسبوع لحماية تعبك.",
                titleEn = "Accounting Reports",
                descEn = "Preview and print 7 official reports: Balanced Trial Balance, Inventory Valuation, Batch Expiry, Customer Withdrawals & Tiers, Suppliers, and Cash Flow.",
                tipEn = "Golden Tip: Back up weekly to Google Drive or encrypted JSON via email."
            )
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = BrandGold)
                        Text(strings.guideTitle, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("guide_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .testTag("guide_screen"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                steps.forEach { step ->
                    val expanded = expandedStep == step.number
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 4.dp else 1.5.dp),
                        border = if (expanded) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedStep = if (expanded) -1 else step.number }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BrandGold,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = step.number.toString(),
                                                color = Color(0xFF0A2458),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isEn) step.titleEn else step.titleAr,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (isEn) step.descEn else step.descAr,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = BrandGoldContainer,
                                        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = Color(0xFF92400E), modifier = Modifier.size(18.dp))
                                            Text(
                                                text = if (isEn) step.tipEn else step.tipAr,
                                                color = Color(0xFF78350F),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(strings.backLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
