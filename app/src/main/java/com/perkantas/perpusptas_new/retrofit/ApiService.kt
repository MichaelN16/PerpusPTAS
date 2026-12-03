package com.perkantas.perpusptas_new.retrofit

import com.perkantas.perpusptas_new.Constants
import com.perkantas.perpusptas_new.model.BookResponse
import com.perkantas.perpusptas_new.model.CategoryResponse
import com.perkantas.perpusptas_new.model.DigitalMaterialCategoryResponse
import com.perkantas.perpusptas_new.model.DigitalMaterialResponse
import com.perkantas.perpusptas_new.model.SectionResponse
import com.perkantas.perpusptas_new.model.LoginRequest
import com.perkantas.perpusptas_new.model.LoginResponse
import com.perkantas.perpusptas_new.model.MyProfileRequest
import com.perkantas.perpusptas_new.model.MyProfileResponse
import com.perkantas.perpusptas_new.model.NotificationResponse
import com.perkantas.perpusptas_new.model.PasswordChangeRequest
import com.perkantas.perpusptas_new.model.PasswordChangeResponse
import com.perkantas.perpusptas_new.model.PasswordResetResponse
import com.perkantas.perpusptas_new.model.ProfileCheckResponse
import com.perkantas.perpusptas_new.model.RegisterRequest
import com.perkantas.perpusptas_new.model.RegisterResponse
import com.perkantas.perpusptas_new.model.RentHistoryResponse
import com.perkantas.perpusptas_new.model.RentRequest
import com.perkantas.perpusptas_new.model.RentResponse
import com.perkantas.perpusptas_new.model.ReviewRequest
import com.perkantas.perpusptas_new.model.ReviewResponse
import com.perkantas.perpusptas_new.model.MyReviewResponse
import com.perkantas.perpusptas_new.model.DeleteReviewResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    //login
    @POST(Constants.LOGIN_URL)
    fun login (@Body request: LoginRequest): Call<LoginResponse>

    //login with google
    @POST(Constants.LOGIN_GOOGLE_URL)
    fun loginGoogle (@Body request: com.perkantas.perpusptas_new.model.GoogleLoginRequest): Call<LoginResponse>

    //register
    @POST(Constants.REGISTER_URL)
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    //load books list
    @GET(Constants.INDEX_URL)
    fun getBookIndex(
        @Query("page") page: Int,
        @Query("total_pages") totalPages: Int,
        @Query("category") category: Int? = null
    ): Call<BookResponse>

    @GET(Constants.SEARCH_URL)
    fun searchBooks(
        @Query("title") title: String,
        @Query("page") page: Int? = 1
    ): Call<BookResponse>

    // get user profile
    @GET(Constants.PROFILE_URL)
    fun getUserProfile(): Call<MyProfileResponse>

    //get category for viewPager tab
    @GET(Constants.CATEGORY_URL)
    fun getCategories(): Call<CategoryResponse>

    @GET(Constants.SECTION_URL)
    fun getSections(): Call<SectionResponse>

    //update user info
    @POST(Constants.PROFILE_URL)
    fun updateUserProfile(
        @Body request: MyProfileRequest): Call<MyProfileResponse>

    //check user profile is filled or not
    @GET(Constants.PROFILE_CHECK)
    fun checkUserProfile(): Call<ProfileCheckResponse>

    @POST(Constants.RENT_URL)
    fun rentRequest(
        @Body request: RentRequest): Call<RentResponse>

    @GET(Constants.RENT_URL)
    fun getRentList(
        @Query("type") type: String
    ): Call<RentHistoryResponse> //query status

    @GET(Constants.NOTIFICATION_URL)
    fun getNotification(): Call<NotificationResponse>

    @POST(Constants.NOTIFICATION_URL_READ)
    fun sendReadMark(
        @Path("id") notificationId: String) : Call<NotificationResponse>

    @POST(Constants.PASSWORD_CHANGE_URL)
    fun passwordChange(
        @Body request: PasswordChangeRequest) : Call<PasswordChangeResponse>

    @FormUrlEncoded
    @POST(Constants.PASSWORD_RESET)
    fun passwordReset(
        @Field("email") email:String
    ) : Call<PasswordResetResponse>

    // Book Reviews
    @GET("${Constants.REVIEW_URL}/{book_id}")
    fun getBookReviews(
        @Path("book_id") bookId: Int
    ): Call<ReviewResponse>

    @POST(Constants.REVIEW_URL)
    fun submitReview(
        @Body request: ReviewRequest
    ): Call<MyReviewResponse>

    @GET("${Constants.REVIEW_URL}/{book_id}/my-review")
    fun getMyReview(
        @Path("book_id") bookId: Int
    ): Call<MyReviewResponse>

    @DELETE("${Constants.REVIEW_URL}/{review_id}")
    fun deleteReview(
        @Path("review_id") reviewId: Int
    ): Call<DeleteReviewResponse>

    // Digital Materials
    @GET(Constants.DIGITAL_MATERIALS_URL)
    fun getDigitalMaterials(
        @Query("page") page: Int,
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("source_type") sourceType: String? = null
    ): Call<DigitalMaterialResponse>

    @GET(Constants.DIGITAL_MATERIAL_CATEGORIES_URL)
    fun getDigitalMaterialCategories(): Call<DigitalMaterialCategoryResponse>

    @POST(Constants.DIGITAL_MATERIAL_ACCESS_URL)
    fun trackDigitalMaterialAccess(
        @Path("id") materialId: Int
    ): Call<Void>

    // In-app update
    @GET(Constants.APP_VERSION_URL)
    fun getAppVersion(): Call<com.perkantas.perpusptas_new.model.AppVersionResponse>
}