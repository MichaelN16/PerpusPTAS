package com.perkantas.perpusptas_new.activity

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityRegisterBinding
import com.perkantas.perpusptas_new.model.RegisterRequest
import com.perkantas.perpusptas_new.model.RegisterResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.LoadingDialog
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private lateinit var loadingDialog: LoadingDialog
    private lateinit var sessionManager: SessionManager
    private lateinit var networkHandler: NetworkHandler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadingDialog = LoadingDialog(this)
        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)

        val slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up)
        binding.formCard.startAnimation(slideUp)

        binding.backBtn.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.registerBtn.setOnClickListener { validateData() }
    }

    private fun validateData() {
        val name = binding.nameEt.text.toString().trim()
        val email = binding.emailEt.text.toString().trim()
        val password = binding.passwordEt.text.toString().trim()
        val cPassword = binding.cPasswordEt.text.toString().trim()

        when {
            name.isEmpty() -> Toast.makeText(this, "Masukkan nama Anda", Toast.LENGTH_SHORT).show()
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                Toast.makeText(this, "Masukkan email yang valid", Toast.LENGTH_SHORT).show()
            password.isEmpty() -> Toast.makeText(this, "Masukkan password", Toast.LENGTH_SHORT).show()
            cPassword.isEmpty() -> Toast.makeText(this, "Masukkan lagi password Anda", Toast.LENGTH_SHORT).show()
            password != cPassword -> Toast.makeText(this, "Password tidak sesuai", Toast.LENGTH_SHORT).show()
            else -> createUserAccount(name, email, password, cPassword)
        }
    }

    private fun createUserAccount(name: String, email: String, password: String, cPassword: String) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        loadingDialog.show("Membuat Akun...")
        val registerRequest = RegisterRequest(name, email, password, cPassword)

        ApiClient.getApiService(this).register(registerRequest)
            .enqueue(object : Callback<RegisterResponse> {
                override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                    loadingDialog.dismiss()
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }

                override fun onResponse(call: Call<RegisterResponse>, response: Response<RegisterResponse>) {
                    loadingDialog.dismiss()
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { registerResponse ->
                            if (registerResponse.statusCode == true && registerResponse.dataReg.authToken.isNotBlank()) {
                                sessionManager.saveAuthToken(registerResponse.dataReg.authToken)
                                networkHandler.showToast("Berhasil membuat akun, silahkan Login")
                                startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                                finish()
                            } else {
                                networkHandler.showToast("Gagal mendaftarkan akun")
                            }
                        },
                        onError = { errorMessage ->
                            networkHandler.showToast(errorMessage)
                        }
                    )
                }
            })
    }
}
