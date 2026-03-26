package com.perkantas.perpusptas_new.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.ActivityMainBinding
import com.perkantas.perpusptas_new.fragment.AccountFragment
import com.perkantas.perpusptas_new.fragment.HistoryFragment
import com.perkantas.perpusptas_new.fragment.LibraryFragment
import com.perkantas.perpusptas_new.fragment.NotificationFragment

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    private lateinit var sessionManager: SessionManager

    private val fragmentLibrary: Fragment = LibraryFragment()
    private val fragmentHistory: Fragment = HistoryFragment()
    private val fragmentNotification: Fragment = NotificationFragment()
    private val fragmentAccount: Fragment = AccountFragment()
    val fm: FragmentManager = supportFragmentManager
    var active: Fragment = fragmentLibrary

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
        setUpBottomNav()
    }

    private fun setUpBottomNav() {
        fm.beginTransaction().add(R.id.container, fragmentLibrary).show(fragmentLibrary).commit()
        fm.beginTransaction().add(R.id.container, fragmentHistory).hide(fragmentHistory).commit()
        fm.beginTransaction().add(R.id.container, fragmentNotification).hide(fragmentNotification).commit()
        fm.beginTransaction().add(R.id.container, fragmentAccount).hide(fragmentAccount).commit()

        bottomNavigationView = findViewById(R.id.nav_view)
        menu = bottomNavigationView.menu
        menuItem = menu.getItem(0)
        menuItem.isChecked = true

        bottomNavigationView.setOnNavigationItemSelectedListener { item ->
            when(item.itemId){
                R.id.navigation_library->{
                    callFragment(0, fragmentLibrary)
                }
                R.id.navigation_history->{
                    callFragment(1, fragmentHistory)
                }
                R.id.navigation_notifications->{
                    callFragment(2, fragmentNotification)
                }
                R.id.navigation_account->{
                    callFragment(3, fragmentAccount)
                }
            }
            false
        }
    }

    private fun callFragment(index: Int, fragment: Fragment){
        if (sessionManager.isLoggedIn() || index == 0) {
            // Allow access to the fragment if the user is logged in or if it's the LibraryFragment (index 0)
            menuItem = menu.getItem(index)
            menuItem.isChecked = true
            fm.beginTransaction().hide(active).show(fragment).commit()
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
}