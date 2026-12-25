package com.schedule1.recomp

import android.app.Activity
import android.graphics.Bitmap
import android.view.View
import android.view.WindowManager
import android.widget.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.security.Security
import org.bouncycastle.jce.provider.BouncyCastleProvider

class SteamPanel(private val activity: Activity, private val container: LinearLayout,
                 private val labels: Array<String>, private val host: Host) {
    interface Host {
        fun busy(value: Boolean)
        fun installed(): Boolean
        fun convert(path: File)
        fun progress(message: String, permille: Int)
        fun finishSteam(message: String)
    }
    private val qr = ImageView(activity).apply { visibility = View.GONE; container.addView(this) }
    private fun button(index: Int, click: () -> Unit) = Button(activity).apply {
        text = labels[index]
        setOnClickListener { click() }
        container.addView(this)
    }
    private val install = DepotInstall(activity)
    @Volatile private var running = false
    @Volatile private var worker: Thread? = null
    private val start = button(9) { begin() }
    private val logout = button(10) {
        val result = runCatching { SteamLogin(activity).clear() }
        host.finishSteam(labels[if (result.isSuccess) 11 else 12])
    }
    private val pause = button(13) { stop(false) }
    private val cancel = button(14) { stop(true) }
    init { controls(false) }
    fun enabled(value: Boolean) {
        start.isEnabled = value
        logout.isEnabled = value
    }
    private fun controls(active: Boolean) {
        for (b in listOf(pause, cancel)) b.visibility = if (active) View.VISIBLE else View.GONE
    }
    private fun stop(discard: Boolean) {
        install.discard = discard
        install.paused = true
        if (qr.visibility == View.VISIBLE) worker?.interrupt()
        controls(false)
    }
    private fun hideQr() {
        qr.setImageDrawable(null)
        qr.visibility = View.GONE
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    private fun begin() {
        if (running) return
        running = true
        install.paused = false
        install.discard = false
        val current = host.installed()
        host.busy(true)
        controls(true)
        host.progress(labels[0], -1)
        worker = kotlin.concurrent.thread(start = false) {
            var state = 0
            var result = labels[12]
            try {
                if (Security.getProvider("BC") !is BouncyCastleProvider) {
                    Security.removeProvider("BC")
                    Security.addProvider(BouncyCastleProvider())
                }
                val session = SteamSession()
                try {
                    SteamLogin(activity).authenticate(session) { url ->
                        val matrix = QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 512, 512)
                        val pixels = IntArray(512*512) { if (matrix[it%512,it/512]) -16777216 else -1 }
                        val image = Bitmap.createBitmap(pixels, 512, 512, Bitmap.Config.ARGB_8888)
                        activity.runOnUiThread {
                            if (running && !install.paused) {
                                activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                                qr.setImageBitmap(image)
                                qr.visibility = View.VISIBLE
                            }
                        }
                    }
                    activity.runOnUiThread { hideQr() }
                    var last = -1
                    var base = 0L
                    var since = 0L
                    var tick = 0L
                    if (!install.paused) install.run(session, current, {
                        state = it
                        if (it == 7) activity.runOnUiThread { controls(false) }
                        host.progress(labels[it], -1)
                    }, { done, total, phase ->
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (last != phase) {
                            last = phase
                            base = done
                            since = now
                            tick = 0
                        }
                        if (now - tick >= 300 || done == total) {
                            tick = now
                            val rate = (done-base)*1000.0 / (now-since).coerceAtLeast(1)
                            val p = (done*1000/total.coerceAtLeast(1)).toInt()
                            val speed = if (phase == 0 && rate > 0)
                                " %.1f MiB/s · %.0f s".format(rate/1048576, (total-done)/rate) else ""
                            host.progress(labels[17+phase] + " " + p/10 + "%" + speed, p)
                        }
                    }, host::convert)
                    result = labels[state]
                } finally { session.close() }
            } catch (_: Exception) {
                result = labels[12] + " " + labels[state]
            } finally {
                if (install.paused) result = if (!install.discard) labels[15]
                    else if (runCatching { install.cancelFiles() }.isSuccess) labels[16] else labels[12]
                activity.runOnUiThread {
                    running = false
                    controls(false)
                    hideQr()
                    host.busy(false)
                    host.finishSteam(result)
                }
            }
        }.also { it.start() }
    }
}
