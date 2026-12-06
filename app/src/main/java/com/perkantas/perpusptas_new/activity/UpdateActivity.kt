package com.perkantas.perpusptas_new.activity

import android.content.Intent
import android.net.Uri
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
import java.util.concurrent.TimeUnit

class UpdateActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUpdateBinding
    private var forceUpdate = false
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
        val versionName = intent.getStringExtra(EXTRA_VERSION_NAME).orEmpty()
        val changelog = intent.getStringExtra(EXTRA_CHANGELOG)

        binding.tvVersion.text = "Versi $versionName"
        binding.tvChangelog.text = if (changelog.isNullOrBlank()) "" else "Yang baru:\n$changelog"
        binding.btnLater.visibility = if (forceUpdate) View.GONE else View.VISIBLE

        binding.btnUpdate.setOnClickListener {
            val apk = downloadedApk
            if (apk != null && apk.exists()) installApk(apk) else startDownload()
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

    override fun onResume() {
        super.onResume()
        // Returning from "Install unknown apps" settings -> continue installing
        val apk = downloadedApk
        if (awaitingPermission && apk != null && apk.exists() && packageManager.canRequestPackageInstalls()) {
            awaitingPermission = false
            installApk(apk)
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
        binding.progressBar.progress = 0
        binding.tvStatus.visibility = View.VISIBLE
        binding.tvStatus.text = "Mengunduh... 0%"

        Thread {
            val result = runCatching { download() }
            runOnUiThread {
                downloading = false
                if (cancelled) return@runOnUiThread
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

    private fun download(): File {
        // Reuse shared connection pool without body logging so large APK downloads aren't buffered in logs.
        val client = OkHttpClient.Builder()
            .connectionPool(ApiClient.getOkHttpClient(applicationContext).connectionPool)
            .addInterceptor(AuthInterceptor(applicationContext))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()

        val request = Request.Builder()
            .url(Constants.BASE_URL + Constants.APP_VERSION_DOWNLOAD_URL)
            .build()

        val dir = File(cacheDir, "updates").apply {
            deleteRecursively()
            mkdirs()
        }
        val target = File(dir, "perpusptas-update.apk")

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw RuntimeException("Gagal mengunduh (kode ${response.code})")
            }
            val body = response.body ?: throw RuntimeException("Respons kosong dari server")
            val total = body.contentLength()

            body.byteStream().use { input ->
                target.outputStream().use { output ->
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
                }
            }
            if (total > 0 && target.length() != total) {
                throw RuntimeException("File unduhan tidak lengkap, coba lagi")
            }
        }
        return target
    }

    private fun installApk(file: File) {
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
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(intent)
    }

    companion object {
        const val EXTRA_VERSION_NAME = "extra_version_name"
        const val EXTRA_CHANGELOG = "extra_changelog"
        const val EXTRA_FORCE_UPDATE = "extra_force_update"
    }
}
