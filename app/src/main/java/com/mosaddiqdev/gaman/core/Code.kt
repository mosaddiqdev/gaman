package com.mosaddiqdev.gaman.core

import java.nio.ByteBuffer
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * The six digit unlock code (RFC 6238, ten minute steps). The key holder's page
 * and the phone work it out separately, so it works with no internet.
 */
object Code {
    const val STEP = 10 * 60_000L

    fun at(secretHex: String, step: Long): String {
        val key = secretHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val mac = Mac.getInstance("HmacSHA1").apply { init(SecretKeySpec(key, "HmacSHA1")) }
            .doFinal(ByteBuffer.allocate(8).putLong(step).array())
        val from = mac.last().toInt() and 15
        val value = ByteBuffer.wrap(mac, from, 4).int and 0x7fffffff
        return "%06d".format(Locale.ROOT, value % 1_000_000)
    }

    /** The one before still counts, so a code read out slowly is not refused. */
    fun matches(secretHex: String, entered: String, clock: Long): Boolean =
        matchedStep(secretHex, entered, clock) != null

    /** Which ten minute step the code belongs to, so the same code can be refused a second time. */
    fun matchedStep(secretHex: String, entered: String, clock: Long): Long? {
        val step = clock / STEP
        return listOf(step, step - 1).firstOrNull { entered == at(secretHex, it) }
    }
}
