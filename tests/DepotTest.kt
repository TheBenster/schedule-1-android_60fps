package com.schedule1.recomp

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

fun main() {
    val root = Files.createTempDirectory("depot-test").toFile()
    try {
        val payload = ByteArray(16384) { it.toByte() }
        val digest = MessageDigest.getInstance("SHA-1").digest(payload)
        val chunk = StoreDownload.Chunk(digest, 0, payload.size, null)
        val item = StoreDownload.Item("folder/file", payload.size.toLong(), digest, "test", listOf(chunk), false)
        val plan = StoreDownload.Plan("test", File(root, "data"), File(root, "journal"), listOf(item),
            listOf("folder"), emptyList(), emptyList(), 0, emptyList(), "test 1")
        var calls = 0
        val fake = object : StoreDownload.Source {
            override val hashAlgorithm = "SHA-1"
            override val servers = 1
            override fun serverName(server: Int) = "local"
            override fun fetch(item: StoreDownload.Item, chunk: StoreDownload.Chunk, server: Int, dest: ByteArray): Int {
                calls++
                payload.copyInto(dest)
                return payload.size
            }
        }
        fun run(stop: Boolean) = StoreDownload(fake).run(plan, 1, { _,_,_ -> }) { stop }
        check(run(true) == StoreDownload.Outcome.PAUSED)
        check(run(false) == StoreDownload.Outcome.DONE && calls == 1)
        val target = File(plan.dest, item.path)
        check(target.readBytes().contentEquals(payload))
        target.writeBytes(ByteArray(payload.size))
        check(run(false) == StoreDownload.Outcome.DONE && calls == 2)
        check(target.readBytes().contentEquals(payload))
        check(StoreDownload.cleanPath("../escape") == null)
        println("Depot test passed")
    } finally { root.deleteRecursively() }
}
