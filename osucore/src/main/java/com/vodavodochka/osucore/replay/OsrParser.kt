package com.vodavodochka.osucore.replay

import com.vodavodochka.osucore.replay.models.Replay
import com.vodavodochka.osucore.replay.models.ReplayFrame
import org.tukaani.xz.LZMAInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder


class OsrReader(bytes: ByteArray) {
    private val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

    fun byte() = buf.get()
    fun short() = buf.short
    fun int() = buf.int
    fun long() = buf.long
    fun bytes(n: Int) = ByteArray(n).also { buf.get(it) }

    private fun uleb128(): Int {
        var result = 0
        var shift = 0
        while (true) {
            val b = buf.get().toInt()
            result = result or ((b and 0x7F) shl shift)
            if (b and 0x80 == 0) return result
            shift += 7
        }
    }

    fun string(): String = when (val marker = buf.get().toInt()) {
        0x00 -> ""
        0x0B -> String(bytes(uleb128()), Charsets.UTF_8)
        else -> error("Неверный маркер строки: $marker")
    }
}

fun OsrParser(bytes: ByteArray): Replay {
    val r = OsrReader(bytes)
    val mode = r.byte()
    val version = r.int()
    val beatmapHash = r.string()
    val playerName = r.string()
    val replayHash = r.string()
    val count300 = r.short()
    val count100 = r.short()
    val count50 = r.short()
    val countGeki = r.short()
    val countKatu = r.short()
    val countMiss = r.short()
    val score = r.int()
    val maxCombo = r.short()
    val isPerfect = r.byte().toInt() != 0
    val mods = r.int()
    val lifeBar = r.string()
    val ticks = r.long()
    val dataLength = r.int()
    val frames = decodeFrames(r.bytes(dataLength))
    val onlineScoreId = when {
        version >= 20140721 -> r.long()
        version >= 20121008 -> r.int().toLong()
        else -> null
    }
    return Replay(
        mode, version, beatmapHash, playerName, replayHash,
        count300, count100, count50, countGeki, countKatu, countMiss,
        score, maxCombo, isPerfect, mods, lifeBar, ticks, frames, onlineScoreId
    )
}

fun decodeFrames(compressed: ByteArray): List<ReplayFrame> {
    if (compressed.isEmpty()) return emptyList()
    val text = LZMAInputStream(compressed.inputStream()).use {
        it.readBytes().toString(Charsets.UTF_8)
    }
    return text.split(',').mapNotNull { raw ->
        if (raw.isBlank()) return@mapNotNull null
        val p = raw.split('|')
        val dt = p[0].toLong()
        if (dt == -12345L) null // служебный кадр с seed для RNG, не реальный ввод
        else ReplayFrame(dt, p[1].toFloat(), p[2].toFloat(), p[3].toInt())
    }
}



