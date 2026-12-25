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
    private const val MAX_APK_SIZE_BYTES = 100L * 1024L * 1024L
    private const val MAX_TEXT_RESPONSE_BYTES = 2 * 1024 * 1024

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

    internal fun sanitizeVersionForFilename(version: String): String {
        val cleaned = version.trim().replace(Regex("""[^0-9A-Za-z._-]"""), "_")
            .replace("..", "_")
            .trim('.', '_')
        return cleaned.ifBlank { "update" }
    }

    internal fun isHttpsUrl(urlString: String): Boolean {
        return try {
            val parsed = URL(urlString)
            parsed.protocol.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    internal fun isTrustedGitHubUrl(urlString: String): Boolean {
        return try {
            val parsed = URL(urlString)
            if (!parsed.protocol.equals("https", ignoreCase = true)) return false
            val host = parsed.host.lowercase()
            host == "github.com" ||
                host == "api.github.com" ||
                host == "raw.githubusercontent.com" ||
                host.endsWith(".githubusercontent.com")
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveSafeApkFile(context: Context, version: String): File? {
        return try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val safeVersion = sanitizeVersionForFilename(version)
            val candidate = File(updatesDir, "CalcFloat-v$safeVersion.apk")
            val dirCanonical = updatesDir.canonicalPath
            val fileCanonical = candidate.canonicalPath
            if (fileCanonical.startsWith(dirCanonical + File.separator)) {
                candidate
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun findCachedValidApk(context: Context, info: UpdateInfo): File? {
        val candidate = resolveSafeApkFile(context, info.latestVersion) ?: return null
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
                "v1.4",
                listOf(
                    "Adicionada a seção \"Conheça meus outros apps\" na tela Sobre com ícones oficiais, descrições e links diretos para download."
                )
            ),
            VersionHistoryEntry(
                "v1.3",
                listOf(
                    "Reforço de segurança no atualizador interno: exigência estrita de HTTPS, validação fechada de assinatura do APK, proteção contra redirecionamento inseguro e limite de tamanho no download.",
                    "Correção na verificação de atualizações sem internet para informar corretamente falhas de conexão.",
                    "Melhorias de estabilidade na janela flutuante, no motor de cálculo com números extremos e na abertura de permissões."
                )
            ),
            VersionHistoryEntry(
                "v1.2",
                listOf(
                    "Adicionada abertura direta da calculadora flutuante ao tocar no ícone do CalcFloat na tela de aplicativos (além do bloco nas Configurações Rápidas).",
                    "Novo ícone oficial realista da calculadora com anéis estilo Saturno aplicado tanto na tela de aplicativos quanto na tela Sobre."
                )
            ),
            VersionHistoryEntry(
                "v1.1",
                listOf(
                    "Adicionada a tela \"Apoiar o projeto\" no menu com opções de contribuição via Pix (com cópia rápida da chave) e Mercado Pago.",
                    "Adicionada a área inferior \"Fechar\" ao arrastar o ícone minimizado para encerrar o aplicativo diretamente.",
                    "Corrigida a área da alça de redimensionamento no canto inferior direito para não interferir no toque da tecla \"=\" em tamanhos pequenos."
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
                "v1.4",
                listOf(
                    "Added the \"Explore my other apps\" section on the About screen with official icons, descriptions, and direct download links."
                )
            ),
            VersionHistoryEntry(
                "v1.3",
                listOf(
                    "Hardened in-app updater security: strict HTTPS enforcement, fail-closed APK signature verification, safe redirect/filename validation, and download size limits.",
                    "Fixed offline update checks so connection errors are accurately reported instead of showing up-to-date.",
                    "Improved stability in the floating window lifecycle, extreme-number calculation handling, and permission settings fallback."
                )
            ),
            VersionHistoryEntry(
                "v1.2",
                listOf(
                    "Added direct launch of the floating calculator when tapping the CalcFloat app icon on the home screen/app drawer (in addition to the Quick Settings Tile).",
                    "Applied the new realistic Saturn-ring calculator icon to both the app launcher and the About screen."
                )
            ),
            VersionHistoryEntry(
                "v1.1",
                listOf(
                    "Added the \"Support the project\" screen in the menu with Pix (quick key copy) and Mercado Pago contribution options.",
                    "Added a bottom \"Close\" target when dragging the minimized bubble to close the app directly.",
                    "Fixed the bottom-right resize handle area so it no longer overlaps the \"=\" key at small window sizes."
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
                "v1.4",
                listOf(
                    "Añadida la sección \"Conoce mis otras apps\" en la pantalla Acerca de con iconos oficiales, descripciones y enlaces directos de descarga."
                )
            ),
            VersionHistoryEntry(
                "v1.3",
                listOf(
                    "Refuerzo de seguridad en el actualizador interno: HTTPS estricto, verificación cerrada de firma del APK, validación segura de redirecciones/archivos y límite de tamaño de descarga.",
                    "Corregida la verificación de actualizaciones sin conexión para informar correctamente los errores de red.",
                    "Mejoras de estabilidad en la ventana flotante, en el motor de cálculo con números extremos y en la apertura de permisos."
                )
            ),
            VersionHistoryEntry(
                "v1.2",
                listOf(
                    "Añadida la apertura directa de la calculadora flotante al tocar el icono de CalcFloat en la pantalla de aplicaciones (además del mosaico en Ajustes Rápidos).",
                    "Aplicado el nuevo icono oficial realista de la calculadora con anillos estilo Saturno tanto en la pantalla de aplicaciones como en la pantalla Acerca de."
                )
            ),
            VersionHistoryEntry(
                "v1.1",
                listOf(
                    "Añadida la pantalla \"Apoyar el proyecto\" en el menú con opciones de contribución por Pix (copia rápida de clave) y Mercado Pago.",
                    "Añadida el área inferior \"Cerrar\" al arrastrar el icono minimizado para cerrar la aplicación directamente.",
                    "Corregida el área del tirador de redimensionamiento en la esquina inferior derecha para no interferir con la tecla \"=\" en tamaños pequeños."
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
            val jsonObject = when (val fetch = fetchLatestReleaseJson()) {
                is ReleaseFetchResult.Found -> fetch.json
                is ReleaseFetchResult.NoRelease -> return@withContext UpdateCheckResult.UpToDate
                is ReleaseFetchResult.NetworkError -> return@withContext UpdateCheckResult.Error(strings.updateCheckError)
            }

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

        if (!isTrustedGitHubUrl(downloadUrl)) {
            return@withContext Result.failure(IllegalStateException("Origem de download não confiável."))
        }

        var connection: HttpURLConnection? = null
        var apkFile: File? = null
        try {
            var currentUrl = downloadUrl
            var redirects = 0
            while (redirects < 5) {
                if (!isHttpsUrl(currentUrl)) {
                    return@withContext Result.failure(IllegalStateException("Conexão segura HTTPS obrigatória."))
                }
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
                    val resolvedUrl = URL(URL(currentUrl), location).toString()
                    if (!isHttpsUrl(resolvedUrl)) {
                        return@withContext Result.failure(IllegalStateException("Redirecionamento inseguro bloqueado."))
                    }
                    currentUrl = resolvedUrl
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

            val totalBytes = activeConn.contentLengthLong
            if (totalBytes > MAX_APK_SIZE_BYTES) {
                return@withContext Result.failure(IllegalStateException("Arquivo APK excede o tamanho permitido."))
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }
            val targetFile = resolveSafeApkFile(context, info.latestVersion)
                ?: return@withContext Result.failure(IllegalStateException("Nome de arquivo de atualização inválido."))
            apkFile = targetFile

            var downloadedBytes = 0L
            var lastReported = -1

            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16384)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        downloadedBytes += read
                        if (downloadedBytes > MAX_APK_SIZE_BYTES) {
                            throw IllegalStateException("Arquivo APK excede o tamanho permitido.")
                        }
                        output.write(buffer, 0, read)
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

    private sealed interface ReleaseFetchResult {
        data class Found(val json: JSONObject) : ReleaseFetchResult
        data object NoRelease : ReleaseFetchResult
        data object NetworkError : ReleaseFetchResult
    }

    private sealed interface HttpResponseResult {
        data class Success(val body: String) : HttpResponseResult
        data object NotFound : HttpResponseResult
        data object Failure : HttpResponseResult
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
                    (archiveDigests.isEmpty() || installedDigests.intersect(archiveDigests).isEmpty())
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
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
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

    private fun fetchLatestReleaseJson(): ReleaseFetchResult {
        when (val latestRes = httpGet(LATEST_RELEASE_API, acceptHeader = "application/vnd.github+json")) {
            is HttpResponseResult.Success -> {
                val parsed = runCatching { JSONObject(latestRes.body) }.getOrNull()
                if (parsed != null) return ReleaseFetchResult.Found(parsed)
            }
            is HttpResponseResult.NotFound -> Unit
            is HttpResponseResult.Failure -> return ReleaseFetchResult.NetworkError
        }

        return when (val listRes = httpGet(ALL_RELEASES_API, acceptHeader = "application/vnd.github+json")) {
            is HttpResponseResult.Success -> {
                val list = runCatching { JSONArray(listRes.body) }.getOrNull()
                    ?: return ReleaseFetchResult.NetworkError
                for (i in 0 until list.length()) {
                    val item = list.optJSONObject(i) ?: continue
                    val isDraft = item.optBoolean("draft", false)
                    if (!isDraft) return ReleaseFetchResult.Found(item)
                }
                ReleaseFetchResult.NoRelease
            }
            is HttpResponseResult.NotFound -> ReleaseFetchResult.NoRelease
            is HttpResponseResult.Failure -> ReleaseFetchResult.NetworkError
        }
    }

    private fun httpGet(urlString: String, acceptHeader: String? = null): HttpResponseResult {
        if (!isHttpsUrl(urlString)) return HttpResponseResult.Failure
        val conn = try {
            (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                if (acceptHeader != null) {
                    setRequestProperty("Accept", acceptHeader)
                }
                setRequestProperty("User-Agent", "CalcFloat-Android")
            }
        } catch (_: Exception) {
            return HttpResponseResult.Failure
        }
        return try {
            val code = conn.responseCode
            when {
                code == HttpURLConnection.HTTP_NOT_FOUND -> HttpResponseResult.NotFound
                code in 200..299 -> {
                    val text = readBoundedText(conn, MAX_TEXT_RESPONSE_BYTES)
                        ?: return HttpResponseResult.Failure
                    HttpResponseResult.Success(text)
                }
                else -> HttpResponseResult.Failure
            }
        } catch (_: Exception) {
            HttpResponseResult.Failure
        } finally {
            conn.disconnect()
        }
    }

    private fun readBoundedText(conn: HttpURLConnection, maxBytes: Int): String? {
        if (conn.contentLengthLong > maxBytes.toLong()) return null
        val out = java.io.ByteArrayOutputStream()
        conn.inputStream.use { input ->
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) return null
                out.write(buffer, 0, read)
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun httpGetText(urlString: String): String? {
        return when (val res = httpGet(urlString)) {
            is HttpResponseResult.Success -> res.body
            else -> null
        }
    }

    private fun httpGetJsonArray(urlString: String): JSONArray? {
        return when (val res = httpGet(urlString, acceptHeader = "application/vnd.github+json")) {
            is HttpResponseResult.Success -> runCatching { JSONArray(res.body) }.getOrNull()
            else -> null
        }
    }

    private fun extractApkDownloadUrl(assets: JSONArray?): String? {
        if (assets == null) return null
        var fallbackUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").lowercase()
            val url = asset.optString("browser_download_url", "")
            if (!name.endsWith(".apk") || url.isBlank() || !isTrustedGitHubUrl(url)) continue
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
