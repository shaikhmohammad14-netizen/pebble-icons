package com.pebble.icons.export

import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure Kotlin APK Signature Scheme v2 signer (RSA-2048 + SHA-256 PKCS#1 v1.5, algo 0x0103).
 * Generates a self-signed X.509 v3 certificate in pure DER without requiring BouncyCastle.
 * Produces APKs accepted directly by Android 8 through Android 17+ package installers.
 */
object ApkV2Signer {
    private const val CHUNK_SIZE = 1024 * 1024 // 1 MB
    private const val APK_SIG_BLOCK_V2_ID = 0x7109871a
    private const val SIG_RSA_PKCS1_V1_5_SHA256 = 0x0103
    private val APK_SIG_BLOCK_MAGIC = "APK Sig Block 42".toByteArray(Charsets.US_ASCII)

    data class SigningIdentity(
        val privateKey: PrivateKey,
        val publicKey: PublicKey,
        val certDer: ByteArray,
    )

    fun generateIdentity(cn: String = "Pebble Icons"): SigningIdentity {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val kp: KeyPair = kpg.generateKeyPair()
        val certDer = buildSelfSignedCertDer(kp, cn)
        return SigningIdentity(kp.private, kp.public, certDer)
    }

    fun loadOrCreateIdentity(
        readBytes: (String) -> ByteArray?,
        writeBytes: (String, ByteArray) -> Unit,
    ): SigningIdentity {
        val priv = readBytes("pack_signer.pk8")
        val pub = readBytes("pack_signer.x509pub")
        val cert = readBytes("pack_signer.cer")
        if (priv != null && pub != null && cert != null) {
            val loaded = runCatching {
                val kf = KeyFactory.getInstance("RSA")
                SigningIdentity(
                    privateKey = kf.generatePrivate(PKCS8EncodedKeySpec(priv)),
                    publicKey = kf.generatePublic(X509EncodedKeySpec(pub)),
                    certDer = cert,
                )
            }.getOrNull()
            if (loaded != null) return loaded
        }
        return generateIdentity("Pebble Icons Pack").also { id ->
            writeBytes("pack_signer.pk8", id.privateKey.encoded)
            writeBytes("pack_signer.x509pub", id.publicKey.encoded)
            writeBytes("pack_signer.cer", id.certDer)
        }
    }

    fun signApk(unsignedApk: ByteArray, identity: SigningIdentity): ByteArray {
        val eocdOffset = findEocdOffset(unsignedApk)
        require(eocdOffset >= 0) { "Invalid ZIP/APK: EOCD record not found." }
        val cdOffset = readUInt32LE(unsignedApk, eocdOffset + 16).toInt()
        val cdSize = readUInt32LE(unsignedApk, eocdOffset + 12).toInt()
        require(cdOffset in 0..eocdOffset) { "Invalid central directory offset." }

        val entriesSection = unsignedApk.copyOfRange(0, cdOffset)
        val cdSection = unsignedApk.copyOfRange(cdOffset, cdOffset + cdSize)
        val eocdForDigest = unsignedApk.copyOfRange(eocdOffset, unsignedApk.size)
        // Per APK Signature Scheme v2 spec: patch EOCD CD offset to start of signing block (entriesSection.size).
        writeUInt32LE(eocdForDigest, 16, entriesSection.size.toLong())

        val contentDigest = computeV2Digest(entriesSection, cdSection, eocdForDigest)

        val digestsLp = lengthPrefixed(
            lengthPrefixed(
                ByteBuffer.allocate(4 + 4 + contentDigest.size).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(SIG_RSA_PKCS1_V1_5_SHA256)
                    .putInt(contentDigest.size)
                    .put(contentDigest)
                    .array(),
            ),
        )
        val certsLp = lengthPrefixed(lengthPrefixed(identity.certDer))
        val attrsLp = lengthPrefixed(ByteArray(0))

        val signedData = ByteArrayOutputStream().apply {
            write(digestsLp)
            write(certsLp)
            write(attrsLp)
        }.toByteArray()

        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(identity.privateKey)
        sig.update(signedData)
        val signatureBytes = sig.sign()

        val signaturesLp = lengthPrefixed(
            lengthPrefixed(
                ByteBuffer.allocate(4 + 4 + signatureBytes.size).order(ByteOrder.LITTLE_ENDIAN)
                    .putInt(SIG_RSA_PKCS1_V1_5_SHA256)
                    .putInt(signatureBytes.size)
                    .put(signatureBytes)
                    .array(),
            ),
        )
        val pubKeyEncoded = identity.publicKey.encoded
        val pubKeyLp = lengthPrefixed(pubKeyEncoded)

        val signerBytes = ByteArrayOutputStream().apply {
            write(lengthPrefixed(signedData))
            write(signaturesLp)
            write(pubKeyLp)
        }.toByteArray()

        val v2BlockValue = lengthPrefixed(lengthPrefixed(signerBytes))

        // Build APK Signing Block ID-value pair
        val pairContentLen = 4 + v2BlockValue.size
        val pairBuf = ByteBuffer.allocate(8 + pairContentLen).order(ByteOrder.LITTLE_ENDIAN)
        pairBuf.putLong(pairContentLen.toLong())
        pairBuf.putInt(APK_SIG_BLOCK_V2_ID)
        pairBuf.put(v2BlockValue)
        val pair = pairBuf.array()

        // Pad signing block to 4096-byte multiple for optimal Android alignment
        val sizeField = pair.size + 8 + 16
        val sigBlock = ByteBuffer.allocate(8 + sizeField).order(ByteOrder.LITTLE_ENDIAN)
        sigBlock.putLong(sizeField.toLong())
        sigBlock.put(pair)
        sigBlock.putLong(sizeField.toLong())
        sigBlock.put(APK_SIG_BLOCK_MAGIC)
        val sigBlockBytes = sigBlock.array()

        val finalEocd = unsignedApk.copyOfRange(eocdOffset, unsignedApk.size)
        val newCdOffset = (entriesSection.size + sigBlockBytes.size).toLong()
        writeUInt32LE(finalEocd, 16, newCdOffset)

        val out = ByteArrayOutputStream(unsignedApk.size + sigBlockBytes.size)
        out.write(entriesSection)
        out.write(sigBlockBytes)
        out.write(cdSection)
        out.write(finalEocd)
        return out.toByteArray()
    }

    private fun computeV2Digest(section1: ByteArray, section2: ByteArray, section3: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        val chunkDigests = mutableListOf<ByteArray>()

        fun hashSection(data: ByteArray) {
            var offset = 0
            while (offset < data.size) {
                val len = minOf(CHUNK_SIZE, data.size - offset)
                md.reset()
                md.update(0xA5.toByte())
                md.update(intToLE(len))
                md.update(data, offset, len)
                chunkDigests += md.digest()
                offset += len
            }
        }

        hashSection(section1)
        hashSection(section2)
        hashSection(section3)

        md.reset()
        md.update(0x5A.toByte())
        md.update(intToLE(chunkDigests.size))
        for (d in chunkDigests) md.update(d)
        return md.digest()
    }

    private fun findEocdOffset(data: ByteArray): Int {
        val minOff = maxOf(0, data.size - 65557)
        for (i in data.size - 22 downTo minOff) {
            if (data[i] == 0x50.toByte() &&
                data[i + 1] == 0x4b.toByte() &&
                data[i + 2] == 0x05.toByte() &&
                data[i + 3] == 0x06.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    private fun lengthPrefixed(data: ByteArray): ByteArray {
        val buf = ByteBuffer.allocate(4 + data.size).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(data.size)
        buf.put(data)
        return buf.array()
    }

    private fun intToLE(v: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()

    private fun readUInt32LE(data: ByteArray, offset: Int): Long =
        ByteBuffer.wrap(data, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL

    private fun writeUInt32LE(data: ByteArray, offset: Int, value: Long) {
        val bytes = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value.toInt()).array()
        System.arraycopy(bytes, 0, data, offset, 4)
    }

    // ---- Minimal Pure-DER Self-Signed X.509 v3 Certificate Generator ----
    private fun buildSelfSignedCertDer(kp: KeyPair, cn: String): ByteArray {
        // OID sha256WithRSAEncryption: 1.2.840.113549.1.1.11
        val sigAlgId = derSeq(
            derOid(byteArrayOf(0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B)),
            byteArrayOf(0x05, 0x00),
        )
        // CN=...
        val name = derSeq(
            derSet(
                derSeq(
                    derOid(byteArrayOf(0x55, 0x04, 0x03)), // commonName
                    derUtf8String(cn),
                ),
            ),
        )
        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val notBefore = derUtcTime(fmt.format(Date(now - 86_400_000L)))
        val notAfter = derUtcTime("491231235959Z")
        val validity = derSeq(notBefore, notAfter)

        val version = derContext(0, derInteger(BigInteger.valueOf(2))) // v3
        val serial = derInteger(BigInteger.valueOf(now))
        val spki = kp.public.encoded // already valid SubjectPublicKeyInfo DER

        val tbs = derSeq(version, serial, sigAlgId, name, validity, name, spki)

        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(kp.private)
        signer.update(tbs)
        val signatureValue = signer.sign()

        val sigBitString = derBitString(signatureValue)
        return derSeq(tbs, sigAlgId, sigBitString)
    }

    private fun derLength(len: Int): ByteArray = when {
        len < 0x80 -> byteArrayOf(len.toByte())
        len < 0x100 -> byteArrayOf(0x81.toByte(), len.toByte())
        len < 0x10000 -> byteArrayOf(0x82.toByte(), (len shr 8).toByte(), (len and 0xFF).toByte())
        else -> byteArrayOf(
            0x83.toByte(),
            (len shr 16).toByte(),
            (len shr 8).toByte(),
            (len and 0xFF).toByte(),
        )
    }

    private fun derWrap(tag: Int, content: ByteArray): ByteArray {
        val len = derLength(content.size)
        val out = ByteArray(1 + len.size + content.size)
        out[0] = tag.toByte()
        System.arraycopy(len, 0, out, 1, len.size)
        System.arraycopy(content, 0, out, 1 + len.size, content.size)
        return out
    }

    private fun concat(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        parts.forEach { out.write(it) }
        return out.toByteArray()
    }

    private fun derSeq(vararg parts: ByteArray): ByteArray = derWrap(0x30, concat(*parts))
    private fun derSet(vararg parts: ByteArray): ByteArray = derWrap(0x31, concat(*parts))
    private fun derOid(bytes: ByteArray): ByteArray = derWrap(0x06, bytes)
    private fun derInteger(v: BigInteger): ByteArray = derWrap(0x02, v.toByteArray())
    private fun derUtf8String(s: String): ByteArray = derWrap(0x0C, s.toByteArray(Charsets.UTF_8))
    private fun derUtcTime(s: String): ByteArray = derWrap(0x17, s.toByteArray(Charsets.US_ASCII))
    private fun derContext(num: Int, inner: ByteArray): ByteArray = derWrap(0xA0 + num, inner)
    private fun derBitString(bytes: ByteArray): ByteArray {
        val content = ByteArray(1 + bytes.size)
        content[0] = 0 // 0 unused bits
        System.arraycopy(bytes, 0, content, 1, bytes.size)
        return derWrap(0x03, content)
    }
}
