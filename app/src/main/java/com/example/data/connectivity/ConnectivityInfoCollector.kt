package com.example.data.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import com.example.model.ConnectivityInfo
import java.net.Inet4Address
import java.net.Inet6Address

class ConnectivityInfoCollector(private val context: Context) {

    @Suppress("DEPRECATION")
    fun collect(): ConnectivityInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

        val privacyNotes = mutableListOf(
            "All connectivity diagnostics remain strictly local and are never transmitted.",
            "Wi-Fi SSID/BSSID and MAC addresses are intentionally omitted to avoid requesting Location permission."
        )

        val activeNetwork = cm?.activeNetwork
        val capabilities = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProperties = activeNetwork?.let { cm.getLinkProperties(it) }

        val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isValidated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val isConnected = activeNetwork != null && hasInternet
        val isVpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEthernet = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

        val activeTransport = when {
            !isConnected -> "Offline"
            isWifi -> "Wi-Fi"
            isCellular -> "Mobile Data"
            isEthernet -> "Ethernet"
            isVpn -> "VPN"
            else -> "Other Network"
        }

        val connectionStatus = when {
            isConnected && isValidated -> "Connected (Validated)"
            isConnected -> "Connected (Unvalidated)"
            else -> "Disconnected"
        }

        val wifiEnabled = runCatching { wm?.isWifiEnabled }.getOrNull()

        val wifiInfo: WifiInfo? = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && capabilities?.transportInfo is WifiInfo ->
                capabilities.transportInfo as? WifiInfo
            else -> runCatching { wm?.connectionInfo }.getOrNull()
        }

        val wifiLinkSpeed = if (isWifi) wifiInfo?.linkSpeed?.takeIf { it > 0 } else null
        val wifiFrequency = if (isWifi) wifiInfo?.frequency?.takeIf { it > 0 } else null
        val wifiRssi = if (isWifi) wifiInfo?.rssi?.takeIf { it in -126..-1 } else null
        val wifiStandard = if (isWifi && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (wifiInfo?.wifiStandard) {
                android.net.wifi.ScanResult.WIFI_STANDARD_LEGACY -> "802.11a/b/g"
                android.net.wifi.ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4 (802.11n)"
                android.net.wifi.ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5 (802.11ac)"
                android.net.wifi.ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6 (802.11ax)"
                android.net.wifi.ScanResult.WIFI_STANDARD_11BE -> "Wi-Fi 7 (802.11be)"
                else -> null
            }
        } else null

        val addresses = linkProperties?.linkAddresses?.map { it.address }.orEmpty()
        val ipv4 = addresses.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }?.hostAddress
        val ipv6 = addresses.firstOrNull { it is Inet6Address && !it.isLoopbackAddress }
            ?.hostAddress
            ?.substringBefore('%')

        val isMetered = capabilities?.let {
            !it.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }
        val downKbps = capabilities?.linkDownstreamBandwidthKbps?.takeIf { it > 0 }
        val upKbps = capabilities?.linkUpstreamBandwidthKbps?.takeIf { it > 0 }

        val operatorName = runCatching {
            tm?.networkOperatorName?.takeIf { it.isNotBlank() }
        }.getOrNull()

        val simState = runCatching {
            when (tm?.simState) {
                TelephonyManager.SIM_STATE_READY -> "Ready"
                TelephonyManager.SIM_STATE_ABSENT -> "No SIM"
                TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN Required"
                TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK Required"
                TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "Network Locked"
                TelephonyManager.SIM_STATE_NOT_READY -> "Not Ready"
                else -> "Unknown"
            }
        }.getOrNull()

        val mobileType = try {
            // dataNetworkType requires READ_PHONE_STATE on API 30+; gracefully report restricted if SecurityException
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mapNetworkType(tm?.dataNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN)
            } else {
                null
            }
        } catch (_: SecurityException) {
            privacyNotes.add("Detailed cellular radio generation requires READ_PHONE_STATE permission, which DeviceInfo does not request by default.")
            "Restricted (Permission not requested)"
        } catch (_: Throwable) {
            null
        }

        return ConnectivityInfo(
            isConnected = isConnected,
            connectionStatus = connectionStatus,
            activeTransport = activeTransport,
            wifiEnabled = wifiEnabled,
            wifiConnected = isWifi,
            wifiLinkSpeedMbps = wifiLinkSpeed,
            wifiFrequencyMhz = wifiFrequency,
            wifiRssiDbm = wifiRssi,
            wifiStandard = wifiStandard,
            ipv4Address = ipv4,
            ipv6Address = ipv6,
            isMetered = isMetered,
            isVpnActive = isVpn,
            downstreamBandwidthKbps = downKbps,
            upstreamBandwidthKbps = upKbps,
            mobileNetworkOperator = operatorName,
            mobileNetworkType = mobileType,
            simState = simState,
            privacyNotes = privacyNotes
        )
    }

    @Suppress("DEPRECATION")
    private fun mapNetworkType(type: Int): String? = when (type) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
        TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G UMTS/HSPA"
        TelephonyManager.NETWORK_TYPE_EDGE,
        TelephonyManager.NETWORK_TYPE_GPRS -> "2G EDGE/GPRS"
        TelephonyManager.NETWORK_TYPE_UNKNOWN -> null
        else -> "Cellular ($type)"
    }
}
