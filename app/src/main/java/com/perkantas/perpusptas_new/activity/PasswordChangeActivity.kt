package com.perkantas.perpusptas_new.activity

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityPasswordChangeBinding
import com.perkantas.perpusptas_new.model.PasswordChangeRequest
import com.perkantas.perpusptas_new.model.PasswordChangeResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.LoadingDialog
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PasswordChangeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPasswordChangeBinding
    private lateinit var loadingDialog: LoadingDialog
    private lateinit var sessionManager: SessionManager
    private lateinit var networkHandler: NetworkHandler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPasswordChangeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadingDialog = LoadingDialog(this)
        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)

        binding.backBtn.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.changePassBtn.setOnClickListener { validateData() }
    }

    private fun validateData() {
        val password = binding.passwordEt.text.toString().trim()
        val newPassword = binding.newPasswordEt.text.toString().trim()
        val cNewPassword = binding.cNewPasswordEt.text.toString().trim()

        when {
            password.isEmpty() -> Toast.makeText(this, "Masukkan password lama Anda", Toast.LENGTH_SHORT).show()
            newPassword.isEmpty() -> Toast.makeText(this, "Masukkan password baru Anda", Toast.LENGTH_SHORT).show()
            cNewPassword.isEmpty() -> Toast.makeText(this, "Konfirmasi password baru Anda", Toast.LENGTH_SHORT).show()
            newPassword != cNewPassword -> Toast.makeText(this, "Password baru tidak sesuai", Toast.LENGTH_SHORT).show()
            else -> changePasswordRequest(password, newPassword, cNewPassword)
        }
    }

    private fun changePasswordRequest(password: String, newPassword: String, cNewPassword: String) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        val email = sessionManager.fetchUserData()?.email ?: return
        val passChange = PasswordChangeRequest(email, password, newPassword, cNewPassword)

        loadingDialog.show("Password sedang diganti...")
        ApiClient.getApiService(this).passwordChange(passChange)
            .enqueue(object : Callback<PasswordChangeResponse> {
                override fun onFailure(call: Call<PasswordChangeResponse>, t: Throwable) {
                    loadingDialog.dismiss()
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }

                override fun onResponse(call: Call<PasswordChangeResponse>, response: Response<PasswordChangeResponse>) {
                    loadingDialog.dismiss()
                    val updateResponse = response.body()
                    if (response.isSuccessful && updateResponse?.status == true) {
                        networkHandler.showToast("Berhasil memperbarui password!")
                        finish()
                    } else {
                        networkHandler.showToast("Gagal memperbarui password. Periksa kembali password lama Anda.")
                    }
                }
            })
    }
}
