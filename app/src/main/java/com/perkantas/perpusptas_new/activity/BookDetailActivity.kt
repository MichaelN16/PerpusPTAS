package com.perkantas.perpusptas_new.activity

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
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
import com.perkantas.perpusptas_new.util.serializableExtra
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale
import kotlin.math.roundToInt

class BookDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBookDetailBinding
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

        sessionManager = SessionManager(this)
        networkHandler = NetworkHandler(this)

        if (!sessionManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val extraBook = intent.serializableExtra<BookResponse.DataBook>("dataBook")
        if (extraBook == null) {
            finish()
            return
        }
        bookData = extraBook

        currentUserId = sessionManager.fetchUserData()?.id
        userProfileCheck()

        binding.backBtn.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        bindBookDetails()
        setupReviewSection()
        loadReviews(bookData.id)
        loadMyReview(bookData.id)
    }

    override fun onResume() {
        super.onResume()
        if (sessionManager.isLoggedIn()) {
            userProfileCheck()
        }
    }

    private fun bindBookDetails() {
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

        Glide.with(this)
            .load("${Constants.BASE_URL}/${bookData.bookCover}")
            .error(R.drawable.ic_error_gray)
            .into(binding.coverBookIv)

        binding.progressBar.visibility = if (bookData.isLoading) View.VISIBLE else View.GONE
    }

    private fun setupReviewSection() {
        binding.reviewsRv.layoutManager = LinearLayoutManager(this)
        binding.reviewsRv.isNestedScrollingEnabled = false

        binding.writeReviewBtn.setOnClickListener {
            if (sessionManager.isLoggedIn()) {
                showAddReviewDialog()
            } else {
                networkHandler.showToast("Silakan login terlebih dahulu untuk menulis ulasan.")
            }
        }
    }

    private fun renderStars(stars: List<ImageView>, filledCount: Int) {
        stars.forEachIndexed { index, imageView ->
            imageView.setImageResource(
                if (index < filledCount) R.drawable.ic_star_filled else R.drawable.ic_star_empty
            )
        }
    }

    private fun loadReviews(bookId: Int) {
        ApiClient.getApiService(this).getBookReviews(bookId)
            .enqueue(object : Callback<ReviewResponse> {
                override fun onResponse(call: Call<ReviewResponse>, response: Response<ReviewResponse>) {
                    response.body()?.data?.takeIf { response.isSuccessful }?.let(::updateReviewUI)
                }

                override fun onFailure(call: Call<ReviewResponse>, t: Throwable) {
                    // Silently fail for reviews - not critical
                }
            })
    }

    private fun updateReviewUI(data: ReviewResponse.ReviewData) {
        binding.averageRatingTv.text = String.format(Locale.getDefault(), "%.1f", data.averageRating)
        binding.totalReviewsTv.text = "${data.totalReviews} ulasan"

        val avgStars = listOf(
            binding.avgStar1, binding.avgStar2, binding.avgStar3,
            binding.avgStar4, binding.avgStar5
        )
        renderStars(avgStars, data.averageRating.roundToInt())

        val total = data.totalReviews.coerceAtLeast(1)
        val distributionRows = listOf(
            "5" to (binding.ratingBar5 to binding.ratingCount5Tv),
            "4" to (binding.ratingBar4 to binding.ratingCount4Tv),
            "3" to (binding.ratingBar3 to binding.ratingCount3Tv),
            "2" to (binding.ratingBar2 to binding.ratingCount2Tv),
            "1" to (binding.ratingBar1 to binding.ratingCount1Tv)
        )
        distributionRows.forEach { (key, views) ->
            val count = data.distribution[key] ?: 0
            views.first.progress = (count * 100) / total
            views.second.text = count.toString()
        }

        if (data.reviews.isNotEmpty()) {
            binding.emptyReviewTv.visibility = View.GONE
            binding.reviewsRv.visibility = View.VISIBLE

            if (reviewAdapter == null) {
                reviewAdapter = AdapterReview(
                    data.reviews,
                    currentUserId,
                    onDeleteClick = ::showDeleteConfirmation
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
        ApiClient.getApiService(this).getMyReview(bookId)
            .enqueue(object : Callback<MyReviewResponse> {
                override fun onResponse(call: Call<MyReviewResponse>, response: Response<MyReviewResponse>) {
                    if (response.isSuccessful) {
                        myExistingReview = response.body()?.data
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
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded)
        dialog.show()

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

        myExistingReview?.let { existing ->
            selectedRating = existing.rating.coerceIn(0, 5)
            reviewEditText.setText(existing.review.orEmpty())
            charCountTv.text = "${existing.review?.length ?: 0}/1000"
            ratingLabelTv.text = ratingLabels[selectedRating]
            renderStars(stars, selectedRating)
        }

        stars.forEachIndexed { index, imageView ->
            imageView.setOnClickListener {
                selectedRating = index + 1
                ratingLabelTv.text = ratingLabels[selectedRating]
                renderStars(stars, selectedRating)
            }
        }

        reviewEditText.doAfterTextChanged { s ->
            charCountTv.text = "${s?.length ?: 0}/1000"
        }

        cancelBtn.setOnClickListener { dialog.dismiss() }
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

        ApiClient.getApiService(this).submitReview(ReviewRequest(bookId, rating, reviewText))
            .enqueue(object : Callback<MyReviewResponse> {
                override fun onResponse(call: Call<MyReviewResponse>, response: Response<MyReviewResponse>) {
                    val body = response.body()
                    if (response.isSuccessful && body != null) {
                        networkHandler.showToast("Ulasan berhasil disimpan!")
                        myExistingReview = body.data
                        binding.writeReviewBtn.text = "Edit Ulasan Saya"
                        loadReviews(bookId)
                    } else {
                        networkHandler.showToast("Gagal menyimpan ulasan. Silakan coba lagi.")
                    }
                }

                override fun onFailure(call: Call<MyReviewResponse>, t: Throwable) {
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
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
            .setNegativeButton("Batal") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun deleteReview(reviewId: Int) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        ApiClient.getApiService(this).deleteReview(reviewId)
            .enqueue(object : Callback<DeleteReviewResponse> {
                override fun onResponse(call: Call<DeleteReviewResponse>, response: Response<DeleteReviewResponse>) {
                    if (response.isSuccessful) {
                        networkHandler.showToast("Ulasan berhasil dihapus.")
                        myExistingReview = null
                        binding.writeReviewBtn.text = "Tulis Ulasan"
                        loadReviews(bookData.id)
                    } else {
                        networkHandler.showToast("Gagal menghapus ulasan.")
                    }
                }

                override fun onFailure(call: Call<DeleteReviewResponse>, t: Throwable) {
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }
            })
    }

    private fun userProfileCheck() {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        ApiClient.getApiService(this).checkUserProfile()
            .enqueue(object : Callback<ProfileCheckResponse> {
                override fun onResponse(call: Call<ProfileCheckResponse>, response: Response<ProfileCheckResponse>) {
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { results ->
                            binding.rentBookBtn.setOnClickListener {
                                if (results.status == true) {
                                    if (bookData.stock > 0) {
                                        showRentDetailDialog(bookData.id)
                                    } else {
                                        networkHandler.showToast("Buku tidak dapat dipinjam karena stok habis!")
                                    }
                                } else {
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
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }
            })
    }

    private fun changeProfileConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Profil Belum Lengkap")
            .setMessage("Anda perlu melengkapi profil untuk meminjam buku!")
            .setPositiveButton("Lengkapi Profil") { _, _ ->
                startActivity(Intent(this, ProfileEditActivity::class.java))
            }
            .setNegativeButton("Kembali") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun showRentDetailDialog(bookId: Int) {
        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Pengajuan Pinjam Buku")
            .setMessage("Apakah Anda yakin ingin meminjam buku ini? Pastikan Anda sudah berada di perpustakaan untuk mengambil buku!")
            .setPositiveButton("Ya") { _, _ -> sendRentRequest(bookId) }
            .setNegativeButton("Batalkan") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun sendRentRequest(bookId: Int) {
        if (!networkHandler.hasNetworkConnection()) {
            networkHandler.showToast("Tidak ada koneksi internet. Silakan periksa koneksi Anda.")
            return
        }

        ApiClient.getApiService(this).rentRequest(RentRequest(bookId))
            .enqueue(object : Callback<RentResponse> {
                override fun onResponse(call: Call<RentResponse>, response: Response<RentResponse>) {
                    networkHandler.handleResponse(
                        response,
                        onSuccess = { rentSuccessDialog() },
                        onError = { errorMessage ->
                            networkHandler.showToast("Gagal mengajukan peminjaman: $errorMessage")
                        }
                    )
                }

                override fun onFailure(call: Call<RentResponse>, t: Throwable) {
                    networkHandler.showToast(networkHandler.handleNetworkError(t))
                }
            })
    }

    private fun rentSuccessDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.rent_success_dialog, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.show()

        dialogView.findViewById<Button>(R.id.confirmBtn).setOnClickListener {
            dialog.dismiss()
        }
    }
}
