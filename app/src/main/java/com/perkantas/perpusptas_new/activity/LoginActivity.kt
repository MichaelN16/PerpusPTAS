package com.perkantas.perpusptas_new.activity

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.messaging.FirebaseMessaging
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityLoginBinding
import com.perkantas.perpusptas_new.model.GoogleLoginRequest
import com.perkantas.perpusptas_new.model.LoginRequest
import com.perkantas.perpusptas_new.model.LoginResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.LoadingDialog
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var loadingDialog: LoadingDialog
    private lateinit var sessionManager: SessionManager
    private lateinit var networkHandler: NetworkHandler
    private lateinit var googleSignInClient: GoogleSignInClient

    private var email = ""
    private var password = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)
        loadingDialog = LoadingDialog(this)

        val slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up)
        binding.formCard.startAnimation(slideUp)

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        binding.googleLoginBtn.setOnClickListener {
            googleSignInLauncher.launch(googleSignInClient.signInIntent)
        }
        binding.noAccountTv.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        binding.loginBtn.setOnClickListener { validateData() }
        binding.forgotTv.setOnClickListener { openForgotPasswordDialog() }
        binding.backBtn.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
    }

    private fun openForgotPasswordDialog() {
        AlertDialog.Builder(this)
            .setTitle("Lupa Password")
            .setMessage("Silahkan hubungi Admin Perpustakaan untuk mengajukan penggantian password!")
            .setPositiveButton("Oke") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun validateData() {
        email = binding.emailEt.text.toString().trim()
        password = binding.passwordEt.text.toString().trim()

        when {
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                Toast.makeText(this, "Masukkan email yang valid", Toast.LENGTH_SHORT).show()
            password.isEmpty() ->
                Toast.makeText(this, "Masukkan password", Toast.LENGTH_SHORT).show()
            else -> loginUser()
        }
    }

    private fun loginUser() {
        performBackendLogin(
            loadingMessage = "Mencoba Login...",
            welcomePrefix = "Berhasil Masuk akun, selamat datang ",
            failureMessage = "Gagal masuk akun"
        ) { fcmToken ->
            ApiClient.getApiService(this).login(LoginRequest(email = email, password = password, fcm_token = fcmToken))
        }
    }

    private val googleSignInLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) return@registerForActivityResult

            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val googleIdToken = account?.idToken
                val googlePhoto = account?.photoUrl?.toString()
                if (!googlePhoto.isNullOrBlank()) {
                    sessionManager.saveGooglePhotoUrl(googlePhoto)
                }

                if (googleIdToken == null) {
                    networkHandler.showToast("Gagal mendapatkan ID Token dari Google")
                    return@registerForActivityResult
                }

                val credential = GoogleAuthProvider.getCredential(googleIdToken, null)
                FirebaseAuth.getInstance()
                    .signInWithCredential(credential)
                    .addOnSuccessListener { authResult ->
                        val firebasePhoto = authResult.user?.photoUrl?.toString()
                        if (sessionManager.fetchGooglePhotoUrl().isNullOrBlank() && !firebasePhoto.isNullOrBlank()) {
                            sessionManager.saveGooglePhotoUrl(firebasePhoto)
                        }
                        authResult.user?.getIdToken(true)
                            ?.addOnSuccessListener { tokenResult ->
                                val firebaseIdToken = tokenResult.token
                                if (firebaseIdToken != null) {
                                    loginWithGoogleBackend(firebaseIdToken)
                                } else {
                                    networkHandler.showToast("Gagal mendapatkan Firebase ID Token")
                                }
                            }
                            ?.addOnFailureListener {
                                networkHandler.showToast("Gagal mendapatkan token: ${it.message}")
                            }
                    }
                    .addOnFailureListener { e ->
                        networkHandler.showToast("Firebase auth gagal: ${e.message}")
                    }
            } catch (e: ApiException) {
                networkHandler.showToast("Google sign in gagal: ${e.message}")
            }
        }

    private fun loginWithGoogleBackend(idToken: String) {
        performBackendLogin(
            loadingMessage = "Mencoba Login dengan Google...",
            welcomePrefix = "Berhasil masuk dengan Google, selamat datang ",
            failureMessage = "Gagal masuk dengan akun Google"
        ) { fcmToken ->
            ApiClient.getApiService(this).loginGoogle(GoogleLoginRequest(idToken = idToken, fcmToken = fcmToken))
        }
    }

    private fun performBackendLogin(
        loadingMessage: String,
        welcomePrefix: String,
        failureMessage: String,
        callProvider: (fcmToken: String?) -> Call<LoginResponse>
    ) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        loadingDialog.show(loadingMessage)

        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            val fcmToken = if (task.isSuccessful) task.result else sessionManager.fetchFcmToken()
            if (fcmToken != null) {
                sessionManager.saveFcmToken(fcmToken)
            }

            callProvider(fcmToken).enqueue(object : Callback<LoginResponse> {
                override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                    loadingDialog.dismiss()
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }

                override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                    loadingDialog.dismiss()
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { loginResponse ->
                            // Gson can leave "non-null" Kotlin fields as null, so guard defensively
                            val dataLog: LoginResponse.DataLog? = loginResponse.dataLog
                            val token: String? = dataLog?.authToken
                            if (dataLog != null && !token.isNullOrBlank()) {
                                sessionManager.saveDataLog(dataLog)
                                val name: String? = dataLog.name
                                networkHandler.showToast(welcomePrefix + (name ?: ""))
                                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                                finish()
                            } else {
                                networkHandler.showToast(failureMessage)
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
}
