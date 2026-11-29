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
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.common.api.ApiException
import androidx.activity.result.contract.ActivityResultContracts
import com.perkantas.perpusptas_new.model.GoogleLoginRequest

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    private lateinit var progressDialog: ProgressDialog

    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient
    private lateinit var networkHandler: NetworkHandler
    private lateinit var googleSignInClient: GoogleSignInClient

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

        // Setup Google Sign In
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        binding.googleLoginBtn.setOnClickListener {
            val signInIntent = googleSignInClient.signInIntent
            googleSignInLauncher.launch(signInIntent)
        }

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

    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val googleIdToken = account?.idToken
                val googlePhoto = account?.photoUrl?.toString()
                if (!googlePhoto.isNullOrBlank()) {
                    sessionManager.saveGooglePhotoUrl(googlePhoto)
                }
                if (googleIdToken != null) {
                    // Sign into Firebase Auth first to get a Firebase ID Token
                    val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(googleIdToken, null)
                    com.google.firebase.auth.FirebaseAuth.getInstance()
                        .signInWithCredential(credential)
                        .addOnSuccessListener { authResult ->
                            val firebasePhoto = authResult.user?.photoUrl?.toString()
                            if (sessionManager.fetchGooglePhotoUrl().isNullOrBlank() && !firebasePhoto.isNullOrBlank()) {
                                sessionManager.saveGooglePhotoUrl(firebasePhoto)
                            }
                            authResult.user?.getIdToken(true)?.addOnSuccessListener { tokenResult ->
                                val firebaseIdToken = tokenResult.token
                                if (firebaseIdToken != null) {
                                    loginWithGoogleBackend(firebaseIdToken)
                                } else {
                                    networkHandler.showToast("Gagal mendapatkan Firebase ID Token")
                                }
                            }?.addOnFailureListener {
                                networkHandler.showToast("Gagal mendapatkan token: ${it.message}")
                            }
                        }
                        .addOnFailureListener { e ->
                            networkHandler.showToast("Firebase auth gagal: ${e.message}")
                        }
                } else {
                    networkHandler.showToast("Gagal mendapatkan ID Token dari Google")
                }
            } catch (e: ApiException) {
                networkHandler.showToast("Google sign in gagal: ${e.message}")
            }
        }
    }

    private fun loginWithGoogleBackend(idToken: String) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        progressDialog.setMessage("Mencoba Login dengan Google...")
        progressDialog.show()

        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            val fcmToken = if (task.isSuccessful) task.result else sessionManager.fetchFcmToken()
            
            if (fcmToken != null) {
                sessionManager.saveFcmToken(fcmToken)
            }

            apiClient.getApiService(this).loginGoogle(GoogleLoginRequest(idToken = idToken, fcmToken = fcmToken))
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
                                    sessionManager.saveDataLog(loginResponse.dataLog)
                                    progressDialog.dismiss()
                                    networkHandler.showToast("Berhasil masuk dengan Google, selamat datang " + loginResponse.dataLog.name)
                                    startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                                    finish()
                                } else {
                                    progressDialog.dismiss()
                                    networkHandler.showToast("Gagal masuk dengan akun Google")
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