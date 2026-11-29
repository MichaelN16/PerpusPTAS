package com.perkantas.perpusptas_new.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat
import com.perkantas.perpusptas_new.R

object ExternalLinkOpener {

    /**
     * Validates that the URL is a safe HTTPS link and opens it using Chrome Custom Tabs,
     * falling back to an external browser Intent if Custom Tabs is unavailable.
     *
     * @return true if an external viewer/browser was launched, false otherwise.
     */
    fun open(context: Context, rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            Toast.makeText(context, "Link materi belum tersedia", Toast.LENGTH_SHORT).show()
            return false
        }

        val uri = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            null
        }

        val isSafeHttps = uri != null &&
            uri.scheme.equals("https", ignoreCase = true) &&
            !uri.host.isNullOrBlank()

        if (!isSafeHttps || uri == null) {
            Toast.makeText(context, "Link materi tidak valid", Toast.LENGTH_SHORT).show()
            return false
        }

        return try {
            val toolbarColor = ContextCompat.getColor(context, R.color.home_tab_selected_bg)
            val colorParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColor)
                .build()

            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setShowTitle(true)
                .build()

            customTabsIntent.launchUrl(context, uri)
            true
        } catch (_: ActivityNotFoundException) {
            openWithFallbackBrowser(context, uri)
        } catch (_: Exception) {
            openWithFallbackBrowser(context, uri)
        }
    }

    private fun openWithFallbackBrowser(context: Context, uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Tidak ada aplikasi browser untuk membuka materi ini",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }
}
