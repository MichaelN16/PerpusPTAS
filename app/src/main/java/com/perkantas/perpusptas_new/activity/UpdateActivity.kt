package com.perkantas.perpusptas_new.activity

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.perkantas.perpusptas_new.Constants
import com.perkantas.perpusptas_new.auth.AuthInterceptor
import com.perkantas.perpusptas_new.databinding.ActivityUpdateBinding
import com.perkantas.perpusptas_new.retrofit.ApiClient
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

class UpdateActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUpdateBinding
    private var forceUpdate = false
    private var customDownloadUrl: String? = null
    private var downloadedApk: File? = null
    private var awaitingPermission = false

    @Volatile
    private var downloading = false

    @Volatile
    private var cancelled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        forceUpdate = intent.getBooleanExtra(EXTRA_FORCE_UPDATE, false)
        customDownloadUrl = intent.getStringExtra(EXTRA_DOWNLOAD_URL)
        val versionName = intent.getStringExtra(EXTRA_VERSION_NAME).orEmpty()
        val changelog = intent.getStringExtra(EXTRA_CHANGELOG)

        if (savedInstanceState != null) {
            awaitingPermission = savedInstanceState.getBoolean(STATE_AWAITING_PERMISSION, false)
            savedInstanceState.getString(STATE_DOWNLOADED_APK_PATH)?.let { path ->
                val restoredFile = File(path)
                if (isValidApkFile(restoredFile)) {
                    downloadedApk = restoredFile
                    binding.btnUpdate.text = "Install Sekarang"
                }
            }
        }

        binding.tvVersion.text = "Versi $versionName"
        binding.tvChangelog.text = if (changelog.isNullOrBlank()) "" else "Yang baru:\n$changelog"
        binding.btnLater.visibility = if (forceUpdate) View.GONE else View.VISIBLE

        binding.btnUpdate.setOnClickListener {
            val apk = downloadedApk
            if (apk != null && isValidApkFile(apk)) {
                installApk(apk)
            } else {
                downloadedApk = null
                startDownload()
            }
        }
        binding.btnLater.setOnClickListener { finish() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (forceUpdate) {
                    Toast.makeText(
                        this@UpdateActivity,
                        "Anda harus memperbarui aplikasi untuk melanjutkan",
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (!downloading) {
                    finish()
                }
            }
        })
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_AWAITING_PERMISSION, awaitingPermission)
        outState.putString(STATE_DOWNLOADED_APK_PATH, downloadedApk?.absolutePath)
    }

    override fun onResume() {
        super.onResume()
        // Returning from "Install unknown apps" settings -> continue installing
        val apk = downloadedApk
        if (awaitingPermission && packageManager.canRequestPackageInstalls()) {
            awaitingPermission = false
            if (apk != null && isValidApkFile(apk)) {
                installApk(apk)
            } else {
                downloadedApk = null
                startDownload()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelled = true
    }

    private fun startDownload() {
        if (downloading) return
        downloading = true
        cancelled = false

        binding.btnUpdate.isEnabled = false
        binding.btnLater.isEnabled = false
        binding.progressBar.visibility = View.VISIBLE
        binding.progressBar.isIndeterminate = false
        binding.progressBar.progress = 0
        binding.tvStatus.visibility = View.VISIBLE
        binding.tvStatus.text = "Mengunduh... 0%"

        Thread {
            val result = runCatching { download() }
            runOnUiThread {
                downloading = false
                if (cancelled) return@runOnUiThread
                binding.progressBar.isIndeterminate = false
                result.onSuccess { file ->
                    downloadedApk = file
                    binding.progressBar.progress = 100
                    binding.tvStatus.text = "Unduhan selesai"
                    binding.btnUpdate.isEnabled = true
                    binding.btnUpdate.text = "Install Sekarang"
                    binding.btnLater.isEnabled = true
                    installApk(file)
                }.onFailure { e ->
                    binding.progressBar.visibility = View.GONE
                    binding.tvStatus.text = e.message ?: "Gagal mengunduh pembaruan"
                    binding.btnUpdate.isEnabled = true
                    binding.btnUpdate.text = "Coba Lagi"
                    binding.btnLater.isEnabled = true
                }
            }
        }.start()
    }

    private fun resolveDownloadUrl(): String {
        val candidate = customDownloadUrl?.trim().orEmpty()
        if (candidate.isNotEmpty()) {
            if (candidate.startsWith("https://", ignoreCase = true)) {
                return candidate
            }
            if (candidate.startsWith("/")) {
                return Constants.BASE_URL + candidate
            }
        }
        return Constants.BASE_URL + Constants.APP_VERSION_DOWNLOAD_URL
    }

    private fun download(): File {
        // Reuse shared connection pool without body logging so large APK downloads aren't buffered in logs.
        val client = OkHttpClient.Builder()
            .connectionPool(ApiClient.getOkHttpClient(applicationContext).connectionPool)
            .addInterceptor(AuthInterceptor(applicationContext))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url(resolveDownloadUrl())
            .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
            .build()

        // Clean legacy cache updates folder if present and store in filesDir so OS won't purge during Settings switch
        File(cacheDir, "updates").deleteRecursively()
        val dir = File(filesDir, "updates").apply {
            deleteRecursively()
            mkdirs()
        }
        val partFile = File(dir, "perpusptas-update.apk.part")
        val target = File(dir, "perpusptas-update.apk")

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw RuntimeException("Gagal mengunduh pembaruan (kode ${response.code})")
            }

            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (contentType.contains("text/html") || contentType.contains("application/json")) {
                throw RuntimeException("File pembaruan tidak valid dari server. Silakan masuk ulang atau coba lagi.")
            }

            val body = response.body ?: throw RuntimeException("Respons kosong dari server")
            val total = body.contentLength()
            if (total <= 0L) {
                runOnUiThread {
                    binding.progressBar.isIndeterminate = true
                    binding.tvStatus.text = "Mengunduh pembaruan..."
                }
            }

            body.byteStream().use { input ->
                partFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    var done = 0L
                    var lastPercent = -1
                    while (input.read(buffer).also { read = it } != -1) {
                        if (cancelled) throw RuntimeException("Dibatalkan")
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) {
                            val percent = (done * 100 / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                runOnUiThread {
                                    binding.progressBar.progress = percent
                                    binding.tvStatus.text = "Mengunduh... $percent%"
                                }
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (partFile.length() <= 0L || (total > 0 && partFile.length() != total)) {
                partFile.delete()
                throw RuntimeException("File unduhan tidak lengkap, silakan coba lagi")
            }
        }

        if (!hasZipMagicBytes(partFile)) {
            partFile.delete()
            throw RuntimeException("File unduhan bukan paket APK yang valid, silakan coba lagi")
        }

        if (!partFile.renameTo(target)) {
            partFile.copyTo(target, overwrite = true)
            partFile.delete()
        }

        if (!isValidApkFile(target)) {
            target.delete()
            throw RuntimeException("Paket APK rusak atau tidak kompatibel, silakan unduh ulang")
        }

        return target
    }

    private fun hasZipMagicBytes(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return try {
            RandomAccessFile(file, "r").use { raf ->
                raf.readByte() == 0x50.toByte() &&
                    raf.readByte() == 0x4B.toByte() &&
                    raf.readByte() == 0x03.toByte() &&
                    raf.readByte() == 0x04.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!hasZipMagicBytes(file)) return false
        return try {
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            }
            archiveInfo != null && archiveInfo.packageName == packageName
        } catch (_: Exception) {
            false
        }
    }

    private fun installApk(file: File) {
        if (!isValidApkFile(file)) {
            file.delete()
            downloadedApk = null
            Toast.makeText(
                this,
                "File pembaruan tidak valid, mengunduh ulang...",
                Toast.LENGTH_SHORT
            ).show()
            startDownload()
            return
        }

        if (!packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                this,
                "Izinkan aplikasi ini untuk memasang aplikasi, lalu kembali",
                Toast.LENGTH_LONG
            ).show()
            awaitingPermission = true
            startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            )
            return
        }

        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                this,
                "Tidak dapat membuka pemasang paket di perangkat ini",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        const val EXTRA_VERSION_NAME = "extra_version_name"
        const val EXTRA_CHANGELOG = "extra_changelog"
        const val EXTRA_FORCE_UPDATE = "extra_force_update"
        const val EXTRA_DOWNLOAD_URL = "extra_download_url"

        private const val STATE_AWAITING_PERMISSION = "state_awaiting_permission"
        private const val STATE_DOWNLOADED_APK_PATH = "state_downloaded_apk_path"
    }
}
