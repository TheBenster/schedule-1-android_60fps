package com.schedule1.recomp

import android.app.Activity
import android.app.AlertDialog
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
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
    private val guard = button(20) { credentials() }
    private var dialog: AlertDialog? = null

    private fun field(label: Int, secure: Boolean) = EditText(activity).apply {
        hint = labels[label]
        isSaveEnabled = false
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        inputType = android.text.InputType.TYPE_CLASS_TEXT or if (secure)
            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD else android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
    }

    private fun credentials() {
        val account = field(21, false)
        val password = field(22, true)
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(account)
            addView(password)
        }
        val prompt = AlertDialog.Builder(activity).setTitle(labels[20]).setView(content)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = account.text.toString().trim()
                val secret = password.text.toString()
                password.text.clear()
                account.text.clear()
                if (name.isNotEmpty() && secret.isNotEmpty()) begin(name, secret)
            }.create()
        prompt.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        prompt.show()
    }

    private fun guardCode(wrong: Boolean): String? {
        val reply = CompletableFuture<String?>()
        activity.runOnUiThread {
            if (install.paused || activity.isDestroyed || activity.isFinishing) reply.complete(null)
            else {
                val code = field(23, true)
                dialog = AlertDialog.Builder(activity).setTitle(labels[if (wrong) 24 else 23])
                    .setView(code).setOnCancelListener { reply.complete(null) }
                    .setNegativeButton(android.R.string.cancel) { _, _ -> reply.complete(null) }
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        reply.complete(code.text.toString().trim())
                        code.text.clear()
                    }.create().apply {
                        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        show()
                    }
            }
        }
        return runCatching { reply.get(120, TimeUnit.SECONDS) }.getOrNull()
    }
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
        guard.isEnabled = value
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
    private fun begin(account: String? = null, password: String? = null) {
        if (running) return
        running = true
        install.paused = false
        install.discard = false
        val current = host.installed()
        host.busy(true)
        controls(true)
        host.progress(labels[if (account == null) 0 else 25], -1)
        worker = kotlin.concurrent.thread(start = false) {
            var state = 0
            var result = labels[12]
            try {
                if (Security.getProvider("BC")?.javaClass != BouncyCastleProvider::class.java) {
                    Security.removeProvider("BC")
                    Security.addProvider(BouncyCastleProvider())
                }
                val session = SteamSession()
                try {
                    val vault = SteamLogin(activity)
                    if (account != null) vault.clear()
                    vault.authenticate(session) {
                        check(!install.paused)
                        if (account != null) session.signInWithPassword("Android launcher", account, checkNotNull(password),
                            { _, wrong -> guardCode(wrong) }, { host.progress(labels[25], -1) })
                        else session.signInWithQr("Android launcher") { url ->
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
                    worker = null
                    dialog?.cancel()
                    dialog = null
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
