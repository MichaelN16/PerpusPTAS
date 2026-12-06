package com.perkantas.perpusptas_new.activity

import android.app.Activity
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputFilter
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.widget.doAfterTextChanged
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.google.android.material.chip.Chip
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityProfileEditBinding
import com.perkantas.perpusptas_new.model.MyProfileRequest
import com.perkantas.perpusptas_new.model.MyProfileResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.DatePickerFragment
import com.perkantas.perpusptas_new.util.NetworkHandler
import com.perkantas.perpusptas_new.util.ProfilePhotoHelper
import com.perkantas.perpusptas_new.util.dateFormatConverter
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ProfileEditActivity : AppCompatActivity(), DatePickerFragment.OnDateSelectedListener {
    private lateinit var binding: ActivityProfileEditBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var networkHandler: NetworkHandler
    private var selectedComponent: String = ""

    private val googlePhotoLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                try {
                    val account = task.getResult(ApiException::class.java)
                    val photoUri = account?.photoUrl?.toString()
                    if (!photoUri.isNullOrBlank()) {
                        sessionManager.saveGooglePhotoUrl(photoUri)
                        val highResUrl = ProfilePhotoHelper.upgradeGooglePhotoQuality(photoUri)
                        ProfilePhotoHelper.loadProfilePhoto(this, binding.profileIv, highResUrl)
                        Toast.makeText(this, "Foto Gmail berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Akun Gmail ini belum memiliki foto profil.", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: ApiException) {
                    Toast.makeText(this, "Gagal mengambil foto Gmail: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)

        setupToolbarAndAnimations()
        setupPhoneFilter()
        setupClearErrorListeners()
        setupComponentChips()
        populateUserData()

        binding.birthEt.setOnClickListener { showDatePickerDialog() }
        binding.birthTil.setEndIconOnClickListener { showDatePickerDialog() }
        binding.syncGmailPhotoBtn.setOnClickListener { syncGmailPhoto() }
        binding.updateBtn.setOnClickListener { updateProfile() }
    }

    private fun setupToolbarAndAnimations() {
        binding.backBtn.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        listOf(binding.avatarCard, binding.formCard).forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = 42f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay((index * 70).toLong())
                .setDuration(360)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun setupPhoneFilter() {
        val phoneFilter = InputFilter { source, start, end, _, _, _ ->
            for (i in start until end) {
                if (!Character.isDigit(source[i])) {
                    return@InputFilter ""
                }
            }
            null
        }
        binding.numberEt.filters = arrayOf(phoneFilter)
    }

    private fun setupClearErrorListeners() {
        binding.nameEt.doAfterTextChanged { binding.nameTil.error = null }
        binding.addressEt.doAfterTextChanged { binding.addressTil.error = null }
        binding.birthPlaceEt.doAfterTextChanged { binding.birthPlaceTil.error = null }
        binding.birthEt.doAfterTextChanged { binding.birthTil.error = null }
        binding.numberEt.doAfterTextChanged { binding.numberTil.error = null }
    }

    private fun setupComponentChips() {
        val komponenList = resources.getStringArray(R.array.komponen)
        val checkedBg = ContextCompat.getColor(this, R.color.history_tab_bg_selected)
        val uncheckedBg = ContextCompat.getColor(this, R.color.profile_info_item_bg)
        val checkedText = ContextCompat.getColor(this, R.color.white)
        val uncheckedText = ContextCompat.getColor(this, R.color.profile_text_primary)
        val strokeColor = ContextCompat.getColor(this, R.color.profile_card_stroke)

        val bgStateList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(checkedBg, uncheckedBg)
        )
        val textStateList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(checkedText, uncheckedText)
        )
        val strokeStateList = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(checkedBg, strokeColor)
        )

        binding.componentChipGroup.removeAllViews()
        komponenList.forEach { label ->
            val chip = Chip(this).apply {
                text = label
                isCheckable = true
                isCheckedIconVisible = true
                checkedIconTint = ColorStateList.valueOf(checkedText)
                chipBackgroundColor = bgStateList
                setTextColor(textStateList)
                chipStrokeColor = strokeStateList
                chipStrokeWidth = resources.displayMetrics.density * 1f
                shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                    .setAllCornerSizes(resources.displayMetrics.density * 14f)
                    .build()
                textSize = 13f
            }
            binding.componentChipGroup.addView(chip)
        }

        binding.componentChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull()
            if (checkedId != null) {
                val chip = group.findViewById<Chip>(checkedId)
                selectedComponent = chip?.text?.toString() ?: ""
            }
        }
    }

    private fun populateUserData() {
        val userData = sessionManager.fetchUserData()
        val photoUrl = ProfilePhotoHelper.resolveBestPhotoUrl(this, sessionManager, userData?.photo)
        ProfilePhotoHelper.loadProfilePhoto(this, binding.profileIv, photoUrl)

        if (userData == null) return

        binding.nameEt.setText(userData.name)
        binding.addressEt.setText(userData.address)
        binding.birthPlaceEt.setText(userData.birthPlace)
        try {
            binding.birthEt.setText(dateFormatConverter(userData.birthDate, "dd/MM/yyyy"))
        } catch (_: Exception) {
            binding.birthEt.setText("")
        }
        binding.numberEt.setText(userData.phone)

        // Pre-select matching component chip
        val currentComponent = userData.component
        var matched = false
        binding.componentChipGroup.children.forEach { view ->
            if (view is Chip && view.text.toString().equals(currentComponent, ignoreCase = true)) {
                view.isChecked = true
                selectedComponent = view.text.toString()
                matched = true
            }
        }
        if (!matched) {
            val firstChip = binding.componentChipGroup.children.firstOrNull() as? Chip
            firstChip?.let {
                it.isChecked = true
                selectedComponent = it.text.toString()
            }
        }
    }

    private fun syncGmailPhoto() {
        val googleClient = ProfilePhotoHelper.createGoogleSignInClient(this)
        googleClient.signOut().addOnCompleteListener {
            googlePhotoLauncher.launch(googleClient.signInIntent)
        }
    }

    private fun showDatePickerDialog() {
        val currentText = binding.birthEt.text?.toString()?.trim().orEmpty()
        var initYear: Int? = null
        var initMonth: Int? = null
        var initDay: Int? = null

        if (currentText.isNotEmpty()) {
            try {
                val parsed = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(currentText)
                if (parsed != null) {
                    val cal = Calendar.getInstance().apply { time = parsed }
                    initYear = cal.get(Calendar.YEAR)
                    initMonth = cal.get(Calendar.MONTH)
                    initDay = cal.get(Calendar.DAY_OF_MONTH)
                }
            } catch (_: ParseException) {
                // Fallback to default current date
            }
        }

        val datePickerFragment = DatePickerFragment(this, initYear, initMonth, initDay)
        datePickerFragment.show(supportFragmentManager, "datePicker")
    }

    override fun onDateSelected(year: Int, month: Int, dayOfMonth: Int) {
        val selectedDate = String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, month + 1, year)
        binding.birthEt.setText(selectedDate)
        binding.birthTil.error = null
    }

    private fun setSavingState(isSaving: Boolean) {
        binding.updateBtn.isEnabled = !isSaving
        binding.updateBtn.text = if (isSaving) "Menyimpan..." else "Simpan Perubahan"
    }

    private fun updateProfile() {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        val name = binding.nameEt.text?.toString()?.trim().orEmpty()
        val address = binding.addressEt.text?.toString()?.trim().orEmpty()
        val birthPlace = binding.birthPlaceEt.text?.toString()?.trim().orEmpty()
        val birthDateStr = binding.birthEt.text?.toString()?.trim().orEmpty()
        val phoneNumber = binding.numberEt.text?.toString()?.trim().orEmpty()

        var hasError = false
        if (name.isEmpty()) {
            binding.nameTil.error = "Nama tidak boleh kosong"
            hasError = true
        }
        if (address.isEmpty()) {
            binding.addressTil.error = "Alamat tidak boleh kosong"
            hasError = true
        }
        if (birthPlace.isEmpty()) {
            binding.birthPlaceTil.error = "Tempat lahir tidak boleh kosong"
            hasError = true
        }
        if (birthDateStr.isEmpty()) {
            binding.birthTil.error = "Pilih tanggal lahir terlebih dahulu"
            hasError = true
        }
        if (phoneNumber.length < 8) {
            binding.numberTil.error = "Masukkan nomor telepon yang valid"
            hasError = true
        }
        if (selectedComponent.isEmpty()) {
            Toast.makeText(this, "Pilih salah satu komponen pelayanan", Toast.LENGTH_SHORT).show()
            hasError = true
        }

        if (hasError) return

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        try {
            val birthDate: Date = dateFormat.parse(birthDateStr) as Date
            val outputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val formattedDate = outputFormat.format(birthDate)

            val updateRequest = MyProfileRequest(name, birthPlace, formattedDate, phoneNumber, address, selectedComponent)
            setSavingState(true)

            ApiClient.getApiService(this).updateUserProfile(updateRequest)
                .enqueue(object : Callback<MyProfileResponse> {
                    override fun onFailure(call: Call<MyProfileResponse>, t: Throwable) {
                        setSavingState(false)
                        val errorMessage = networkHandler.handleNetworkError(t)
                        networkHandler.showToast(errorMessage)
                    }

                    override fun onResponse(call: Call<MyProfileResponse>, response: Response<MyProfileResponse>) {
                        setSavingState(false)
                        networkHandler.handleResponse(
                            response,
                            onSuccess = { updateResponse ->
                                if (updateResponse.success) {
                                    networkHandler.showToast("Berhasil memperbarui profil!")
                                    finish()
                                } else {
                                    networkHandler.showToast("Gagal memperbarui profil")
                                }
                            },
                            onError = { errorMessage ->
                                networkHandler.showToast(errorMessage)
                            }
                        )
                    }
                })
        } catch (e: ParseException) {
            binding.birthTil.error = "Format tanggal tidak valid"
        }
    }
}
