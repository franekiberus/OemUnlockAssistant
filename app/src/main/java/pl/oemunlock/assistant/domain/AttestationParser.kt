package pl.oemunlock.assistant.domain

/**
 * Parser rozszerzenia Key Attestation (OID 1.3.6.1.4.1.11129.2.1.17).
 * Wyciąga RootOfTrust: deviceLocked i verifiedBootState.
 */
object AttestationParser {

    const val OID = "1.3.6.1.4.1.11129.2.1.17"
    private const val TAG_ROOT_OF_TRUST = 704

    data class Result(
        val deviceLocked: Boolean,
        val verifiedBootState: Int,
        /** true, gdy atestację podpisało TEE lub StrongBox. */
        val hardwareBacked: Boolean,
        val challenge: ByteArray
    )

    private class Node(
        val tagClass: Int,
        val tag: Int,
        val data: ByteArray,
        val start: Int,
        val end: Int
    ) {
        fun content(): ByteArray = data.copyOfRange(start, end)

        fun children(): List<Node> {
            val out = ArrayList<Node>()
            var pos = start
            while (pos < end) {
                val node = read(data, pos, end)
                out.add(node)
                pos = node.end
            }
            return out
        }
    }

    private fun read(data: ByteArray, offset: Int, limit: Int): Node {
        var pos = offset
        fun next(): Int {
            require(pos < limit) { "Ucięte dane DER" }
            return data[pos++].toInt() and 0xFF
        }
        val first = next()
        val tagClass = first ushr 6
        var tag = first and 0x1F
        if (tag == 0x1F) {
            tag = 0
            var count = 0
            do {
                val b = next()
                require(++count <= 4) { "Zbyt długi tag" }
                tag = (tag shl 7) or (b and 0x7F)
            } while (b and 0x80 != 0)
        }
        var length = next()
        if (length and 0x80 != 0) {
            val bytes = length and 0x7F
            require(bytes in 1..3) { "Nieobsługiwana długość DER" }
            length = 0
            repeat(bytes) { length = (length shl 8) or next() }
        }
        require(length <= limit - pos) { "Długość poza zakresem" }
        return Node(tagClass, tag, data, pos, pos + length)
    }

    /**
     * @param extension wartość z X509Certificate.getExtensionValue(OID),
     * czyli OCTET STRING zawierający strukturę KeyDescription.
     * @return null, gdy brak RootOfTrust lub dane są uszkodzone.
     */
    fun parse(extension: ByteArray): Result? = try {
        val outer = read(extension, 0, extension.size)
        require(outer.tagClass == 0 && outer.tag == 4)
        val description = read(extension, outer.start, outer.end).children()
        require(description.size >= 8)
        val securityLevel = description[1].content().last().toInt()
        val challenge = description[4].content()
        // RootOfTrust przyjmujemy wyłącznie z listy hardwareEnforced (indeks 7).
        val tagged = description[7].children()
            .firstOrNull { it.tagClass == 2 && it.tag == TAG_ROOT_OF_TRUST }
        if (tagged == null) {
            null
        } else {
            val root = tagged.children().first().children()
            Result(
                deviceLocked = root[1].content().any { it.toInt() != 0 },
                verifiedBootState = root[2].content().last().toInt(),
                hardwareBacked = securityLevel >= 1,
                challenge = challenge
            )
        }
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: IndexOutOfBoundsException) {
        null
    } catch (e: NoSuchElementException) {
        null
    }
}
