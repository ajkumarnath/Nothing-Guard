package com.nothing.guard.utils

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.nothing.guard.SecurityPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.tasks.await
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import kotlinx.coroutines.runBlocking
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

object GoogleDriveSyncManager {
    private const val TAG = "GoogleDriveSync"
    const val FOLDER_NAME = "NothingGuard"
    val DRIVE_FILE_SCOPE = Scope("https://www.googleapis.com/auth/drive.file")

    const val WEB_CLIENT_ID = "468315958081-3ri1gt1a1k459ne581u52mmoame8bo3g.apps.googleusercontent.com"

    fun getAuthorizationRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(DRIVE_FILE_SCOPE))
            .build()

    fun isUserSignedIn(context: Context): Boolean =
        !SecurityPreferences.getGoogleDriveEmail(context).isNullOrBlank() &&
            SecurityPreferences.isGoogleDriveScopeGranted(context)

    fun isAccountSelected(context: Context): Boolean =
        !SecurityPreferences.getGoogleDriveEmail(context).isNullOrBlank()

    fun getSignedInAccountEmail(context: Context): String? =
        SecurityPreferences.getGoogleDriveEmail(context)

    fun recordSuccessfulSignIn(context: Context, email: String) {
        SecurityPreferences.setGoogleDriveEmail(context, email)
        SecurityPreferences.setGoogleDriveScopeGranted(context, true)
        DebugLogger.log(context, TAG, "Recorded active Google Drive account: $email", force = true)
    }

    fun signOut(context: Context, onComplete: () -> Unit) {
        Thread {
            try {
                // Revoke the currently authorized OAuth token through Google's
                // standard token-revocation endpoint. This avoids depending on
                // optional AuthorizationClient request model classes.
                val token = runBlocking { getAccessToken(context) }
                if (!token.isNullOrBlank()) {
                    val revokeConnection = URL("https://oauth2.googleapis.com/revoke").openConnection() as HttpURLConnection
                    try {
                        revokeConnection.requestMethod = "POST"
                        revokeConnection.doOutput = true
                        revokeConnection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                        revokeConnection.connectTimeout = 10000
                        revokeConnection.readTimeout = 10000
                        val body = "token=" + URLEncoder.encode(token, "UTF-8")
                        revokeConnection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                        val code = revokeConnection.responseCode
                        DebugLogger.log(context, TAG, "Google OAuth token revocation returned HTTP $code", force = true)
                    } finally {
                        revokeConnection.disconnect()
                    }
                }
            } catch (e: Exception) {
                DebugLogger.log(context, TAG, "Google Drive remote revocation note: ${e.message}", force = true)
            }
            try {
                runBlocking {
                    CredentialManager.create(context)
                        .clearCredentialState(ClearCredentialStateRequest())
                }
            } catch (e: Exception) {
                DebugLogger.log(context, TAG, "Credential state clear note: ${e.message}", force = true)
            }
            SecurityPreferences.setGoogleDriveEmail(context, null)
            SecurityPreferences.setGoogleDriveFolderId(context, null)
            SecurityPreferences.setGoogleDriveScopeGranted(context, false)
            DebugLogger.log(context, TAG, "Google Drive account disconnected.", force = true)
            Handler(Looper.getMainLooper()).post(onComplete)
        }.start()
    }

    fun getSigningCertificateSha1(context: Context): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                packageInfo.signatures
            }
            val cert = signatures?.firstOrNull()?.toByteArray() ?: return "Unable to read certificate"
            val md = MessageDigest.getInstance("SHA-1")
            val digest = md.digest(cert)
            digest.joinToString(":") { String.format("%02X", it) }
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }

    private suspend fun getAccessToken(context: Context): String? = withContext(Dispatchers.IO) {
        if (SecurityPreferences.getGoogleDriveEmail(context).isNullOrBlank() ||
            !SecurityPreferences.isGoogleDriveScopeGranted(context)) {
            DebugLogger.log(context, TAG, "OAuth token unavailable: Drive account is not connected.", force = true)
            return@withContext null
        }
        try {
            val result = Identity.getAuthorizationClient(context)
                .authorize(getAuthorizationRequest()).await()
            result.accessToken?.takeIf { it.isNotBlank() }?.also {
                DebugLogger.log(context, TAG, "Obtained Google Drive access token through AuthorizationClient.")
            } ?: run {
                DebugLogger.log(context, TAG, "Drive authorization needs user interaction. Open Cloud Backup and reconnect the account.", force = true)
                null
            }
        } catch (e: Exception) {
            DebugLogger.log(context, TAG, "Failed to obtain Google Drive access token: ${e.message}", force = true)
            null
        }
    }

    private suspend fun getOrCreateFolderId(context: Context, accessToken: String): String? = withContext(Dispatchers.IO) {
        val cachedFolderId = SecurityPreferences.getGoogleDriveFolderId(context)
        if (!cachedFolderId.isNullOrBlank()) {
            return@withContext cachedFolderId
        }

        try {
            // 1. Search for existing folder named FOLDER_NAME
            val query = URLEncoder.encode("name = '$FOLDER_NAME' and mimeType = 'application/vnd.google-apps.folder' and trashed = false", "UTF-8")
            val searchUrl = URL("https://www.googleapis.com/drive/v3/files?q=$query&spaces=drive&fields=files(id,name)")
            val searchConn = searchUrl.openConnection() as HttpURLConnection
            searchConn.requestMethod = "GET"
            searchConn.setRequestProperty("Authorization", "Bearer $accessToken")
            searchConn.connectTimeout = 10000
            searchConn.readTimeout = 10000

            try {
                val searchCode = searchConn.responseCode
                if (searchCode in 200..299) {
                    val responseText = searchConn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(responseText)
                    val files = json.optJSONArray("files")
                    if (files != null && files.length() > 0) {
                        val folderId = files.getJSONObject(0).getString("id")
                        SecurityPreferences.setGoogleDriveFolderId(context, folderId)
                        DebugLogger.log(context, TAG, "Found existing Drive folder '$FOLDER_NAME': $folderId", force = true)
                        return@withContext folderId
                    }
                }
            } finally {
                searchConn.disconnect()
            }

            // 2. Create the folder if not found
            val createUrl = URL("https://www.googleapis.com/drive/v3/files")
            val createConn = createUrl.openConnection() as HttpURLConnection
            createConn.requestMethod = "POST"
            createConn.doOutput = true
            createConn.setRequestProperty("Authorization", "Bearer $accessToken")
            createConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            createConn.connectTimeout = 10000
            createConn.readTimeout = 10000

            val folderMeta = JSONObject().apply {
                put("name", FOLDER_NAME)
                put("mimeType", "application/vnd.google-apps.folder")
            }

            try {
                OutputStreamWriter(createConn.outputStream, "UTF-8").use { writer ->
                    writer.write(folderMeta.toString())
                    writer.flush()
                }

                val createCode = createConn.responseCode
                if (createCode in 200..299) {
                    val createResponse = createConn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(createResponse)
                    val folderId = json.getString("id")
                    SecurityPreferences.setGoogleDriveFolderId(context, folderId)
                    DebugLogger.log(context, TAG, "Created new Drive folder '$FOLDER_NAME': $folderId", force = true)
                    return@withContext folderId
                } else {
                    val errorBody = createConn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    DebugLogger.log(context, TAG, "Failed to create Drive folder '$FOLDER_NAME' (HTTP $createCode): $errorBody", force = true)
                }
            } finally {
                createConn.disconnect()
            }
        } catch (e: Exception) {
            DebugLogger.log(context, TAG, "Folder resolution error: ${e.message}", force = true)
        }
        null
    }


    /** Metadata for an encrypted settings backup stored in the dedicated Drive subfolder. */
    data class SettingsBackupFile(
        val id: String,
        val name: String,
        val createdTime: String?,
        val sizeBytes: Long?
    )

    private const val SETTINGS_BACKUP_FOLDER_NAME = "SettingsBackups"
    private const val SETTINGS_BACKUP_MIME = "application/vnd.nothingguard.settings-backup"
    private const val MAX_SETTINGS_BACKUP_BYTES = 10 * 1024 * 1024
    private const val MAX_SETTINGS_BACKUP_FILES = 5000

    private suspend fun getOrCreateSettingsBackupFolderId(
        context: Context,
        accessToken: String
    ): String? = withContext(Dispatchers.IO) {
        val rootId = getOrCreateFolderId(context, accessToken)
            ?: return@withContext null
        val escapedName = SETTINGS_BACKUP_FOLDER_NAME
        val queryText = "name = '$escapedName' and '$rootId' in parents and " +
            "mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val query = URLEncoder.encode(queryText, "UTF-8")
        val search = URL("https://www.googleapis.com/drive/v3/files?q=$query&spaces=drive&pageSize=10&fields=files(id,name)")
        val searchConn = search.openConnection() as HttpURLConnection
        try {
            searchConn.requestMethod = "GET"
            searchConn.setRequestProperty("Authorization", "Bearer $accessToken")
            searchConn.connectTimeout = 10000
            searchConn.readTimeout = 15000
            if (searchConn.responseCode in 200..299) {
                val files = JSONObject(searchConn.inputStream.bufferedReader().use { it.readText() })
                    .optJSONArray("files")
                if (files != null && files.length() > 0) {
                    return@withContext files.getJSONObject(0).getString("id")
                }
            } else {
                DebugLogger.log(context, TAG, "Settings backup folder lookup failed (HTTP ${searchConn.responseCode}).", force = true)
                return@withContext null
            }
        } finally {
            searchConn.disconnect()
        }

        val createConn = (URL("https://www.googleapis.com/drive/v3/files").openConnection() as HttpURLConnection)
        try {
            createConn.requestMethod = "POST"
            createConn.doOutput = true
            createConn.setRequestProperty("Authorization", "Bearer $accessToken")
            createConn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            createConn.connectTimeout = 10000
            createConn.readTimeout = 15000
            val metadata = JSONObject().apply {
                put("name", SETTINGS_BACKUP_FOLDER_NAME)
                put("mimeType", "application/vnd.google-apps.folder")
                put("parents", org.json.JSONArray().put(rootId))
            }
            createConn.outputStream.use { it.write(metadata.toString().toByteArray(Charsets.UTF_8)) }
            if (createConn.responseCode in 200..299) {
                JSONObject(createConn.inputStream.bufferedReader().use { it.readText() }).getString("id")
            } else {
                DebugLogger.log(context, TAG, "Settings backup folder creation failed (HTTP ${createConn.responseCode}).", force = true)
                null
            }
        } finally {
            createConn.disconnect()
        }
    }

    /** Uploads an already encrypted .ngbackup file. Evidence upload methods remain unchanged. */
    suspend fun uploadSettingsBackup(
        context: Context,
        encryptedBackup: ByteArray,
        fileName: String
    ): Boolean = withContext(Dispatchers.IO) {
        require(fileName.endsWith(".ngbackup", ignoreCase = true)) {
            "Settings backups must use the .ngbackup extension."
        }
        require(encryptedBackup.isNotEmpty() && encryptedBackup.size <= MAX_SETTINGS_BACKUP_BYTES) {
            "Settings backup is empty or exceeds the 10 MB safety limit."
        }
        if (!isUserSignedIn(context)) return@withContext false
        val token = getAccessToken(context) ?: return@withContext false
        val folderId = getOrCreateSettingsBackupFolderId(context, token)
            ?: return@withContext false
        val boundary = "NothingGuardSettingsBackup${System.currentTimeMillis()}"
        val conn = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size,createdTime")
            .openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            conn.connectTimeout = 15000
            conn.readTimeout = 60000
            val metadata = JSONObject().apply {
                put("name", fileName)
                put("mimeType", SETTINGS_BACKUP_MIME)
                put("parents", org.json.JSONArray().put(folderId))
            }
            val head = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${metadata}\r\n" +
                "--$boundary\r\nContent-Type: application/octet-stream\r\n\r\n"
            conn.outputStream.use { out ->
                out.write(head.toByteArray(Charsets.UTF_8))
                out.write(encryptedBackup)
                out.write("\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            if (code in 200..299) {
                DebugLogger.log(context, TAG, "Encrypted settings backup uploaded: $fileName", force = true)
                true
            } else {
                val error = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                DebugLogger.log(context, TAG, "Settings backup upload failed (HTTP $code): $error", force = true)
                false
            }
        } catch (e: Exception) {
            DebugLogger.log(context, TAG, "Settings backup upload error: ${e.message}", force = true)
            false
        } finally {
            conn.disconnect()
        }
    }

    /** Lists every backup. No automatic retention or deletion is performed. */
    suspend fun listSettingsBackups(context: Context): List<SettingsBackupFile> =
        withContext(Dispatchers.IO) {
            if (!isUserSignedIn(context)) return@withContext emptyList()
            val token = getAccessToken(context) ?: return@withContext emptyList()
            val folderId = getOrCreateSettingsBackupFolderId(context, token)
                ?: return@withContext emptyList()
            val queryText = "'$folderId' in parents and trashed = false"
            val query = URLEncoder.encode(queryText, "UTF-8")
            val fields = URLEncoder.encode("nextPageToken,files(id,name,createdTime,size,mimeType)", "UTF-8")
            val results = mutableListOf<SettingsBackupFile>()
            var pageToken: String? = null
            var pageCount = 0
            do {
                pageCount++
                require(pageCount <= 50 && results.size <= MAX_SETTINGS_BACKUP_FILES) {
                    "Too many settings backups to list safely."
                }
                val page = pageToken?.let { "&pageToken=" + URLEncoder.encode(it, "UTF-8") }.orEmpty()
                val url = URL("https://www.googleapis.com/drive/v3/files?q=$query&spaces=drive&pageSize=100&orderBy=createdTime%20desc&fields=$fields$page")
                val conn = url.openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = "GET"
                    conn.setRequestProperty("Authorization", "Bearer $token")
                    conn.connectTimeout = 10000
                    conn.readTimeout = 20000
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        DebugLogger.log(context, TAG, "Settings backup listing failed (HTTP $code).", force = true)
                        return@withContext emptyList()
                    }
                    val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val files = json.optJSONArray("files")
                    if (files != null) {
                        for (i in 0 until files.length()) {
                            val item = files.getJSONObject(i)
                            val name = item.optString("name")
                            val mimeType = item.optString("mimeType")
                            if (name.endsWith(".ngbackup", ignoreCase = true) && mimeType == SETTINGS_BACKUP_MIME) {
                                val size = item.optString("size").toLongOrNull()
                                if (size != null && size in 1..MAX_SETTINGS_BACKUP_BYTES.toLong()) {
                                    results += SettingsBackupFile(
                                        id = item.getString("id"),
                                        name = name,
                                        createdTime = item.optString("createdTime").takeIf { it.isNotBlank() },
                                        sizeBytes = size
                                    )
                                }
                            }
                        }
                    }
                    pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
                } catch (e: Exception) {
                    DebugLogger.log(context, TAG, "Settings backup listing error: ${e.message}", force = true)
                    return@withContext emptyList()
                } finally {
                    conn.disconnect()
                }
            } while (pageToken != null)
            results
        }

    /** Downloads raw encrypted backup bytes. Decryption and validation belong to the restore layer. */
    suspend fun downloadSettingsBackup(context: Context, fileId: String): ByteArray? =
        withContext(Dispatchers.IO) {
            if (!isUserSignedIn(context) || fileId.isBlank()) return@withContext null
            val token = getAccessToken(context) ?: return@withContext null
            val url = URL("https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(fileId, "UTF-8")}?alt=media")
            val conn = url.openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "GET"
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.connectTimeout = 15000
                conn.readTimeout = 60000
                val code = conn.responseCode
                if (code in 200..299) {
                    val declaredLength = conn.contentLengthLong
                    if (declaredLength > MAX_SETTINGS_BACKUP_BYTES) {
                        DebugLogger.log(context, TAG, "Settings backup download rejected: file exceeds safety limit.", force = true)
                        return@withContext null
                    }
                    conn.inputStream.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > MAX_SETTINGS_BACKUP_BYTES) {
                                DebugLogger.log(context, TAG, "Settings backup download stopped: file exceeds safety limit.", force = true)
                                return@withContext null
                            }
                            output.write(buffer, 0, count)
                        }
                        if (total == 0) null else output.toByteArray()
                    }
                } else {
                    DebugLogger.log(context, TAG, "Settings backup download failed (HTTP $code).", force = true)
                    null
                }
            } catch (e: Exception) {
                DebugLogger.log(context, TAG, "Settings backup download error: ${e.message}", force = true)
                null
            } finally {
                conn.disconnect()
            }
        }

    suspend fun uploadBytes(context: Context, data: ByteArray, fileName: String, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        if (!isUserSignedIn(context)) {
            DebugLogger.log(context, TAG, "Upload skipped: Google Drive account not connected ($fileName)", force = true)
            return@withContext false
        }

        DebugLogger.log(context, TAG, "Initiating Google Drive cloud upload for: $fileName (${data.size} bytes)...", force = true)

        var currentAccessToken = getAccessToken(context)
        if (currentAccessToken == null) {
            DebugLogger.log(context, TAG, "Upload skipped: Unable to acquire OAuth2 access token.", force = true)
            return@withContext false
        }

        // Retry loop: max 2 attempts (handles token refresh on 401 or folder recreation on 404)
        for (attempt in 1..2) {
            val token = currentAccessToken ?: break
            val folderId = getOrCreateFolderId(context, token)
            val boundary = "NothingGuardBoundary${System.currentTimeMillis()}"

            try {
                val uploadUrl = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                val conn = uploadUrl.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                conn.connectTimeout = 15000
                conn.readTimeout = 30000

                val metadataJson = JSONObject().apply {
                    put("name", fileName)
                    put("mimeType", mimeType)
                    if (!folderId.isNullOrBlank()) {
                        put("parents", org.json.JSONArray().put(folderId))
                    }
                }

                val metadataPart = "--$boundary\r\n" +
                        "Content-Type: application/json; charset=UTF-8\r\n\r\n" +
                        metadataJson.toString() + "\r\n"

                val mediaHeader = "--$boundary\r\n" +
                        "Content-Type: $mimeType\r\n\r\n"

                val endBoundary = "\r\n--$boundary--\r\n"

                conn.outputStream.use { os ->
                    os.write(metadataPart.toByteArray(Charsets.UTF_8))
                    os.write(mediaHeader.toByteArray(Charsets.UTF_8))
                    os.write(data)
                    os.write(endBoundary.toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                val responseCode = conn.responseCode
                if (responseCode in 200..299) {
                    DebugLogger.log(context, TAG, "Successfully uploaded $fileName (${data.size} bytes) to Google Drive folder '$FOLDER_NAME' (HTTP $responseCode)!", force = true)
                    conn.disconnect()
                    return@withContext true
                } else if (responseCode == 401) {
                    // Token expired; clear cache and try to fetch fresh token for attempt 2
                    // The next authorize() call below obtains a replacement token.
                    // Token-cache clearing is intentionally omitted for compatibility
                    // with CodeAssist's resolved Play Services API surface.
                    val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    DebugLogger.log(context, TAG, "Upload unauthorized (HTTP 401, attempt $attempt): $errorBody. Refreshing token...", force = true)
                    conn.disconnect()
                    currentAccessToken = getAccessToken(context)
                    if (currentAccessToken == null) break
                } else if (responseCode == 404) {
                    // Folder parent might be invalid or removed
                    SecurityPreferences.setGoogleDriveFolderId(context, null)
                    val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    DebugLogger.log(context, TAG, "Upload target folder not found (HTTP 404, attempt $attempt): $errorBody. Re-creating folder...", force = true)
                    conn.disconnect()
                } else {
                    val errorBody = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                    DebugLogger.log(context, TAG, "Google Drive upload failed (HTTP $responseCode): $errorBody", force = true)
                    conn.disconnect()
                    break
                }
            } catch (e: Exception) {
                DebugLogger.log(context, TAG, "Google Drive upload network error for $fileName (attempt $attempt): ${e.message}", force = true)
            }
        }
        false
    }

    suspend fun uploadUri(context: Context, uri: Uri, fileName: String, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        try {
            var bytes: ByteArray? = null
            // Retry reading up to 3 times in case MediaStore file handle is pending or being finalized
            for (i in 0..2) {
                bytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
                if (bytes != null && bytes.isNotEmpty()) break
                kotlinx.coroutines.delay(400L)
            }
            if (bytes == null || bytes.isEmpty()) {
                DebugLogger.log(context, TAG, "Upload skipped: Empty or unreadable content URI: $uri", force = true)
                return@withContext false
            }
            uploadBytes(context, bytes, fileName, mimeType)
        } catch (e: Exception) {
            DebugLogger.log(context, TAG, "Error reading content URI $uri: ${e.message}", force = true)
            false
        }
    }

    suspend fun uploadFile(context: Context, file: File, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            DebugLogger.log(context, TAG, "Upload skipped: File does not exist (${file.name})", force = true)
            return@withContext false
        }
        try {
            val bytes = file.readBytes()
            uploadBytes(context, bytes, file.name, mimeType)
        } catch (e: Exception) {
            DebugLogger.log(context, TAG, "Error reading file ${file.name}: ${e.message}", force = true)
            false
        }
    }
}
