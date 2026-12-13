package com.bmsoft.tajerlite.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.ui.components.ProIcon
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.BackupWorker
import com.bmsoft.tajerlite.utils.ShareHelper
import com.example.R
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val OAUTH_DEBUG_SHA1 = "9F:07:2C:AA:60:DB:49:82:68:3C:B9:E2:EC:B9:59:81:04:B5:55:23"
private const val OAUTH_PROJECT_ID = "spatial-tooling-sdrm3"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish

    val lastBackupTime by vm.lastBackupTimeMillis.collectAsStateWithLifecycle()
    val lastBackupType by vm.lastBackupType.collectAsStateWithLifecycle()
    val savedBackupEmail by vm.backupEmail.collectAsStateWithLifecycle()
    val autoBackupEnabled by vm.autoBackupEnabled.collectAsStateWithLifecycle()

    var emailInput by remember(savedBackupEmail) { mutableStateOf(savedBackupEmail) }
    var connectedDriveEmail by remember { mutableStateOf(BackupWorker.getConnectedDriveEmail(context)) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var showShaConfigHelp by remember { mutableStateOf(false) }
    var pendingDriveAction by remember { mutableStateOf<String?>(null) }

    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }

    val signInClient = remember(context) {
        GoogleSignIn.getClient(
            context,
            GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(Scope(DriveScopes.DRIVE_FILE))
                .build()
        )
    }

    fun executeDriveAction(action: String, accessToken: String? = null) {
        scope.launch {
            isBusy = true
            statusIsError = false
            val res = if (action == "upload") {
                vm.backupNowToDrive(accessToken)
            } else {
                vm.restoreFromDrive(accessToken)
            }
            connectedDriveEmail = BackupWorker.getConnectedDriveEmail(context) ?: res.accountEmail
            statusMessage = res.message
            statusIsError = !res.success
            isBusy = false
            Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
        }
    }

    fun handleAuthFailure(e: Exception) {
        val code = (e as? ApiException)?.statusCode
        isBusy = false
        pendingDriveAction = null
        if (code == CommonStatusCodes.CANCELED || code == 12501) {
            statusIsError = false
            statusMessage = if (isEn) "Google Drive sign-in cancelled" else "تم إلغاء تسجيل الدخول إلى Google Drive"
            return
        }
        statusIsError = true
        val needsOAuthClient = code == CommonStatusCodes.DEVELOPER_ERROR || code == 12500
        showShaConfigHelp = needsOAuthClient
        statusMessage = if (needsOAuthClient) {
            if (isEn) {
                "Google Play Services rejected direct OAuth (code $code): Android SHA-1 is not registered yet for ${context.packageName}. Use the System Drive Save button below or register SHA-1."
            } else {
                "رفضت خدمات Google التسجيل المباشر (رمز $code): شهادة SHA-1 للتطبيق غير مسجلة بعد في مشروع السحابة. يمكنك الحفظ فوراً عبر زر (حفظ في Drive عبر النظام) بالأسفل أو نسخ بيانات SHA-1 لإضافتها."
            }
        } else {
            val detail = code?.let { "${CommonStatusCodes.getStatusCodeString(it)} ($it)" } ?: (e.localizedMessage ?: "error")
            if (isEn) "Google Drive connection failed: $detail" else "تعذر ربط Google Drive: $detail"
        }
        Toast.makeText(context, statusMessage, Toast.LENGTH_LONG).show()
    }

    val legacySignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
            val acctEmail = account.email ?: account.account?.name
            if (!acctEmail.isNullOrBlank()) {
                com.bmsoft.tajerlite.utils.AppPrefs.setConnectedDriveEmail(context, acctEmail)
            }
            connectedDriveEmail = BackupWorker.getConnectedDriveEmail(context) ?: acctEmail
            showShaConfigHelp = false
            val action = pendingDriveAction
            pendingDriveAction = null
            if (action == "upload" || action == "restore") {
                executeDriveAction(action)
            } else {
                isBusy = false
                statusIsError = false
                statusMessage = if (isEn) "Connected: $connectedDriveEmail" else "تم ربط حساب Google بنجاح: $connectedDriveEmail"
            }
        } catch (e: Exception) {
            handleAuthFailure(e)
        }
    }

    val authIntentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val activity = context.findActivity()
        if (activity == null) {
            isBusy = false
            pendingDriveAction = null
            return@rememberLauncherForActivityResult
        }
        try {
            val authResult = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(result.data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                BackupWorker.cacheDriveAccessToken(token)
                showShaConfigHelp = false
                val action = pendingDriveAction
                pendingDriveAction = null
                if (action == "upload" || action == "restore") {
                    executeDriveAction(action, token)
                } else {
                    scope.launch {
                        val resolved = BackupWorker.resolveAndStoreDriveEmail(context, token)
                        connectedDriveEmail = resolved ?: BackupWorker.getConnectedDriveEmail(context)
                        isBusy = false
                        statusIsError = false
                        statusMessage = if (isEn) {
                            "Connected to Google Drive${connectedDriveEmail?.let { ": $it" } ?: ""}"
                        } else {
                            "تم ربط حساب Google Drive بنجاح${connectedDriveEmail?.let { ": $it" } ?: ""}"
                        }
                    }
                }
            } else {
                legacySignInLauncher.launch(signInClient.signInIntent)
            }
        } catch (e: ApiException) {
            if (e.statusCode == CommonStatusCodes.CANCELED || e.statusCode == 12501) {
                handleAuthFailure(e)
            } else {
                legacySignInLauncher.launch(signInClient.signInIntent)
            }
        } catch (e: Exception) {
            handleAuthFailure(e)
        }
    }

    fun startDriveAuthorization(action: String?) {
        val activity = context.findActivity()
        if (activity == null) {
            Toast.makeText(
                context,
                if (isEn) "Unable to open Google sign-in from this screen" else "تعذر فتح شاشة تسجيل Google من هذه الواجهة",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        pendingDriveAction = action
        isBusy = true
        statusIsError = false
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DriveScopes.DRIVE_FILE)))
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { authResult ->
                val pendingIntent = authResult.pendingIntent
                val token = authResult.accessToken
                if (authResult.hasResolution() && pendingIntent != null) {
                    authIntentLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                } else if (!token.isNullOrBlank()) {
                    BackupWorker.cacheDriveAccessToken(token)
                    showShaConfigHelp = false
                    val act = pendingDriveAction
                    pendingDriveAction = null
                    if (act == "upload" || act == "restore") {
                        executeDriveAction(act, token)
                    } else {
                        scope.launch {
                            val resolved = BackupWorker.resolveAndStoreDriveEmail(context, token)
                            connectedDriveEmail = resolved ?: BackupWorker.getConnectedDriveEmail(context)
                            isBusy = false
                            statusMessage = if (isEn) {
                                "Connected to Google Drive${connectedDriveEmail?.let { ": $it" } ?: ""}"
                            } else {
                                "تم ربط حساب Google Drive بنجاح${connectedDriveEmail?.let { ": $it" } ?: ""}"
                            }
                        }
                    }
                } else {
                    legacySignInLauncher.launch(signInClient.signInIntent)
                }
            }
            .addOnFailureListener {
                // Fall back to GoogleSignIn so older Play Services or device profiles still work
                legacySignInLauncher.launch(signInClient.signInIntent)
            }
    }

    val createSystemDriveDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            scope.launch {
                isBusy = true
                val ok = vm.saveJsonBackupToUri(it)
                isBusy = false
                statusIsError = !ok
                statusMessage = if (ok) {
                    if (isEn) "Backup saved to selected Google Drive / folder successfully!"
                    else "تم حفظ النسخة الاحتياطية في Google Drive / الموقع المختار بنجاح!"
                } else {
                    if (isEn) "Failed to write backup to selected destination"
                    else "تعذر حفظ النسخة في الموقع المختار"
                }
                Toast.makeText(context, statusMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    val restoreFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                isBusy = true
                val ok = vm.restoreFromUri(it)
                isBusy = false
                statusIsError = !ok
                val msg = if (ok) {
                    if (isEn) "Backup restored successfully!" else "تمت استعادة البيانات من الملف بنجاح!"
                } else {
                    if (isEn) "Invalid or corrupted backup file" else "الملف المختار غير صالح كنسخة احتياطية"
                }
                statusMessage = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProIcon(resId = R.drawable.ic_pro_drive, contentDescription = null, size = 28.dp)
                        Text(strings.backupTitle, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("backup_back_button")) {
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("backup_screen"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Last Backup Status Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (lastBackupTime > 0L) {
                            val label = if (isEn) "Last Backup:" else "آخر نسخة احتياطية:"
                            "$label ${dateFmt.format(Date(lastBackupTime))} ($lastBackupType)"
                        } else {
                            if (isEn) "No backup recorded yet — create one now to protect your data."
                            else "لم يتم إنشاء نسخة احتياطية بعد — احفظ نسختك الآن لحماية بياناتك."
                        },
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = if (isEn) {
                            "Offline-first architecture: Your ledger works 100% without internet, while Google Drive & Email backups sync your full snapshot whenever online for seamless cross-device recovery."
                        } else {
                            "وضع العمل أوفلاين وأونلاين: يعمل التطبيق بكامل قوته دون إنترنت، وعند اتصالك يتيح لك مزامنة نسختك إلى Google Drive أو الإيميل واستعادتها في أي هاتف جديد."
                        },
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        fontSize = 11.5.sp
                    )
                    if (!statusMessage.isNullOrBlank()) {
                        Text(
                            text = statusMessage!!,
                            fontSize = 12.sp,
                            color = if (statusIsError) BrandRed else BrandGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (isBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(if (isEn) "Processing..." else "جاري التنفيذ...", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Section 1: Google Drive (JSON Upload First, Verify, Delete Old, 1-Tap Restore)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "1. Google Drive (JSON)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 16.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (connectedDriveEmail != null) BrandGreen.copy(alpha = 0.14f) else BrandRed.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (connectedDriveEmail != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = if (connectedDriveEmail != null) BrandGreen else BrandRed,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = connectedDriveEmail ?: if (isEn) "Disconnected" else "غير متصل",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (connectedDriveEmail != null) BrandGreen else BrandRed
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isEn) {
                            "Uploads verified JSON first before replacing older snapshots, allowing seamless cross-device restore."
                        } else {
                            "يرفع ملف JSON الموثق أولاً ويتأكد من حفظه قبل استبدال النسخ القديمة لضمان عدم ضياع البيانات."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { startDriveAuthorization(null) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("backup_drive_connect_button")
                        ) {
                            Text(
                                if (connectedDriveEmail == null) {
                                    if (isEn) "Connect Google Account" else "ربط حساب Google Drive"
                                } else {
                                    if (isEn) "Switch Account" else "تغيير حساب Google"
                                },
                                fontSize = 12.sp
                            )
                        }
                        if (connectedDriveEmail != null) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        BackupWorker.signOutDrive(context)
                                        connectedDriveEmail = null
                                        statusIsError = false
                                        statusMessage = if (isEn) "Google Drive disconnected" else "تم فصل حساب Google Drive"
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = BrandRed)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEn) "Disconnect" else "فصل", fontSize = 11.5.sp, color = BrandRed)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (BackupWorker.hasDrivePermission(context)) {
                                    executeDriveAction("upload")
                                } else {
                                    startDriveAuthorization("upload")
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_drive_upload_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEn) "Upload JSON" else "رفع إلى Drive", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                if (BackupWorker.hasDrivePermission(context)) {
                                    executeDriveAction("restore")
                                } else {
                                    startDriveAuthorization("restore")
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_drive_restore_button")
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isEn) "1-Tap Restore" else "استرجاع فوري", fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            createSystemDriveDocLauncher.launch("tajer_lite_backup_$stamp.json")
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("backup_system_drive_save_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEn) "Save to Google Drive via System Picker (No OAuth Setup)" else "حفظ مباشر في Google Drive (عبر ملفات النظام)",
                            fontSize = 12.sp
                        )
                    }

                    if (showShaConfigHelp) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isEn) {
                                        "For direct background Drive API sync, add an Android OAuth Client in Google Cloud Console ($OAUTH_PROJECT_ID):"
                                    } else {
                                        "لتفعيل المزامنة التلقائية المباشرة في الخلفية، أضف Android OAuth Client في Google Cloud ($OAUTH_PROJECT_ID):"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Package: ${context.packageName}\nSHA-1: $OAUTH_DEBUG_SHA1",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(
                                            ClipData.newPlainText(
                                                "Drive OAuth Android Config",
                                                "Project: $OAUTH_PROJECT_ID\nPackage: ${context.packageName}\nSHA-1: $OAUTH_DEBUG_SHA1"
                                            )
                                        )
                                        Toast.makeText(
                                            context,
                                            if (isEn) "Copied package & SHA-1" else "تم نسخ اسم الحزمة و SHA-1",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isEn) "Copy Package & SHA-1" else "نسخ بيانات الربط (Package + SHA-1)", fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Daily Auto-Backup to Drive (24h)" else "نسخ احتياطي تلقائي يومي لـ Drive",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isEn) "Runs automatically every 24h when online" else "يعمل تلقائياً كل 24 ساعة عند توفر الإنترنت",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoBackupEnabled,
                            onCheckedChange = { enabled ->
                                vm.setAutoBackupEnabled(enabled)
                                Toast.makeText(
                                    context,
                                    if (enabled) {
                                        if (isEn) "Daily auto-backup enabled" else "تم تفعيل النسخ التلقائي كل 24 ساعة"
                                    } else {
                                        if (isEn) "Daily auto-backup disabled" else "تم إيقاف النسخ التلقائي"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                }
            }

            // Section 2: Encrypted Email JSON Backup
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEn) "2. Email Encrypted JSON Backup" else "2. النسخة المشفرة عبر الإيميل (AES-256)",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text(if (isEn) "Recipient Email" else "البريد الإلكتروني المستلم") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            vm.setBackupEmail(emailInput)
                            scope.launch {
                                isBusy = true
                                val file = vm.exportEncryptedJsonFile()
                                isBusy = false
                                if (file != null) {
                                    ShareHelper.shareEncryptedBackupToEmail(context, file, emailInput)
                                } else {
                                    Toast.makeText(context, "تعذر إنشاء النسخة المشفرة", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGold, contentColor = Color(0xFF0A2458)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_email_send_button")
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Send Encrypted JSON to Email" else "إرسال نسخة JSON مشفرة للإيميل",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Section 3: Local JSON Export & Red Restore Button
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEn) "3. Local JSON Backup & Restore" else "3. النسخ المحلي واستعادة الملفات",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isBusy = true
                                val file = vm.exportJsonFile()
                                isBusy = false
                                if (file != null) {
                                    ShareHelper.shareBackupFile(context, file)
                                } else {
                                    Toast.makeText(context, "تعذر تصدير ملف JSON", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_local_export_button")
                    ) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEn) "Save / Share JSON File" else "تصدير وحفظ نسخة JSON محلياً")
                    }

                    Button(
                        onClick = { restoreFileLauncher.launch(arrayOf("*/*")) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("backup_restore_file_button")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Restore Backup From File (.json / .tjr.json / .db)" else "استعادة من ملف خارجي (JSON / مشفر / DB)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }
    }
}
