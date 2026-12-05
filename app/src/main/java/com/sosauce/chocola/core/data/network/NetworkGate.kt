package com.sosauce.chocola.core.data.network

import okhttp3.Call
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Process-wide gate for ByMusic-owned HTTP, including response streams still being read. */
internal class NetworkGate(private val blockedMessage: () -> String) {
    private val lock = Any()
    private val ready = CountDownLatch(1)
    private val active = mutableSetOf<Call>()

    @Volatile
    private var allowed = false

    fun setAllowed(value: Boolean) = synchronized(lock) {
        allowed = value
        if (!value) active.toList().forEach(Call::cancel)
        ready.countDown()
    }

    fun configure(builder: OkHttpClient.Builder): OkHttpClient.Builder = builder
        .eventListenerFactory {
            object : EventListener() {
                override fun callStart(call: Call) = synchronized(lock) {
                    // Keep queued and running calls registered, including after execute() returns.
                    active.add(call)
                    if (ready.count == 0L && !allowed) call.cancel()
                    Unit
                }

                override fun callEnd(call: Call) = remove(call)

                override fun callFailed(call: Call, ioe: IOException) = remove(call)
            }
        }
        .addInterceptor { chain ->
            // Cold startup must not send anything before persisted policy is known.
            // A short bounded wait avoids dropping normal startup playback/cover requests.
            try {
                ready.await(2, TimeUnit.SECONDS)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException(blockedMessage(), e)
            }
            if (!allowed) throw IOException(blockedMessage())
            if (chain.call().isCanceled()) throw IOException("Canceled")
            chain.proceed(chain.request())
        }

    fun protectDns(delegate: Dns): Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            // A DNS lookup already inside Android's resolver cannot be interrupted by OkHttp.
            if (!allowed) throw UnknownHostException(blockedMessage())
            return delegate.lookup(hostname)
        }
    }

    private fun remove(call: Call) {
        synchronized(lock) { active.remove(call) }
    }
}
