package com.perkantas.perpusptas_new.util

import android.content.Context
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.perkantas.perpusptas_new.Constants
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.auth.SessionManager

/**
 * Resolves and loads the user's profile photo, prioritizing their synced Gmail/Google photo
 * and falling back to the backend profile photo or default avatar.
 */
object ProfilePhotoHelper {

    fun createGoogleSignInClient(context: Context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    fun upgradeGooglePhotoQuality(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return url.replace(Regex("=s\\d+-c$"), "=s400-c")
    }

    fun resolveBestPhotoUrl(
        context: Context,
        sessionManager: SessionManager,
        backendPhoto: String? = null
    ): String? {
        val savedGmailPhoto = sessionManager.fetchGooglePhotoUrl()
        if (!savedGmailPhoto.isNullOrBlank()) {
            return upgradeGooglePhotoQuality(savedGmailPhoto)
        }

        val lastGoogleAccountPhoto = GoogleSignIn.getLastSignedInAccount(context)?.photoUrl?.toString()
        if (!lastGoogleAccountPhoto.isNullOrBlank()) {
            sessionManager.saveGooglePhotoUrl(lastGoogleAccountPhoto)
            return upgradeGooglePhotoQuality(lastGoogleAccountPhoto)
        }

        val firebasePhoto = FirebaseAuth.getInstance().currentUser?.photoUrl?.toString()
        if (!firebasePhoto.isNullOrBlank()) {
            sessionManager.saveGooglePhotoUrl(firebasePhoto)
            return upgradeGooglePhotoQuality(firebasePhoto)
        }

        if (!backendPhoto.isNullOrBlank() && backendPhoto != "null") {
            return when {
                backendPhoto.startsWith("https://") -> backendPhoto
                backendPhoto.startsWith("http://") -> backendPhoto.replaceFirst("http://", "https://")
                else -> {
                    val path = if (backendPhoto.startsWith("/")) backendPhoto else "/$backendPhoto"
                    "${Constants.BASE_URL}$path"
                }
            }
        }

        return null
    }

    fun loadProfilePhoto(
        context: Context,
        imageView: ImageView,
        photoUrl: String?
    ) {
        if (photoUrl.isNullOrBlank()) {
            imageView.setImageResource(R.drawable.ic_person_gray)
            return
        }

        Glide.with(context)
            .load(photoUrl)
            .circleCrop()
            .placeholder(R.drawable.ic_person_gray)
            .error(R.drawable.ic_person_gray)
            .transition(DrawableTransitionOptions.withCrossFade(250))
            .into(imageView)
    }
}
