package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class NetworkStatusMonitor(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun isCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return true
        return try {
            val activeNetwork = cm.activeNetwork ?: return false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            hasInternetAccess(capabilities)
        } catch (_: Exception) {
            true
        }
    }

    val isOnline: Flow<Boolean> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            trySend(true)
            close()
            return@callbackFlow
        }

        val activeNetworks = mutableSetOf<Network>()

        fun refreshState() {
            val anyConnected = try {
                activeNetworks.any { network ->
                    hasInternetAccess(cm.getNetworkCapabilities(network))
                } || isCurrentlyOnline()
            } catch (_: Exception) {
                isCurrentlyOnline()
            }
            trySend(anyConnected)
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                activeNetworks.add(network)
                refreshState()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                if (hasInternetAccess(networkCapabilities)) {
                    activeNetworks.add(network)
                } else {
                    activeNetworks.remove(network)
                }
                val hasActive = activeNetworks.isNotEmpty() || isCurrentlyOnline()
                trySend(hasActive)
            }

            override fun onLost(network: Network) {
                activeNetworks.remove(network)
                val remainingConnected = try {
                    activeNetworks.any { net ->
                        hasInternetAccess(cm.getNetworkCapabilities(net))
                    }
                } catch (_: Exception) {
                    false
                }
                trySend(remainingConnected)
            }

            override fun onUnavailable() {
                activeNetworks.clear()
                trySend(false)
            }
        }

        // Emit initial state immediately
        trySend(isCurrentlyOnline())

        val registered = try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            true
        } catch (_: Exception) {
            try {
                cm.registerDefaultNetworkCallback(callback)
                true
            } catch (_: Exception) {
                false
            }
        }

        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()

    companion object {
        internal fun hasInternetAccess(capabilities: NetworkCapabilities?): Boolean {
            if (capabilities == null) return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }
}
