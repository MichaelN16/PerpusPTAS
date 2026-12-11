package com.perkantas.perpusptas_new.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.R as MaterialR
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityMainBinding
import com.perkantas.perpusptas_new.fragment.AccountFragment
import com.perkantas.perpusptas_new.fragment.DigitalMaterialFragment
import com.perkantas.perpusptas_new.fragment.HistoryFragment
import com.perkantas.perpusptas_new.fragment.LibraryFragment
import com.perkantas.perpusptas_new.fragment.NotificationFragment
import com.perkantas.perpusptas_new.model.AppVersionResponse
import com.perkantas.perpusptas_new.retrofit.ApiClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    private lateinit var sessionManager: SessionManager

    private lateinit var fragmentLibrary: Fragment
    private lateinit var fragmentDigitalMaterial: Fragment
    private lateinit var fragmentHistory: Fragment
    private lateinit var fragmentNotification: Fragment
    private lateinit var fragmentAccount: Fragment
    val fm: FragmentManager = supportFragmentManager
    lateinit var active: Fragment

    private lateinit var menu: Menu
    private lateinit var menuItem: MenuItem
    private lateinit var bottomNavigationView: BottomNavigationView

    // Declare the launcher at the top of your Activity/Fragment:
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            // FCM SDK (and your app) can post notifications.
        } else {
            // Inform user that that your app will not show notifications.
            showToast("Notifikasi tidak diizinkan")
        }
    }

    private fun askNotificationPermission() {
        // This is only necessary for API level >= 33 (TIRAMISU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                // FCM SDK (and your app) can post notifications.
            } else if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                // In an educational UI, explain to the user why your app requires this
                // permission for a specific feature to behave as expected, and what
                // features are disabled if it's declined. 
                showToast("Notifikasi diperlukan untuk memberitahu Anda tentang aktivitas perpustakaan")
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                // Directly ask for the permission
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        askNotificationPermission()

        //mengaktifkan fungsi bottom nav
        setUpBottomNav(savedInstanceState)

        if (savedInstanceState == null && sessionManager.isLoggedIn()) {
            checkForAppUpdate()
        }
    }

    private fun checkForAppUpdate() {
        ApiClient.getApiService(this).getAppVersion()
            .enqueue(object : Callback<AppVersionResponse> {
                override fun onResponse(
                    call: Call<AppVersionResponse>,
                    response: Response<AppVersionResponse>
                ) {
                    val data = response.body() ?: return
                    if (isFinishing || isDestroyed) return
                    val currentCode = packageManager.getPackageInfo(packageName, 0).longVersionCode
                    if (data.versionCode > currentCode) {
                        startActivity(
                            Intent(this@MainActivity, UpdateActivity::class.java).apply {
                                putExtra(UpdateActivity.EXTRA_VERSION_NAME, data.versionName)
                                putExtra(UpdateActivity.EXTRA_CHANGELOG, data.changelog)
                                putExtra(UpdateActivity.EXTRA_FORCE_UPDATE, data.forceUpdate)
                                putExtra(UpdateActivity.EXTRA_DOWNLOAD_URL, data.downloadUrl)
                            }
                        )
                    }
                }

                override fun onFailure(call: Call<AppVersionResponse>, t: Throwable) {
                    // Silent: update check must never block the app
                }
            })
    }

    private fun setUpBottomNav(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            fragmentLibrary = LibraryFragment()
            fragmentDigitalMaterial = DigitalMaterialFragment()
            fragmentHistory = HistoryFragment()
            fragmentNotification = NotificationFragment()
            fragmentAccount = AccountFragment()
            fm.beginTransaction()
                .add(R.id.container, fragmentLibrary, "library").show(fragmentLibrary)
                .add(R.id.container, fragmentDigitalMaterial, "digital_material").hide(fragmentDigitalMaterial)
                .add(R.id.container, fragmentHistory, "history").hide(fragmentHistory)
                .add(R.id.container, fragmentNotification, "notification").hide(fragmentNotification)
                .add(R.id.container, fragmentAccount, "account").hide(fragmentAccount)
                .commit()
            active = fragmentLibrary
        } else {
            fragmentLibrary = fm.findFragmentByTag("library") ?: LibraryFragment()
            fragmentDigitalMaterial = fm.findFragmentByTag("digital_material") ?: DigitalMaterialFragment()
            fragmentHistory = fm.findFragmentByTag("history") ?: HistoryFragment()
            fragmentNotification = fm.findFragmentByTag("notification") ?: NotificationFragment()
            fragmentAccount = fm.findFragmentByTag("account") ?: AccountFragment()
            active = listOf(
                fragmentLibrary,
                fragmentDigitalMaterial,
                fragmentHistory,
                fragmentNotification,
                fragmentAccount
            ).firstOrNull { !it.isHidden } ?: fragmentLibrary
        }

        bottomNavigationView = findViewById(R.id.nav_view)
        menu = bottomNavigationView.menu
        menuItem = menu.getItem(0)
        menuItem.isChecked = true
        animateSelectedIcon(0)

        bottomNavigationView.setOnItemSelectedListener { item ->
            when(item.itemId){
                R.id.navigation_library->{
                    callFragment(0, fragmentLibrary)
                    true
                }
                R.id.navigation_digital_material->{
                    callFragment(1, fragmentDigitalMaterial)
                    true
                }
                R.id.navigation_history->{
                    callFragment(2, fragmentHistory)
                    true
                }
                R.id.navigation_notifications->{
                    callFragment(3, fragmentNotification)
                    true
                }
                R.id.navigation_account->{
                    callFragment(4, fragmentAccount)
                    true
                }
                else -> false
            }
        }
    }

    private fun callFragment(index: Int, fragment: Fragment){
        if (sessionManager.isLoggedIn() || index == 0 || index == 1) {
            // Allow access to the fragment if logged in, or for Buku (0) and Materi Digital (1)
            menuItem = menu.getItem(index)
            menuItem.isChecked = true
            animateSelectedIcon(index)
            fm.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .hide(active)
                .show(fragment)
                .commit()
            active = fragment
        } else {
            // Handle the case where the user is not logged in and attempting to access other fragments
            showToast("Silahkan masuk akun untuk menggunakan fitur ini")
            // Redirect to the login screen
            startActivity(Intent(this, VerificationActivity::class.java))
            finish()
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun animateSelectedIcon(index: Int) {
        val menuView = bottomNavigationView.getChildAt(0) as? ViewGroup ?: return
        val itemView = menuView.getChildAt(index) as? ViewGroup ?: return
        val iconView = itemView.findViewById<ImageView>(MaterialR.id.navigation_bar_item_icon_view) ?: return

        iconView.animate().cancel()
        iconView.scaleX = 0.92f
        iconView.scaleY = 0.92f
        iconView.animate()
            .scaleX(1.12f)
            .scaleY(1.12f)
            .setDuration(120)
            .setInterpolator(OvershootInterpolator(1.1f))
            .withEndAction {
                iconView.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(120)
                    .start()
            }
            .start()
    }
}