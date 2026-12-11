package com.perkantas.perpusptas_new.fragment

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.activity.LoginActivity
import com.perkantas.perpusptas_new.activity.ProfileEditActivity
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.FragmentAccountBinding
import com.perkantas.perpusptas_new.model.MyProfileResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.NetworkHandler
import com.perkantas.perpusptas_new.util.ProfilePhotoHelper
import com.perkantas.perpusptas_new.util.dateFormatConverter
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AccountFragment : Fragment() {
    private var _binding: FragmentAccountBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager
    private lateinit var networkHandler: NetworkHandler
    private var hasAnimatedEntrance = false

    private val googlePhotoLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (!isAdded) return@registerForActivityResult
            if (result.resultCode == Activity.RESULT_OK) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                try {
                    val account = task.getResult(ApiException::class.java)
                    val photoUri = account?.photoUrl?.toString()
                    if (!photoUri.isNullOrBlank()) {
                        sessionManager.saveGooglePhotoUrl(photoUri)
                        val highResUrl = ProfilePhotoHelper.upgradeGooglePhotoQuality(photoUri)
                        ProfilePhotoHelper.loadProfilePhoto(requireContext(), binding.profileIv, highResUrl)
                        animateAvatarPop()
                        Toast.makeText(requireContext(), "Foto profil Gmail berhasil dipasang!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), "Akun Gmail ini belum memiliki foto profil.", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: ApiException) {
                    Toast.makeText(requireContext(), "Gagal mengambil foto Gmail: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountBinding.inflate(inflater, container, false)

        sessionManager = SessionManager(requireContext())
        networkHandler = NetworkHandler(requireContext())

        setupSwipeRefresh()
        setupClickListeners()
        setupVersionLabel()
        bindCachedProfile()
        fetchProfile()

        if (!hasAnimatedEntrance) {
            hasAnimatedEntrance = true
            playEntranceAnimations()
        }

        return binding.root
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(
            R.color.auth_button_start,
            R.color.history_header_end
        )
        binding.swipeRefresh.setOnRefreshListener {
            fetchProfile()
        }
    }

    private fun setupClickListeners() {
        val openEditProfile = View.OnClickListener {
            if (!sessionManager.isLoggedIn()) {
                promptLoginRequired()
                return@OnClickListener
            }
            startActivity(Intent(requireContext(), ProfileEditActivity::class.java))
        }

        binding.headerEditBtn.setOnClickListener(openEditProfile)
        binding.updateBtn.setOnClickListener(openEditProfile)
        binding.completionContainer.setOnClickListener(openEditProfile)

        binding.avatarContainer.setOnClickListener { syncGmailPhoto() }

        binding.passwordTv.setOnClickListener {
            if (!sessionManager.isLoggedIn()) {
                promptLoginRequired()
                return@setOnClickListener
            }
            openPasswordChangeDialog()
        }

        binding.guestLoginBtn.setOnClickListener {
            navigateToLogin()
        }

        binding.aboutAppTv.setOnClickListener {
            openAboutAppDialog()
        }

        binding.logoutBtn.setOnClickListener {
            showLogoutConfirmationDialog()
        }
    }

    private fun setupVersionLabel() {
        try {
            val packageInfo = requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
            binding.aboutAppTv.text = "Tentang Aplikasi • v${packageInfo.versionName}"
        } catch (_: Exception) {
            binding.aboutAppTv.text = "Tentang Aplikasi"
        }
    }

    private fun syncGmailPhoto() {
        if (!sessionManager.isLoggedIn()) {
            promptLoginRequired()
            return
        }

        val googleClient = ProfilePhotoHelper.createGoogleSignInClient(requireContext())
        // Sign out cached Google client selection first so user can freely choose/refresh their Gmail account
        googleClient.signOut().addOnCompleteListener {
            if (!isAdded) return@addOnCompleteListener
            googlePhotoLauncher.launch(googleClient.signInIntent)
        }
    }

    private fun promptLoginRequired() {
        Toast.makeText(requireContext(), "Yuk masuk dulu buat akses fitur ini!", Toast.LENGTH_SHORT).show()
        navigateToLogin()
    }

    private fun navigateToLogin() {
        val intent = Intent(requireContext(), LoginActivity::class.java)
        startActivity(intent)
    }

    private fun playEntranceAnimations() {
        val views = listOf(binding.profileCardMcv, binding.quickActionsRow, binding.infoLl)
        views.forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = 48f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay((index * 70).toLong())
                .setDuration(380)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
        animateAvatarPop()
    }

    private fun animateAvatarPop() {
        binding.avatarContainer.scaleX = 0.86f
        binding.avatarContainer.scaleY = 0.86f
        binding.avatarContainer.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(420)
            .setInterpolator(OvershootInterpolator(1.3f))
            .start()
    }

    private fun bindCachedProfile() {
        if (!sessionManager.isLoggedIn()) {
            applyGuestModeUi()
            return
        }

        binding.guestBannerCard.visibility = View.GONE
        binding.logoutBtn.visibility = View.VISIBLE
        val cached = sessionManager.fetchUserData()
        if (cached != null) {
            bindProfileData(cached)
        } else {
            val photoUrl = ProfilePhotoHelper.resolveBestPhotoUrl(requireContext(), sessionManager)
            ProfilePhotoHelper.loadProfilePhoto(requireContext(), binding.profileIv, photoUrl)
        }
    }

    private fun applyGuestModeUi() {
        binding.guestBannerCard.visibility = View.VISIBLE
        binding.logoutBtn.visibility = View.GONE
        binding.nameTv.text = "Sobat Perpus"
        binding.emailTv.text = "Mode Tamu • Belum Masuk"
        binding.componentBadgeTv.text = "Guest"
        binding.addressTv.text = "Login untuk melihat alamat"
        binding.birthPlaceTv.text = "-"
        binding.birthDateTv.text = ""
        binding.phoneTv.text = "-"
        binding.componentTv.text = "Guest"
        ProfilePhotoHelper.loadProfilePhoto(requireContext(), binding.profileIv, null)
        updateCompletionMeter(0, "Masuk akun dulu yuk biar profilmu aktif →")
    }

    private fun bindProfileData(profile: MyProfileResponse.DataProf) {
        val formattedDate = try {
            dateFormatConverter(profile.birthDate, "dd/MM/yyyy")
        } catch (_: Exception) {
            "-"
        }

        val safeName = profile.name?.takeIf { it.isNotBlank() } ?: "Pengguna"
        val safeEmail = profile.email?.takeIf { it.isNotBlank() } ?: "-"
        val safeAddress = profile.address?.takeIf { it.isNotBlank() } ?: "Belum diisi"
        val safeBirthPlace = profile.birthPlace?.takeIf { it.isNotBlank() } ?: "Belum diisi"
        val safePhone = profile.phone?.takeIf { it.isNotBlank() } ?: "Belum diisi"
        val safeComponent = profile.component?.takeIf { it.isNotBlank() } ?: "Belum dipilih"

        binding.nameTv.text = safeName
        binding.emailTv.text = safeEmail
        binding.componentBadgeTv.text = safeComponent
        binding.addressTv.text = safeAddress
        binding.birthPlaceTv.text = safeBirthPlace
        binding.birthDateTv.text = if (formattedDate.isNotBlank() && formattedDate != "-") "• $formattedDate" else ""
        binding.phoneTv.text = safePhone
        binding.componentTv.text = safeComponent

        val photoUrl = ProfilePhotoHelper.resolveBestPhotoUrl(
            requireContext(),
            sessionManager,
            profile.photo
        )
        ProfilePhotoHelper.loadProfilePhoto(requireContext(), binding.profileIv, photoUrl)

        // Calculate profile completion dynamically
        var filledCount = 0
        val totalFields = 6
        if (!profile.name.isNullOrBlank()) filledCount++
        if (!profile.address.isNullOrBlank()) filledCount++
        if (!profile.birthPlace.isNullOrBlank()) filledCount++
        if (formattedDate.isNotBlank() && formattedDate != "-") filledCount++
        if (!profile.phone.isNullOrBlank()) filledCount++
        if (!profile.component.isNullOrBlank()) filledCount++

        val percent = (filledCount * 100) / totalFields
        val hint = when {
            percent == 100 -> "Profil kamu sudah 100% lengkap!"
            else -> "Tinggal ${totalFields - filledCount} data lagi buat lengkapi profil →"
        }
        updateCompletionMeter(percent, hint)
    }

    private fun updateCompletionMeter(percent: Int, hint: String) {
        binding.completionPercentTv.text = "$percent%"
        binding.completionHintTv.text = hint
        ObjectAnimator.ofInt(binding.completionProgress, "progress", binding.completionProgress.progress, percent)
            .apply {
                duration = 500
                interpolator = DecelerateInterpolator()
                start()
            }
    }

    private fun showLogoutConfirmationDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Konfirmasi Keluar")
        builder.setMessage("Yakin mau keluar dari akun sekarang?")
        builder.setPositiveButton("Ya, Keluar") { _, _ ->
            sessionManager.clearUserData()
            FirebaseAuth.getInstance().signOut()
            ProfilePhotoHelper.createGoogleSignInClient(requireContext()).signOut()
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }
        builder.setNegativeButton("Batal") { dialog, _ ->
            dialog.dismiss()
        }
        builder.show()
    }

    private fun openAboutAppDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_about_app, null)
        val builder = AlertDialog.Builder(requireContext())
        builder.setView(dialogView)

        val dialog = builder.create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.attributes?.windowAnimations = R.style.WindowAnimationPerpusPTASDialogModern

        val appName = dialogView.findViewById<TextView>(R.id.appName)
        val appVersion = dialogView.findViewById<TextView>(R.id.appVersion)
        val btnClose = dialogView.findViewById<Button>(R.id.btnClose)

        val versionName = try {
            requireContext().packageManager.getPackageInfo(requireContext().packageName, 0).versionName
        } catch (_: Exception) {
            "-"
        }

        appName.text = getString(R.string.app_name)
        appVersion.text = "Versi $versionName"

        btnClose.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun openPasswordChangeDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_password_change, null)
        val builder = AlertDialog.Builder(requireContext())
        builder.setView(dialogView)

        val dialog = builder.create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.attributes?.windowAnimations = R.style.WindowAnimationPerpusPTASDialogModern

        val btnClose = dialogView.findViewById<Button>(R.id.passwordDialogCloseBtn)
        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    override fun onResume() {
        super.onResume()
        bindCachedProfile()
        fetchProfile()
    }

    private fun fetchProfile() {
        if (!sessionManager.isLoggedIn()) {
            binding.swipeRefresh.isRefreshing = false
            applyGuestModeUi()
            return
        }

        if (!networkHandler.hasNetworkConnection()) {
            binding.swipeRefresh.isRefreshing = false
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        ApiClient.getApiService(requireContext()).getUserProfile()
            .enqueue(object : Callback<MyProfileResponse> {
                override fun onFailure(call: Call<MyProfileResponse>, t: Throwable) {
                    if (!isAdded || _binding == null) return
                    binding.swipeRefresh.isRefreshing = false
                    val errorMessage = networkHandler.handleNetworkError(t)
                    networkHandler.showToast(errorMessage)
                }

                override fun onResponse(call: Call<MyProfileResponse>, response: Response<MyProfileResponse>) {
                    if (!isAdded || _binding == null) return
                    binding.swipeRefresh.isRefreshing = false
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { profileResponse ->
                            val profile = profileResponse.dataProf ?: return@handleResponse
                            sessionManager.saveUserData(profile)
                            bindProfileData(profile)
                        },
                        onError = { errorMessage ->
                            networkHandler.showToast(errorMessage)
                        }
                    )
                }
            })
    }
}
