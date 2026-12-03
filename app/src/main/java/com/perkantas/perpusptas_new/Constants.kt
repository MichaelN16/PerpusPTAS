package com.perkantas.perpusptas_new

object Constants {
    // WARNING: Do not commit local/test URLs to production. Use HTTPS and the production domain.
    const val BASE_URL = "https://perpustakaan.perkantas-semarang.org"
    const val LOGIN_URL = "/api/login"
    const val LOGIN_GOOGLE_URL = "/api/login/google"
    const val REGISTER_URL = "/api/register"
    const val PROFILE_URL = "/api/myProfile"
    const val CATEGORY_URL = "/api/categories"
    const val SECTION_URL = "/api/sections"
    const val INDEX_URL = "/api/index"
    const val SEARCH_URL = "/api/search"
    const val PROFILE_CHECK = "/api/checkProfile"
    const val RENT_URL = "/api/rent"
    const val NOTIFICATION_URL = "/api/notifications"
    const val NOTIFICATION_URL_READ = "/api/notifications/{id}"
    const val PASSWORD_CHANGE_URL = "/api/change-password-dummy"
    const val PASSWORD_RESET = "/api/forgot-password"
    const val REVIEW_URL = "/api/reviews"
    const val MY_REVIEW_URL = "/api/reviews/{book_id}/my-review"
    const val DIGITAL_MATERIALS_URL = "/api/digital-materials"
    const val DIGITAL_MATERIAL_CATEGORIES_URL = "/api/digital-materials/categories"
    const val DIGITAL_MATERIAL_ACCESS_URL = "/api/digital-materials/{id}/access"
    const val APP_VERSION_URL = "/api/app-version"
    const val APP_VERSION_DOWNLOAD_URL = "/api/app-version/download"
}