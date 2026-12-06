package com.perkantas.perpusptas_new.activity

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.perkantas.perpusptas_new.databinding.ActivityForgotPasswordBinding
import com.perkantas.perpusptas_new.model.PasswordResetResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.LoadingDialog
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ForgotPasswordActivity : AppCompatActivity() {
    private lateinit var binding: ActivityForgotPasswordBinding
    private lateinit var loadingDialog: LoadingDialog
    private lateinit var networkHandler: NetworkHandler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadingDialog = LoadingDialog(this)
        networkHandler = NetworkHandler(this)

        binding.backBtn.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.resetPasswordBtn.setOnClickListener { validateData() }
    }

    private fun validateData() {
        val email = binding.emailEt.text.toString().trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Masukkan email yang telah terdaftar", Toast.LENGTH_SHORT).show()
        } else {
            passwordReset(email)
        }
    }

    private fun passwordReset(email: String) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        loadingDialog.show("Mengajukan password reset...")
        ApiClient.getApiService(this).passwordReset(email)
            .enqueue(object : Callback<PasswordResetResponse> {
                override fun onFailure(call: Call<PasswordResetResponse>, t: Throwable) {
                    loadingDialog.dismiss()
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }

                override fun onResponse(call: Call<PasswordResetResponse>, response: Response<PasswordResetResponse>) {
                    loadingDialog.dismiss()
                    if (response.isSuccessful) {
                        networkHandler.showToast("Berhasil mengirim konfirmasi password, silahkan cek email Anda!")
                        finish()
                    } else {
                        networkHandler.showToast("Gagal mengirim permintaan reset password. Silakan coba lagi.")
                    }
                }
            })
    }
}
