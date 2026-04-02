package com.perkantas.perpusptas_new.activity

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityRegisterBinding
import com.perkantas.perpusptas_new.model.RegisterRequest
import com.perkantas.perpusptas_new.model.RegisterResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.perkantas.perpusptas_new.R

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

    private lateinit var progressDialog: ProgressDialog
    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient
    private lateinit var networkHandler: NetworkHandler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        progressDialog = ProgressDialog(this)
        progressDialog.setTitle("Mohon Tunggu")
        progressDialog.setCanceledOnTouchOutside(false)

        apiClient = ApiClient()
        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)

        // Slide-up animation for form card
        val slideUp = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up)
        binding.formCard.startAnimation(slideUp)

        //handle click, back btn
        binding.backBtn.setOnClickListener {
            onBackPressed()
        }

        //handle click, submit registration btn
        binding.registerBtn.setOnClickListener {
            validateData()
        }
    }

    private var name = ""
    private var email = ""
    private var password = ""
    private var cPassword = ""

    private fun validateData() {
        //Input, gather all user information data
        name = binding.nameEt.text.toString().trim()
        email = binding.emailEt.text.toString().trim()
        password = binding.passwordEt.text.toString().trim()
        cPassword = binding.cPasswordEt.text.toString().trim()

        //Validate Data, to prevent empty or unvalidate data
        if (name.isEmpty()) {
            Toast.makeText(this, "Masukkan nama Anda", Toast.LENGTH_SHORT).show()
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Masukkan email yang valid", Toast.LENGTH_SHORT).show()
        } else if (password.isEmpty()) {
            Toast.makeText(this, "Masukkan password", Toast.LENGTH_SHORT).show()
        } else if (cPassword.isEmpty()) {
            Toast.makeText(this, "Masukkan lagi password Anda", Toast.LENGTH_SHORT).show()
        } else if (password != cPassword){
            Toast.makeText(this, "Password tidak sesuai", Toast.LENGTH_SHORT).show()
        }
        else {
            createUserAccount()
        }
    }

    private fun createUserAccount() {
        if (!networkHandler.hasNetworkConnection()) {
            progressDialog.dismiss()
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }
        
        progressDialog.setMessage("Membuat Akun...")
        progressDialog.show()
        val registerRequest = RegisterRequest(name, email, password,cPassword)

        apiClient.getApiService(this).register(registerRequest).enqueue(object : Callback<RegisterResponse>{
                override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                    progressDialog.dismiss()
                    val errorMessage = networkHandler.handleNetworkError(t)
                    networkHandler.showToast(errorMessage)
                }
                override fun onResponse(call: Call<RegisterResponse>, response: Response<RegisterResponse>) {
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { registerResponse ->
                            if (registerResponse.statusCode == true && registerResponse.dataReg.authToken != null) {
                                sessionManager.saveAuthToken(registerResponse.dataReg.authToken)
                                progressDialog.dismiss()
                                networkHandler.showToast("Berhasil membuat akun, silahkan Login")
                                startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                                finish()
                            } else {
                                progressDialog.dismiss()
                                networkHandler.showToast("Gagal mendaftarkan akun")
                            }
                        },
                        onError = { errorMessage ->
                            progressDialog.dismiss()
                            networkHandler.showToast(errorMessage)
                        }
                    )
                }
            })
    }
}