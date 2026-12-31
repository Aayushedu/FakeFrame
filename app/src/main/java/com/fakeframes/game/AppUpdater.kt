package com.fakeframes.game

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.Locale

// Raw GitHub URL pointing to updates/latest.json on main for in-app updates.
const val UPDATE_MANIFEST_URL =
    "https://raw.githubusercontent.com/Aayushedu/FakeFrame/main/updates/latest.json"

private const val UPDATE_CHECK_TIMEOUT_MS = 5_000
private const val UPDATE_DOWNLOAD_READ_TIMEOUT_MS = 20_000
private const val UPDATE_MAX_MANIFEST_BYTES = 65_536
private const val UPDATE_MAX_REDIRECTS = 5

private val ALLOWED_UPDATE_HOSTS = setOf(
    "github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com",
    "raw.githubusercontent.com"
)

@Immutable
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val mandatory: Boolean,
    val sha256: String?
)

interface UpdateSkipStore {
    fun getSkippedVersionCode(): Int
    fun setSkippedVersionCode(versionCode: Int)
    fun getDismissCount(): Int = 0
    fun setDismissCount(count: Int) {}
    fun isNeverMentionUpdates(): Boolean = false
    fun setNeverMentionUpdates(never: Boolean) {}
}

class SharedPreferencesUpdateSkipStore(
    private val prefs: SharedPreferences
) : UpdateSkipStore {
    override fun getSkippedVersionCode(): Int = prefs.getInt("skipped_version_code", 0)
    override fun setSkippedVersionCode(versionCode: Int) {
        prefs.edit { putInt("skipped_version_code", versionCode) }
    }

    override fun getDismissCount(): Int = prefs.getInt("dismiss_count", 0)
    override fun setDismissCount(count: Int) {
        prefs.edit { putInt("dismiss_count", count.coerceAtLeast(0)) }
    }

    override fun isNeverMentionUpdates(): Boolean = prefs.getBoolean("never_mention_updates", false)
    override fun setNeverMentionUpdates(never: Boolean) {
        prefs.edit { putBoolean("never_mention_updates", never) }
    }
}

class UpdateStreamResponse(
    val contentLength: Long,
    val stream: InputStream,
    private val onClose: (() -> Unit)? = null
) : Closeable {
    override fun close() {
        runCatching { stream.close() }
        onClose?.invoke()
    }
}

fun interface UpdateTransport {
    @Throws(IOException::class)
    fun openStream(
        url: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        checkAllowedUrl: (String) -> Boolean
    ): UpdateStreamResponse
}

class HttpUrlUpdateTransport : UpdateTransport {
    override fun openStream(
        url: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        checkAllowedUrl: (String) -> Boolean
    ): UpdateStreamResponse {
        var current = url
        repeat(UPDATE_MAX_REDIRECTS + 1) { hop ->
            if (!checkAllowedUrl(current)) {
                throw SecurityException("Blocked untrusted update URL.")
            }
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json, application/vnd.android.package-archive, */*")
                setRequestProperty("User-Agent", "FakeFramesParty/${BuildConfig.VERSION_NAME} (Android)")
            }
            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                if (location.isEmpty() || hop == UPDATE_MAX_REDIRECTS) {
                    throw IOException("Too many redirects while checking update.")
                }
                current = URL(URL(current), location).toString()
                return@repeat
            }
            if (code !in 200..299) {
                conn.disconnect()
                throw IOException("HTTP $code")
            }
            val contentLength = conn.getHeaderField("Content-Length")?.toLongOrNull()
                ?: conn.contentLength.toLong()
            return UpdateStreamResponse(
                contentLength = contentLength,
                stream = conn.inputStream,
                onClose = { conn.disconnect() }
            )
        }
        throw IOException("Redirect limit exceeded.")
    }
}

fun isAllowedUpdateUrl(rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return false
    val parsed = runCatching { URL(trimmed) }.getOrNull() ?: return false
    if (!parsed.protocol.equals("https", ignoreCase = true)) return false
    val host = parsed.host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return false
    if (host.isEmpty()) return false
    return ALLOWED_UPDATE_HOSTS.any { allowed ->
        host == allowed || host.endsWith(".$allowed")
    }
}

fun isManifestUrlConfigured(url: String = UPDATE_MANIFEST_URL): Boolean {
    val trimmed = url.trim()
    if (trimmed.contains("<user>", ignoreCase = true) || trimmed.contains("<repo>", ignoreCase = true)) {
        return false
    }
    return isAllowedUpdateUrl(trimmed)
}

fun parseUpdateManifest(rawJson: String): UpdateManifest {
    val obj = JSONObject(rawJson)
    val versionCode = obj.optInt("versionCode", -1)
    require(versionCode > 0) { "Manifest missing valid versionCode." }
    val versionName = obj.optString("versionName", "").trim()
    require(versionName.isNotEmpty()) { "Manifest missing versionName." }
    val apkUrl = obj.optString("apkUrl", "").trim()
    require(isAllowedUpdateUrl(apkUrl)) { "APK URL must use HTTPS on an allowed GitHub host." }
    val notes = obj.optString("notes", "").trim()
    val mandatory = obj.optBoolean("mandatory", false)
    val rawSha = obj.optString("sha256", "").trim()
    val sha256 = if (rawSha.isEmpty() || rawSha.startsWith("<")) null else rawSha.lowercase(Locale.ROOT)
    return UpdateManifest(
        versionCode = versionCode,
        versionName = versionName,
        apkUrl = apkUrl,
        notes = notes,
        mandatory = mandatory,
        sha256 = sha256
    )
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val manifest: UpdateManifest) : UpdateCheckResult
    data class UpToDate(val currentVersionCode: Int) : UpdateCheckResult
    data class SuppressedSkipped(val manifest: UpdateManifest) : UpdateCheckResult
    data object NotConfigured : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadResult {
    data class Success(val file: File) : ApkDownloadResult
    data class Error(val message: String, val isNetworkError: Boolean = false) : ApkDownloadResult
}

class AppUpdateRepository(
    private val cacheDir: File,
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    private val manifestUrl: String = UPDATE_MANIFEST_URL,
    private val skipStore: UpdateSkipStore? = null,
    private val transport: UpdateTransport = HttpUrlUpdateTransport()
) {
    suspend fun checkForUpdate(isManual: Boolean): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!isManifestUrlConfigured(manifestUrl)) {
            return@withContext UpdateCheckResult.NotConfigured
        }
        try {
            val rawJson = transport.openStream(
                url = manifestUrl,
                connectTimeoutMs = UPDATE_CHECK_TIMEOUT_MS,
                readTimeoutMs = UPDATE_CHECK_TIMEOUT_MS,
                checkAllowedUrl = ::isAllowedUpdateUrl
            ).use { resp ->
                readSmallUtf8(resp.stream, UPDATE_MAX_MANIFEST_BYTES)
            }
            val manifest = parseUpdateManifest(rawJson)
            if (manifest.versionCode <= currentVersionCode) {
                return@withContext UpdateCheckResult.UpToDate(currentVersionCode)
            }
            val skipped = skipStore?.getSkippedVersionCode() ?: 0
            val neverMention = skipStore?.isNeverMentionUpdates() == true
            if (!manifest.mandatory && !isManual && (neverMention || manifest.versionCode <= skipped)) {
                return@withContext UpdateCheckResult.SuppressedSkipped(manifest)
            }
            UpdateCheckResult.UpdateAvailable(manifest)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            UpdateCheckResult.Error("No internet connection.")
        } catch (e: SocketTimeoutException) {
            UpdateCheckResult.Error("Connection timed out checking for updates.")
        } catch (e: SecurityException) {
            UpdateCheckResult.Error(e.message ?: "Blocked untrusted update source.")
        } catch (e: Exception) {
            val msg = if (e.message == "HTTP 404") {
                "No release published yet on GitHub."
            } else {
                e.message?.takeIf { it.isNotBlank() } ?: "Could not check for updates."
            }
            UpdateCheckResult.Error(msg)
        }
    }

    suspend fun checkForUpdateOrNullOnLaunch(): UpdateManifest? =
        (checkForUpdate(isManual = false) as? UpdateCheckResult.UpdateAvailable)?.manifest

    suspend fun markVersionSkipped(versionCode: Int) = withContext(Dispatchers.IO) {
        skipStore?.setSkippedVersionCode(versionCode)
    }

    suspend fun getSkippedVersionCode(): Int = withContext(Dispatchers.IO) {
        skipStore?.getSkippedVersionCode() ?: 0
    }

    suspend fun getDismissCount(): Int = withContext(Dispatchers.IO) {
        skipStore?.getDismissCount() ?: 0
    }

    suspend fun setDismissCount(count: Int) = withContext(Dispatchers.IO) {
        skipStore?.setDismissCount(count)
    }

    suspend fun isNeverMentionUpdates(): Boolean = withContext(Dispatchers.IO) {
        skipStore?.isNeverMentionUpdates() == true
    }

    suspend fun setNeverMentionUpdates(never: Boolean) = withContext(Dispatchers.IO) {
        skipStore?.setNeverMentionUpdates(never)
    }

    suspend fun downloadAndVerifyApk(
        manifest: UpdateManifest,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        if (!isAllowedUpdateUrl(manifest.apkUrl)) {
            return@withContext ApkDownloadResult.Error("Update URL is not from an allowed GitHub host.")
        }
        val updatesDir = File(cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { child ->
            if (child.isFile && (child.name.endsWith(".apk") || child.name.endsWith(".part"))) {
                child.delete()
            }
        }
        val partFile = File(updatesDir, "update-${manifest.versionCode}.apk.part")
        val targetFile = File(updatesDir, "fake-frame-${manifest.versionName}-${manifest.versionCode}.apk")

        try {
            val digest = MessageDigest.getInstance("SHA-256")
            transport.openStream(
                url = manifest.apkUrl,
                connectTimeoutMs = UPDATE_CHECK_TIMEOUT_MS,
                readTimeoutMs = UPDATE_DOWNLOAD_READ_TIMEOUT_MS,
                checkAllowedUrl = ::isAllowedUpdateUrl
            ).use { resp ->
                val buf = ByteArray(8192)
                var downloaded = 0L
                var lastEmitBytes = 0L
                FileOutputStream(partFile).use { out ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = resp.stream.read(buf)
                        if (read < 0) break
                        out.write(buf, 0, read)
                        digest.update(buf, 0, read)
                        downloaded += read
                        if (downloaded - lastEmitBytes >= 16_384L || downloaded == resp.contentLength) {
                            lastEmitBytes = downloaded
                            onProgress(downloaded, resp.contentLength)
                        }
                    }
                    out.flush()
                }
                onProgress(downloaded, resp.contentLength.takeIf { it > 0L } ?: downloaded)
            }

            if (manifest.sha256 != null) {
                val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualHex.equals(manifest.sha256, ignoreCase = true)) {
                    partFile.delete()
                    targetFile.delete()
                    return@withContext ApkDownloadResult.Error("Download failed, try again")
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            ApkDownloadResult.Success(targetFile)
        } catch (ce: CancellationException) {
            partFile.delete()
            targetFile.delete()
            throw ce
        } catch (e: UnknownHostException) {
            partFile.delete()
            ApkDownloadResult.Error("No internet connection.", isNetworkError = true)
        } catch (e: SocketTimeoutException) {
            partFile.delete()
            ApkDownloadResult.Error("Download timed out. Tap Retry.", isNetworkError = true)
        } catch (e: IOException) {
            partFile.delete()
            val msg = e.message.orEmpty()
            if (msg.contains("ENOSPC", ignoreCase = true) || msg.contains("No space", ignoreCase = true)) {
                ApkDownloadResult.Error("Storage is full. Free some space and try again.")
            } else {
                ApkDownloadResult.Error("Download failed, try again")
            }
        } catch (e: SecurityException) {
            partFile.delete()
            ApkDownloadResult.Error("Blocked untrusted download host.")
        } catch (e: Exception) {
            partFile.delete()
            ApkDownloadResult.Error("Download failed, try again")
        }
    }

    private fun readSmallUtf8(stream: InputStream, maxBytes: Int): String {
        val buf = ByteArray(4096)
        val chunks = mutableListOf<ByteArray>()
        var total = 0
        while (true) {
            val read = stream.read(buf)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                throw IOException("Manifest is unexpectedly large.")
            }
            chunks += buf.copyOf(read)
        }
        val all = ByteArray(total)
        var pos = 0
        chunks.forEach { chunk ->
            System.arraycopy(chunk, 0, all, pos, chunk.size)
            pos += chunk.size
        }
        return String(all, Charsets.UTF_8)
    }
}

enum class UpdateDialogPhase {
    HIDDEN,
    AVAILABLE,
    CONFIRM_NEVER_MENTION,
    DOWNLOADING,
    NEEDS_PERMISSION,
    READY_OR_INSTALLING,
    ERROR
}

@Immutable
data class UpdateUiState(
    val phase: UpdateDialogPhase = UpdateDialogPhase.HIDDEN,
    val manifest: UpdateManifest? = null,
    val progressFraction: Float = 0f,
    val progressPercent: Int = 0,
    val indeterminateProgress: Boolean = false,
    val downloadedApk: File? = null,
    val errorMessage: String = "",
    val isChecking: Boolean = false,
    val settingsStatusText: String = "",
    val skippedVersionCode: Int = 0,
    val dismissCount: Int = 0,
    val neverMentionUpdates: Boolean = false
)

class AppUpdateController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    repositoryOverride: AppUpdateRepository? = null
) {
    private val repository: AppUpdateRepository by lazy {
        repositoryOverride ?: AppUpdateRepository(
            cacheDir = appContext.cacheDir,
            skipStore = SharedPreferencesUpdateSkipStore(
                appContext.getSharedPreferences("app_updates", Context.MODE_PRIVATE)
            )
        )
    }

    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private var launchCheckCompleted = false
    private var launchCheckInFlight = false
    private var activeDownloadJob: Job? = null

    init {
        scope.launch(Dispatchers.IO) {
            val skipped = repository.getSkippedVersionCode()
            val dismissCount = repository.getDismissCount()
            val neverMention = repository.isNeverMentionUpdates()
            val configured = isManifestUrlConfigured()
            _uiState.value = _uiState.value.copy(
                skippedVersionCode = skipped,
                dismissCount = dismissCount,
                neverMentionUpdates = neverMention,
                settingsStatusText = when {
                    neverMention -> "Auto update popups paused (tap Check for updates anytime)"
                    configured -> "Current v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"
                    else -> "Current v${BuildConfig.VERSION_NAME} · Ready for your GitHub release URL"
                }
            )
        }
    }

    fun checkOnLaunchOnce() {
        checkOnLaunchIfNeeded(isDeviceOnlineCompat(appContext))
    }

    fun checkOnLaunchIfNeeded(isOnline: Boolean = isDeviceOnlineCompat(appContext)) {
        if (!isOnline || launchCheckCompleted || launchCheckInFlight) return
        if (_uiState.value.neverMentionUpdates) return
        launchCheckInFlight = true
        scope.launch {
            try {
                when (val res = repository.checkForUpdate(isManual = false)) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        launchCheckCompleted = true
                        _uiState.value = _uiState.value.copy(
                            phase = UpdateDialogPhase.AVAILABLE,
                            manifest = res.manifest,
                            errorMessage = "",
                            settingsStatusText = "Update v${res.manifest.versionName} available"
                        )
                    }
                    is UpdateCheckResult.UpToDate,
                    is UpdateCheckResult.SuppressedSkipped,
                    is UpdateCheckResult.NotConfigured -> {
                        launchCheckCompleted = true
                    }
                    is UpdateCheckResult.Error -> Unit
                }
            } finally {
                launchCheckInFlight = false
            }
        }
    }

    fun checkManually() {
        if (_uiState.value.isChecking) return
        _uiState.value = _uiState.value.copy(
            isChecking = true,
            settingsStatusText = "Checking for updates…"
        )
        scope.launch {
            when (val res = repository.checkForUpdate(isManual = true)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _uiState.value = _uiState.value.copy(
                        isChecking = false,
                        phase = UpdateDialogPhase.AVAILABLE,
                        manifest = res.manifest,
                        errorMessage = "",
                        settingsStatusText = "Update v${res.manifest.versionName} available"
                    )
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.value = _uiState.value.copy(
                        isChecking = false,
                        settingsStatusText = "You're on the latest version (v${BuildConfig.VERSION_NAME})"
                    )
                }
                is UpdateCheckResult.NotConfigured -> {
                    _uiState.value = _uiState.value.copy(
                        isChecking = false,
                        settingsStatusText = "Set your GitHub URL in UPDATE_MANIFEST_URL to enable live checks"
                    )
                }
                is UpdateCheckResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isChecking = false,
                        settingsStatusText = res.message
                    )
                }
                is UpdateCheckResult.SuppressedSkipped -> {
                    _uiState.value = _uiState.value.copy(
                        isChecking = false,
                        phase = UpdateDialogPhase.AVAILABLE,
                        manifest = res.manifest,
                        errorMessage = ""
                    )
                }
            }
        }
    }

    fun dismissLater() {
        val m = _uiState.value.manifest ?: return
        if (m.mandatory) return
        activeDownloadJob?.cancel()
        val (nextCount, showOptOutStep) = computeNextUpdateDismissOutcome(
            currentDismissCount = _uiState.value.dismissCount,
            neverMentionAlready = _uiState.value.neverMentionUpdates
        )
        _uiState.value = _uiState.value.copy(
            phase = if (showOptOutStep) UpdateDialogPhase.CONFIRM_NEVER_MENTION else UpdateDialogPhase.HIDDEN,
            dismissCount = nextCount,
            errorMessage = ""
        )
        scope.launch {
            repository.setDismissCount(nextCount)
        }
    }

    fun neverMentionUpdatesAgain() {
        activeDownloadJob?.cancel()
        _uiState.value = _uiState.value.copy(
            phase = UpdateDialogPhase.HIDDEN,
            neverMentionUpdates = true,
            errorMessage = "",
            settingsStatusText = "Auto update popups paused (tap Check for updates anytime)"
        )
        scope.launch {
            repository.setNeverMentionUpdates(true)
        }
    }

    fun keepUpdateRemindersOnDismiss() {
        _uiState.value = _uiState.value.copy(
            phase = UpdateDialogPhase.HIDDEN,
            errorMessage = ""
        )
    }

    fun resumeUpdateReminders() {
        _uiState.value = _uiState.value.copy(
            neverMentionUpdates = false,
            dismissCount = 0,
            skippedVersionCode = 0,
            settingsStatusText = "Update reminders turned back on"
        )
        scope.launch {
            repository.setNeverMentionUpdates(false)
            repository.setDismissCount(0)
            repository.markVersionSkipped(0)
        }
    }

    fun startDownload() {
        val m = _uiState.value.manifest ?: return
        if (activeDownloadJob?.isActive == true) return
        _uiState.value = _uiState.value.copy(
            phase = UpdateDialogPhase.DOWNLOADING,
            progressFraction = 0f,
            progressPercent = 0,
            indeterminateProgress = true,
            errorMessage = ""
        )
        activeDownloadJob = scope.launch {
            try {
                when (val result = repository.downloadAndVerifyApk(m) { bytes, total ->
                    val hasTotal = total > 0L
                    val frac = if (hasTotal) (bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _uiState.value = _uiState.value.copy(
                        indeterminateProgress = !hasTotal,
                        progressFraction = frac,
                        progressPercent = (frac * 100f).toInt().coerceIn(0, 100)
                    )
                }) {
                    is ApkDownloadResult.Success -> {
                        proceedToInstall(result.file)
                    }
                    is ApkDownloadResult.Error -> {
                        _uiState.value = _uiState.value.copy(
                            phase = UpdateDialogPhase.ERROR,
                            errorMessage = result.message
                        )
                    }
                }
            } catch (_: CancellationException) {
                val restorePhase = if (m.mandatory) UpdateDialogPhase.AVAILABLE else UpdateDialogPhase.HIDDEN
                _uiState.value = _uiState.value.copy(
                    phase = restorePhase,
                    progressFraction = 0f,
                    progressPercent = 0,
                    errorMessage = ""
                )
            }
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
    }

    private fun proceedToInstall(apkFile: File) {
        if (!canRequestPackageInstallsCompat(appContext)) {
            _uiState.value = _uiState.value.copy(
                phase = UpdateDialogPhase.NEEDS_PERMISSION,
                downloadedApk = apkFile,
                errorMessage = "Allow FakeFrames Party to install updates"
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            phase = UpdateDialogPhase.READY_OR_INSTALLING,
            downloadedApk = apkFile,
            errorMessage = ""
        )
        val launched = launchApkInstallIntent(appContext, apkFile)
        launched.onFailure { err ->
            _uiState.value = _uiState.value.copy(
                phase = UpdateDialogPhase.ERROR,
                errorMessage = err.message ?: "Unable to start Android package installer."
            )
        }
    }

    fun onPermissionSettingsRequested(activityContext: Context) {
        openUnknownSourcesSettings(activityContext)
    }

    fun retryInstallAfterResume() {
        val current = _uiState.value
        val apk = current.downloadedApk ?: return
        if (current.phase == UpdateDialogPhase.NEEDS_PERMISSION && apk.exists() && canRequestPackageInstallsCompat(appContext)) {
            proceedToInstall(apk)
        }
    }

    fun installDownloadedApkAgain() {
        val apk = _uiState.value.downloadedApk ?: return
        if (apk.exists()) {
            proceedToInstall(apk)
        } else {
            startDownload()
        }
    }

    fun dismissErrorOrReset() {
        val m = _uiState.value.manifest
        _uiState.value = if (m?.mandatory == true) {
            _uiState.value.copy(phase = UpdateDialogPhase.AVAILABLE, errorMessage = "")
        } else {
            _uiState.value.copy(phase = UpdateDialogPhase.HIDDEN, errorMessage = "")
        }
    }
}

fun computeNextUpdateDismissOutcome(
    currentDismissCount: Int,
    neverMentionAlready: Boolean
): Pair<Int, Boolean> {
    val next = (currentDismissCount.coerceAtLeast(0)) + 1
    return next to (!neverMentionAlready && next >= 3)
}

fun isDeviceOnlineCompat(context: Context): Boolean = runCatching {
    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return@runCatching false
    val net = cm.activeNetwork ?: return@runCatching false
    val caps = cm.getNetworkCapabilities(net) ?: return@runCatching false
    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}.getOrDefault(false)

fun canRequestPackageInstallsCompat(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= 26) {
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    } else {
        true
    }

fun openUnknownSourcesSettings(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 26) return false
    val intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        "package:${context.packageName}".toUri()
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

fun launchApkInstallIntent(context: Context, apkFile: File): Result<Unit> = runCatching {
    val contentUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        apkFile
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        throw IOException("Install blocked: no Android package installer available.")
    }
}

internal fun FakeUpdateTransportForTests(jsonPayload: String): UpdateTransport =
    UpdateTransport { _, _, _, _ ->
        val bytes = jsonPayload.toByteArray(Charsets.UTF_8)
        UpdateStreamResponse(bytes.size.toLong(), ByteArrayInputStream(bytes))
    }
