package com.perkantas.perpusptas_new.retrofit

import android.content.Context
import com.google.gson.GsonBuilder
import com.perkantas.perpusptas_new.BuildConfig
import com.perkantas.perpusptas_new.Constants
import com.perkantas.perpusptas_new.auth.AuthInterceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    @Volatile
    private var apiService: ApiService? = null

    @Volatile
    private var sharedClient: OkHttpClient? = null

    fun getApiService(context: Context): ApiService {
        return apiService ?: synchronized(this) {
            apiService ?: createApiService(context.applicationContext).also { apiService = it }
        }
    }

    fun getOkHttpClient(context: Context): OkHttpClient {
        return sharedClient ?: synchronized(this) {
            sharedClient ?: createOkHttpClient(context.applicationContext).also { sharedClient = it }
        }
    }

    private fun createApiService(appContext: Context): ApiService {
        val gson = GsonBuilder()
            .setLenient()
            .create()

        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(getOkHttpClient(appContext))
            .build()
            .create(ApiService::class.java)
    }

    private fun createOkHttpClient(appContext: Context): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
            redactHeader("Cookie")
        }

        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(AuthInterceptor(appContext))
            .connectTimeout(40, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .writeTimeout(40, TimeUnit.SECONDS)
            .build()
    }
}
