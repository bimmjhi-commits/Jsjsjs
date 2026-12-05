package com.example.security

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class KeystoreConfig(
    val appName: String = "Voice Changer Pro",
    val alias: String = "mykey",
    val storePassword: String = "password123",
    val keyPassword: String = "password123",
    val ownerName: String = "Developer",
    val organization: String = "MyApp",
    val city: String = "Jakarta",
    val country: String = "ID"
)

data class GeneratedKeystoreResult(
    val keystoreBytes: ByteArray,
    val base64: String,
    val alias: String,
    val storePassword: String,
    val keyPassword: String,
    val keystoreProperties: String,
    val keytoolCommand: String,
    val certificateSubject: String,
    val sha256Fingerprint: String
)

object KeystoreGenerator {

    fun generate(config: KeystoreConfig): GeneratedKeystoreResult {
        val safeAlias = config.alias.trim().ifEmpty { "mykey" }
        val safeStorePass = config.storePassword.ifEmpty { "password123" }
        val safeKeyPass = config.keyPassword.ifEmpty { safeStorePass }
        val safeName = config.ownerName.trim().ifEmpty { config.appName.trim().ifEmpty { "VoiceChanger" } }
        val safeOrg = config.organization.trim().ifEmpty { config.appName.trim().ifEmpty { "MyApp" } }
        val safeCity = config.city.trim().ifEmpty { "Jakarta" }
        val safeCountry = config.country.trim().uppercase(Locale.US).take(2).padEnd(2, 'D').let {
            if (it.length == 2 && it.all { ch -> ch in 'A'..'Z' }) it else "ID"
        }

        // 1. Generate 2048-bit RSA KeyPair
        val keyPairGen = KeyPairGenerator.getInstance("RSA")
        keyPairGen.initialize(2048, SecureRandom())
        val keyPair = keyPairGen.generateKeyPair()

        // 2. Build self-signed X.509 v3 certificate in pure ASN.1 DER
        val dnParts = listOf(
            intArrayOf(2, 5, 4, 3) to safeName,       // CN
            intArrayOf(2, 5, 4, 11) to "MobileDev",   // OU
            intArrayOf(2, 5, 4, 10) to safeOrg,       // O
            intArrayOf(2, 5, 4, 7) to safeCity,       // L
            intArrayOf(2, 5, 4, 8) to safeCity,       // ST
            intArrayOf(2, 5, 4, 6) to safeCountry     // C
        )

        val now = Date()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = now
            add(Calendar.DAY_OF_YEAR, 10000)
        }
        val notAfter = cal.time

        val serial = BigInteger(63, SecureRandom()).abs().let {
            if (it == BigInteger.ZERO) BigInteger.ONE else it
        }

        val sigAlgId = derSequence(
            derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 11)), // sha256WithRSAEncryption
            derNull()
        )

        val issuerSeq = derName(dnParts)
        val validitySeq = derSequence(derTime(now), derTime(notAfter))
        val spkiBytes = keyPair.public.encoded

        val tbsCert = derSequence(
            derContextExplicit(0, derInteger(BigInteger.valueOf(2))), // v3
            derInteger(serial),
            sigAlgId,
            issuerSeq,
            validitySeq,
            issuerSeq, // self-signed: subject == issuer
            spkiBytes
        )

        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(keyPair.private)
        signer.update(tbsCert)
        val signatureBytes = signer.sign()

        val certDer = derSequence(
            tbsCert,
            sigAlgId,
            derBitString(signatureBytes)
        )

        val certFactory = CertificateFactory.getInstance("X.509")
        val cert = certFactory.generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate

        // 3. Store in PKCS12 KeyStore (.jks compatible with keytool, AGP, apksigner)
        val keyStore = KeyStore.getInstance("PKCS12")
        keyStore.load(null, null)
        keyStore.setKeyEntry(safeAlias, keyPair.private, safeKeyPass.toCharArray(), arrayOf(cert))

        val baos = ByteArrayOutputStream()
        keyStore.store(baos, safeStorePass.toCharArray())
        val keystoreBytes = baos.toByteArray()

        // Standard Base64 without line breaks for easy GitHub Secrets paste
        val base64Str = encodeBase64(keystoreBytes)

        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        val fingerprint = digest.joinToString(":") { "%02X".format(it) }

        val propertiesText = buildString {
            appendLine("storeFile=release.keystore")
            appendLine("storePassword=$safeStorePass")
            appendLine("keyAlias=$safeAlias")
            appendLine("keyPassword=$safeKeyPass")
        }.trim()

        val dname = "CN=$safeName, OU=MobileDev, O=$safeOrg, L=$safeCity, ST=$safeCity, C=$safeCountry"
        val keytoolCmd =
            "keytool -genkey -v -keystore release.keystore -alias $safeAlias " +
                "-keyalg RSA -keysize 2048 -validity 10000 " +
                "-storepass $safeStorePass -keypass $safeKeyPass " +
                "-dname \"$dname\""

        return GeneratedKeystoreResult(
            keystoreBytes = keystoreBytes,
            base64 = base64Str,
            alias = safeAlias,
            storePassword = safeStorePass,
            keyPassword = safeKeyPass,
            keystoreProperties = propertiesText,
            keytoolCommand = keytoolCmd,
            certificateSubject = dname,
            sha256Fingerprint = fingerprint
        )
    }

    // --- Minimal ASN.1 DER Encoding Helpers ---

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val lenBytes = encodeLength(content.size)
        val out = ByteArray(1 + lenBytes.size + content.size)
        out[0] = tag.toByte()
        System.arraycopy(lenBytes, 0, out, 1, lenBytes.size)
        System.arraycopy(content, 0, out, 1 + lenBytes.size, content.size)
        return out
    }

    private fun encodeLength(len: Int): ByteArray {
        if (len < 128) return byteArrayOf(len.toByte())
        val tmp = mutableListOf<Byte>()
        var v = len
        while (v > 0) {
            tmp.add(0, (v and 0xFF).toByte())
            v = v ushr 8
        }
        return byteArrayOf((0x80 or tmp.size).toByte()) + tmp.toByteArray()
    }

    private fun derSequence(vararg items: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        items.forEach { baos.write(it) }
        return derTag(0x30, baos.toByteArray())
    }

    private fun derSet(vararg items: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        items.forEach { baos.write(it) }
        return derTag(0x31, baos.toByteArray())
    }

    private fun derContextExplicit(tagNum: Int, content: ByteArray): ByteArray =
        derTag(0xA0 or tagNum, content)

    private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)

    private fun derInteger(value: BigInteger): ByteArray =
        derTag(0x02, value.toByteArray())

    private fun derBitString(bytes: ByteArray): ByteArray {
        val content = ByteArray(bytes.size + 1)
        content[0] = 0x00 // 0 unused bits
        System.arraycopy(bytes, 0, content, 1, bytes.size)
        return derTag(0x03, content)
    }

    private fun derOid(oid: IntArray): ByteArray {
        val baos = ByteArrayOutputStream()
        baos.write(oid[0] * 40 + oid[1])
        for (i in 2 until oid.size) {
            var v = oid[i]
            val chunks = mutableListOf<Int>()
            chunks.add(v and 0x7F)
            v = v ushr 7
            while (v > 0) {
                chunks.add(0, (v and 0x7F) or 0x80)
                v = v ushr 7
            }
            chunks.forEach { baos.write(it) }
        }
        return derTag(0x06, baos.toByteArray())
    }

    private fun derUtf8String(text: String): ByteArray =
        derTag(0x0C, text.toByteArray(StandardCharsets.UTF_8))

    private fun derPrintableString(text: String): ByteArray =
        derTag(0x13, text.toByteArray(StandardCharsets.US_ASCII))

    private fun derName(attrs: List<Pair<IntArray, String>>): ByteArray {
        val rdns = attrs.map { (oid, value) ->
            val strBytes = if (oid.contentEquals(intArrayOf(2, 5, 4, 6))) {
                derPrintableString(value)
            } else {
                derUtf8String(value)
            }
            derSet(derSequence(derOid(oid), strBytes))
        }.toTypedArray()
        return derSequence(*rdns)
    }

    private fun derTime(date: Date): ByteArray {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = date }
        val year = cal.get(Calendar.YEAR)
        return if (year in 1950..2049) {
            val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTag(0x17, fmt.format(date).toByteArray(StandardCharsets.US_ASCII))
        } else {
            val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTag(0x18, fmt.format(date).toByteArray(StandardCharsets.US_ASCII))
        }
    }

    private fun encodeBase64(data: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val sb = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else -1

            sb.append(alphabet[b0 ushr 2])
            if (b1 >= 0) {
                sb.append(alphabet[((b0 and 0x03) shl 4) or (b1 ushr 4)])
                if (b2 >= 0) {
                    sb.append(alphabet[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
                    sb.append(alphabet[b2 and 0x3F])
                } else {
                    sb.append(alphabet[(b1 and 0x0F) shl 2])
                    sb.append('=')
                }
            } else {
                sb.append(alphabet[(b0 and 0x03) shl 4])
                sb.append("==")
            }
            i += 3
        }
        return sb.toString()
    }
}
