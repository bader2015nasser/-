package com.bmsoft.tajerlite.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.utils.LicenseManager
import com.bmsoft.tajerlite.utils.LicenseVerificationResult
import com.bmsoft.tajerlite.utils.ShareHelper
import com.bmsoft.tajerlite.utils.SubscriptionMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WhatsAppGreen = Color(0xFF16A34A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivationScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val strings = LocalAppStrings.current
    val isEn = strings.isEnglish

    val deviceId = remember { LicenseManager.getDeviceId(context) }
    var subscriptionState by remember { mutableStateOf(LicenseManager.getSubscriptionState(context)) }
    var tokenInput by remember { mutableStateOf("") }
    var feedbackMsg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEn) "App Activation & Subscription" else "تفعيل التطبيق والاشتراك",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("activation_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isEn) "Back" else "رجوع",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("activation_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // License Status Card
            val isSubscribed = subscriptionState.mode == SubscriptionMode.SUBSCRIBED
            val isTrial = subscriptionState.mode == SubscriptionMode.TRIAL
            val statusColor = when (subscriptionState.mode) {
                SubscriptionMode.SUBSCRIBED -> BrandGreen
                SubscriptionMode.TRIAL -> BrandBlue
                SubscriptionMode.READ_ONLY -> BrandRed
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.2.dp,
                    if (isSubscribed) BrandGreen.copy(alpha = 0.5f)
                    else if (isTrial) BrandGold.copy(alpha = 0.55f)
                    else BrandRed.copy(alpha = 0.55f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = statusColor.copy(alpha = 0.13f)
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSubscribed) Icons.Filled.CheckCircle else Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = when (subscriptionState.mode) {
                                    SubscriptionMode.SUBSCRIBED ->
                                        if (isEn) "Subscription Active" else "اشتراكك نشط ومفعّل"
                                    SubscriptionMode.TRIAL ->
                                        if (isEn) "14-Day Free Trial" else "فترة التجربة المجانية (14 يوماً)"
                                    SubscriptionMode.READ_ONLY ->
                                        if (isEn) "Trial / Subscription Expired" else "انتهى الاشتراك، يرجى التجديد"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = statusColor
                            )
                            val expText = SimpleDateFormat("yyyy/MM/dd", Locale.US)
                                .format(Date(subscriptionState.trialEndDate))
                            Text(
                                text = when (subscriptionState.mode) {
                                    SubscriptionMode.SUBSCRIBED ->
                                        if (isEn) "Remaining: ${subscriptionState.remainingDays} days • Ends: $expText"
                                        else "اشتراكك نشط، متبقي ${subscriptionState.remainingDays} أيام • حتى $expText"
                                    SubscriptionMode.TRIAL ->
                                        if (isEn) "Remaining: ${subscriptionState.remainingDays} days • Ends: $expText"
                                        else "متبقي على انتهاء التجربة: ${subscriptionState.remainingDays} أيام • حتى $expText"
                                    SubscriptionMode.READ_ONLY ->
                                        if (isEn) "Renew now via WhatsApp or enter your activation code"
                                        else "يرجى تجديد الاشتراك عبر واتساب أو إدخال كود التفعيل"
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Device ID Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "Device ID" else "معرف الجهاز (Device ID)",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = deviceId,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("activation_device_id_text")
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(deviceId))
                                    Toast.makeText(
                                        context,
                                        if (isEn) "Device ID copied" else "تم نسخ معرف الجهاز",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("copy_device_id_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isEn) "Copy" else "نسخ", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Activation Key Input Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isEn) "Enter Activation Code" else "إدخال كود التفعيل",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = BrandBlue
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text(if (isEn) "License Code (JWT)" else "كود التفعيل المعتمد") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_token_input")
                    )

                    feedbackMsg?.let { (msg, ok) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = (if (ok) BrandGreen else BrandRed).copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = msg,
                                color = if (ok) BrandGreen else BrandRed,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val res = LicenseManager.verifyCode(context, tokenInput)
                            subscriptionState = LicenseManager.getSubscriptionState(context)
                            feedbackMsg = when (res) {
                                is LicenseVerificationResult.Valid -> {
                                    tokenInput = ""
                                    (if (isEn) "Subscription activated successfully!" else "تم تفعيل الاشتراك بنجاح!") to true
                                }
                                is LicenseVerificationResult.Invalid -> {
                                    (if (isEn) "Invalid activation code: ${res.reason}" else "كود التفعيل غير صالح: ${res.reason}") to false
                                }
                            }
                        },
                        enabled = tokenInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = BrandGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("activate_license_button")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEn) "Activate License" else "تفعيل الاشتراك الآن",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Prominent WhatsApp Subscription Renewal CTA
            Button(
                onClick = { ShareHelper.openWhatsAppSubscriptionRenewal(context) },
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("whatsapp_renew_activation_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "تجديد الاشتراك عبر واتساب",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
            }
        }
    }
}
