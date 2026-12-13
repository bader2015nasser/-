package com.bmsoft.tajerlite.utils

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bmsoft.tajerlite.data.AppDatabase
import com.bmsoft.tajerlite.data.TajerRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.FileContent
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class DriveBackupResult(
    val success: Boolean,
    val accountEmail: String?,
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

class BackupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val res = uploadJsonBackupToDriveNow(applicationContext)
        if (res.success) {
            NotificationHelper.showNotification(
                applicationContext,
                1001,
                "النسخ الاحتياطي - تاجر لايت",
                res.message
            )
            Result.success()
        } else {
            Result.retry()
        }
    }

    companion object {
        private const val ENCRYPTED_PREFIX = "TAJER_ENC_V1:"
        private const val AUTO_BACKUP_WORK_NAME = "tajer_auto_backup_24h"
        // Deterministic app-level AES-256 key derived cleanly for transparent self-restore across user devices
        private val APP_BACKUP_KEY_BYTES = "TajerLiteBM2026!SecureJsonKey32B".toByteArray(Charsets.UTF_8).copyOf(32)

        @Volatile
        private var cachedAccessToken: String? = null
        @Volatile
        private var cachedTokenTimestampMillis: Long = 0L
        private const val TOKEN_CACHE_TTL_MS = 50L * 60L * 1000L

        fun cacheDriveAccessToken(token: String?) {
            if (token.isNullOrBlank()) {
                cachedAccessToken = null
                cachedTokenTimestampMillis = 0L
            } else {
                cachedAccessToken = token
                cachedTokenTimestampMillis = System.currentTimeMillis()
            }
        }

        private fun validCachedToken(): String? {
            val token = cachedAccessToken ?: return null
            return if (System.currentTimeMillis() - cachedTokenTimestampMillis < TOKEN_CACHE_TTL_MS) {
                token
            } else {
                null
            }
        }

        fun schedulePeriodicBackup(context: Context, enabled: Boolean) {
            val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
            if (!enabled) {
                wm.cancelUniqueWork(AUTO_BACKUP_WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                AUTO_BACKUP_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun getConnectedDriveEmail(context: Context): String? {
            val acct = runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull()
            if (acct != null) {
                val gsiEmail = acct.email ?: acct.account?.name
                if (!gsiEmail.isNullOrBlank()) return gsiEmail
            }
            return AppPrefs.getConnectedDriveEmail(context)
        }

        fun hasDrivePermission(context: Context): Boolean {
            if (validCachedToken() != null) return true
            val acct = runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull() ?: return false
            return runCatching {
                GoogleSignIn.hasPermissions(acct, Scope(DriveScopes.DRIVE_FILE))
            }.getOrDefault(false)
        }

        private fun requestSilentDriveToken(context: Context): String? {
            return try {
                val request = AuthorizationRequest.builder()
                    .setRequestedScopes(listOf(Scope(DriveScopes.DRIVE_FILE)))
                    .build()
                val result = Tasks.await(
                    Identity.getAuthorizationClient(context).authorize(request),
                    15,
                    TimeUnit.SECONDS
                )
                if (!result.hasResolution() && !result.accessToken.isNullOrBlank()) {
                    cacheDriveAccessToken(result.accessToken)
                    result.accessToken
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

        fun buildDriveService(context: Context, explicitAccessToken: String? = null): Drive? {
            val token = explicitAccessToken?.takeIf { it.isNotBlank() }
                ?: validCachedToken()
                ?: requestSilentDriveToken(context)

            if (!token.isNullOrBlank()) {
                val initializer = HttpRequestInitializer { request ->
                    request.headers.authorization = "Bearer $token"
                    request.connectTimeout = 20_000
                    request.readTimeout = 30_000
                }
                return Drive.Builder(
                    NetHttpTransport(),
                    GsonFactory.getDefaultInstance(),
                    initializer
                ).setApplicationName("TajerLite").build()
            }

            val signInAcct = runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull() ?: return null
            val account = signInAcct.account ?: return null
            val credential = GoogleAccountCredential.usingOAuth2(
                context,
                listOf(DriveScopes.DRIVE_FILE)
            ).apply {
                selectedAccount = account
            }
            return Drive.Builder(
                NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                credential
            ).setApplicationName("TajerLite").build()
        }

        suspend fun resolveAndStoreDriveEmail(context: Context, explicitAccessToken: String? = null): String? =
            withContext(Dispatchers.IO) {
                val existing = getConnectedDriveEmail(context)
                val drive = buildDriveService(context, explicitAccessToken) ?: return@withContext existing
                val fetched = runCatching {
                    drive.about().get().setFields("user(emailAddress,displayName)").execute().user?.emailAddress
                }.getOrNull()?.takeIf { it.isNotBlank() }
                val finalEmail = fetched ?: existing
                if (!finalEmail.isNullOrBlank()) {
                    AppPrefs.setConnectedDriveEmail(context, finalEmail)
                }
                finalEmail
            }

        suspend fun signOutDrive(context: Context) = withContext(Dispatchers.IO) {
            cacheDriveAccessToken(null)
            AppPrefs.setConnectedDriveEmail(context, null)
            runCatching {
                val client = GoogleSignIn.getClient(
                    context,
                    GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
                )
                Tasks.await(client.signOut(), 10, TimeUnit.SECONDS)
            }
        }

        suspend fun uploadJsonBackupToDriveNow(
            context: Context,
            explicitAccessToken: String? = null
        ): DriveBackupResult = withContext(Dispatchers.IO) {
            if (!explicitAccessToken.isNullOrBlank()) {
                cacheDriveAccessToken(explicitAccessToken)
            }
            val drive = buildDriveService(context, explicitAccessToken)
            var email = getConnectedDriveEmail(context)
            if (drive == null) {
                return@withContext DriveBackupResult(
                    success = false,
                    accountEmail = email,
                    message = "يرجى ربط حساب Google ومنح صلاحية Google Drive أولاً"
                )
            }
            if (email.isNullOrBlank()) {
                email = runCatching {
                    drive.about().get().setFields("user(emailAddress)").execute().user?.emailAddress
                }.getOrNull()?.also { AppPrefs.setConnectedDriveEmail(context, it) }
            }

            try {
                val repo = TajerRepository(AppDatabase.getDatabase(context))
                val jsonPayload = repo.exportFullJsonBackup()
                val jsonFile = File(context.cacheDir, "tajer_drive_upload_${System.currentTimeMillis()}.json")
                jsonFile.writeText(jsonPayload, Charsets.UTF_8)

                val folderQuery = drive.files().list()
                    .setQ("mimeType='application/vnd.google-apps.folder' and name='TajerLiteBackup' and trashed=false")
                    .execute()

                val folder = folderQuery.files.firstOrNull() ?: drive.files().create(
                    com.google.api.services.drive.model.File().apply {
                        name = "TajerLiteBackup"
                        mimeType = "application/vnd.google-apps.folder"
                    }
                ).execute()

                val existingOldFiles = drive.files().list()
                    .setQ("'${folder.id}' in parents and trashed=false")
                    .execute()
                    .files
                    .orEmpty()

                // Upload FIRST, verify uploaded ID is non-null, ONLY THEN delete old files!
                val meta = com.google.api.services.drive.model.File().apply {
                    name = "tajer_backup_${System.currentTimeMillis()}.json"
                    parents = listOf(folder.id)
                    mimeType = "application/json"
                }
                val uploaded = drive.files()
                    .create(meta, FileContent("application/json", jsonFile))
                    .setFields("id,name")
                    .execute()

                jsonFile.delete()

                if (uploaded?.id.isNullOrBlank()) {
                    return@withContext DriveBackupResult(
                        success = false,
                        accountEmail = email,
                        message = "فشل تأكيد رفع النسخة إلى Google Drive، تم الإبقاء على النسخ السابقة"
                    )
                }

                // Confirmed upload succeeded — safely delete older backups
                existingOldFiles.filter { it.id != uploaded.id }.forEach { oldFile ->
                    runCatching { drive.files().delete(oldFile.id).execute() }
                }

                val now = System.currentTimeMillis()
                val label = email ?: "Google Drive"
                AppPrefs.setLastBackupInfo(context, now, "Google Drive ($label)")
                DriveBackupResult(
                    success = true,
                    accountEmail = email,
                    message = "تم رفع النسخة الاحتياطية JSON إلى Drive بنجاح ($label)",
                    timestampMillis = now
                )
            } catch (e: GoogleJsonResponseException) {
                if (e.statusCode == 401 || e.statusCode == 403) cacheDriveAccessToken(null)
                DriveBackupResult(
                    success = false,
                    accountEmail = email,
                    message = "فشل الرفع إلى Drive (${e.statusCode}): ${e.details?.message ?: e.localizedMessage ?: "تأكد من تفعيل Drive API وصلاحية الحساب"}"
                )
            } catch (e: Exception) {
                DriveBackupResult(
                    success = false,
                    accountEmail = email,
                    message = "فشل الرفع إلى Drive: ${e.localizedMessage ?: "تأكد من الاتصال بالإنترنت وصلاحية الحساب"}"
                )
            }
        }

        suspend fun restoreLatestFromDrive(
            context: Context,
            explicitAccessToken: String? = null
        ): DriveBackupResult = withContext(Dispatchers.IO) {
            if (!explicitAccessToken.isNullOrBlank()) {
                cacheDriveAccessToken(explicitAccessToken)
            }
            var email = getConnectedDriveEmail(context)
            val drive = buildDriveService(context, explicitAccessToken)
                ?: return@withContext DriveBackupResult(
                    success = false,
                    accountEmail = email,
                    message = "يرجى ربط حساب Google Drive أولاً"
                )
            if (email.isNullOrBlank()) {
                email = runCatching {
                    drive.about().get().setFields("user(emailAddress)").execute().user?.emailAddress
                }.getOrNull()?.also { AppPrefs.setConnectedDriveEmail(context, it) }
            }
            try {
                val folderQuery = drive.files().list()
                    .setQ("mimeType='application/vnd.google-apps.folder' and name='TajerLiteBackup' and trashed=false")
                    .execute()
                val folder = folderQuery.files.firstOrNull()
                    ?: return@withContext DriveBackupResult(false, email, "لم يتم العثور على مجلد النسخ الاحتياطي في Drive")

                val backups = drive.files().list()
                    .setQ("'${folder.id}' in parents and trashed=false")
                    .setOrderBy("modifiedTime desc")
                    .setFields("files(id,name,mimeType)")
                    .execute()
                    .files
                val latest = backups.firstOrNull()
                    ?: return@withContext DriveBackupResult(false, email, "لا توجد نسخ احتياطية محفوظة في Drive")

                val tempFile = File(context.cacheDir, "drive_restore_temp_${System.currentTimeMillis()}")
                FileOutputStream(tempFile).use { out ->
                    drive.files().get(latest.id).executeMediaAndDownloadTo(out)
                }

                val restored = restoreFromLocalFile(context, tempFile)
                tempFile.delete()
                if (restored) {
                    DriveBackupResult(true, email, "تم استرجاع أحدث نسخة احتياطية (${latest.name}) بنجاح")
                } else {
                    DriveBackupResult(false, email, "النسخة في Drive غير صالحة أو تالفة")
                }
            } catch (e: GoogleJsonResponseException) {
                if (e.statusCode == 401 || e.statusCode == 403) cacheDriveAccessToken(null)
                DriveBackupResult(false, email, "فشل الاسترجاع من Drive (${e.statusCode}): ${e.details?.message ?: e.localizedMessage ?: "خطأ في الاتصال"}")
            } catch (e: Exception) {
                DriveBackupResult(false, email, "فشل الاسترجاع من Drive: ${e.localizedMessage ?: "خطأ في الاتصال"}")
            }
        }

        suspend fun writeJsonBackupToUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
            try {
                val repo = TajerRepository(AppDatabase.getDatabase(context))
                val json = repo.exportFullJsonBackup()
                val stream = context.contentResolver.openOutputStream(uri) ?: return@withContext false
                stream.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                AppPrefs.setLastBackupInfo(context, System.currentTimeMillis(), "Google Drive / ملف النظام")
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }

        suspend fun exportLocalJsonBackupFile(context: Context): File? = withContext(Dispatchers.IO) {
            try {
                val repo = TajerRepository(AppDatabase.getDatabase(context))
                val json = repo.exportFullJsonBackup()
                val outFile = File(context.cacheDir, "tajer_lite_backup_${System.currentTimeMillis()}.json")
                outFile.writeText(json, Charsets.UTF_8)
                AppPrefs.setLastBackupInfo(context, System.currentTimeMillis(), "JSON محلي")
                outFile
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

        suspend fun exportEncryptedJsonBackupFile(context: Context): File? = withContext(Dispatchers.IO) {
            try {
                val repo = TajerRepository(AppDatabase.getDatabase(context))
                val json = repo.exportFullJsonBackup()
                val encrypted = encryptString(json)
                val outFile = File(context.cacheDir, "tajer_lite_encrypted_${System.currentTimeMillis()}.tjr.json")
                outFile.writeText(encrypted, Charsets.UTF_8)
                AppPrefs.setLastBackupInfo(context, System.currentTimeMillis(), "JSON مشفر (إيميل)")
                outFile
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }

        suspend fun exportLocalBackupFile(context: Context): File? = exportLocalJsonBackupFile(context)

        suspend fun restoreFromLocalUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
            try {
                val tempFile = File(context.cacheDir, "restore_local_temp_${System.currentTimeMillis()}")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext false

                val ok = restoreFromLocalFile(context, tempFile)
                tempFile.delete()
                ok
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }

        private suspend fun restoreFromLocalFile(context: Context, tempFile: File): Boolean {
            if (!tempFile.exists() || tempFile.length() == 0L) return false

            // 1. Check SQLite DB format
            if (isValidSqliteFile(tempFile)) {
                AppDatabase.closeInstance()
                val dbPath = context.getDatabasePath("tajer_lite_database")
                dbPath.parentFile?.mkdirs()
                tempFile.copyTo(dbPath, overwrite = true)
                File("${dbPath.absolutePath}-wal").delete()
                File("${dbPath.absolutePath}-shm").delete()
                return true
            }

            // 2. Check Plain or Encrypted JSON format
            val rawText = tempFile.readText(Charsets.UTF_8).trim()
            val jsonText = if (rawText.startsWith(ENCRYPTED_PREFIX)) {
                decryptString(rawText) ?: return false
            } else {
                rawText
            }
            val repo = TajerRepository(AppDatabase.getDatabase(context))
            return repo.restoreFullJsonBackup(jsonText)
        }

        fun encryptString(plainText: String): String {
            val iv = ByteArray(12)
            SecureRandom().nextBytes(iv)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(APP_BACKUP_KEY_BYTES, "AES"), GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            return ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }

        fun decryptString(encodedText: String): String? {
            return try {
                if (!encodedText.startsWith(ENCRYPTED_PREFIX)) return null
                val raw = Base64.decode(encodedText.removePrefix(ENCRYPTED_PREFIX), Base64.NO_WRAP)
                if (raw.size <= 12) return null
                val iv = raw.copyOfRange(0, 12)
                val payload = raw.copyOfRange(12, raw.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(APP_BACKUP_KEY_BYTES, "AES"), GCMParameterSpec(128, iv))
                String(cipher.doFinal(payload), Charsets.UTF_8)
            } catch (_: Exception) {
                null
            }
        }

        suspend fun restoreLatestBackup(context: Context): Boolean = restoreLatestFromDrive(context).success

        private fun isValidSqliteFile(file: File): Boolean {
            if (!file.exists() || file.length() < 16) return false
            val header = ByteArray(15)
            file.inputStream().use { stream ->
                if (stream.read(header) < 15) return false
            }
            return String(header, Charsets.US_ASCII) == "SQLite format 3"
        }
    }
}
