package com.perkantas.perpusptas_new.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.activity.ProfileEditActivity
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.FragmentAccountBinding
import com.perkantas.perpusptas_new.model.MyProfileResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.NetworkHandler
import com.perkantas.perpusptas_new.util.dateFormatConverter
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response


class AccountFragment : Fragment() {
    private lateinit var binding: FragmentAccountBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient
    private lateinit var networkHandler: NetworkHandler

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        binding = FragmentAccountBinding.inflate(layoutInflater)

        apiClient = ApiClient()
        sessionManager = SessionManager(requireContext())
        networkHandler = NetworkHandler(requireContext())

        //fetch user data from API
        fetchProfile()

        binding.updateBtn.setOnClickListener {
            startActivity(Intent(requireContext(), ProfileEditActivity::class.java))
        }

        binding.passwordTv.setOnClickListener {
            openPasswordChangeDialog()
        }

        binding.aboutAppTv.setOnClickListener{
            openAboutAppDialog()
        }

        binding.logoutBtn.setOnClickListener {
            showLogoutConfirmationDialog()
        }
        return binding.root
    }

    private fun showLogoutConfirmationDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Konfirmasi Logout")
        builder.setMessage("Apakah Anda yakin ingin keluar?")
        builder.setPositiveButton("Ya") { _, _ ->
            sessionManager.clearUserData()
            val intent = Intent(requireContext(), com.perkantas.perpusptas_new.activity.LoginActivity::class.java)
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

        // Fill data dynamically if needed
        val appName = dialogView.findViewById<TextView>(R.id.appName)
        val appVersion = dialogView.findViewById<TextView>(R.id.appVersion)
        val btnClose = dialogView.findViewById<Button>(R.id.btnClose)

        val packageInfo = requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
        val versionName = packageInfo.versionName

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

    override fun onResume() {
        //load data when fragment clicked
        fetchProfile()
        super.onResume()
    }

    private fun fetchProfile() {
        // Check if user is logged in before attempting to fetch profile data
        if (!sessionManager.isLoggedIn()) {
            // Don't fetch profile data in guest mode
            // Set UI to indicate guest mode
            binding.nameTv.text = "Guest User"
            binding.emailTv.text = "Not logged in"
            binding.addressTv.text = "Guest Mode - Login required for full access"
            binding.birthPlaceTv.text = "Not available"
            binding.componentTv.text = "Guest"
            binding.birthDateTv.text = "Not available"
            binding.phoneTv.text = "Not available"
            return
        }
        
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }
        
        apiClient.getApiService(requireContext()).getUserProfile()
            .enqueue(object : Callback<MyProfileResponse> {
                override fun onFailure(call: Call<MyProfileResponse>, t: Throwable) {
                    val errorMessage = networkHandler.handleNetworkError(t)
                    networkHandler.showToast(errorMessage)
                    return
                }

                override fun onResponse(call: Call<MyProfileResponse>, response: Response<MyProfileResponse>) {
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { profileResponse ->
                            val profile = profileResponse.dataProf
                            sessionManager.saveUserData(profile)
                            //convert date
                            val formattedDate = dateFormatConverter(profile.birthDate,"dd/MM/yyyy")
                            binding.nameTv.text = profile.name
                            binding.emailTv.text = profile.email
                            binding.addressTv.text = profile.address
                            binding.birthPlaceTv.text = profile.birthPlace
                            binding.componentTv.text = profile.component
                            binding.birthDateTv.text = formattedDate
                            binding.phoneTv.text = profile.phone
                        },
                        onError = { errorMessage ->
                            networkHandler.showToast(errorMessage)
                        }
                    )
                }
            })
    }
}