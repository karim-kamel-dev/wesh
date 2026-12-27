package com.karim.wesh

import java.util.Locale

/**
 * حساب توكن Sec-MS-GEC اللي خدمة Edge بتطلبه (نسخة v2).
 * نفس الخوارزمية اللي في مكتبة edge-tts 7.3.0.
 */
object SecMsGec {

    const val TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
    const val SEC_MS_GEC_VERSION = "2-143.0.3650.75"

    private val WIN_EPOCH = 11644473600L

    private val SHA256_INITIAL = intArrayOf(
        0x6A09E667, 0xBB67AE85.toInt(), 0x3C6EF372.toInt(), 0xA54FF53A.toInt(),
        0x510E527F, 0x9B05688C.toInt(), 0x1F83D9AB, 0x5BE0CD19
    )

    private val SHA256_STATE = intArrayOf(
        0xFD9FBEA2.toInt(), 0x91243CE7.toInt(), 0xBE499094.toInt(), 0xCD2E1E0A.toInt(),
        0x6C006F49, 0x04BD35AB, 0xFEB0A7E4.toInt(), 0x03EFFBD2
    )

    private val SHA256_SCHEDULE = intArrayOf(
        0xEB24BF9E.toInt(), 0x1558691F, 0xA0C09EE2.toInt(), 0x0CFA32BA,
        0xA622EE8C.toInt(), 0xD1DD9491.toInt(), 0xC0DD25A0.toInt(), 0xF9E70AB6.toInt(),
        0xF0C31573.toInt(), 0x7058CE4E, 0x7188E606, 0x00E5AB33,
        0xD258B060.toInt(), 0x72766564
    )

    private val ROUND_CONSTANTS = intArrayOf(
        0x428A2F98, 0x71374491, 0xB5C0FBCF.toInt(), 0xE9B5DBA5.toInt(),
        0x3956C25B, 0x59F111F1, 0x923F82A4.toInt(), 0xAB1C5ED5.toInt(),
        0xD807AA98.toInt(), 0x12835B01, 0x243185BE, 0x550C7DC3,
        0x72BE5D74, 0x80DEB1FE.toInt(), 0x9BDC06A7.toInt(), 0xC19BF174.toInt(),
        0xE49B69C1.toInt(), 0xEFBE4786.toInt(), 0x0FC19DC6, 0x240CA1CC,
        0x2DE92C6F, 0x4A7484AA, 0x5CB0A9DC, 0x76F988DA,
        0x983E5152.toInt(), 0xA831C66D.toInt(), 0xB00327C8.toInt(), 0xBF597FC7.toInt(),
        0xC6E00BF3.toInt(), 0xD5A79147.toInt(), 0x06CA6351, 0x14292967,
        0x27B70A85, 0x2E1B2138, 0x4D2C6DFC, 0x53380D13,
        0x650A7354, 0x766A0ABB, 0x81C2C92E.toInt(), 0x92722C85.toInt(),
        0xA2BFE8A1.toInt(), 0xA81A664B.toInt(), 0xC24B8B70.toInt(), 0xC76C51A3.toInt(),
        0xD192E819.toInt(), 0xD6990624.toInt(), 0xF40E3585.toInt(), 0x106AA070,
        0x19A4C116, 0x1E376C08, 0x2748774C, 0x34B0BCB5,
        0x391C0CB3, 0x4ED8AA4A, 0x5B9CCA4F, 0x682E6FF3,
        0x748F82EE, 0x78A5636F, 0x84C87814.toInt(), 0x8CC70208.toInt(),
        0x90BEFFFA.toInt(), 0xA4506CEB.toInt(), 0xBEF9A3F7.toInt(), 0xC67178F2.toInt()
    )

    private val SHA256_ADJUSTMENT = 0xC9DC06A7.toInt()
    private val SHA256_SIGMA0_ADJUSTMENT = 0x059C0B80
    private val SHA256_SIGMA1_ADJUSTMENT = 0x000B92C0

    private val BLOCK_CONSTANTS: IntArray = ROUND_CONSTANTS.copyOf().also { it[14] = SHA256_ADJUSTMENT }

    private val CS64_COEFFICIENTS = arrayOf(
        intArrayOf(0xE82E91B1.toInt(), 0xB32700D0.toInt()),
        intArrayOf(0x44DE24C6, 0x88DFF51D.toInt()),
        intArrayOf(0x3BEB65BC, 0x29514038),
        intArrayOf(0xC89C5933.toInt(), 0xB328CBDF.toInt()),
        intArrayOf(0x8D1EC211.toInt(), 0xD405B4D5.toInt()),
        intArrayOf(0x314EF5D5, 0x26E55F3C),
        intArrayOf(0xE92491B1.toInt(), 0x607801C6),
        intArrayOf(0xF0A5B9D5.toInt(), 0x82B2C1FB.toInt()),
        intArrayOf(0x06064CF3, 0xFA51A3DA.toInt()),
        intArrayOf(0xDA79FA60.toInt(), 0x207CC464),
        intArrayOf(0xBED20560.toInt(), 0x3C3C74F3),
        intArrayOf(0x89F9C9F8.toInt(), 0xD2D14B61.toInt()),
        intArrayOf(0x35FA38C6, 0xBB04A2C1.toInt()),
        intArrayOf(0xCB49E3C6.toInt(), 0xC5626167.toInt())
    )

    private val CS64_FACTOR = 0x82893933.toInt()
    private val CS64_ADJUSTMENT0 = 0xF2F90B1A.toInt()
    private val CS64_ADJUSTMENT1 = 0x0B1A0000

    /** التوكن الكامل بالشكل "<16 hex>-<64 hex>". */
    fun generate(unixSeconds: Double = System.currentTimeMillis() / 1000.0): String {
        var ticks = unixSeconds + WIN_EPOCH
        ticks -= ticks % 300.0
        ticks *= 1e9 / 100.0
        val stamp = String.format(Locale.US, "%.0f", ticks)
        val data = (stamp + TRUSTED_CLIENT_TOKEN).toByteArray(Charsets.US_ASCII)
        val digest = sha256Digest(data)
        val cs64 = cs64Digest(data, digest)
        return leHex32(cs64[0]) + leHex32(cs64[1]) + "-" + digest.joinToString("") { hex8(it) }
    }

    private fun hex8(b: Byte): String = String.format(Locale.US, "%02X", b.toInt() and 0xFF)

    private fun leHex32(v: Int): String = String.format(
        Locale.US, "%02X%02X%02X%02X",
        v and 0xFF, (v ushr 8) and 0xFF, (v ushr 16) and 0xFF, (v ushr 24) and 0xFF
    )

    private fun rol16(v: Int): Int = (v shl 16) or (v ushr 16)

    private fun sigma0(x: Int): Int = (x ushr 7) xor (x shl 25) xor (x ushr 18) xor (x shl 14) xor (x ushr 3)

    private fun sigma1(x: Int): Int = (x ushr 17) xor (x shl 15) xor (x ushr 19) xor (x shl 13) xor (x ushr 10)

    private fun rotr(x: Int, n: Int): Int = (x ushr n) or (x shl (32 - n))

    private fun expandSchedule(words: IntArray, firstWord: Int) {
        for (index in firstWord until 64) {
            words[index] = sigma1(words[index - 2]) + words[index - 7] +
                sigma0(words[index - 15]) + words[index - 16]
        }
    }

    private fun rounds(state: IntArray, words: IntArray, firstRound: Int): IntArray {
        var a = state[0]; var b = state[1]; var c = state[2]; var d = state[3]
        var e = state[4]; var f = state[5]; var g = state[6]; var h = state[7]
        val constants = if (firstRound == 14) BLOCK_CONSTANTS else ROUND_CONSTANTS
        for (index in firstRound until 64) {
            val s1 = rotr(e, 6) xor rotr(e, 11) xor rotr(e, 25)
            val ch = g xor (e and (f xor g))
            val t1 = h + s1 + ch + constants[index] + words[index]
            val s0 = rotr(a, 2) xor rotr(a, 13) xor rotr(a, 22)
            val maj = (a and b) or (c and (a or b))
            val t2 = s0 + maj
            h = g; g = f; f = e; e = d + t1
            d = c; c = b; b = a; a = t1 + t2
        }
        return intArrayOf(a, b, c, d, e, f, g, h)
    }

    private fun sha256Init(data: ByteArray): IntArray {
        val words = IntArray(64)
        words[14] = ((data[0].toInt() and 0xFF) shl 16) or ((data[1].toInt() and 0xFF) shl 8) or (data[2].toInt() and 0xFF)
        words[15] = ((data[3].toInt() and 0xFF) shl 24) or ((data[4].toInt() and 0xFF) shl 16) or
            ((data[5].toInt() and 0xFF) shl 8) or (data[6].toInt() and 0xFF)
        for (index in 16..29) {
            var value = SHA256_SCHEDULE[index - 16]
            if (index - 2 >= 14) {
                value += if (index == 16) sigma1(words[index - 2]) xor SHA256_SIGMA1_ADJUSTMENT else sigma1(words[index - 2])
            }
            if (index - 7 >= 14) value += words[index - 7]
            if (index - 15 >= 14) {
                value += if (index == 29) sigma0(words[index - 15]) xor SHA256_SIGMA0_ADJUSTMENT else sigma0(words[index - 15])
            }
            words[index] = value
        }
        words[30] = sigma1(words[28]) + words[23] + sigma0(words[15]) + words[14] +
            SHA256_ADJUSTMENT - ROUND_CONSTANTS[14]
        expandSchedule(words, 31)
        val working = rounds(SHA256_STATE, words, 14)
        return IntArray(8) { SHA256_INITIAL[it] + working[it] }
    }

    private fun sha256Digest(data: ByteArray): ByteArray {
        require(data.size >= 7) { "token salt too short" }
        val length = 57 + data.size
        val padded = ArrayList<Byte>(128)
        for (i in 7 until data.size) padded.add(data[i])
        padded.add(0x80.toByte())
        val zeros = ((55 - length) % 64 + 64) % 64
        repeat(zeros) { padded.add(0) }
        val bitLength = length.toLong() * 8
        for (shift in 56 downTo 0 step 8) padded.add(((bitLength ushr shift) and 0xFF).toByte())
        var state = sha256Init(data)
        var offset = 0
        while (offset < padded.size) {
            val words = IntArray(64)
            for (i in 0 until 16) {
                val p = offset + i * 4
                words[i] = ((padded[p].toInt() and 0xFF) shl 24) or ((padded[p + 1].toInt() and 0xFF) shl 16) or
                    ((padded[p + 2].toInt() and 0xFF) shl 8) or (padded[p + 3].toInt() and 0xFF)
            }
            expandSchedule(words, 16)
            val working = rounds(state, words, 0)
            state = IntArray(8) { state[it] + working[it] }
            offset += 64
        }
        val out = ByteArray(32)
        for (i in 0 until 8) {
            out[i * 4] = (state[i] ushr 24).toByte()
            out[i * 4 + 1] = (state[i] ushr 16).toByte()
            out[i * 4 + 2] = (state[i] ushr 8).toByte()
            out[i * 4 + 3] = state[i].toByte()
        }
        return out
    }

    private fun cs64Digest(data: ByteArray, digest: ByteArray): IntArray {
        fun leWord(at: Int): Int = (digest[at].toInt() and 0xFF) or
            ((digest[at + 1].toInt() and 0xFF) shl 8) or
            ((digest[at + 2].toInt() and 0xFF) shl 16) or
            ((digest[at + 3].toInt() and 0xFF) shl 24)

        val keyA = leWord(0) or 1
        val keyB = leWord(4) or 1
        val factors = intArrayOf(keyA * CS64_FACTOR, keyB * CS64_FACTOR)

        val terms = ArrayList<Int>()
        val offsets = ArrayList<Int>()
        for (index in CS64_COEFFICIENTS.indices) {
            terms.add(CS64_COEFFICIENTS[index][0] * factors[index % 2])
            offsets.add(CS64_COEFFICIENTS[index][1])
        }

        // b"\x00" + data مقسومة لكلمات 32-bit little-endian
        val raw = ByteArray(data.size + 1)
        System.arraycopy(data, 0, raw, 1, data.size)
        val paddedLen = raw.size + ((4 - raw.size % 4) % 4)
        var wordsCount = if (paddedLen == 0) 0 else paddedLen / 4
        if (wordsCount % 2 == 1) wordsCount += 1
        for (index in 0 until wordsCount) {
            var word = 0
            for (byteIndex in 0 until 4) {
                val at = index * 4 + byteIndex
                val value = if (at < raw.size) raw[at].toInt() and 0xFF else 0
                word = word or (value shl (8 * byteIndex))
            }
            var term = word * (if (index % 2 == 0) keyA else keyB)
            var offset = rol16(word) * (if (index % 2 == 0) 0xEF0569FB.toInt() else 0xC31713DB.toInt())
            if (index == 0) {
                term += CS64_ADJUSTMENT0 * factors[0]
                offset += CS64_ADJUSTMENT1
            }
            terms.add(term)
            offsets.add(offset)
        }

        var swapAcc = 0
        var swapLast = 0
        var state = 0
        var acc = 0
        var index = 0
        while (index < terms.size) {
            val x = terms[index]
            val y = terms[index + 1]
            var t = rol16(offsets[index] + x)
            var q = t * 0x76F50F34
            swapAcc += rol16(q) * 0xC3EFEA97.toInt() + q
            t = rol16(offsets[index + 1] + y)
            q = t * 0x1881CE3C
            swapLast = rol16(q) * 0x35BD1EC9 + q
            swapAcc += swapLast

            state = state * keyA + x
            state = rol16(state) * 0xCF98B111.toInt()
            state = rol16(state) * 0x87085B9F.toInt()
            state = rol16(state) * 0x12CEB96D
            state = rol16(state) * 0x257E1D83
            acc += state
            t = state * keyB + y
            t = rol16(t) * 0xA27416F5.toInt()
            t = rol16(t) * 0xD38396FF.toInt()
            state = rol16(rol16(t) * 0x7C932B89) * 0xBFA49F69.toInt()
            acc += state
            index += 2
        }
        return intArrayOf(swapLast xor state, swapAcc xor acc)
    }
}
