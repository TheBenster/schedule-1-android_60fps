package com.schedule1.recomp

import android.content.Context
import java.io.File

internal class DepotInstall(private val context: Context) {
    private val root = File(context.noBackupFilesDir, "depot")
    @Volatile var paused = false
    @Volatile var discard = false
    fun cancelFiles() = check(root.deleteRecursively())

    fun run(session: SteamSession, current: Boolean, status: (Int) -> Unit,
            progress: (Long, Long, Int) -> Unit, convert: (File) -> Unit) {
        status(1)
        val game = session.ownedApps().single { it.appId == 3164500 }
        val depot = game.depots.single { it.id == 3164501 && it.manifestId != 0L &&
            (it.os.isBlank() || "windows" in it.os.split(',')) }
        val prefs = context.getSharedPreferences("steam_install", 0)
        val version = depot.manifestId.toString()
        if (current && prefs.getString("manifest", "") == version) return status(2)
        if (paused) return
        status(3)
        val stage = File(root, version)
        root.listFiles()?.filter { it != stage }?.forEach { check(it.deleteRecursively()) }
        val dest = File(stage, "game").apply { mkdirs() }
        val source = SteamDownload(session).plan(game, dest, File(stage, "journal"),
            session.contentServers(), only = listOf(depot))
        val plan = source.plan
        status(4)
        val paths = plan.files.map { it.path }.toSet()
        val data = "Schedule I_Data/"
        check(paths.containsAll(listOf("GameAssembly.dll", data + "globalgamemanagers",
            data + "il2cpp_data/Metadata/global-metadata.dat")))
        check(plan.links.isEmpty() && plan.skippedLinks.isEmpty())
        val download = StoreDownload(source)
        status(5)
        check(dest.usableSpace > download.roomNeeded(plan) + plan.bytes + (1L shl 30))
        status(6)
        val result = download.run(plan, 4, progress) { paused }
        if (paused) return
        check(result == StoreDownload.Outcome.DONE)
        status(4)
        val header = ByteArray(128)
        File(dest, data + "globalgamemanagers").inputStream().use { java.io.DataInputStream(it).readFully(header) }
        check(header.decodeToString().contains("2022.3.62f2\u0000"))
        if (paused) return
        status(7)
        convert(dest)
        check(prefs.edit().putString("manifest", version).commit())
        root.deleteRecursively()
        status(8)
    }
}
