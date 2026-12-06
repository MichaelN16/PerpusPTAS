package com.perkantas.perpusptas_new.util

import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import java.io.Serializable

/**
 * Lightweight replacement for the deprecated android.app.ProgressDialog.
 */
class LoadingDialog(private val context: Context) {
    private var dialog: AlertDialog? = null
    private var messageView: TextView? = null

    fun show(message: String = "Mohon Tunggu...") {
        if (dialog == null) {
            val padding = (20 * context.resources.displayMetrics.density).toInt()
            val spacing = (16 * context.resources.displayMetrics.density).toInt()

            val progressBar = ProgressBar(context).apply {
                isIndeterminate = true
            }
            val textView = TextView(context).apply {
                textSize = 15f
                setPadding(spacing, 0, 0, 0)
            }
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(padding, padding, padding, padding)
                addView(progressBar)
                addView(textView)
            }

            messageView = textView
            dialog = AlertDialog.Builder(context)
                .setView(container)
                .setCancelable(false)
                .create()
        }
        messageView?.text = message
        if (dialog?.isShowing != true) {
            dialog?.show()
        }
    }

    fun dismiss() {
        if (dialog?.isShowing == true) {
            dialog?.dismiss()
        }
    }
}

/**
 * Compatibility helper for Intent.getSerializableExtra without deprecation warnings on API 33+.
 */
inline fun <reified T : Serializable> Intent.serializableExtra(key: String): T? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getSerializableExtra(key, T::class.java)
    } else {
        @Suppress("DEPRECATION")
        getSerializableExtra(key) as? T
    }
}

/**
 * Hides the soft keyboard from the given view's window token.
 */
fun Context.hideKeyboard(view: View) {
    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
}
