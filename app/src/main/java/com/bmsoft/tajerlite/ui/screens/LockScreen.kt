package com.bmsoft.tajerlite.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.ui.components.ProIcon
import com.bmsoft.tajerlite.ui.theme.BrandBlueDark
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.BiometricStatus
import com.bmsoft.tajerlite.utils.SecurityManager
import com.example.R
import kotlinx.coroutines.delay

private tailrec fun Context?.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
fun LockScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish

    val adminAccount by vm.adminAccount.collectAsStateWithLifecycle()
    val staffUsers by vm.staffUsers.collectAsStateWithLifecycle()
    val activeUser by vm.activeUser.collectAsStateWithLifecycle()
    val pendingLockAccountId by vm.pendingLockAccountId.collectAsStateWithLifecycle()
    val biometricEnabled by vm.biometricEnabled.collectAsStateWithLifecycle()
    val failedAttempts by vm.failedUnlockAttempts.collectAsStateWithLifecycle()
    val cooldownUntil by vm.unlockCooldownUntilMillis.collectAsStateWithLifecycle()

    val accounts = remember(adminAccount, staffUsers) {
        listOf(adminAccount) + staffUsers.filter { it.isActive }
    }

    var selectedAccountId by remember(pendingLockAccountId, activeUser.id, accounts) {
        val preferred = pendingLockAccountId ?: activeUser.id
        mutableStateOf(
            if (accounts.any { it.id == preferred }) preferred else adminAccount.id
        )
    }
    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId } ?: adminAccount

    var passwordInput by remember(selectedAccountId) { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMsg by remember(selectedAccountId) { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var autoPrompted by remember { mutableStateOf(false) }

    val biometricStatus = remember(context) { SecurityManager.getBiometricStatus(context) }
    val canUseBiometrics = biometricEnabled &&
        selectedAccount.biometricAllowed &&
        biometricStatus == BiometricStatus.READY

    val remainingCooldownSec = ((cooldownUntil - nowMillis) / 1000L).coerceAtLeast(0L)

    LaunchedEffect(cooldownUntil) {
        while (System.currentTimeMillis() < cooldownUntil) {
            nowMillis = System.currentTimeMillis()
            delay(500L)
        }
        nowMillis = System.currentTimeMillis()
    }

    fun launchBiometric() {
        val activity = context.findFragmentActivity() ?: return
        SecurityManager.showBiometricPrompt(
            activity = activity,
            title = if (isEn) "Unlock Tajer Lite" else "فتح قفل تاجر لايت",
            subtitle = if (isEn) {
                "Fingerprint or Face unlock for ${selectedAccount.name}"
            } else {
                "استخدم بصمة الإصبع أو الوجه للدخول إلى (${selectedAccount.name})"
            },
            negativeButtonText = if (isEn) "Use Password" else "استخدام كلمة السر",
            onSuccess = {
                vm.unlockWithBiometric(selectedAccount.id)
            },
            onError = { err ->
                errorMsg = err
            }
        )
    }

    LaunchedEffect(canUseBiometrics, selectedAccountId) {
        if (canUseBiometrics && !autoPrompted && selectedAccount.hasPassword) {
            autoPrompted = true
            launchBiometric()
        }
    }

    fun attemptUnlock() {
        if (remainingCooldownSec > 0) {
            errorMsg = if (isEn) {
                "Too many attempts. Wait ${remainingCooldownSec}s"
            } else {
                "محاولات خاطئة متكررة. انتظر ${remainingCooldownSec} ثانية"
            }
            return
        }
        val ok = vm.unlockAccountWithPassword(selectedAccount.id, passwordInput)
        if (!ok) {
            errorMsg = if (isEn) {
                "Incorrect password ($failedAttempts)"
            } else {
                "كلمة السر غير صحيحة"
            }
        } else {
            errorMsg = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(BrandBlueDark, MaterialTheme.colorScheme.primary, Color(0xFF0A1B38))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                ProIcon(resId = R.drawable.ic_pro_store, contentDescription = null, size = 50.dp)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isEn) "Tajer Lite Security Vault" else "قفل الأمان وتعدد المستخدمين",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isEn) "Select account & authenticate to continue" else "اختر الحساب وتحقق بالهوية للمتابعة",
                    color = BrandGold,
                    fontSize = 12.5.sp
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (accounts.size > 1) {
                        Text(
                            text = if (isEn) "Select Account:" else "اختر الحساب:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            accounts.forEach { acct ->
                                FilterChip(
                                    selected = acct.id == selectedAccount.id,
                                    onClick = { selectedAccountId = acct.id },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (acct.isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = if (acct.hasPassword) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (acct.isAdmin) "${acct.name} (${if (isEn) "Admin" else "مدير"})" else acct.name,
                                            fontSize = 12.sp
                                        )
                                    },
                                    modifier = Modifier.testTag("lock_account_chip_${acct.id}")
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedAccount.isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = selectedAccount.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (selectedAccount.isAdmin) {
                                        if (isEn) "Administrator • Full Access" else "حساب المدير • كامل الصلاحيات"
                                    } else {
                                        if (isEn) "Limited User • Custom Permissions" else "مستخدم بصلاحيات محددة من المدير"
                                    },
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (selectedAccount.hasPassword) {
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                errorMsg = null
                            },
                            label = { Text(if (isEn) "Password / PIN" else "كلمة السر / رمز الدخول") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { attemptUnlock() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lock_password_input")
                        )
                    } else {
                        Text(
                            text = if (isEn) {
                                "This account has no password lock. Tap Enter to continue."
                            } else {
                                "هذا الحساب غير مقفل بكلمة سر. اضغط دخول للمتابعة."
                            },
                            fontSize = 12.sp,
                            color = BrandGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (remainingCooldownSec > 0) {
                        Text(
                            text = if (isEn) {
                                "Wait ${remainingCooldownSec}s before retrying"
                            } else {
                                "يرجى الانتظار ${remainingCooldownSec} ثانية قبل المحاولة مجدداً"
                            },
                            color = BrandRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (!errorMsg.isNullOrBlank()) {
                        Text(
                            text = errorMsg!!,
                            color = BrandRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { attemptUnlock() },
                        enabled = remainingCooldownSec == 0L,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("lock_unlock_button")
                    ) {
                        Icon(
                            imageVector = if (selectedAccount.hasPassword) Icons.Filled.LockOpen else Icons.Filled.Person,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (selectedAccount.hasPassword) {
                                if (isEn) "Unlock Account" else "فتح الحساب"
                            } else {
                                if (isEn) "Enter Account" else "دخول للحساب"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (canUseBiometrics) {
                        OutlinedButton(
                            onClick = { launchBiometric() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("lock_biometric_button")
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = BrandGreen)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEn) "Unlock with Fingerprint / Face" else "فتح ببصمة الإصبع أو الوجه",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccessDeniedScreen(
    userName: String,
    isEn: Boolean,
    onBack: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = BrandRed, modifier = Modifier.size(48.dp))
                Text(
                    text = if (isEn) "Access Restricted" else "الصلاحية غير متوفرة",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = if (isEn) {
                        "Current account ($userName) does not have permission to open this section."
                    } else {
                        "الحساب الحالي ($userName) لا يملك صلاحية الوصول إلى هذا القسم. يمكنك الرجوع أو التبديل لحساب المدير."
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onSwitchAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (isEn) "Switch Account / Admin Login" else "تبديل الحساب / دخول المدير")
                }
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(if (isEn) "Back to Home" else "العودة للرئيسية")
                }
            }
        }
    }
}
