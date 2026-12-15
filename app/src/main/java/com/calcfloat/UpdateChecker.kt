package com.calcfloat

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class UpdateInfo(
    val latestVersion: String,
    val tagName: String,
    val releaseName: String,
    val notes: String,
    val apkUrl: String?,
    val releasePageUrl: String
)

@Immutable
data class VersionHistoryEntry(
    val version: String,
    val notes: List<String>
)

private data class LocalizedText(
    val en: String,
    val es: String
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkInstallResult {
    data object Started : ApkInstallResult
    data object PermissionRequired : ApkInstallResult
    data class Error(val message: String) : ApkInstallResult
}

sealed interface UpdateInstallEvent {
    data object PendingUserConfirmation : UpdateInstallEvent
    data object Success : UpdateInstallEvent
    data object Cancelled : UpdateInstallEvent
    data class Error(val message: String) : UpdateInstallEvent
}

object UpdateChecker {

    private const val REPO_OWNER = "amsi72"
    private const val REPO_NAME = "CalcFloat"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    private const val ALL_RELEASES_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases"
    private const val RAW_BASE_URL =
        "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/main"
    private const val PREFS_NAME = "calcfloat_update_prefs"
    private const val KEY_LAST_AUTO_CHECK_MS = "last_auto_check_ms"
    private const val KEY_AUTO_CHECK_ENABLED = "auto_check_enabled"
    private const val KEY_HISTORY_CACHE_PREFIX = "version_history_cache_"
    private const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

    private val _installEvents = MutableSharedFlow<UpdateInstallEvent>(extraBufferCapacity = 8)
    val installEvents: SharedFlow<UpdateInstallEvent> = _installEvents.asSharedFlow()

    internal fun emitInstallEvent(event: UpdateInstallEvent) {
        _installEvents.tryEmit(event)
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun requestInstallPermission(context: Context): Boolean {
        if (canRequestPackageInstalls(context)) return true
        return try {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun cleanupCachedUpdates(context: Context) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates")
            if (updatesDir.exists() && updatesDir.isDirectory) {
                updatesDir.listFiles()?.forEach { file ->
                    runCatching { file.delete() }
                }
            }
        }
    }

    fun findCachedValidApk(context: Context, info: UpdateInfo): File? {
        val candidate = File(File(context.cacheDir, "updates"), "CalcFloat-v${info.latestVersion}.apk")
        if (!candidate.exists() || !candidate.isFile || candidate.length() <= 0L) return null
        return when (validateUpdateApk(context, candidate)) {
            ApkValidationStatus.Valid -> candidate
            else -> {
                runCatching { candidate.delete() }
                null
            }
        }
    }

    private val versionHeaderRegex = Regex(
        pattern = """^#{0,3}\s*(v\d+(?:\.\d+)+)\s*$""",
        option = RegexOption.IGNORE_CASE
    )

    private val knownHistoryTranslations: Map<String, LocalizedText> = mapOf(
        "Correção da área útil em tela expandida para exibir integralmente os cantos e as teclas inferiores." to LocalizedText(
            en = "Fixed usable bounds in expanded mode so bottom corners and keys are fully visible.",
            es = "Corrección del área útil en pantalla expandida para mostrar por completo las esquinas y teclas inferiores."
        ),
        "Lançamento inicial do CalcFloat com janela flutuante redimensionável, expansão máxima e minimização em bolha." to LocalizedText(
            en = "Initial release of CalcFloat with resizable floating window, maximum expand/restore, and bubble minimization.",
            es = "Lanzamiento inicial de CalcFloat con ventana flotante redimensionable, expansión máxima y minimización en burbuja."
        ),
        "Idiomas disponíveis: português, inglês e espanhol." to LocalizedText(
            en = "Available languages: Portuguese, English, and Spanish.",
            es = "Idiomas disponibles: portugués, inglés y español."
        ),
        "Lista de cálculos em formato vertical estilo bobina com opção de cópia completa e histórico contínuo." to LocalizedText(
            en = "Vertical tape-style calculation list with full copy support and continuous history.",
            es = "Lista de cálculos en formato vertical estilo cinta con copia completa e historial continuo."
        ),
        "Temas (incluindo AMOLED), personalização de cores por grupo, transparência dinâmica e atualização interna." to LocalizedText(
            en = "Themes (including AMOLED), per-group color customization, dynamic transparency, and in-app updates.",
            es = "Temas (incluido AMOLED), personalización de colores por grupo, transparencia dinámica y actualización interna."
        )
    )

    fun isAutoCheckEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_CHECK_ENABLED, true)
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_CHECK_ENABLED, enabled).apply()
    }

    fun shouldAutoCheck(context: Context): Boolean {
        if (!isAutoCheckEnabled(context)) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_AUTO_CHECK_MS, 0L)
        return (System.currentTimeMillis() - last) >= AUTO_CHECK_INTERVAL_MS
    }

    fun markAutoChecked(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_AUTO_CHECK_MS, System.currentTimeMillis()).apply()
    }

    fun loadCachedVersionHistory(
        context: Context,
        language: AppLanguage
    ): List<VersionHistoryEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_HISTORY_CACHE_PREFIX${language.code}", null)
        if (!raw.isNullOrBlank()) {
            val parsed = deserializeHistoryJson(raw)
            if (parsed.isNotEmpty()) return parsed
        }
        return defaultVersionHistory(language)
    }

    suspend fun fetchVersionHistory(
        context: Context,
        language: AppLanguage
    ): List<VersionHistoryEntry> = withContext(Dispatchers.IO) {
        val rawFileCandidates = when (language) {
            AppLanguage.PT -> listOf("$RAW_BASE_URL/CHANGELOG.md")
            AppLanguage.EN -> listOf("$RAW_BASE_URL/CHANGELOG_EN.md", "$RAW_BASE_URL/CHANGELOG.md")
            AppLanguage.ES -> listOf("$RAW_BASE_URL/CHANGELOG_ES.md", "$RAW_BASE_URL/CHANGELOG.md")
        }

        for ((index, candidateUrl) in rawFileCandidates.withIndex()) {
            val text = httpGetText(candidateUrl)
            if (!text.isNullOrBlank()) {
                val parsed = parseChangelogMarkdown(text)
                if (parsed.isNotEmpty()) {
                    val localized = if (language != AppLanguage.PT && index > 0) {
                        parsed.map { entry ->
                            entry.copy(notes = entry.notes.map { translateHistoryLine(it, language) })
                        }
                    } else {
                        parsed
                    }
                    saveCachedVersionHistory(context, language, localized)
                    return@withContext localized
                }
            }
        }

        val releasesArray = httpGetJsonArray(ALL_RELEASES_API)
        if (releasesArray != null && releasesArray.length() > 0) {
            val fromReleases = mutableListOf<VersionHistoryEntry>()
            for (i in 0 until releasesArray.length()) {
                val item = releasesArray.optJSONObject(i) ?: continue
                if (item.optBoolean("draft", false)) continue
                val tag = item.optString("tag_name", "").trim()
                    .ifBlank { item.optString("name", "").trim() }
                if (tag.isBlank()) continue
                val versionLabel = if (tag.startsWith("v", ignoreCase = true)) tag else "v$tag"
                val body = item.optString("body", "").trim()
                val notes = parseReleaseBodyNotes(body, language)
                if (notes.isNotEmpty()) {
                    fromReleases.add(VersionHistoryEntry(version = versionLabel, notes = notes))
                }
            }
            if (fromReleases.isNotEmpty()) {
                saveCachedVersionHistory(context, language, fromReleases)
                return@withContext fromReleases
            }
        }

        loadCachedVersionHistory(context, language)
    }

    private fun saveCachedVersionHistory(
        context: Context,
        language: AppLanguage,
        entries: List<VersionHistoryEntry>
    ) {
        try {
            val arr = JSONArray()
            entries.forEach { entry ->
                val obj = JSONObject()
                obj.put("version", entry.version)
                val notesArr = JSONArray()
                entry.notes.forEach { notesArr.put(it) }
                obj.put("notes", notesArr)
                arr.put(obj)
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("$KEY_HISTORY_CACHE_PREFIX${language.code}", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun deserializeHistoryJson(raw: String): List<VersionHistoryEntry> {
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<VersionHistoryEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val ver = obj.optString("version", "").trim()
                val notesArr = obj.optJSONArray("notes") ?: continue
                val notes = mutableListOf<String>()
                for (j in 0 until notesArr.length()) {
                    val line = notesArr.optString(j, "").trim()
                    if (line.isNotEmpty()) notes.add(line)
                }
                if (ver.isNotEmpty() && notes.isNotEmpty()) {
                    result.add(VersionHistoryEntry(version = ver, notes = notes))
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    internal fun parseChangelogMarkdown(markdown: String): List<VersionHistoryEntry> {
        val entries = mutableListOf<VersionHistoryEntry>()
        var currentVersion: String? = null
        val currentNotes = mutableListOf<String>()

        markdown.lines().forEach { rawLine ->
            val line = rawLine.trim()
            val match = versionHeaderRegex.matchEntire(line)
            if (match != null) {
                val prevVer = currentVersion
                if (prevVer != null && currentNotes.isNotEmpty()) {
                    entries.add(VersionHistoryEntry(version = prevVer, notes = currentNotes.toList()))
                }
                currentVersion = match.groupValues[1]
                currentNotes.clear()
            } else if (currentVersion != null && (line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• "))) {
                val cleaned = line.drop(2).trim()
                if (cleaned.isNotEmpty()) {
                    currentNotes.add(cleaned)
                }
            }
        }
        val lastVer = currentVersion
        if (lastVer != null && currentNotes.isNotEmpty()) {
            entries.add(VersionHistoryEntry(version = lastVer, notes = currentNotes.toList()))
        }
        return entries
    }

    private fun parseReleaseBodyNotes(body: String, language: AppLanguage): List<String> {
        if (body.isBlank()) return emptyList()
        val bullets = body.lines()
            .map { it.trim() }
            .filter { it.startsWith("- ") || it.startsWith("* ") || it.startsWith("• ") }
            .map { it.drop(2).trim() }
            .filter { it.isNotEmpty() }
        val lines = if (bullets.isNotEmpty()) {
            bullets
        } else {
            body.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(6)
        }
        return if (language == AppLanguage.PT) {
            lines
        } else {
            lines.map { translateHistoryLine(it, language) }
        }
    }

    private fun translateHistoryLine(line: String, language: AppLanguage): String {
        if (language == AppLanguage.PT) return line
        val exact = knownHistoryTranslations[line] ?: return line
        return when (language) {
            AppLanguage.EN -> exact.en
            AppLanguage.ES -> exact.es
            AppLanguage.PT -> line
        }
    }

    fun defaultVersionHistory(language: AppLanguage): List<VersionHistoryEntry> = when (language) {
        AppLanguage.PT -> listOf(
            VersionHistoryEntry(
                "v1.1",
                listOf(
                    "Correção da área útil em tela expandida para exibir integralmente os cantos e as teclas inferiores."
                )
            ),
            VersionHistoryEntry(
                "v1.0",
                listOf(
                    "Lançamento inicial do CalcFloat com janela flutuante redimensionável, expansão máxima e minimização em bolha.",
                    "Idiomas disponíveis: português, inglês e espanhol.",
                    "Lista de cálculos em formato vertical estilo bobina com opção de cópia completa e histórico contínuo.",
                    "Temas (incluindo AMOLED), personalização de cores por grupo, transparência dinâmica e atualização interna."
                )
            )
        )

        AppLanguage.EN -> listOf(
            VersionHistoryEntry(
                "v1.1",
                listOf(
                    "Fixed usable bounds in expanded mode so bottom corners and keys are fully visible."
                )
            ),
            VersionHistoryEntry(
                "v1.0",
                listOf(
                    "Initial release of CalcFloat with resizable floating window, maximum expand/restore, and bubble minimization.",
                    "Available languages: Portuguese, English, and Spanish.",
                    "Vertical tape-style calculation list with full copy support and continuous history.",
                    "Themes (including AMOLED), per-group color customization, dynamic transparency, and in-app updates."
                )
            )
        )

        AppLanguage.ES -> listOf(
            VersionHistoryEntry(
                "v1.1",
                listOf(
                    "Corrección del área útil en pantalla expandida para mostrar por completo las esquinas y teclas inferiores."
                )
            ),
            VersionHistoryEntry(
                "v1.0",
                listOf(
                    "Lanzamiento inicial de CalcFloat con ventana flotante redimensionable, expansión máxima y minimización en burbuja.",
                    "Idiomas disponibles: portugués, inglés y español.",
                    "Lista de cálculos en formato vertical estilo cinta con copia completa e historial continuo.",
                    "Temas (incluido AMOLED), personalización de colores por grupo, transparencia dinámica y actualización interna."
                )
            )
        )
    }

    suspend fun checkForUpdate(
        currentVersionName: String = BuildConfig.VERSION_NAME,
        language: AppLanguage = AppLanguage.PT
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val strings = AppLocalization.strings(language)
        try {
            val jsonObject = fetchLatestReleaseJson()
                ?: return@withContext UpdateCheckResult.UpToDate

            val tagName = jsonObject.optString("tag_name", "").trim()
            val cleanRemote = normalizeVersionString(
                tagName.ifBlank { jsonObject.optString("name", "") }
            )
            if (cleanRemote.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate
            }

            if (!isRemoteNewer(current = currentVersionName, remote = cleanRemote)) {
                return@withContext UpdateCheckResult.UpToDate
            }

            val releasePageUrl = jsonObject.optString(
                "html_url",
                "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
            )
            val releaseName = jsonObject.optString("name", "").trim()
                .ifBlank { "CalcFloat v$cleanRemote" }
            val notes = jsonObject.optString("body", "").trim()
            val apkUrl = extractApkDownloadUrl(jsonObject.optJSONArray("assets"))

            UpdateCheckResult.Available(
                UpdateInfo(
                    latestVersion = cleanRemote,
                    tagName = tagName.ifBlank { "v$cleanRemote" },
                    releaseName = releaseName,
                    notes = notes,
                    apkUrl = apkUrl,
                    releasePageUrl = releasePageUrl
                )
            )
        } catch (_: Exception) {
            UpdateCheckResult.Error(strings.updateCheckError)
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: UpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val downloadUrl = info.apkUrl?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(IllegalStateException("APK indisponível na release."))

        var connection: HttpURLConnection? = null
        var apkFile: File? = null
        try {
            var currentUrl = downloadUrl
            var redirects = 0
            while (redirects < 5) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 12000
                    readTimeout = 20000
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "CalcFloat-Android")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank()) {
                        return@withContext Result.failure(IllegalStateException("Redirecionamento inválido."))
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                } else {
                    connection = conn
                    break
                }
            }

            val activeConn = connection
                ?: return@withContext Result.failure(IllegalStateException("Falha ao conectar ao servidor."))

            if (activeConn.responseCode !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Erro HTTP ${activeConn.responseCode} ao baixar APK.")
                )
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val targetFile = File(updatesDir, "CalcFloat-v${info.latestVersion}.apk")
            apkFile = targetFile

            val totalBytes = activeConn.contentLengthLong
            var downloadedBytes = 0L
            var lastReported = -1

            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16384)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        if (totalBytes > 0L) {
                            val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                withContext(Dispatchers.Main) { onProgress(pct) }
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                runCatching { targetFile.delete() }
                return@withContext Result.failure(IllegalStateException("Arquivo APK vazio."))
            }

            Result.success(targetFile)
        } catch (e: Exception) {
            apkFile?.let { runCatching { it.delete() } }
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun installApk(
        context: Context,
        apkFile: File,
        language: AppLanguage = AppLanguage.PT
    ): ApkInstallResult = withContext(Dispatchers.IO) {
        val strings = AppLocalization.strings(language)
        if (!canRequestPackageInstalls(context)) {
            val opened = withContext(Dispatchers.Main) {
                requestInstallPermission(context)
            }
            return@withContext if (opened) {
                ApkInstallResult.PermissionRequired
            } else {
                ApkInstallResult.Error(strings.unknownSourcesPermissionRequired)
            }
        }

        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) {
            return@withContext ApkInstallResult.Error(strings.invalidUpdatePackageError)
        }

        when (validateUpdateApk(context, apkFile)) {
            ApkValidationStatus.Valid -> Unit
            ApkValidationStatus.InvalidPackage -> {
                runCatching { apkFile.delete() }
                return@withContext ApkInstallResult.Error(strings.invalidUpdatePackageError)
            }
            ApkValidationStatus.IncompatibleVersionOrSignature -> {
                runCatching { apkFile.delete() }
                return@withContext ApkInstallResult.Error(strings.updateConflictError)
            }
        }

        val packageInstaller = context.packageManager.packageInstaller
        runCatching {
            packageInstaller.mySessions.forEach { stale ->
                runCatching { packageInstaller.abandonSession(stale.sessionId) }
            }
        }

        val apkLength = apkFile.length()
        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        ).apply {
            setAppPackageName(context.packageName)
            setSize(apkLength)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setPackageSource(PackageInstaller.PACKAGE_SOURCE_OTHER)
            }
        }

        var sessionId = -1
        var session: PackageInstaller.Session? = null
        var committed = false

        try {
            sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            session.openWrite("calcfloat_update.apk", 0L, apkLength).use { out ->
                apkFile.inputStream().use { input ->
                    val buffer = ByteArray(16384)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                    }
                }
                session.fsync(out)
            }

            val callbackIntent = Intent(context, UpdateInstallReceiver::class.java).apply {
                action = UpdateInstallReceiver.ACTION_INSTALL_RESULT
                putExtra(UpdateInstallReceiver.EXTRA_SESSION_ID, sessionId)
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val statusPendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                pendingFlags
            )

            session.commit(statusPendingIntent.intentSender)
            committed = true
            ApkInstallResult.Started
        } catch (_: SecurityException) {
            ApkInstallResult.Error(strings.unknownSourcesPermissionRequired)
        } catch (_: Exception) {
            ApkInstallResult.Error(strings.installerOpenError)
        } finally {
            if (!committed) {
                runCatching { session?.abandon() }
                if (sessionId >= 0) {
                    runCatching { packageInstaller.abandonSession(sessionId) }
                }
            }
            runCatching { session?.close() }
        }
    }

    private enum class ApkValidationStatus {
        Valid,
        InvalidPackage,
        IncompatibleVersionOrSignature
    }

    private fun validateUpdateApk(context: Context, apkFile: File): ApkValidationStatus {
        return try {
            val pm = context.packageManager
            val archiveInfo = loadArchivePackageInfo(pm, apkFile.absolutePath)
                ?: return ApkValidationStatus.InvalidPackage

            if (archiveInfo.packageName != context.packageName) {
                return ApkValidationStatus.InvalidPackage
            }

            val installedInfo = loadInstalledPackageInfo(pm, context.packageName)
            if (installedInfo != null) {
                val archiveCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
                val installedCode = PackageInfoCompat.getLongVersionCode(installedInfo)
                if (archiveCode < installedCode) {
                    return ApkValidationStatus.IncompatibleVersionOrSignature
                }

                val installedDigests = extractSigningSha256Digests(installedInfo)
                val archiveDigests = extractSigningSha256Digests(archiveInfo)
                if (installedDigests.isNotEmpty() &&
                    archiveDigests.isNotEmpty() &&
                    installedDigests.intersect(archiveDigests).isEmpty()
                ) {
                    return ApkValidationStatus.IncompatibleVersionOrSignature
                }
            }

            ApkValidationStatus.Valid
        } catch (_: Exception) {
            ApkValidationStatus.InvalidPackage
        }
    }

    private fun loadArchivePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(
                apkPath,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
            ) ?: pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(0L))
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
                ?: pm.getPackageArchiveInfo(apkPath, 0)
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
                ?: pm.getPackageArchiveInfo(apkPath, 0)
        }
    }

    private fun loadInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractSigningSha256Digests(info: PackageInfo): Set<String> {
        val rawSignatures: List<ByteArray> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            val certs = when {
                signingInfo == null -> null
                signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                else -> signingInfo.signingCertificateHistory
            }
            certs?.map { it.toByteArray() } ?: emptyList()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.map { it.toByteArray() } ?: emptyList()
        }

        if (rawSignatures.isEmpty()) return emptySet()

        val md = MessageDigest.getInstance("SHA-256")
        return rawSignatures.map { bytes ->
            md.digest(bytes).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun fetchLatestReleaseJson(): JSONObject? {
        val latestResponse = httpGetJsonObject(LATEST_RELEASE_API)
        if (latestResponse != null) return latestResponse

        val listResponse = httpGetJsonArray(ALL_RELEASES_API)
        if (listResponse != null && listResponse.length() > 0) {
            for (i in 0 until listResponse.length()) {
                val item = listResponse.optJSONObject(i) ?: continue
                val isDraft = item.optBoolean("draft", false)
                if (!isDraft) return item
            }
        }
        return null
    }

    private fun httpGetText(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "CalcFloat-Android")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetJsonObject(urlString: String): JSONObject? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "CalcFloat-Android")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetJsonArray(urlString: String): JSONArray? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "CalcFloat-Android")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONArray(body)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun extractApkDownloadUrl(assets: JSONArray?): String? {
        if (assets == null) return null
        var fallbackUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").lowercase()
            val url = asset.optString("browser_download_url", "")
            if (!name.endsWith(".apk") || url.isBlank()) continue
            if (name.contains("unsigned")) continue
            if (name.startsWith("calcfloat")) {
                return url
            }
            if (fallbackUrl == null) {
                fallbackUrl = url
            }
        }
        return fallbackUrl
    }

    internal fun normalizeVersionString(raw: String): String {
        val trimmed = raw.trim()
        val withoutPrefix = if (trimmed.startsWith("v", ignoreCase = true)) {
            trimmed.drop(1)
        } else {
            trimmed
        }
        return withoutPrefix.substringBefore("-").substringBefore("+").trim()
    }

    internal fun isRemoteNewer(current: String, remote: String): Boolean {
        val curParts = parseVersionParts(normalizeVersionString(current))
        val remParts = parseVersionParts(normalizeVersionString(remote))
        if (curParts.isEmpty() || remParts.isEmpty()) return false

        val maxLen = maxOf(curParts.size, remParts.size)
        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0 }
            val r = remParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        return version.split(".")
            .mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
    }
}
