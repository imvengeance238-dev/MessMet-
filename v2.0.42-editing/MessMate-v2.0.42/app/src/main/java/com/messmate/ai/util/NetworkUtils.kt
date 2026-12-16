package com.messmate.ai.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object NetworkUtils {
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasTransport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        return hasInternet && hasTransport
    }

    fun isNetworkException(throwable: Throwable): Boolean {
        var cur: Throwable? = throwable
        while (cur != null) {
            if (cur is UnknownHostException || cur is ConnectException || cur is SocketTimeoutException) {
                return true
            }
            val msg = cur.message.orEmpty().lowercase()
            if (msg.contains("unable to resolve host") ||
                msg.contains("no address associated with hostname") ||
                msg.contains("failed to connect") ||
                msg.contains("network is unreachable") ||
                msg.contains("timeout")
            ) {
                return true
            }
            cur = cur.cause
        }
        return false
    }

    fun offlineActionMessage(isBangla: Boolean): String = if (isBangla) {
        "ইন্টারনেট সংযোগ বিচ্ছিন্ন! কোনো পরিবর্তন করতে হলে অনলাইন থাকুন।"
    } else {
        "No internet connection! Please connect to the internet to make changes."
    }

    fun offlineLoginMessage(isBangla: Boolean): String = if (isBangla) {
        "ইন্টারনেট সংযোগ নেই। লগইন করতে অনুগ্রহ করে ইন্টারনেট চালু করুন।"
    } else {
        "No internet connection. Please turn on your internet to sign in."
    }
}

object OfflineNoticeBus {
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var isBangla: Boolean = true

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun isOnline(): Boolean {
        val ctx = appContext ?: return true
        return NetworkUtils.isOnline(ctx)
    }

    fun requireOnline(): Boolean {
        if (isOnline()) return true
        notifyOffline()
        return false
    }

    fun notifyOffline() {
        _notice.value = NetworkUtils.offlineActionMessage(isBangla)
    }

    fun clear() {
        _notice.value = null
    }
}
