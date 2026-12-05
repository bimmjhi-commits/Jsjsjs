package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.Base64

class KeystoreGeneratorTest {
    @Test
    fun generateProducesValidReloadablePkcs12Keystore() {
        val config = KeystoreConfig(
            appName = "Voice Changer Pro",
            alias = "mykey",
            storePassword = "password123",
            keyPassword = "password123",
            ownerName = "Tester",
            organization = "VoiceStudio",
            city = "Jakarta",
            country = "ID"
        )

        val result = KeystoreGenerator.generate(config)

        assertTrue(result.keystoreBytes.isNotEmpty())
        assertTrue(result.base64.isNotEmpty())

        val decoded = Base64.getDecoder().decode(result.base64)
        assertEquals(result.keystoreBytes.size, decoded.size)

        val ks = KeyStore.getInstance("PKCS12")
        ks.load(ByteArrayInputStream(decoded), config.storePassword.toCharArray())

        assertTrue(ks.containsAlias(config.alias))
        val key = ks.getKey(config.alias, config.keyPassword.toCharArray())
        assertNotNull(key)

        val cert = ks.getCertificate(config.alias) as X509Certificate
        cert.verify(cert.publicKey)
        assertTrue(cert.subjectX500Principal.name.contains("CN=Tester"))
    }
}
