package com.bebshaos.app

import android.app.Application
import com.bebshaos.app.di.AppContainer

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.bebshaos.app.sync.SyncWorker

class BebshaApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        SyncWorker.schedulePeriodicSync(this)
        registerNetworkSyncListener()
    }

    private fun registerNetworkSyncListener() {
        try {
            val connectivityManager = getSystemService(ConnectivityManager::class.java) ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()

            connectivityManager.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    super.onAvailable(network)
                    // Trigger immediate sync as soon as mobile data or Wi-Fi becomes available
                    SyncWorker.triggerImmediateSync(applicationContext)
                }
            })
        } catch (e: Exception) {
            android.util.Log.e("BebshaApp", "Failed to register network sync callback", e)
        }
    }
}
