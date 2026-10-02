package com.blivtech.emptrack.ui

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.blivtech.emptrack.ui.offline.OfflineActivity

abstract class BaseActivity : AppCompatActivity() {

    private lateinit var connectivityManager: ConnectivityManager

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupFullscreen()

        connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE)
                    as ConnectivityManager
    }

    // ---------------------------------------------------------
    // ACTIVITY START
    // ---------------------------------------------------------

    override fun onStart() {
        super.onStart()

        startNetworkMonitoring()

        // Check immediately
        checkInternetConnection()
    }

    // ---------------------------------------------------------
    // ACTIVITY STOP
    // ---------------------------------------------------------

    override fun onStop() {
        super.onStop()

        stopNetworkMonitoring()
    }

    // ---------------------------------------------------------
    // FULLSCREEN
    // ---------------------------------------------------------

    private fun setupFullscreen() {

        // Disable dark mode
        AppCompatDelegate.setDefaultNightMode(
            AppCompatDelegate.MODE_NIGHT_NO
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            WindowCompat.setDecorFitsSystemWindows(
                window,
                false
            )

            val controller =
                WindowInsetsControllerCompat(
                    window,
                    window.decorView
                )

            controller.hide(
                WindowInsetsCompat.Type.statusBars() or
                        WindowInsetsCompat.Type.navigationBars()
            )

            controller.systemBarsBehavior =
                WindowInsetsControllerCompat
                    .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        } else {

            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }
    }

    // ---------------------------------------------------------
    // INTERNET CHECK
    // ---------------------------------------------------------

    private fun isInternetAvailable(): Boolean {

        val network =
            connectivityManager.activeNetwork
                ?: return false

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) &&
                capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_VALIDATED
                )
    }

    // ---------------------------------------------------------
    // NETWORK MONITOR
    // ---------------------------------------------------------

    private fun startNetworkMonitoring() {

        if (networkCallback != null) {
            return
        }

        networkCallback =
            object : ConnectivityManager.NetworkCallback() {

                override fun onAvailable(
                    network: Network
                ) {

                    runOnUiThread {

                        // Network is available.
                        // Check actual internet.
                        if (isInternetAvailable()) {
                            // Online
                        }
                    }
                }

                override fun onLost(
                    network: Network
                ) {

                    runOnUiThread {

                        showOfflineScreen()
                    }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {

                    val online =
                        networkCapabilities.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_INTERNET
                        ) &&
                                networkCapabilities.hasCapability(
                                    NetworkCapabilities.NET_CAPABILITY_VALIDATED
                                )

                    runOnUiThread {

                        if (!online) {

                            showOfflineScreen()
                        }
                    }
                }
            }

        try {

            connectivityManager.registerDefaultNetworkCallback(
                networkCallback!!
            )

        } catch (e: Exception) {

            e.printStackTrace()

            networkCallback = null
        }
    }

    // ---------------------------------------------------------
    // STOP NETWORK MONITOR
    // ---------------------------------------------------------

    private fun stopNetworkMonitoring() {

        networkCallback?.let { callback ->

            try {

                connectivityManager.unregisterNetworkCallback(
                    callback
                )

            } catch (e: Exception) {

                e.printStackTrace()
            }
        }

        networkCallback = null
    }

    // ---------------------------------------------------------
    // CHECK CURRENT CONNECTION
    // ---------------------------------------------------------

    private fun checkInternetConnection() {

        if (!isInternetAvailable()) {

            showOfflineScreen()
        }
    }

    // ---------------------------------------------------------
    // SHOW OFFLINE SCREEN
    // ---------------------------------------------------------

    private fun showOfflineScreen() {

        if (isOfflineActivityOpen) {
            return
        }

        isOfflineActivityOpen = true

        val intent =
            Intent(
                this,
                OfflineActivity::class.java
            )

        startActivity(intent)
    }

    // ---------------------------------------------------------
    // OFFLINE ACTIVITY CLOSED
    // ---------------------------------------------------------

    companion object {

        @Volatile
        private var isOfflineActivityOpen = false

        fun offlineActivityClosed() {

            isOfflineActivityOpen = false
        }
    }
}