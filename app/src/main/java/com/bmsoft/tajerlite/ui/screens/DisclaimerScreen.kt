package com.bmsoft.tajerlite.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings

private data class DisclaimerClause(
    val icon: ImageVector,
    val titleAr: String,
    val bodyAr: String,
    val titleEn: String,
    val bodyEn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisclaimerScreen(
    isReadOnly: Boolean = false,
    onAccept: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish

    val clauses = listOf(
        DisclaimerClause(
            icon = Icons.Filled.Handyman,
            titleAr = "التطبيق أداة مساعدة",
            bodyAr = "تاجر لايت هو أداة محاسبية وإدارية مساعدة لتنظيم الفواتير والمخزون والذمم، ولا يُغني عن المراجعة المحاسبية أو الاستشارة القانونية والضريبية الرسمية.",
            titleEn = "Assisting Management Tool",
            bodyEn = "Tajer Lite is an assisting accounting tool for managing invoices, inventory, and ledgers and does not replace official tax or legal counsel."
        ),
        DisclaimerClause(
            icon = Icons.Filled.Backup,
            titleAr = "مسؤولية النسخ الاحتياطي تقع على المستخدم",
            bodyAr = "تقع مسؤولية حفظ النسخ الاحتياطية الدورية على عاتق المستخدم عبر زر النسخ الاحتياطي (JSON أو Google Drive أو الإيميل المشفر) لتفادي فقدان البيانات عند تلف أو تغيير الهاتف.",
            titleEn = "User Backup Responsibility",
            bodyEn = "Regular data backups via JSON, Google Drive, or encrypted email are the user's responsibility to prevent data loss upon device change or failure."
        ),
        DisclaimerClause(
            icon = Icons.Filled.FactCheck,
            titleAr = "دقة الإدخال والمراجعة",
            bodyAr = "تعتمد صحة التقارير وميزان المراجعة على دقة الكميات والأسعار والتواريخ التي يدخلها المستخدم ويراجعها دورياً.",
            titleEn = "Input Accuracy & Review",
            bodyEn = "Report and trial balance accuracy depends on the quantities, prices, and dates entered and verified by the user."
        ),
        DisclaimerClause(
            icon = Icons.Filled.Security,
            titleAr = "حفظ خاص على جهازك 100%",
            bodyAr = "تُحفظ كافة بيانات متجرك وعملائك محلياً على هاتفك فقط دون إعلانات أو مشاركة خارجية إلا عند رفعك للنسخة الاحتياطية بنفسك.",
            titleEn = "100% Local & Private",
            bodyEn = "All store and customer records remain strictly on your device with zero ads unless you explicitly trigger a cloud backup."
        )
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = BrandGold)
                        Text(
                            text = if (isEn) "Disclaimer & Terms" else "إخلاء المسؤولية",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = if (isReadOnly) {
                    {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                } else {
                    {}
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .testTag("disclaimer_screen"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(28.dp))
                        Text(
                            text = if (isEn) {
                                "Please read carefully before starting: Tajer Lite is an assisting tool, and periodic backup responsibility lies with you."
                            } else {
                                "يرجى القراءة قبل البدء: التطبيق أداة مساعدة لإدارة تجارتك، ومسؤولية النسخ الاحتياطي الدوري تقع على المستخدم."
                            },
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

                clauses.forEach { clause ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = BrandGold.copy(alpha = 0.2f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(clause.icon, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isEn) clause.titleEn else clause.titleAr,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                                Text(
                                    text = if (isEn) clause.bodyEn else clause.bodyAr,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (!isReadOnly) {
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("disclaimer_accept_button")
                ) {
                    Text(
                        text = if (isEn) "I Agree" else "أوافق",
                        color = BrandGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            } else {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = BrandGold
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.backLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
