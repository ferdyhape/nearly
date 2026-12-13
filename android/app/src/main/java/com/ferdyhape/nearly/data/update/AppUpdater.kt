package com.ferdyhape.nearly.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.ferdyhape.nearly.BuildConfig
import com.ferdyhape.nearly.data.network.AppReleaseDto
import com.ferdyhape.nearly.data.network.UpdateApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data object UpToDate : UpdateState

    data object Failed : UpdateState

    data class Available(
        val release: AppReleaseDto,
    ) : UpdateState

    data object Downloading : UpdateState

    data class Ready(
        val apk: File,
    ) : UpdateState
}

/** Whether [release] is newer than the installed build. */
fun isNewer(
    release: AppReleaseDto,
    installedCode: Int,
): Boolean = release.versionCode > installedCode

/** A downloaded file is only installed when its SHA-256 matches the published one. */
fun sha256Matches(
    file: File,
    expected: String,
): Boolean {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }.equals(expected, ignoreCase = true)
}

private const val BUFFER_SIZE = 8192
private const val HTTP_NOT_FOUND = 404

/**
 * Self-update (spec Decision #61): one cheap check when the app opens or the
 * user taps the button, never polling. The APK comes over HTTPS from the URL
 * the server publishes, is checked against its SHA-256, and is handed to the
 * system installer, which also requires the same signing key.
 */
@Singleton
class AppUpdater
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val api: UpdateApi,
    ) {
        // Separate client: the device token must never go to the download host.
        private val downloader = OkHttpClient.Builder().followSslRedirects(false).build()

        private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
        val state: StateFlow<UpdateState> = _state.asStateFlow()

        private val _dialog = MutableStateFlow(false)

        /** True while the update dialog should be on screen; the user can always dismiss it. */
        val dialog: StateFlow<Boolean> = _dialog.asStateFlow()

        private var checkedOnOpen = false

        /** Called on every start of the main screen; only the first call per process checks. */
        suspend fun checkOnOpen() {
            if (checkedOnOpen) return
            checkedOnOpen = true
            check()
        }

        suspend fun check() {
            if (_state.value is UpdateState.Checking || _state.value is UpdateState.Downloading) return
            _state.value = UpdateState.Checking
            val response = runCatching { api.version() }.getOrNull()
            val release = response?.body()
            _state.value =
                when {
                    response == null -> UpdateState.Failed
                    response.code() == HTTP_NOT_FOUND -> UpdateState.UpToDate
                    !response.isSuccessful || release == null -> UpdateState.Failed
                    isNewer(release, BuildConfig.VERSION_CODE) -> UpdateState.Available(release)
                    else -> UpdateState.UpToDate
                }
            if (_state.value is UpdateState.Available) _dialog.value = true
        }

        fun showDialog() {
            _dialog.value = true
        }

        fun dismissDialog() {
            _dialog.value = false
        }

        suspend fun download(release: AppReleaseDto) {
            _state.value = UpdateState.Downloading
            val file = withContext(Dispatchers.IO) { runCatching { fetch(release) }.getOrNull() }
            _state.value = if (file != null) UpdateState.Ready(file) else UpdateState.Failed
        }

        private fun fetch(release: AppReleaseDto): File? {
            if (!release.apkUrl.startsWith("https://")) return null
            val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val target = File(dir, "nearly-${release.version}.apk")
            downloader.newCall(Request.Builder().url(release.apkUrl).build()).execute().use { response ->
                if (!response.isSuccessful) return null
                target.outputStream().use { out -> response.body.byteStream().copyTo(out) }
            }
            if (!sha256Matches(target, release.sha256)) {
                target.delete()
                return null
            }
            return target
        }

        /** The system installer intent, or the "install unknown apps" screen first when it is not allowed yet. */
        fun installIntent(apk: File): Intent {
            if (!context.packageManager.canRequestPackageInstalls()) {
                return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
            return Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, APK_MIME)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        private companion object {
            const val UPDATE_DIR = "updates"
            const val APK_MIME = "application/vnd.android.package-archive"
        }
    }
