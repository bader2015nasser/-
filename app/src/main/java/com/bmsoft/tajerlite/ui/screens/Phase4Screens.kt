package com.bmsoft.tajerlite.ui.screens.phase4

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.RepairBalancesResult
import com.bmsoft.tajerlite.TrialBalanceBigDecimalSummary
import com.bmsoft.tajerlite.data.TrialBalanceRow
import com.bmsoft.tajerlite.data.TrialBalanceSummary
import com.bmsoft.tajerlite.ui.components.PdfPreviewDialog
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.OfficialReportsPdfHelper
import com.bmsoft.tajerlite.utils.PdfHelper
import com.example.R
import kotlinx.coroutines.launch
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Phase4Blue = Color(0xFF0A3B8A)
private val Phase4BlueDark = Color(0xFF06255B)
private val Phase4Gold = Color(0xFFD4AF37)
private val Phase4Green = Color(0xFF00B06B)
private val Phase4Red = Color(0xFFD32F2F)

private const val PHASE4_PREFS_NAME = "tajer_lite_prefs"
private const val PHASE4_KEY_DISCLAIMER = "has_accepted_disclaimer"

// ============================================================================
// 1. شاشة البداية وإخلاء المسؤولية (StartupFlow)
// ============================================================================

@Composable
fun StartupFlow(
    vm: MainViewModel,
    onNavigateToMain: () -> Unit
) {
    val context = LocalContext.current
    val isEn = LocalAppStrings.current.isEnglish
    var currentStep by remember { mutableIntStateOf(0) }

    BackHandler(enabled = currentStep == 1) {
        currentStep = 0
    }

    AnimatedContent(
        targetState = currentStep,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "startup_flow_transition"
    ) { step ->
        when (step) {
            0 -> Phase4SplashStep(
                isEn = isEn,
                onStartClick = {
                    vm.markSplashSeen()
                    currentStep = 1
                }
            )
            else -> Phase4DisclaimerStep(
                isEn = isEn,
                onAgreeClick = {
                    context.getSharedPreferences(PHASE4_PREFS_NAME, Context.MODE_PRIVATE)
                        .edit {
                            putBoolean(PHASE4_KEY_DISCLAIMER, true)
                        }
                    vm.acceptDisclaimer()
                    onNavigateToMain()
                }
            )
        }
    }
}

@Composable
private fun Phase4SplashStep(
    isEn: Boolean,
    onStartClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Phase4BlueDark, Phase4Blue, Color(0xFF051A40))
                )
            )
            .testTag("phase4_splash_step")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Phase4Gold.copy(alpha = 0.09f),
                radius = size.minDimension * 0.44f,
                center = Offset(size.width * 0.88f, size.height * 0.14f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.minDimension * 0.36f,
                center = Offset(size.width * 0.10f, size.height * 0.85f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(8.dp))

            // بسم الله والصلاة على النبي بلون ذهبي
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.2.dp, Phase4Gold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        color = Phase4Gold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "اللهم صلِّ على نبينا محمد",
                        color = Phase4Gold,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Phase4BlueDark,
                    shadowElevation = 18.dp,
                    border = BorderStroke(3.dp, Phase4Gold),
                    modifier = Modifier.size(148.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_tajer_foreground),
                            contentDescription = "Tajer Lite Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(140.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                Text(
                    text = if (isEn) "Tajer Lite" else "تاجر لايت",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isEn) "Smart CPA Accounting & Inventory" else "المحاسبة الذكية وإدارة المخزون",
                    color = Phase4Gold,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onStartClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Phase4Gold,
                    contentColor = Color(0xFF0A1B3D)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("phase4_splash_start_button")
            ) {
                Text(
                    text = if (isEn) "Start Using" else "ابدأ الاستخدام",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class Phase4DisclaimerItem(
    val icon: ImageVector,
    val titleAr: String,
    val bodyAr: String,
    val titleEn: String,
    val bodyEn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Phase4DisclaimerStep(
    isEn: Boolean,
    onAgreeClick: () -> Unit
) {
    val items = remember {
        listOf(
            Phase4DisclaimerItem(
                icon = Icons.Filled.Handyman,
                titleAr = "التطبيق أداة مساعدة",
                bodyAr = "تطبيق تاجر لايت أداة محاسبية وإدارية مساعدة لتنظيم الفواتير والمخزون والذمم، ولا يُغني عن المراجعة المحاسبية أو الاستشارة القانونية والضريبية المعتمدة.",
                titleEn = "Assisting Tool",
                bodyEn = "Tajer Lite is an assisting accounting and inventory tool and does not replace certified CPA auditing or legal counsel."
            ),
            Phase4DisclaimerItem(
                icon = Icons.Filled.Backup,
                titleAr = "النسخ الاحتياطي مسؤولية المستخدم",
                bodyAr = "تقع مسؤولية أخذ النسخ الاحتياطية الدورية (عبر JSON أو Google Drive) وحفظها في مكان آمن على عاتق المستخدم بالكامل لتفادي ضياع البيانات.",
                titleEn = "Backup Is User's Responsibility",
                bodyEn = "Taking periodic backups via JSON or Google Drive and keeping them secure is solely the user's responsibility."
            ),
            Phase4DisclaimerItem(
                icon = Icons.Filled.FactCheck,
                titleAr = "دقة البيانات والتقارير",
                bodyAr = "تعتمد صحة التقارير المالية وميزان المراجعة على دقة الأسعار والكميات والقيود المدخلة ومراجعتها من قِبل المستخدم.",
                titleEn = "Data & Report Accuracy",
                bodyEn = "Accuracy of financial statements and trial balance depends on accurate entries and periodic review by the user."
            ),
            Phase4DisclaimerItem(
                icon = Icons.Filled.Security,
                titleAr = "الخصوصية الكاملة على جهازك",
                bodyAr = "تُخزن بيانات متجرك محلياً على جهازك ولا يتم مشاركتها مع أي جهة خارجية إلا عند قيامك بالنسخ الاحتياطي السحابي بإرادتك.",
                titleEn = "Local Device Privacy",
                bodyEn = "Your store data stays locally on your device and is never shared externally unless you initiate a cloud backup."
            )
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, tint = Phase4Gold)
                        Text(
                            text = if (isEn) "Disclaimer" else "إخلاء المسؤولية",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Phase4Blue)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .testTag("phase4_disclaimer_step"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Phase4Blue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Phase4Gold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) {
                            "Please review the terms below carefully before entering the main workspace."
                        } else {
                            "يرجى قراءة البنود التالية بعناية قبل الدخول إلى التطبيق:"
                        },
                        color = Phase4Blue,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                items.forEach { item ->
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
                                color = Phase4Gold.copy(alpha = 0.2f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = Phase4Blue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isEn) item.titleEn else item.titleAr,
                                    color = Phase4Blue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                                Text(
                                    text = if (isEn) item.bodyEn else item.bodyAr,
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

            Button(
                onClick = onAgreeClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Phase4Blue,
                    contentColor = Phase4Gold
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("phase4_disclaimer_accept_button")
            ) {
                Text(
                    text = if (isEn) "I Agree" else "أوافق",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ============================================================================
// 2. شاشة الإعدادات (SettingsScreen)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onOpenDriveBackup: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEn = LocalAppStrings.current.isEnglish

    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val valuationMethod by vm.valuationMethod.collectAsStateWithLifecycle()
    val lastBackupTime by vm.lastBackupTimeMillis.collectAsStateWithLifecycle()
    val lastBackupType by vm.lastBackupType.collectAsStateWithLifecycle()

    var isDrivingUpload by remember { mutableStateOf(false) }
    var isRepairing by remember { mutableStateOf(false) }
    var repairResultBanner by remember { mutableStateOf<RepairBalancesResult?>(null) }

    val createJsonBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            scope.launch {
                val ok = vm.saveJsonBackupToUri(it)
                Toast.makeText(
                    context,
                    if (ok) {
                        if (isEn) "JSON backup saved successfully" else "تم حفظ النسخة الاحتياطية JSON بنجاح"
                    } else {
                        if (isEn) "Failed to save JSON backup" else "تعذر حفظ النسخة الاحتياطية JSON"
                    },
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val restoreJsonBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                val ok = vm.restoreFromUri(it)
                Toast.makeText(
                    context,
                    if (ok) {
                        if (isEn) "Backup restored successfully" else "تمت استعادة النسخة الاحتياطية بنجاح"
                    } else {
                        if (isEn) "Invalid backup file" else "ملف النسخة الاحتياطية غير صالح"
                    },
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEn) "Settings" else "الإعدادات",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Phase4Blue)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("phase4_settings_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. قسم المظهر واللغة
            Phase4SectionCard(
                title = if (isEn) "Appearance & Report Language" else "قسم المظهر ولغة التقارير",
                icon = Icons.Filled.DarkMode
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Dark Mode" else "الوضع الليلي",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (isEn) "Switch between light and dark theme" else "التبديل بين الوضع النهاري والليلي",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = themeMode == "dark",
                        onCheckedChange = { enabled ->
                            vm.setThemeMode(if (enabled) "dark" else "light")
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Phase4Gold,
                            checkedTrackColor = Phase4Blue
                        ),
                        modifier = Modifier.testTag("phase4_dark_mode_switch")
                    )
                }

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = Phase4Blue, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isEn) "Reports & Interface Language:" else "لغة التقارير والواجهة:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ar" to "العربية", "en" to "English").forEach { (code, label) ->
                        FilterChip(
                            selected = language == code,
                            onClick = { vm.setLanguage(code) },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Phase4Blue,
                                selectedLabelColor = Phase4Gold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("phase4_lang_chip_$code")
                        )
                    }
                }
            }

            // 2. قسم المحاسبة (طريقة التكلفة FIFO/WAC)
            Phase4SectionCard(
                title = if (isEn) "Accounting & Costing" else "قسم المحاسبة وتقييم التكلفة",
                icon = Icons.Filled.AccountBalance
            ) {
                Text(
                    text = if (isEn) "Inventory Costing Method (IAS 2):" else "طريقة حساب تكلفة المخزون (FIFO / WAC):",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "FIFO" to if (isEn) "FIFO (First-In)" else "FIFO (الوارد أولاً)",
                        "WAC" to if (isEn) "WAC (Weighted)" else "WAC (المتوسط المرجح)"
                    ).forEach { (method, label) ->
                        FilterChip(
                            selected = valuationMethod == method,
                            onClick = { vm.setValuationMethod(method) },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Phase4Blue,
                                selectedLabelColor = Phase4Gold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("phase4_valuation_$method")
                        )
                    }
                }
            }

            // 3. قسم النسخ الاحتياطي (حفظ JSON، استعادة، رفع Google Drive)
            Phase4SectionCard(
                title = if (isEn) "Backup & Restore" else "قسم النسخ الاحتياطي",
                icon = Icons.Filled.Backup
            ) {
                if (lastBackupTime > 0L) {
                    val fmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }
                    Text(
                        text = if (isEn) {
                            "Last backup: ${fmt.format(Date(lastBackupTime))} ($lastBackupType)"
                        } else {
                            "آخر نسخة احتياطية: ${fmt.format(Date(lastBackupTime))} ($lastBackupType)"
                        },
                        fontSize = 11.5.sp,
                        color = Phase4Green,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            createJsonBackupLauncher.launch("tajer_lite_backup_$stamp.json")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Phase4Blue,
                            contentColor = Phase4Gold
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("phase4_backup_json_btn")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEn) "Save JSON" else "حفظ JSON",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { restoreJsonBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Phase4Red,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("phase4_restore_json_btn")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEn) "Restore" else "استعادة",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (!isDrivingUpload) {
                            scope.launch {
                                isDrivingUpload = true
                                val res = vm.backupNowToDrive()
                                isDrivingUpload = false
                                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                if (!res.success) {
                                    onOpenDriveBackup()
                                }
                            }
                        }
                    },
                    border = BorderStroke(1.3.dp, Phase4Gold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("phase4_upload_drive_btn")
                ) {
                    if (isDrivingUpload) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Phase4Blue
                        )
                    } else {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = Phase4Blue)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isEn) "Upload to Google Drive" else "رفع Google Drive",
                        color = Phase4Blue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 4. قسم الإصلاح المحاسبي (إصلاح ميزان المراجعة)
            Phase4SectionCard(
                title = if (isEn) "Accounting Integrity Repair" else "قسم الإصلاح المحاسبي",
                icon = Icons.Filled.Build
            ) {
                Text(
                    text = if (isEn) {
                        "Scans legacy customers and suppliers with opening balances and posts missing double-entry journal records."
                    } else {
                        "يفحص العملاء والموردين الحاليين وينشئ القيود الافتتاحية المفقودة لضمان توازن ميزان المراجعة 100%."
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                Button(
                    onClick = {
                        if (!isRepairing) {
                            scope.launch {
                                isRepairing = true
                                val res = vm.repairOldBalances()
                                repairResultBanner = res
                                isRepairing = false
                                val fixedCount = res.repairedCustomers + res.repairedSuppliers
                                val msg = if (fixedCount > 0) {
                                    if (isEn) {
                                        "Repaired ${res.repairedCustomers} customers and ${res.repairedSuppliers} suppliers (${res.totalAmountRepaired})"
                                    } else {
                                        "تم إصلاح ${res.repairedCustomers} عميل و ${res.repairedSuppliers} مورد بإجمالي ${res.totalAmountRepaired}"
                                    }
                                } else {
                                    if (isEn) "Trial balance is already balanced." else "ميزان المراجعة متوازن ولا توجد أرصدة ناقصة"
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Phase4Blue,
                        contentColor = Phase4Gold
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("phase4_repair_balances_btn")
                ) {
                    if (isRepairing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Phase4Gold
                        )
                    } else {
                        Icon(Icons.Filled.Build, contentDescription = null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isEn) "Repair Trial Balance" else "إصلاح ميزان المراجعة",
                        fontWeight = FontWeight.Bold
                    )
                }

                repairResultBanner?.let { res ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Phase4Green.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEn) {
                                "Last check: ${res.repairedCustomers} customers, ${res.repairedSuppliers} suppliers fixed (Total: ${res.totalAmountRepaired})"
                            } else {
                                "نتيجة الفحص: تم إصلاح ${res.repairedCustomers} عميل و ${res.repairedSuppliers} مورد (الإجمالي: ${res.totalAmountRepaired})"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Phase4Green,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Phase4SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Phase4Gold.copy(alpha = 0.2f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = Phase4Blue, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = title,
                    color = Phase4Blue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            content()
        }
    }
}

// ============================================================================
// 3. شاشة التقارير (ReportsScreen)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    vm: MainViewModel,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEn = LocalAppStrings.current.isEnglish

    val products by vm.products.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val cardTransactions by vm.cardTransactions.collectAsStateWithLifecycle()
    val dailyEntries by vm.dailyEntries.collectAsStateWithLifecycle()
    val valuationMethod by vm.valuationMethod.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()

    var trialBalance by remember { mutableStateOf<TrialBalanceBigDecimalSummary?>(null) }
    var isLoadingTrialBalance by remember { mutableStateOf(false) }
    var showProfitReport by remember { mutableStateOf(false) }
    var showInventoryReport by remember { mutableStateOf(false) }
    var pdfPreviewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val profitMetrics = remember(transactions, products, cardTransactions, dailyEntries) {
        fun bd(v: Double): BigDecimal = BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP)
        val productMap = products.associateBy { it.id }

        val grossSales = transactions.filter { it.type == "sale" }
            .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.amount)) }
        val salesReturns = transactions.filter { it.type == "sale_return" }
            .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.amount)) }
        val netSales = grossSales.subtract(salesReturns).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

        val soldCogs = transactions.filter { it.type == "sale" }
            .fold(BigDecimal.ZERO) { acc, tx ->
                val lineCost = if (tx.costAmount > 0.0) {
                    bd(tx.costAmount)
                } else {
                    bd((tx.productId?.let { productMap[it]?.costPrice } ?: 0.0) * tx.quantity)
                }
                acc.add(lineCost)
            }
        val returnedCogs = transactions.filter { it.type == "sale_return" }
            .fold(BigDecimal.ZERO) { acc, tx ->
                val lineCost = if (tx.costAmount > 0.0) {
                    bd(tx.costAmount)
                } else {
                    bd((tx.productId?.let { productMap[it]?.costPrice } ?: 0.0) * tx.quantity)
                }
                acc.add(lineCost)
            }
        val netCogs = soldCogs.subtract(returnedCogs).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val grossProfit = netSales.subtract(netCogs).setScale(2, RoundingMode.HALF_UP)

        val cardsProfit = cardTransactions.filter { it.type == "sale" }
            .fold(BigDecimal.ZERO) { acc, ctx -> acc.add(bd(ctx.profit)) }
        val expenses = dailyEntries.filter { it.category == "expense_out" }
            .fold(BigDecimal.ZERO) { acc, e -> acc.add(bd(e.amount)) }
            .add(
                transactions.filter { it.type == "supplier_payment" && it.partyId == 0L && it.paymentMethod != "credit" }
                    .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.amount)) }
            )
        val netProfit = grossProfit.add(cardsProfit).subtract(expenses).setScale(2, RoundingMode.HALF_UP)

        Phase4ProfitMetrics(
            grossSales = grossSales.setScale(2, RoundingMode.HALF_UP),
            salesReturns = salesReturns.setScale(2, RoundingMode.HALF_UP),
            netSales = netSales,
            cogs = netCogs,
            grossProfit = grossProfit,
            cardsProfit = cardsProfit.setScale(2, RoundingMode.HALF_UP),
            expenses = expenses.setScale(2, RoundingMode.HALF_UP),
            netProfit = netProfit
        )
    }

    val inventoryRows = remember(products, transactions) {
        products.map { prod ->
            val pTxs = transactions.filter { it.productId == prod.id }
            val qtyIn = pTxs.filter { it.type == "purchase" || it.type == "sale_return" }.sumOf { it.quantity }
            val qtyOut = pTxs.filter { it.type == "sale" || it.type == "purchase_return" }.sumOf { it.quantity }
            val value = BigDecimal.valueOf(prod.costPrice)
                .multiply(BigDecimal.valueOf(prod.quantity.toLong()))
                .setScale(2, RoundingMode.HALF_UP)
            Phase4InventoryRow(
                name = prod.name,
                qtyIn = qtyIn,
                qtyOut = qtyOut,
                stockQty = prod.quantity,
                stockValue = value
            )
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEn) "Financial Reports" else "التقارير المحاسبية",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("phase4_reports_back_btn")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isEn) "Back" else "رجوع",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Phase4Blue)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("phase4_reports_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. زر عرض ميزان المراجعة + جدول النتائج
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    isLoadingTrialBalance = true
                                    trialBalance = vm.getTrialBalance()
                                    isLoadingTrialBalance = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Phase4Blue,
                                contentColor = Phase4Gold
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("phase4_show_trial_balance_btn")
                        ) {
                            if (isLoadingTrialBalance) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Phase4Gold
                                )
                            } else {
                                Icon(Icons.Filled.Assessment, contentDescription = null)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEn) "View Trial Balance" else "عرض ميزان المراجعة",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }

                        AnimatedVisibility(visible = trialBalance != null) {
                            trialBalance?.let { summary ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) {
                                                "Trial Balance (${summary.rows.size} accounts)"
                                            } else {
                                                "ميزان المراجعة (${summary.rows.size} حساب)"
                                            },
                                            fontWeight = FontWeight.Bold,
                                            color = Phase4Blue,
                                            fontSize = 14.sp
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (summary.isBalanced) Phase4Green.copy(alpha = 0.14f) else Phase4Red.copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (summary.isBalanced) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                                    contentDescription = null,
                                                    tint = if (summary.isBalanced) Phase4Green else Phase4Red,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = if (summary.isBalanced) {
                                                        if (isEn) "Balanced" else "متوازن 100%"
                                                    } else {
                                                        if (isEn) "Diff: ${summary.difference}" else "فرق: ${summary.difference}"
                                                    },
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (summary.isBalanced) Phase4Green else Phase4Red
                                                )
                                            }
                                        }
                                    }

                                    // رأس الجدول: اسم الحساب، مدين، دائن
                                    Phase4TableHeader(
                                        columns = listOf(
                                            (if (isEn) "Account Name" else "اسم الحساب") to 1.6f,
                                            (if (isEn) "Debit" else "مدين") to 1f,
                                            (if (isEn) "Credit" else "دائن") to 1f
                                        )
                                    )

                                    if (summary.rows.isEmpty()) {
                                        Text(
                                            text = if (isEn) "No journal entries recorded yet." else "لا توجد قيود محاسبية مسجلة بعد.",
                                            fontSize = 12.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp)
                                        )
                                    } else {
                                        summary.rows.forEachIndexed { idx, row ->
                                            Phase4TableRow(
                                                cells = listOf(
                                                    Triple(row.accountName, 1.6f, MaterialTheme.colorScheme.onSurface),
                                                    Triple(row.totalDebit.toPlainString(), 1f, Phase4Green),
                                                    Triple(row.totalCredit.toPlainString(), 1f, Phase4Blue)
                                                ),
                                                alternate = idx % 2 == 1
                                            )
                                        }

                                        // الإجمالي في الأسفل
                                        Phase4TableFooter(
                                            cells = listOf(
                                                Triple(if (isEn) "Total" else "الإجمالي", 1.6f, Phase4Gold),
                                                Triple(summary.totalDebits.toPlainString(), 1f, Color.White),
                                                Triple(summary.totalCredits.toPlainString(), 1f, Phase4Gold)
                                            )
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val legacySummary = TrialBalanceSummary(
                                                rows = summary.rows.map {
                                                    TrialBalanceRow(
                                                        accountName = it.accountName,
                                                        totalDebit = it.totalDebit.toDouble(),
                                                        totalCredit = it.totalCredit.toDouble()
                                                    )
                                                },
                                                totalDebits = summary.totalDebits.toDouble(),
                                                totalCredits = summary.totalCredits.toDouble(),
                                                totalNetDebits = summary.rows.sumOf { it.netDebit.toDouble() },
                                                totalNetCredits = summary.rows.sumOf { it.netCredit.toDouble() }
                                            )
                                            val pdfFile = OfficialReportsPdfHelper.generateTrialBalancePdf(context, legacySummary)
                                            pdfPreviewFile = pdfFile to (if (isEn) "Trial Balance PDF" else "ميزان المراجعة PDF")
                                        },
                                        border = BorderStroke(1.2.dp, Phase4Blue),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .testTag("phase4_export_trial_balance_pdf_btn")
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Phase4Red)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isEn) "Export Trial Balance PDF" else "تصدير ميزان المراجعة PDF",
                                            color = Phase4Blue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. أزرار تقرير الأرباح وتقرير حركة الأصناف مع خيار تصدير PDF
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isEn) "Profit & Inventory Reports" else "تقارير الأرباح وحركة الأصناف",
                            color = Phase4Blue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showProfitReport = !showProfitReport },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (showProfitReport) Phase4Blue else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (showProfitReport) Phase4Gold else MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("phase4_profit_report_btn")
                            ) {
                                Icon(Icons.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isEn) "Profit Report" else "تقرير الأرباح",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = { showInventoryReport = !showInventoryReport },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (showInventoryReport) Phase4Blue else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (showInventoryReport) Phase4Gold else MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("phase4_inventory_report_btn")
                            ) {
                                Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isEn) "Stock Movement" else "حركة الأصناف",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // تقرير الأرباح
                        AnimatedVisibility(visible = showProfitReport) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider()
                                Text(
                                    text = if (isEn) "Income & Profit Statement ($valuationMethod)" else "تقرير الأرباح والخسائر ($valuationMethod)",
                                    fontWeight = FontWeight.Bold,
                                    color = Phase4Blue,
                                    fontSize = 14.sp
                                )

                                Phase4TableHeader(
                                    columns = listOf(
                                        (if (isEn) "Item" else "البند") to 1.6f,
                                        (if (isEn) "Amount ($currency)" else "المبلغ ($currency)") to 1.2f
                                    )
                                )

                                val profitRows = listOf(
                                    Triple(if (isEn) "Gross Sales" else "إجمالي المبيعات", profitMetrics.grossSales.toPlainString(), Phase4Green),
                                    Triple(if (isEn) "(-) Sales Returns" else "(-) مرتجعات المبيعات", profitMetrics.salesReturns.toPlainString(), Phase4Red),
                                    Triple(if (isEn) "(=) Net Sales" else "(=) صافي المبيعات", profitMetrics.netSales.toPlainString(), Phase4Blue),
                                    Triple(if (isEn) "(-) COGS ($valuationMethod)" else "(-) تكلفة المبيعات ($valuationMethod)", profitMetrics.cogs.toPlainString(), MaterialTheme.colorScheme.onSurfaceVariant),
                                    Triple(if (isEn) "(=) Gross Profit" else "(=) مجمل الربح", profitMetrics.grossProfit.toPlainString(), Phase4Green),
                                    Triple(if (isEn) "(+) Cards Profit" else "(+) ربح صندوق الكروت", profitMetrics.cardsProfit.toPlainString(), Phase4Green),
                                    Triple(if (isEn) "(-) Operating Expenses" else "(-) المصاريف التشغيلية", profitMetrics.expenses.toPlainString(), Phase4Red)
                                )

                                profitRows.forEachIndexed { idx, row ->
                                    Phase4TableRow(
                                        cells = listOf(
                                            Triple(row.first, 1.6f, MaterialTheme.colorScheme.onSurface),
                                            Triple(row.second, 1.2f, row.third)
                                        ),
                                        alternate = idx % 2 == 1
                                    )
                                }

                                Phase4TableFooter(
                                    cells = listOf(
                                        Triple(if (isEn) "Net Profit" else "صافي الربح", 1.6f, Phase4Gold),
                                        Triple(
                                            "${profitMetrics.netProfit.toPlainString()} $currency",
                                            1.2f,
                                            if (profitMetrics.netProfit >= BigDecimal.ZERO) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                                        )
                                    )
                                )

                                OutlinedButton(
                                    onClick = {
                                        val title = if (isEn) "Profit & Loss Report" else "تقرير الأرباح والخسائر"
                                        val lines = listOf(
                                            if (isEn) "Gross Sales: ${profitMetrics.grossSales} $currency" else "إجمالي المبيعات: ${profitMetrics.grossSales} $currency",
                                            if (isEn) "Sales Returns: ${profitMetrics.salesReturns} $currency" else "مرتجعات المبيعات: ${profitMetrics.salesReturns} $currency",
                                            if (isEn) "Net Sales: ${profitMetrics.netSales} $currency" else "صافي المبيعات: ${profitMetrics.netSales} $currency",
                                            if (isEn) "COGS ($valuationMethod): ${profitMetrics.cogs} $currency" else "تكلفة المبيعات ($valuationMethod): ${profitMetrics.cogs} $currency",
                                            if (isEn) "Gross Profit: ${profitMetrics.grossProfit} $currency" else "مجمل الربح: ${profitMetrics.grossProfit} $currency",
                                            if (isEn) "Cards Profit: ${profitMetrics.cardsProfit} $currency" else "ربح الكروت: ${profitMetrics.cardsProfit} $currency",
                                            if (isEn) "Operating Expenses: ${profitMetrics.expenses} $currency" else "المصاريف التشغيلية: ${profitMetrics.expenses} $currency",
                                            if (isEn) "Net Profit: ${profitMetrics.netProfit} $currency" else "صافي الربح: ${profitMetrics.netProfit} $currency"
                                        )
                                        val file = PdfHelper.generateGeneralReportPdf(
                                            context = context,
                                            reportTitle = title,
                                            summaryLines = lines,
                                            transactions = transactions.reversed()
                                        )
                                        pdfPreviewFile = file to title
                                    },
                                    border = BorderStroke(1.2.dp, Phase4Blue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("phase4_export_profit_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Phase4Red)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Export Profit PDF" else "تصدير تقرير الأرباح PDF",
                                        color = Phase4Blue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // تقرير حركة الأصناف
                        AnimatedVisibility(visible = showInventoryReport) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider()
                                Text(
                                    text = if (isEn) "Inventory Movement Report ($valuationMethod)" else "تقرير حركة الأصناف ($valuationMethod)",
                                    fontWeight = FontWeight.Bold,
                                    color = Phase4Blue,
                                    fontSize = 14.sp
                                )

                                Phase4TableHeader(
                                    columns = listOf(
                                        (if (isEn) "Item" else "الصنف") to 1.4f,
                                        (if (isEn) "In" else "وارد") to 0.6f,
                                        (if (isEn) "Out" else "صادر") to 0.6f,
                                        (if (isEn) "Bal" else "رصيد") to 0.6f,
                                        (if (isEn) "Value" else "القيمة") to 1.0f
                                    )
                                )

                                if (inventoryRows.isEmpty()) {
                                    Text(
                                        text = if (isEn) "No products registered yet." else "لا توجد أصناف مسجلة بعد.",
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                    )
                                } else {
                                    inventoryRows.forEachIndexed { idx, row ->
                                        Phase4TableRow(
                                            cells = listOf(
                                                Triple(row.name, 1.4f, MaterialTheme.colorScheme.onSurface),
                                                Triple(row.qtyIn.toString(), 0.6f, Phase4Green),
                                                Triple(row.qtyOut.toString(), 0.6f, Phase4Red),
                                                Triple(row.stockQty.toString(), 0.6f, Phase4Blue),
                                                Triple(row.stockValue.toPlainString(), 1.0f, MaterialTheme.colorScheme.onSurface)
                                            ),
                                            alternate = idx % 2 == 1
                                        )
                                    }

                                    val totalStockVal = inventoryRows.fold(BigDecimal.ZERO) { acc, r ->
                                        acc.add(r.stockValue)
                                    }.setScale(2, RoundingMode.HALF_UP)

                                    Phase4TableFooter(
                                        cells = listOf(
                                            Triple(if (isEn) "Total" else "الإجمالي", 1.4f, Phase4Gold),
                                            Triple(inventoryRows.sumOf { it.qtyIn }.toString(), 0.6f, Color.White),
                                            Triple(inventoryRows.sumOf { it.qtyOut }.toString(), 0.6f, Color.White),
                                            Triple(inventoryRows.sumOf { it.stockQty }.toString(), 0.6f, Color.White),
                                            Triple(totalStockVal.toPlainString(), 1.0f, Phase4Gold)
                                        )
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val title = if (isEn) "Inventory Movement PDF" else "تقرير حركة الأصناف PDF"
                                        val file = OfficialReportsPdfHelper.generateInventoryValuationPdf(
                                            context = context,
                                            products = products,
                                            transactions = transactions,
                                            valuationMethod = valuationMethod
                                        )
                                        pdfPreviewFile = file to title
                                    },
                                    border = BorderStroke(1.2.dp, Phase4Blue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("phase4_export_inventory_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Phase4Red)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Export Inventory PDF" else "تصدير حركة الأصناف PDF",
                                        color = Phase4Blue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pdfPreviewFile?.let { (file, title) ->
        PdfPreviewDialog(
            file = file,
            title = title,
            onDismiss = { pdfPreviewFile = null }
        )
    }
}

private data class Phase4ProfitMetrics(
    val grossSales: BigDecimal,
    val salesReturns: BigDecimal,
    val netSales: BigDecimal,
    val cogs: BigDecimal,
    val grossProfit: BigDecimal,
    val cardsProfit: BigDecimal,
    val expenses: BigDecimal,
    val netProfit: BigDecimal
)

private data class Phase4InventoryRow(
    val name: String,
    val qtyIn: Int,
    val qtyOut: Int,
    val stockQty: Int,
    val stockValue: BigDecimal
)

@Composable
private fun Phase4TableHeader(columns: List<Pair<String, Float>>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Phase4Blue, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEach { (title, weight) ->
            Text(
                text = title,
                color = Phase4Gold,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(weight)
            )
        }
    }
}

@Composable
private fun Phase4TableRow(
    cells: List<Triple<String, Float, Color>>,
    alternate: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (alternate) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surface
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cells.forEach { (text, weight, color) ->
            Text(
                text = text,
                color = color,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(weight)
            )
        }
    }
}

@Composable
private fun Phase4TableFooter(cells: List<Triple<String, Float, Color>>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Phase4BlueDark, RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cells.forEach { (text, weight, color) ->
            Text(
                text = text,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(weight)
            )
        }
    }
}
