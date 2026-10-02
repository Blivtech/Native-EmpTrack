package com.blivtech.emptrack.ui.offline

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.R
import com.blivtech.emptrack.ui.BaseActivity

class OfflineActivity : AppCompatActivity() {

    private lateinit var connectivityManager: ConnectivityManager

    private var networkCallback:
            ConnectivityManager.NetworkCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_offline)

        connectivityManager =
            getSystemService(Context.CONNECTIVITY_SERVICE)
                    as ConnectivityManager
    }

    override fun onStart() {
        super.onStart()

        startNetworkMonitoring()

        // Check immediately
        if (isInternetAvailable()) {

            closeOfflineScreen()
        }
    }

    override fun onStop() {
        super.onStop()

        stopNetworkMonitoring()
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

                        if (isInternetAvailable()) {

                            closeOfflineScreen()
                        }
                    }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    capabilities: NetworkCapabilities
                ) {

                    val online =
                        capabilities.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_INTERNET
                        ) &&
                                capabilities.hasCapability(
                                    NetworkCapabilities.NET_CAPABILITY_VALIDATED
                                )

                    if (online) {

                        runOnUiThread {

                            closeOfflineScreen()
                        }
                    }
                }

                override fun onLost(
                    network: Network
                ) {
                    // Still offline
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
    // CLOSE OFFLINE SCREEN
    // ---------------------------------------------------------

    private fun closeOfflineScreen() {

        BaseActivity.offlineActivityClosed()

        finish()
    }
}