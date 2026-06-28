package com.lanmusic.player

import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkUtil {
    /** 返回设备在局域网中的 IPv4 地址（优先内网地址）。无网络时返回 null。 */
    fun getLocalIpAddress(): String? {
        var fallback: String? = null
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        if (addr.isSiteLocalAddress) return host
                        if (fallback == null) fallback = host
                    }
                }
            }
        } catch (_: Exception) {
        }
        return fallback
    }
}
