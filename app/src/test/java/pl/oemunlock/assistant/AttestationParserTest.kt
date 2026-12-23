package pl.oemunlock.assistant

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.oemunlock.assistant.domain.AttestationParser
import java.io.ByteArrayOutputStream

class AttestationParserTest {

    private fun tlv(tag: IntArray, vararg parts: ByteArray): ByteArray {
        val body = ByteArrayOutputStream()
        parts.forEach { body.write(it) }
        val content = body.toByteArray()
        val out = ByteArrayOutputStream()
        tag.forEach { out.write(it) }
        if (content.size < 128) {
            out.write(content.size)
        } else {
            out.write(0x82)
            out.write(content.size shr 8)
            out.write(content.size and 0xFF)
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun seq(vararg p: ByteArray) = tlv(intArrayOf(0x30), *p)
    private fun int(v: Int) = tlv(intArrayOf(0x02), byteArrayOf(v.toByte()))
    private fun enumerated(v: Int) = tlv(intArrayOf(0x0A), byteArrayOf(v.toByte()))
    private fun octets(v: ByteArray) = tlv(intArrayOf(0x04), v)
    private fun bool(v: Boolean) = tlv(intArrayOf(0x01), byteArrayOf(if (v) -1 else 0))

    private val challenge = byteArrayOf(1, 2, 3, 4)

    private fun extension(locked: Boolean, boot: Int, level: Int, inHardware: Boolean = true): ByteArray {
        val root = seq(octets(ByteArray(200)), bool(locked), enumerated(boot), octets(ByteArray(32)))
        // [704] EXPLICIT: BF 85 40
        val tagged = tlv(intArrayOf(0xBF, 0x85, 0x40), root)
        val software = if (inHardware) seq() else seq(tagged)
        val hardware = if (inHardware) seq(tagged) else seq()
        return octets(
            seq(int(100), enumerated(level), int(100), enumerated(level), octets(challenge), octets(ByteArray(0)), software, hardware)
        )
    }

    @Test
    fun readsLockedDevice() {
        val r = AttestationParser.parse(extension(true, 0, 1))!!
        assertEquals(true, r.deviceLocked)
        assertEquals(0, r.verifiedBootState)
        assertEquals(true, r.hardwareBacked)
        assertArrayEquals(challenge, r.challenge)
    }

    @Test
    fun readsUnlockedDevice() {
        val r = AttestationParser.parse(extension(false, 2, 2))!!
        assertEquals(false, r.deviceLocked)
        assertEquals(2, r.verifiedBootState)
    }

    @Test
    fun softwareOnlyRootOfTrustIsIgnored() {
        assertNull(AttestationParser.parse(extension(true, 0, 1, inHardware = false)))
    }

    @Test
    fun garbageReturnsNull() {
        val valid = extension(true, 0, 1)
        for (length in 0 until valid.size) {
            assertNull(AttestationParser.parse(valid.copyOfRange(0, length)))
        }
    }
}
