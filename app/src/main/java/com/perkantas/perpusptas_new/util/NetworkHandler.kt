package com.perkantas.perpusptas_new.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class NetworkHandler(context: Context) {
    private val appContext = context.applicationContext
    companion object {
        private const val TOAST_DEBOUNCE_TIME = 2000L // 2 seconds
        private var lastToastTime = 0L
        private var lastToastMessage: String? = null
    }

    fun hasNetworkConnection(): Boolean {
        val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
            else -> false
        }
    }

    fun <T : Any> handleResponse(
        response: Response<T>?,
        onSuccess: (T) -> Unit,
        onError: (String) -> Unit
    ) {
        when {
            response == null -> {
                onError("Tidak ada respons dari server")
            }
            response.isSuccessful -> {
                val body = response.body()
                if (body != null) {
                    // Check if the response has a statusCode field (using reflection to handle different response types)
                    val bodyClass = body::class.java
                    val statusCodeField = bodyClass.declaredFields.find { it.name == "statusCode" }
                    if (statusCodeField != null) {
                        statusCodeField.isAccessible = true
                        val statusCode = statusCodeField.get(body)
                        if (statusCode is Boolean && statusCode) {
                            onSuccess(body)
                        } else {
                            onError("Permintaan gagal. Silakan coba lagi.")
                        }
                    } else {
                        // For responses without statusCode field, we treat non-null body as success
                        onSuccess(body)
                    }
                } else {
                    onError("Respons dari server kosong")
                }
            }
            else -> {
                when (response.code()) {
                    401 -> onError("Autentikasi gagal. Silakan login kembali.")
                    403 -> onError("Akses ditolak.")
                    404 -> onError("Data tidak ditemukan.")
                    500 -> onError("Terjadi kesalahan server. Silakan coba lagi nanti.")
                    else -> onError("Kesalahan tidak terduga. Kode: ${response.code()}")
                }
            }
        }
    }

    fun handleNetworkError(throwable: Throwable): String {
        return when (throwable) {
            is UnknownHostException -> {
                "Tidak ada koneksi internet. Silakan periksa koneksi Anda."
            }
            is SocketTimeoutException -> {
                "Waktu koneksi habis. Silakan coba lagi."
            }
            is SSLException -> {
                "Kesalahan keamanan dalam koneksi. Silakan coba lagi."
            }
            is IOException -> {
                "Terjadi kesalahan jaringan. Silakan periksa koneksi Anda."
            }
            else -> {
                "Terjadi kesalahan. Silakan coba lagi. ${throwable.message ?: ""}"
            }
        }
    }

    fun showToast(message: String) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastToastTime > TOAST_DEBOUNCE_TIME || lastToastMessage != message) {
            lastToastTime = currentTime
            lastToastMessage = message
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
            }
        }
    }
}