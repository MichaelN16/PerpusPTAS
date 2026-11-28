package com.perkantas.perpusptas_new.activity

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.perkantas.perpusptas_new.Constants
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.adapter.AdapterReview
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityBookDetailBinding
import com.perkantas.perpusptas_new.model.BookResponse
import com.perkantas.perpusptas_new.model.DeleteReviewResponse
import com.perkantas.perpusptas_new.model.MyReviewResponse
import com.perkantas.perpusptas_new.model.ProfileCheckResponse
import com.perkantas.perpusptas_new.model.RentRequest
import com.perkantas.perpusptas_new.model.RentResponse
import com.perkantas.perpusptas_new.model.ReviewRequest
import com.perkantas.perpusptas_new.model.ReviewResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import com.perkantas.perpusptas_new.util.NetworkHandler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BookDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBookDetailBinding
    private lateinit var apiClient: ApiClient
    private lateinit var sessionManager: SessionManager
    private lateinit var networkHandler: NetworkHandler
    private lateinit var bookData: BookResponse.DataBook

    private var reviewAdapter: AdapterReview? = null
    private var myExistingReview: ReviewResponse.ReviewItem? = null
    private var currentUserId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        apiClient = ApiClient()
        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)

        // Check if the user is logged in
        if (sessionManager.isLoggedIn()) {
            // Fetch the user profile and book data
            userProfileCheck()
            // Get current user ID for review ownership check
            loadCurrentUserId()
        } else {
            // Redirect to the login screen
            startActivity(Intent(this, LoginActivity::class.java))
            finish() // Close this activity to prevent returning to it after login
        }

        //handle back button
        binding.backBtn.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Retrieve the data from the intent
        bookData = intent.getSerializableExtra("dataBook") as BookResponse.DataBook

        // Set the book details to the views
        binding.titleTv.text = bookData.bookTitle
        binding.bookIndTv.text = bookData.bookCode
        binding.categoryTv.text = bookData.category
        binding.authorTv.text = bookData.author
        binding.publisherTv.text = bookData.publisher
        if (bookData.stock > 0) {
            binding.stockTv.text = "Tersedia: ${bookData.stock}"
        } else {
            binding.stockTv.text = "Stok habis"
            binding.stockTv.setTextColor(getColor(R.color.review_delete_text))
            binding.rentBookBtn.isEnabled = false
            binding.rentBookBtn.alpha = 0.55f
            binding.rentBookBtn.text = "Stok Sedang Kosong"
        }

        binding.descriptionTv.text = bookData.bookDesc
        var isSynopsisExpanded = false
        binding.descriptionTv.post {
            val layout = binding.descriptionTv.layout
            val isEllipsized = layout != null && layout.lineCount > 0 &&
                layout.getEllipsisCount(layout.lineCount - 1) > 0
            if (isEllipsized || binding.descriptionTv.lineCount > 4) {
                binding.toggleSynopsisTv.visibility = View.VISIBLE
            }
        }
        binding.toggleSynopsisTv.setOnClickListener {
            isSynopsisExpanded = !isSynopsisExpanded
            binding.descriptionTv.maxLines = if (isSynopsisExpanded) Int.MAX_VALUE else 4
            binding.toggleSynopsisTv.text = if (isSynopsisExpanded) "Tutup" else "Baca selengkapnya"
        }

        // Use Glide to load the book cover asynchronously
        Glide.with(this)
            .load(Constants.BASE_URL + "/" + bookData.bookCover)
            .error(R.drawable.ic_error_gray) // Placeholder for error case
            .into(binding.coverBookIv)

        // Set the visibility of the ProgressBar based on the loading status
        if (bookData.isLoading) {
            binding.progressBar.visibility = View.VISIBLE
        } else {
            binding.progressBar.visibility = View.GONE
        }

        // Setup review section
        setupReviewSection()

        // Load reviews (public, no auth needed)
        loadReviews(bookData.id)

        // Load user's existing review if logged in
        if (sessionManager.isLoggedIn()) {
            loadMyReview(bookData.id)
        }
    }

    override fun onResume() {
        super.onResume()
        // Check if the user is logged in
        if (sessionManager.isLoggedIn()) {
            // Fetch the user profile again when activity resumes to reflect any profile updates
            userProfileCheck()
        }
    }

    private fun loadCurrentUserId() {
        val userData = sessionManager.fetchUserData()
        currentUserId = userData?.id
    }

    private fun setupReviewSection() {
        // Setup RecyclerView
        binding.reviewsRv.layoutManager = LinearLayoutManager(this)
        binding.reviewsRv.isNestedScrollingEnabled = false

        // Write review button
        binding.writeReviewBtn.setOnClickListener {
            if (sessionManager.isLoggedIn()) {
                showAddReviewDialog()
            } else {
                networkHandler.showToast("Silakan login terlebih dahulu untuk menulis ulasan.")
            }
        }
    }

    private fun loadReviews(bookId: Int) {
        apiClient.getApiService(this).getBookReviews(bookId)
            .enqueue(object : Callback<ReviewResponse> {
                override fun onResponse(
                    call: Call<ReviewResponse>,
                    response: Response<ReviewResponse>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        val reviewData = response.body()!!.data
                        if (reviewData != null) {
                            updateReviewUI(reviewData)
                        }
                    }
                }

                override fun onFailure(call: Call<ReviewResponse>, t: Throwable) {
                    // Silently fail for reviews - not critical
                }
            })
    }

    private fun updateReviewUI(data: ReviewResponse.ReviewData) {
        // Update average rating text
        binding.averageRatingTv.text = String.format("%.1f", data.averageRating)

        // Update total reviews count
        binding.totalReviewsTv.text = "${data.totalReviews} ulasan"

        // Update average stars
        val avgStars = listOf(
            binding.avgStar1, binding.avgStar2, binding.avgStar3,
            binding.avgStar4, binding.avgStar5
        )
        val roundedRating = Math.round(data.averageRating)
        avgStars.forEachIndexed { index, imageView ->
            if (index < roundedRating) {
                imageView.setImageResource(R.drawable.ic_star_filled)
            } else {
                imageView.setImageResource(R.drawable.ic_star_empty)
            }
        }

        // Update distribution bars
        val total = data.totalReviews.coerceAtLeast(1)
        val dist = data.distribution
        val count5 = dist["5"] ?: 0
        val count4 = dist["4"] ?: 0
        val count3 = dist["3"] ?: 0
        val count2 = dist["2"] ?: 0
        val count1 = dist["1"] ?: 0
        binding.ratingBar5.progress = (count5 * 100) / total
        binding.ratingBar4.progress = (count4 * 100) / total
        binding.ratingBar3.progress = (count3 * 100) / total
        binding.ratingBar2.progress = (count2 * 100) / total
        binding.ratingBar1.progress = (count1 * 100) / total
        binding.ratingCount5Tv.text = count5.toString()
        binding.ratingCount4Tv.text = count4.toString()
        binding.ratingCount3Tv.text = count3.toString()
        binding.ratingCount2Tv.text = count2.toString()
        binding.ratingCount1Tv.text = count1.toString()

        // Update review list
        if (data.reviews.isNotEmpty()) {
            binding.emptyReviewTv.visibility = View.GONE
            binding.reviewsRv.visibility = View.VISIBLE

            if (reviewAdapter == null) {
                reviewAdapter = AdapterReview(
                    data.reviews,
                    currentUserId,
                    onDeleteClick = { review -> showDeleteConfirmation(review) }
                )
                binding.reviewsRv.adapter = reviewAdapter
            } else {
                reviewAdapter?.updateData(data.reviews)
            }
        } else {
            binding.emptyReviewTv.visibility = View.VISIBLE
            binding.reviewsRv.visibility = View.GONE
        }
    }

    private fun loadMyReview(bookId: Int) {
        apiClient.getApiService(this).getMyReview(bookId)
            .enqueue(object : Callback<MyReviewResponse> {
                override fun onResponse(
                    call: Call<MyReviewResponse>,
                    response: Response<MyReviewResponse>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        myExistingReview = response.body()!!.data
                        // Update button text if already reviewed
                        if (myExistingReview != null) {
                            binding.writeReviewBtn.text = "Edit Ulasan Saya"
                        }
                    }
                }

                override fun onFailure(call: Call<MyReviewResponse>, t: Throwable) {
                    // Silently fail
                }
            })
    }

    private fun showAddReviewDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_review, null)
        val builder = AlertDialog.Builder(this)
        builder.setView(dialogView)

        val dialog = builder.create()
        dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded)
        dialog.show()

        // Get dialog views
        val stars = listOf(
            dialogView.findViewById<ImageView>(R.id.dialogStar1),
            dialogView.findViewById<ImageView>(R.id.dialogStar2),
            dialogView.findViewById<ImageView>(R.id.dialogStar3),
            dialogView.findViewById<ImageView>(R.id.dialogStar4),
            dialogView.findViewById<ImageView>(R.id.dialogStar5)
        )
        val ratingLabelTv = dialogView.findViewById<TextView>(R.id.ratingLabelTv)
        val reviewEditText = dialogView.findViewById<EditText>(R.id.reviewEditText)
        val charCountTv = dialogView.findViewById<TextView>(R.id.charCountTv)
        val cancelBtn = dialogView.findViewById<MaterialButton>(R.id.cancelBtn)
        val submitBtn = dialogView.findViewById<MaterialButton>(R.id.submitBtn)

        var selectedRating = 0

        val ratingLabels = arrayOf(
            "Ketuk bintang untuk memberi rating",
            "Sangat Buruk",
            "Buruk",
            "Cukup",
            "Bagus",
            "Sangat Bagus"
        )

        // Pre-fill if editing existing review
        myExistingReview?.let { existing ->
            selectedRating = existing.rating
            reviewEditText.setText(existing.review ?: "")
            charCountTv.text = "${existing.review?.length ?: 0}/1000"
            ratingLabelTv.text = ratingLabels[selectedRating]
            // Update stars
            stars.forEachIndexed { index, iv ->
                if (index < selectedRating) {
                    iv.setImageResource(R.drawable.ic_star_filled)
                } else {
                    iv.setImageResource(R.drawable.ic_star_empty)
                }
            }
        }

        // Star click listeners
        stars.forEachIndexed { index, imageView ->
            imageView.setOnClickListener {
                selectedRating = index + 1
                ratingLabelTv.text = ratingLabels[selectedRating]
                stars.forEachIndexed { i, iv ->
                    if (i < selectedRating) {
                        iv.setImageResource(R.drawable.ic_star_filled)
                    } else {
                        iv.setImageResource(R.drawable.ic_star_empty)
                    }
                }
            }
        }

        // Character counter
        reviewEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                charCountTv.text = "${s?.length ?: 0}/1000"
            }
        })

        // Cancel
        cancelBtn.setOnClickListener {
            dialog.dismiss()
        }

        // Submit
        submitBtn.setOnClickListener {
            if (selectedRating == 0) {
                networkHandler.showToast("Silakan pilih rating bintang terlebih dahulu.")
                return@setOnClickListener
            }

            val reviewText = reviewEditText.text.toString().trim().ifEmpty { null }
            submitReview(bookData.id, selectedRating, reviewText)
            dialog.dismiss()
        }
    }

    private fun submitReview(bookId: Int, rating: Int, reviewText: String?) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        val request = ReviewRequest(bookId, rating, reviewText)
        apiClient.getApiService(this).submitReview(request)
            .enqueue(object : Callback<MyReviewResponse> {
                override fun onResponse(
                    call: Call<MyReviewResponse>,
                    response: Response<MyReviewResponse>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        networkHandler.showToast("Ulasan berhasil disimpan!")
                        myExistingReview = response.body()!!.data
                        binding.writeReviewBtn.text = "Edit Ulasan Saya"
                        // Refresh reviews list
                        loadReviews(bookId)
                    } else {
                        networkHandler.showToast("Gagal menyimpan ulasan. Silakan coba lagi.")
                    }
                }

                override fun onFailure(call: Call<MyReviewResponse>, t: Throwable) {
                    val errorMessage = networkHandler.handleNetworkError(t)
                    networkHandler.showToast(errorMessage)
                }
            })
    }

    private fun showDeleteConfirmation(review: ReviewResponse.ReviewItem) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Ulasan")
            .setMessage("Apakah Anda yakin ingin menghapus ulasan Anda?")
            .setPositiveButton("Hapus") { dialog, _ ->
                deleteReview(review.id)
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun deleteReview(reviewId: Int) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        apiClient.getApiService(this).deleteReview(reviewId)
            .enqueue(object : Callback<DeleteReviewResponse> {
                override fun onResponse(
                    call: Call<DeleteReviewResponse>,
                    response: Response<DeleteReviewResponse>
                ) {
                    if (response.isSuccessful) {
                        networkHandler.showToast("Ulasan berhasil dihapus.")
                        myExistingReview = null
                        binding.writeReviewBtn.text = "Tulis Ulasan"
                        // Refresh reviews
                        loadReviews(bookData.id)
                    } else {
                        networkHandler.showToast("Gagal menghapus ulasan.")
                    }
                }

                override fun onFailure(call: Call<DeleteReviewResponse>, t: Throwable) {
                    val errorMessage = networkHandler.handleNetworkError(t)
                    networkHandler.showToast(errorMessage)
                }
            })
    }

    private fun userProfileCheck() {
        // Check network connectivity before making the request
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        apiClient.getApiService(this).checkUserProfile()
            .enqueue(object : Callback<ProfileCheckResponse> {
                override fun onResponse(call: Call<ProfileCheckResponse>, response: Response<ProfileCheckResponse>) {
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { results ->
                            if (results.status == true) {
                                binding.rentBookBtn.setOnClickListener {
                                    if(bookData.stock > 0){
                                        val bookId = bookData.id
                                        showRentDetailDialog(bookId)
                                    } else {
                                        networkHandler.showToast("Buku tidak dapat dipinjam karena stok habis!")
                                    }
                                }
                            } else {
                                binding.rentBookBtn.setOnClickListener {
                                    changeProfileConfirmationDialog()
                                }
                            }
                        },
                        onError = { errorMessage ->
                            networkHandler.showToast("Gagal mengambil data profil: $errorMessage")
                        }
                    )
                }
                override fun onFailure(call: Call<ProfileCheckResponse>, t: Throwable) {
                    val errorMessage = networkHandler.handleNetworkError(t)
                    networkHandler.showToast(errorMessage)
                }
            })
    }

    private fun changeProfileConfirmationDialog() {
        val builder: AlertDialog.Builder = AlertDialog.Builder(this)
        builder
            .setTitle("Profil Belum Lengkap")
            .setMessage("Anda perlu melengkapi profil untuk meminjam buku!")
            .setPositiveButton("Lengkapi Profil") { dialog, which ->
                startActivity(Intent(this, ProfileEditActivity::class.java))
            }
            .setNegativeButton("Kembali") { dialog, which ->
                dialog.dismiss()
            }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun showRentDetailDialog(bookId: Int) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Konfirmasi Pengajuan Pinjam Buku")
        builder.setMessage("Apakah Anda yakin ingin meminjam buku ini? Pastikan Anda sudah berada di perpustakaan untuk mengambil buku!")
        builder.setPositiveButton("Ya") { dialog, which ->
            sendRentRequest(bookId)
        }
        builder.setNegativeButton("Batalkan") { dialog, which ->
            dialog.dismiss()
        }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun sendRentRequest(bookId: Int) {
        // Check network connectivity before making the request
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        val rentRequest = RentRequest(bookId)
        apiClient.getApiService(this).rentRequest(rentRequest).enqueue(object : Callback<RentResponse>{
            override fun onResponse(call: Call<RentResponse>, response: Response<RentResponse>) {
                networkHandler.handleResponse(
                    response,
                    onSuccess = {
                        rentSuccessDialog()
                    },
                    onError = { errorMessage ->
                        networkHandler.showToast("Gagal mengajukan peminjaman: $errorMessage")
                    }
                )
            }

            override fun onFailure(call: Call<RentResponse>, t: Throwable) {
                val errorMessage = networkHandler.handleNetworkError(t)
                networkHandler.showToast(errorMessage)
            }

        })
    }

    private fun rentSuccessDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.rent_success_dialog, null)
        val builder = AlertDialog.Builder(this)
        builder.setView(dialogView)

        val btnConfirm = dialogView.findViewById<Button>(R.id.confirmBtn)

        val dialog: AlertDialog = builder.create()
        dialog.show()

        btnConfirm.setOnClickListener {
            dialog.dismiss()
        }
    }
}