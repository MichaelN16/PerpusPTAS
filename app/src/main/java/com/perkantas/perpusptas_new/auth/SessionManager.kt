package com.perkantas.perpusptas_new.auth

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.model.LoginResponse
import com.perkantas.perpusptas_new.model.MyProfileResponse

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = getOrCreatePrefs(context.applicationContext)

    companion object{
        const val USER_TOKEN = "user_token"
        const val USER_NAME = "user_name"
        const val USER_DATA = "user"
        const val FCM_TOKEN = "fcm_token"
        const val GOOGLE_PHOTO_URL = "google_photo_url"

        @Volatile
        private var cachedPrefs: SharedPreferences? = null

        private val gson = Gson()

        private fun getOrCreatePrefs(appContext: Context): SharedPreferences {
            return cachedPrefs ?: synchronized(this) {
                cachedPrefs ?: createEncryptedPrefs(appContext).also { cachedPrefs = it }
            }
        }

        private fun createEncryptedPrefs(context: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(context, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val fileName = context.getString(R.string.app_name)
            return try {
                EncryptedSharedPreferences.create(
                    context,
                    fileName,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (e: Exception) {
                Log.e("SessionManager", "Failed to initialize EncryptedSharedPreferences, resetting", e)
                context.getSharedPreferences(fileName, Context.MODE_PRIVATE).edit().clear().apply()
                try {
                    val prefFile = java.io.File(context.applicationInfo.dataDir + "/shared_prefs/" + fileName + ".xml")
                    if (prefFile.exists()) {
                        prefFile.delete()
                    }
                } catch (ex: Exception) {
                    Log.e("SessionManager", "Failed to delete corrupted prefs file", ex)
                }
                EncryptedSharedPreferences.create(
                    context,
                    fileName,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }
        }
    }

    fun saveDataLog(data: LoginResponse.DataLog){
        val editor = prefs.edit()
        editor.putString(USER_NAME, data.name)
        editor.putString(USER_TOKEN, data.authToken)
        editor.apply()
    }

    fun saveUserData(value: MyProfileResponse.DataProf) {
        prefs.edit().putString(USER_DATA, gson.toJson(value)).apply()
    }

    //func to save auth token
    fun saveAuthToken(token: String){
        val editor = prefs.edit()
        editor.putString(USER_TOKEN, token)
        editor.apply()
    }

    //func to fetch auth token
    fun fetchAuthToken(): String?{
        return prefs.getString(USER_TOKEN, null)
    }

    fun saveFcmToken(token: String){
        val editor = prefs.edit()
        editor.putString(FCM_TOKEN, token)
        editor.apply()
    }

    fun fetchFcmToken(): String?{
        return prefs.getString(FCM_TOKEN, null)
    }

    fun saveGooglePhotoUrl(url: String?) {
        val editor = prefs.edit()
        if (url.isNullOrBlank()) {
            editor.remove(GOOGLE_PHOTO_URL)
        } else {
            editor.putString(GOOGLE_PHOTO_URL, url)
        }
        editor.apply()
    }

    fun fetchGooglePhotoUrl(): String? {
        return prefs.getString(GOOGLE_PHOTO_URL, null)
    }

    fun fetchDataLog(): LoginResponse.DataLog{
        val token = prefs.getString(USER_TOKEN, null)
        val name = prefs.getString(USER_NAME, null)
        
        if (token == null){
            return LoginResponse.DataLog("","")
        }
        
        // If name is missing, try to get it from MyProfile data as fallback
        var finalName = name ?: ""
        if (name.isNullOrEmpty()) {
            val profileData = fetchUserData()
            if (profileData != null && !profileData.name.isNullOrEmpty()) {
                finalName = profileData.name
            }
        }
        
        return LoginResponse.DataLog(
            token,
            finalName
        )
    }

    fun fetchUserData(): MyProfileResponse.DataProf? {
        val json = prefs.getString(USER_DATA, null) ?: return null
        return try {
            gson.fromJson(json, MyProfileResponse.DataProf::class.java)
        } catch (e: Exception) {
            Log.e("SessionManager", "Error parsing user data: ${e.message}")
            null
        }
    }

    fun clearUserData(){
        val editor = prefs.edit()
        editor.remove(USER_TOKEN)
        editor.remove(USER_NAME)
        editor.remove(USER_DATA)
        editor.remove(FCM_TOKEN)
        editor.remove(GOOGLE_PHOTO_URL)
        editor.apply()
    }

    //func to delete auth token
    fun deleteAuthToken(){
        val editor = prefs.edit()
        editor.remove(USER_TOKEN)
        editor.apply()
    }

    fun isLoggedIn(): Boolean {
        return fetchAuthToken() != null
    }
}