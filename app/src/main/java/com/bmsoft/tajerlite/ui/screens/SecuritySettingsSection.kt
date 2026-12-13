package com.bmsoft.tajerlite.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.ui.components.SectionHeader
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.AppUserAccount
import com.bmsoft.tajerlite.utils.AppUserPermissions
import com.bmsoft.tajerlite.utils.BiometricStatus
import com.bmsoft.tajerlite.utils.SecurityManager
import com.example.R

@Composable
fun SecuritySettingsCard(vm: MainViewModel) {
    val context = LocalContext.current
    val isEn = LocalAppStrings.current.isEnglish

    val appLockEnabled by vm.appLockEnabled.collectAsStateWithLifecycle()
    val biometricEnabled by vm.biometricEnabled.collectAsStateWithLifecycle()
    val adminAccount by vm.adminAccount.collectAsStateWithLifecycle()
    val staffUsers by vm.staffUsers.collectAsStateWithLifecycle()

    val biometricStatus = remember(context) { SecurityManager.getBiometricStatus(context) }

    var showAdminDialog by remember { mutableStateOf(false) }
    var editingStaffUser by remember { mutableStateOf<AppUserAccount?>(null) }
    var showCreateStaffDialog by remember { mutableStateOf(false) }
    var clearPasswordTarget by remember { mutableStateOf<AppUserAccount?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title = if (isEn) "App Lock, Biometrics & User Roles" else "قفل التطبيق والبصمة وحسابات المستخدمين",
                iconRes = R.drawable.ic_pro_settings,
                subtitle = if (isEn) {
                    "Password, Fingerprint / Face unlock, Admin & Limited Users"
                } else {
                    "كلمة السر، بصمة الإصبع والوجه، وحساب المدير والمستخدمين بصلاحيات محددة"
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Lock App on Launch" else "قفل التطبيق عند الفتح",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = if (isEn) "Always ask for authentication when opening" else "مطالبة بالتحقق أو كلمة السر عند فتح التطبيق",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appLockEnabled,
                    onCheckedChange = { enabled ->
                        vm.setAppLockEnabled(enabled)
                        if (enabled && !adminAccount.hasPassword && !biometricEnabled) {
                            showAdminDialog = true
                        }
                    },
                    modifier = Modifier.testTag("switch_app_lock_enabled")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isEn) "Fingerprint & Face Unlock" else "الفتح ببصمة الإصبع والوجه",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }
                    val bioHint = when (biometricStatus) {
                        BiometricStatus.READY -> if (isEn) "Biometric hardware ready on this device" else "البصمة والوجه مفعلة وجاهزة على الجهاز"
                        BiometricStatus.NONE_ENROLLED -> if (isEn) "No fingerprint/face enrolled in device Settings" else "لا توجد بصمة مسجلة في إعدادات الجهاز"
                        BiometricStatus.HW_UNAVAILABLE -> if (isEn) "Biometric sensor temporarily unavailable" else "مستشعر البصمة غير متاح حالياً"
                        BiometricStatus.NO_HARDWARE -> if (isEn) "Biometric hardware unavailable" else "الجهاز لا يدعم مستشعر البصمة"
                    }
                    Text(bioHint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && biometricStatus != BiometricStatus.READY) {
                            Toast.makeText(
                                context,
                                if (isEn) "Please enroll fingerprint or face in device settings first" else "يرجى تسجيل بصمة الإصبع أو الوجه في إعدادات الهاتف أولاً",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            vm.setBiometricEnabled(enabled)
                        }
                    },
                    modifier = Modifier.testTag("switch_biometric_enabled")
                )
            }

            if (biometricStatus == BiometricStatus.NONE_ENROLLED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val enrollIntent = Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                                putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, SecurityManager.ALLOWED_BIOMETRIC_AUTHENTICATORS)
                            }
                            context.startActivity(enrollIntent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEn) "Enroll Fingerprint / Face in Device" else "تسجيل البصمة أو الوجه في إعدادات الهاتف")
                }
            }

            HorizontalDivider()

            // Admin Account Box
            Text(
                text = if (isEn) "Administrator Account (Full Permissions)" else "حساب المدير (صلاحيات كاملة)",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(adminAccount.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = if (adminAccount.hasPassword) {
                                    if (isEn) "Password Protected • Full Control" else "مغلق بكلمة سر • كامل الصلاحيات"
                                } else {
                                    if (isEn) "No Password Set • Full Control" else "بدون كلمة سر • كامل الصلاحيات"
                                },
                                fontSize = 11.5.sp,
                                color = if (adminAccount.hasPassword) BrandGreen else BrandGold
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showAdminDialog = true },
                        modifier = Modifier.testTag("edit_admin_security_button")
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isEn) "Manage" else "ضبط", fontSize = 12.sp)
                    }
                }
            }

            // Limited Users Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Limited Users (${staffUsers.size})" else "حسابات المستخدمين المحدودة (${staffUsers.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { showCreateStaffDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier.testTag("add_staff_user_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isEn) "Add User" else "إضافة مستخدم", fontSize = 12.sp)
                }
            }

            if (staffUsers.isEmpty()) {
                Text(
                    text = if (isEn) {
                        "No limited users added yet. Add cashiers or staff and assign custom permissions & optional passwords."
                    } else {
                        "لا يوجد مستخدمون بصلاحيات محدودة حالياً. يمكنك إضافة مستخدم أو أكثر وتحديد صلاحياتهم وكلمة سر لكل حساب."
                    },
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                staffUsers.forEach { user ->
                    val permCount = listOf(
                        user.permissions.sales,
                        user.permissions.purchases,
                        user.permissions.inventory,
                        user.permissions.customers,
                        user.permissions.vouchersAndCash,
                        user.permissions.reports,
                        user.permissions.backup,
                        user.permissions.canDelete
                    ).count { it }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(user.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        Icon(
                                            imageVector = if (user.hasPassword) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                            contentDescription = null,
                                            tint = if (user.hasPassword) BrandGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    val statusLabel = if (!user.isActive) {
                                        if (isEn) "Disabled" else "معطل"
                                    } else if (user.hasPassword) {
                                        if (isEn) "Locked • $permCount/8 permissions" else "مقفل بكلمة سر • $permCount/8 صلاحيات"
                                    } else {
                                        if (isEn) "No Password • $permCount/8 permissions" else "بدون كلمة سر • $permCount/8 صلاحيات"
                                    }
                                    Text(statusLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row {
                                if (user.hasPassword) {
                                    IconButton(
                                        onClick = { clearPasswordTarget = user },
                                        modifier = Modifier.testTag("clear_staff_password_${user.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LockOpen,
                                            contentDescription = if (isEn) "Remove Password" else "حذف كلمة السر",
                                            tint = BrandGold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { editingStaffUser = user },
                                    modifier = Modifier.testTag("edit_staff_user_${user.id}")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = if (isEn) "Edit" else "تعديل", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { vm.deleteStaffUser(user.id) },
                                    modifier = Modifier.testTag("delete_staff_user_${user.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = if (isEn) "Delete" else "حذف", tint = BrandRed)
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { vm.lockApp() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_lock_now_button")
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isEn) "Lock App & Switch Account" else "قفل التطبيق وتجربة الدخول")
            }
        }
    }

    clearPasswordTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { clearPasswordTarget = null },
            title = {
                Text(
                    text = if (isEn) "Remove User Password" else "حذف كلمة سر المستخدم",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isEn) {
                        "Are you sure you want to remove the password for \"${target.name}\"? Permissions will remain intact."
                    } else {
                        "هل تريد حذف كلمة سر المستخدم \"${target.name}\"؟ سيبقى الحساب وصلاحياته كما هي بدون كلمة سر."
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { clearPasswordTarget = null }) {
                    Text(if (isEn) "Cancel" else "إلغاء")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.upsertStaffUser(target, clearPassword = true)
                        Toast.makeText(
                            context,
                            if (isEn) "Password removed for ${target.name}" else "تم حذف كلمة سر ${target.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                        clearPasswordTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                    modifier = Modifier.testTag("confirm_clear_staff_password_button")
                ) {
                    Text(if (isEn) "Remove Password" else "حذف كلمة السر")
                }
            }
        )
    }

    if (showAdminDialog) {
        AdminSecurityDialog(
            adminAccount = adminAccount,
            isEn = isEn,
            onDismiss = { showAdminDialog = false },
            onSave = { name, newPass, clearPass, bioAllowed ->
                vm.updateAdminSecurity(
                    name = name,
                    newPassword = newPass,
                    clearPassword = clearPass,
                    biometricAllowed = bioAllowed
                )
                Toast.makeText(
                    context,
                    if (isEn) "Admin security updated" else "تم تحديث أمان حساب المدير",
                    Toast.LENGTH_SHORT
                ).show()
                showAdminDialog = false
            }
        )
    }

    if (showCreateStaffDialog || editingStaffUser != null) {
        StaffUserEditorDialog(
            existing = editingStaffUser,
            isEn = isEn,
            onDismiss = {
                showCreateStaffDialog = false
                editingStaffUser = null
            },
            onSave = { account, newPass, clearPass ->
                vm.upsertStaffUser(account, newPass, clearPass)
                Toast.makeText(
                    context,
                    if (isEn) "User saved" else "تم حفظ بيانات المستخدم وصلاحياته",
                    Toast.LENGTH_SHORT
                ).show()
                showCreateStaffDialog = false
                editingStaffUser = null
            }
        )
    }
}

@Composable
private fun AdminSecurityDialog(
    adminAccount: AppUserAccount,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, newPassword: String?, clearPassword: Boolean, biometricAllowed: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(adminAccount.name) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var clearPassword by remember { mutableStateOf(false) }
    var biometricAllowed by remember { mutableStateOf(adminAccount.biometricAllowed) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEn) "Administrator Security" else "ضبط أمان حساب المدير",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEn) "Admin Name" else "اسم المدير") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        clearPassword = false
                        errorMsg = null
                    },
                    label = {
                        Text(
                            if (adminAccount.hasPassword) {
                                if (isEn) "New Password (leave empty to keep)" else "كلمة سر جديدة (اتركه فارغاً للإبقاء)"
                            } else {
                                if (isEn) "Set Admin Password" else "تعيين كلمة سر المدير"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_password_input")
                )
                if (newPassword.isNotBlank()) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMsg = null
                        },
                        label = { Text(if (isEn) "Confirm Password" else "تأكيد كلمة السر") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (adminAccount.hasPassword) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isEn) "Remove Admin Password" else "إلغاء كلمة سر المدير", fontSize = 12.5.sp, color = BrandRed)
                        Switch(
                            checked = clearPassword,
                            onCheckedChange = {
                                clearPassword = it
                                if (it) {
                                    newPassword = ""
                                    confirmPassword = ""
                                }
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isEn) "Allow Fingerprint/Face for Admin" else "السماح بالبصمة/الوجه للمدير", fontSize = 12.5.sp)
                    Switch(checked = biometricAllowed, onCheckedChange = { biometricAllowed = it })
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = BrandRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedPass = newPassword.trim()
                    if (trimmedPass.isNotEmpty() && trimmedPass != confirmPassword.trim()) {
                        errorMsg = if (isEn) "Passwords do not match" else "كلمة السر غير متطابقة"
                        return@Button
                    }
                    onSave(name.trim().ifBlank { "المدير" }, trimmedPass.ifEmpty { null }, clearPassword, biometricAllowed)
                },
                modifier = Modifier.testTag("save_admin_security_button")
            ) {
                Text(if (isEn) "Save" else "حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "إلغاء")
            }
        }
    )
}

@Composable
private fun StaffUserEditorDialog(
    existing: AppUserAccount?,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (account: AppUserAccount, newPassword: String?, clearPassword: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var newPassword by remember { mutableStateOf("") }
    var clearPassword by remember { mutableStateOf(false) }
    var biometricAllowed by remember { mutableStateOf(existing?.biometricAllowed ?: false) }
    var isActive by remember { mutableStateOf(existing?.isActive ?: true) }
    var perms by remember { mutableStateOf(existing?.permissions ?: AppUserPermissions()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) {
                    if (isEn) "Add Limited User" else "إضافة مستخدم بصلاحية محدودة"
                } else {
                    if (isEn) "Edit User Permissions" else "تعديل صلاحيات المستخدم"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text(if (isEn) "User Name (e.g. Cashier 1)" else "اسم المستخدم (مثال: كاشير 1)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_name_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        clearPassword = false
                    },
                    label = {
                        Text(
                            if (existing?.hasPassword == true) {
                                if (isEn) "New Password (optional)" else "كلمة سر جديدة (اختياري)"
                            } else {
                                if (isEn) "Account Password (optional)" else "كلمة سر الحساب (اختياري)"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_password_input")
                )
                if (existing?.hasPassword == true) {
                    PermissionToggleRow(
                        label = if (isEn) "Remove User Password" else "إلغاء كلمة سر هذا الحساب",
                        checked = clearPassword,
                        onCheckedChange = {
                            clearPassword = it
                            if (it) newPassword = ""
                        }
                    )
                }
                PermissionToggleRow(
                    label = if (isEn) "Account Active" else "تفعيل الحساب",
                    checked = isActive,
                    onCheckedChange = { isActive = it }
                )
                PermissionToggleRow(
                    label = if (isEn) "Allow Fingerprint/Face Unlock" else "السماح بفتح الحساب بالبصمة/الوجه",
                    checked = biometricAllowed,
                    onCheckedChange = { biometricAllowed = it }
                )

                HorizontalDivider()
                Text(
                    text = if (isEn) "Allowed Permissions:" else "الصلاحيات الممنوحة لهذا المستخدم:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                PermissionToggleRow(if (isEn) "Sales & Returns" else "المبيعات ومرتجعات البيع", perms.sales) { perms = perms.copy(sales = it) }
                PermissionToggleRow(if (isEn) "Purchases & Suppliers" else "المشتريات والموردون", perms.purchases) { perms = perms.copy(purchases = it) }
                PermissionToggleRow(if (isEn) "Inventory, Batches & Stocktaking" else "الأصناف والصلاحية والجرد والكروت", perms.inventory) { perms = perms.copy(inventory = it) }
                PermissionToggleRow(if (isEn) "Customers & Messaging" else "العملاء والتنبيهات والرسائل", perms.customers) { perms = perms.copy(customers = it) }
                PermissionToggleRow(if (isEn) "Vouchers & Cash/Expenses" else "السندات والتسديدات والمصروفات", perms.vouchersAndCash) { perms = perms.copy(vouchersAndCash = it) }
                PermissionToggleRow(if (isEn) "Official Reports" else "التقارير الرسمية والميزان", perms.reports) { perms = perms.copy(reports = it) }
                PermissionToggleRow(if (isEn) "Backup & Drive Sync" else "النسخ الاحتياطي وGoogle Drive", perms.backup) { perms = perms.copy(backup = it) }
                PermissionToggleRow(if (isEn) "Allow Delete / Reversal" else "صلاحية الحذف وعكس القيود", perms.canDelete) { perms = perms.copy(canDelete = it) }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = BrandRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        errorMsg = if (isEn) "Please enter user name" else "يرجى كتابة اسم المستخدم"
                        return@Button
                    }
                    val account = AppUserAccount(
                        id = existing?.id ?: "staff_${System.currentTimeMillis()}",
                        name = cleanName,
                        isAdmin = false,
                        passwordHash = existing?.passwordHash,
                        biometricAllowed = biometricAllowed,
                        permissions = perms,
                        isActive = isActive
                    )
                    onSave(account, newPassword.trim().ifEmpty { null }, clearPassword)
                },
                modifier = Modifier.testTag("save_staff_user_button")
            ) {
                Text(if (isEn) "Save User" else "حفظ المستخدم")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "إلغاء")
            }
        }
    )
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
