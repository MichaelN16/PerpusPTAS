package com.perkantas.perpusptas_new.activity

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityLoginBinding
import com.perkantas.perpusptas_new.model.LoginRequest
import com.perkantas.perpusptas_new.model.LoginResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.google.firebase.messaging.FirebaseMessaging
import com.perkantas.perpusptas_new.R

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    private lateinit var progressDialog: ProgressDialog

    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient
    private lateinit var networkHandler: NetworkHandler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        apiClient = ApiClient()
        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)

        // Slide-up animation for form card
        val slideUp = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up)
        binding.formCard.startAnimation(slideUp)

        //init progress dialog, will show while login User
        progressDialog = ProgressDialog(this)
        progressDialog.setTitle("Mohon Tunggu")
        progressDialog.setCanceledOnTouchOutside(false)

        //no account text button
        binding.noAccountTv.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        //handle click, begin login
        binding.loginBtn.setOnClickListener {
            /*Steps
            * 1. Input Data
            * 2. Validate Data
            * 3. Login*/
            validateData()
        }

        //forgot password button
        binding.forgotTv.setOnClickListener {
//            startActivity(Intent(this, ForgotPasswordActivity::class.java))
            openForgotPasswordDialog()
        }

        //back button
        binding.backBtn.setOnClickListener {
            onBackPressed()
        }
    }


    private fun openForgotPasswordDialog() {
        val builder: AlertDialog.Builder = AlertDialog.Builder(this)
        builder
            .setTitle("Lupa Password")
            .setMessage("Silahkan hubungi Admin Perpustakaan untuk mengajukan penggantian password!")
            .setPositiveButton("Oke") {dialog, which ->
                dialog.dismiss()
            }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private var email = ""
    private var password = ""

    private fun validateData() {
        //1. Input Data
        email = binding.emailEt.text.toString().trim()
        password = binding.passwordEt.text.toString().trim()

        //2. Validate Data
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()){
            Toast.makeText(this, "Masukkan email yang valid", Toast.LENGTH_SHORT).show()
        } else if (password.isEmpty()){
            Toast.makeText(this, "Masukkan password", Toast.LENGTH_SHORT).show()
        } else{
            loginUser()
        }
    }

    private fun loginUser() {
        // Check network connectivity before making the request
        if (!networkHandler.hasNetworkConnection()) {
            progressDialog.dismiss()
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        progressDialog.setMessage("Mencoba Login...")
        progressDialog.show()

        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            val fcmToken = if (task.isSuccessful) {
                task.result
            } else {
                sessionManager.fetchFcmToken()
            }
            
            if (fcmToken != null) {
                sessionManager.saveFcmToken(fcmToken)
            }

            apiClient.getApiService(this@LoginActivity).login(LoginRequest(email = email, password = password, fcm_token = fcmToken))
                .enqueue(object : Callback<LoginResponse> {
                    override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                        progressDialog.dismiss()
                        val errorMessage = networkHandler.handleNetworkError(t)
                        networkHandler.showToast(errorMessage)
                    }

                    override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { loginResponse ->
                            if (loginResponse.dataLog?.authToken != null) {
                                // Login success
                                sessionManager.saveDataLog(loginResponse.dataLog)
                                progressDialog.dismiss()
                                networkHandler.showToast("Berhasil Masuk akun, selamat datang " + loginResponse.dataLog.name)
                                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                                finish()
                            } else {
                                progressDialog.dismiss()
                                networkHandler.showToast("Gagal masuk akun")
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
}