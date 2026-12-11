package com.perkantas.perpusptas_new.auth

import android.content.Context
import android.net.Uri
import com.perkantas.perpusptas_new.Constants
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(context: Context) : Interceptor {
    private val sessionManager = SessionManager(context.applicationContext)
    private val apiHost: String? = Uri.parse(Constants.BASE_URL).host

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()

        if (originalRequest.header("Accept") == null) {
            requestBuilder.header("Accept", "application/json")
        }

        val isSameApiHost = apiHost != null && originalRequest.url.host.equals(apiHost, ignoreCase = true)
        if (isSameApiHost) {
            sessionManager.fetchAuthToken()?.let { token ->
                requestBuilder.header("Authorization", "Bearer $token")
            }
        }
        return chain.proceed(requestBuilder.build())
    }
}
