package com.bmsoft.tajerlite.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

object ShareHelper {
    fun sharePdfToWhatsApp(context: Context, file: File, message: String = "") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage("com.whatsapp")
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(fallback, "مشاركة الملف"))
            } catch (_: Exception) {
                Toast.makeText(context, "لا يوجد تطبيق متاح لمشاركة PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareExcel(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة ملف الإكسل"))
        } catch (_: Exception) {
            Toast.makeText(context, "لا يوجد تطبيق متاح لمشاركة Excel", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendWhatsAppText(context: Context, phone: String, text: String) {
        val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
        if (cleanPhone.isBlank()) {
            Toast.makeText(context, "رقم الهاتف غير متوفر", Toast.LENGTH_SHORT).show()
            return
        }
        val url = "https://wa.me/$cleanPhone?text=${Uri.encode(text)}"
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح واتساب", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildWhatsAppSubscriptionRenewalUrl(appName: String, deviceId: String): String {
        val message = "مرحباً، أريد تجديد اشتراك تطبيق $appName. معرف جهازي هو: $deviceId"
        return "https://wa.me/967717806060?text=${Uri.encode(message)}"
    }

    fun openWhatsAppSubscriptionRenewal(context: Context) {
        val appName = runCatching {
            context.getString(com.example.R.string.app_name)
        }.getOrElse { "تاجر لايت" }
        val deviceId = LicenseManager.getDeviceId(context)
        val url = buildWhatsAppSubscriptionRenewalUrl(appName = appName, deviceId = deviceId)
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح واتساب", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareBackupFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية - تاجر لايت")
                putExtra(Intent.EXTRA_TEXT, "ملف النسخة الاحتياطية لقاعدة بيانات تطبيق تاجر لايت.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "إرسال النسخة الاحتياطية عبر الإيميل أو التطبيقات"))
        } catch (_: Exception) {
            Toast.makeText(context, "لا يوجد تطبيق متاح لمشاركة النسخة", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareEncryptedBackupToEmail(context: Context, file: File, targetEmail: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                if (targetEmail.isNotBlank()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(targetEmail.trim()))
                }
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية مشفرة - تاجر لايت")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "مرفق نسخة احتياطية مشفرة بتشفير AES-256-GCM لبيانات تطبيق تاجر لايت. احتفظ بالملف لاستعادته من داخل التطبيق في أي وقت."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "إرسال النسخة المشفرة عبر الإيميل"))
        } catch (_: Exception) {
            Toast.makeText(context, "لا يوجد تطبيق بريد إلكتروني متاح", Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePdfAnyApp(context: Context, file: File, title: String = "تقرير PDF - تاجر لايت") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: Exception) {
            Toast.makeText(context, "لا يوجد تطبيق متاح لمشاركة ملف PDF", Toast.LENGTH_SHORT).show()
        }
    }
}
