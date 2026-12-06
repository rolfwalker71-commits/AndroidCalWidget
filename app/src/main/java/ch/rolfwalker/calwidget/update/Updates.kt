package ch.rolfwalker.calwidget.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import ch.rolfwalker.calwidget.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

/** A published version of the app. */
data class Release(val name: String, val code: Long, val url: String, val size: Long)

@Serializable
private data class GithubAsset(val name: String, val browser_download_url: String, val size: Long = 0)

@Serializable
private data class GithubRelease(val assets: List<GithubAsset> = emptyList())

private val lenient = Json { ignoreUnknownKeys = true }

/** The APK is called CalWidget-<version>-<build>.apk. */
private val apkName = Regex("""CalWidget-([0-9.]+)-(\d+)\.apk""")

/** Reads GitHub's description of a release; null if it carries no app. */
fun parseRelease(json: String): Release? = lenient.decodeFromString<GithubRelease>(json).assets.firstNotNullOfOrNull { asset ->
    val match = apkName.matchEntire(asset.name) ?: return@firstNotNullOfOrNull null
    if (!asset.browser_download_url.startsWith("https://github.com/")) return@firstNotNullOfOrNull null
    val code = match.groupValues[2].toLongOrNull() ?: return@firstNotNullOfOrNull null
    Release(match.groupValues[1], code, asset.browser_download_url, asset.size)
}

/** Updates straight from the releases on GitHub. Android only installs them if they carry the same signature. */
object Updates {
    private const val LATEST = "https://api.github.com/repos/rolfwalker71-commits/AndroidCalWidget/releases/latest"
    private val client = OkHttpClient()

    /** The newest release if it is newer than this app, otherwise null. Throws without a connection. */
    suspend fun newer(): Release? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(LATEST).header("Accept", "application/vnd.github+json").build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return@use null // no release yet, or the repository is private
            if (!response.isSuccessful) throw IOException("GitHub antwortet mit ${response.code}")
            parseRelease(response.body.string())?.takeIf { it.code > BuildConfig.VERSION_CODE }
        }
    }

    /** Loads the APK into the cache; [progress] counts from 0 to 1. */
    suspend fun download(context: Context, release: Release, progress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "updates").apply { mkdirs() }
        folder.listFiles()?.forEach { it.delete() }
        val file = File(folder, "calwidget-${release.code}.apk")
        client.newCall(Request.Builder().url(release.url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Laden fehlgeschlagen (${response.code})")
            response.body.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (release.size > 0) progress((done.toFloat() / release.size).coerceAtMost(1f))
                    }
                    if (release.size > 0 && done != release.size) throw IOException("Die Datei kam unvollständig an")
                }
            }
        }
        // Not somebody else's app, and not an older version.
        val info = context.packageManager.getPackageArchiveInfo(file.path, 0)
        if (info?.packageName != context.packageName || info.longVersionCode <= BuildConfig.VERSION_CODE) {
            file.delete()
            throw IOException("Die geladene Datei ist keine neuere CalWidget-App")
        }
        file
    }

    fun mayInstall(context: Context) = context.packageManager.canRequestPackageInstalls()

    /** The Android page on which this app is allowed to install updates. */
    fun allowInstall(context: Context) = context.startActivity(
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
    )

    /** Hands the file to Android, which asks the person before installing. */
    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
