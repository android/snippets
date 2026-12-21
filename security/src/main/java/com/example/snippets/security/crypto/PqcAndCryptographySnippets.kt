/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.snippets.security.crypto

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.annotation.RequiresApi
import java.net.InetAddress
import java.net.Socket
import java.net.URL
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.MGF1ParameterSpec
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import okhttp3.OkHttpClient

// [START android_security_crypto_pqc_mldsa_signer]
class PqcDocumentSigner(private val context: Context) {

    private fun hasKeyMint5Hardware(): Boolean {
        return context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_HARDWARE_KEYSTORE,
            500,
        )
    }

    private fun ensureSigningKey(alias: String) {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(alias)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN && hasKeyMint5Hardware()) {
            val kpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_ML_DSA,
                "AndroidKeyStore",
            )
            // Omit setDigests() (or pass DIGEST_NONE) and do not force StrongBox for ML-DSA.
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_SIGN,
            ).build()
            kpg.initialize(spec)
            kpg.generateKeyPair()
        } else {
            val kpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_EC,
                "AndroidKeyStore",
            )
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp384r1"))
                .setDigests(KeyProperties.DIGEST_SHA384)
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair()
        }
    }

    private fun signatureAlgorithmFor(keyAlgorithm: String): String {
        return if (keyAlgorithm.startsWith("ML-DSA", ignoreCase = true)) {
            "ML-DSA"
        } else {
            "SHA384withECDSA"
        }
    }

    fun signDocument(alias: String, data: ByteArray): ByteArray {
        ensureSigningKey(alias)
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val privateKey = keyStore.getKey(alias, null) as PrivateKey
        val sig = Signature.getInstance(signatureAlgorithmFor(privateKey.algorithm))
        sig.initSign(privateKey)
        sig.update(data)
        return sig.sign()
    }

    fun verifyDocument(alias: String, data: ByteArray, signatureBytes: ByteArray): Boolean {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val publicKey: PublicKey = keyStore.getCertificate(alias)?.publicKey ?: return false
        val sig = Signature.getInstance(signatureAlgorithmFor(publicKey.algorithm))
        sig.initVerify(publicKey)
        sig.update(data)
        return sig.verify(signatureBytes)
    }
}
// [END android_security_crypto_pqc_mldsa_signer]

// [START android_security_crypto_keystore_aes_gcm_oaep]
class SecureTokenVault(context: Context) {

    private val prefs = context.getSharedPreferences("secure_tokens", Context.MODE_PRIVATE)

    private fun getOrCreateAesKey(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore",
        )
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return keyGenerator.generateKey()
    }

    fun saveToken(alias: String, token: ByteArray) {
        val key = getOrCreateAesKey(alias)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(token)
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        prefs.edit().putString(alias, Base64.encodeToString(combined, Base64.NO_WRAP)).apply()
    }

    fun readToken(alias: String): ByteArray? {
        val encoded = prefs.getString(alias, null) ?: return null
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        if (combined.size <= 12) return null
        val iv = combined.copyOfRange(0, 12)
        val ciphertext = combined.copyOfRange(12, combined.size)
        val key = getOrCreateAesKey(alias)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    fun wrapKeyWithRsaOaep(publicKey: PublicKey, keyBytes: ByteArray): ByteArray {
        val oaepParams = OAEPParameterSpec(
            "SHA-256",
            "MGF1",
            MGF1ParameterSpec.SHA1,
            PSource.PSpecified.DEFAULT,
        )
        val cipher = Cipher.getInstance("RSA/ECB/OAEPPadding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey, oaepParams)
        return cipher.doFinal(keyBytes)
    }
}
// [END android_security_crypto_keystore_aes_gcm_oaep]

// [START android_security_crypto_okhttp_platform_tls]
fun createPlatformTlsClient(): OkHttpClient {
    // Rely on platform-managed Conscrypt TLS defaults (TLS 1.3 + X25519MLKEM768)
    // without static pins or custom socket factory overrides.
    return OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
}
// [END android_security_crypto_okhttp_platform_tls]

// [START android_security_crypto_tls_named_groups_workaround]
class PartnerTlsConnector {

    companion object {
        // Temporary pre-change classical baseline while partner WAF/CDN upgrades
        // for >= 4 KB multi-segment ClientHello and Bot Management ML / WAF rules.
        private val TEMPORARY_CLASSICAL_GROUPS = arrayOf("X25519", "P-256", "P-384")
        private const val TEMPORARY_CLASSICAL_GROUPS_PROP = "X25519,P-256,P-384"
    }

    fun openConnection(url: URL): HttpsURLConnection {
        val connection = url.openConnection() as HttpsURLConnection
        val defaultFactory = SSLContext.getDefault().socketFactory
        connection.sslSocketFactory = ClassicalGroupsSocketFactory(defaultFactory)
        return connection
    }

    private class ClassicalGroupsSocketFactory(
        private val delegate: SSLSocketFactory,
    ) : SSLSocketFactory() {

        override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
        override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

        override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean): Socket =
            configure(delegate.createSocket(s, host, port, autoClose))

        override fun createSocket(host: String, port: Int): Socket =
            configure(delegate.createSocket(host, port))

        override fun createSocket(
            host: String,
            port: Int,
            localHost: InetAddress,
            localPort: Int,
        ): Socket = configure(delegate.createSocket(host, port, localHost, localPort))

        override fun createSocket(host: InetAddress, port: Int): Socket =
            configure(delegate.createSocket(host, port))

        override fun createSocket(
            address: InetAddress,
            port: Int,
            localAddress: InetAddress,
            localPort: Int,
        ): Socket = configure(delegate.createSocket(address, port, localAddress, localPort))

        private fun configure(socket: Socket): Socket {
            if (socket is SSLSocket) {
                val params = socket.sslParameters
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
                    params.namedGroups = TEMPORARY_CLASSICAL_GROUPS
                    socket.sslParameters = params
                } else {
                    try {
                        val setNamedGroups = SSLParameters::class.java.getMethod(
                            "setNamedGroups",
                            Array<String>::class.java,
                        )
                        setNamedGroups.invoke(params, TEMPORARY_CLASSICAL_GROUPS as Any)
                        socket.sslParameters = params
                    } catch (_: ReflectiveOperationException) {
                        // Android 12-16 devices without updated ART Mainline fall back to the
                        // JVM property. Note: this mutates the process-wide setting for all TLS
                        // connections, not just this socket.
                        System.setProperty("jdk.tls.namedGroups", TEMPORARY_CLASSICAL_GROUPS_PROP)
                    }
                }
            }
            return socket
        }
    }
}
// [END android_security_crypto_tls_named_groups_workaround]

// [START android_security_crypto_pqc_key_attestation]
class PqcAttestationKeyManager(private val context: Context) {

    private fun hasKeyMint5Hardware(): Boolean {
        return context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_HARDWARE_KEYSTORE,
            500,
        )
    }

    fun generateAttestationChain(alias: String, challenge: ByteArray): List<ByteArray> {
        require(challenge.isNotEmpty()) { "Attestation challenge must not be empty" }
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(alias)) {
            keyStore.deleteEntry(alias)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN && hasKeyMint5Hardware()) {
            val kpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_ML_DSA,
                "AndroidKeyStore",
            )
            val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                .setAttestationChallenge(challenge)
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair()
        } else {
            val kpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_EC,
                "AndroidKeyStore",
            )
            val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp384r1"))
                .setDigests(KeyProperties.DIGEST_SHA384)
                .setAttestationChallenge(challenge)
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair()
        }

        val chain = keyStore.getCertificateChain(alias)
            ?: throw IllegalStateException("Missing attestation certificate chain for $alias")
        return chain.map { it.encoded }
    }
}
// [END android_security_crypto_pqc_key_attestation]

// [START android_security_crypto_p384_ecdh_key_agreement]
class P384SessionKeyExchange {

    class DerivedSessionKey(
        val sessionKey: ByteArray,
        val localPublicKey: PublicKey,
    )

    fun deriveSessionKey(
        alias: String,
        peerPublicKey: PublicKey,
        salt: ByteArray,
    ): DerivedSessionKey {
        require(salt.isNotEmpty()) { "Salt must not be empty" }
        val ecPeer = peerPublicKey as? ECPublicKey
            ?: throw IllegalArgumentException("Expected an EC peer public key")
        require(ecPeer.params.curve.field.fieldSize == 384) {
            "Peer EC key curve must be P-384 (384 bits)"
        }

        val sharedSecret: ByteArray
        val localPublicKey: PublicKey
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (!keyStore.containsAlias(alias)) {
                val kpg = KeyPairGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_EC,
                    "AndroidKeyStore",
                )
                val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_AGREE_KEY)
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp384r1"))
                    .build()
                kpg.initialize(spec)
                kpg.generateKeyPair()
            }
            val privateKey = keyStore.getKey(alias, null) as PrivateKey
            localPublicKey = keyStore.getCertificate(alias)?.publicKey
                ?: throw IllegalStateException("Missing public key for alias $alias")
            sharedSecret = KeyAgreement.getInstance("ECDH", "AndroidKeyStore").run {
                init(privateKey)
                doPhase(peerPublicKey, true)
                generateSecret()
            }
        } else {
            val kpg = KeyPairGenerator.getInstance("EC").apply {
                initialize(ECGenParameterSpec("secp384r1"))
            }
            val keyPair = kpg.generateKeyPair()
            localPublicKey = keyPair.public
            sharedSecret = KeyAgreement.getInstance("ECDH").run {
                init(keyPair.private)
                doPhase(peerPublicKey, true)
                generateSecret()
            }
        }

        val mac = Mac.getInstance("HmacSHA384").apply {
            init(SecretKeySpec(salt, "HmacSHA384"))
        }
        return DerivedSessionKey(
            sessionKey = mac.doFinal(sharedSecret).copyOf(32),
            localPublicKey = localPublicKey,
        )
    }
}
// [END android_security_crypto_p384_ecdh_key_agreement]

// [START android_security_crypto_p256_key_rotation]
class P256KeyMigrator(private val context: Context) {

    private fun hasKeyMint5Hardware(): Boolean {
        return context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_HARDWARE_KEYSTORE,
            500,
        )
    }

    fun isLegacyP256Key(alias: String): Boolean {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val pubKey = keyStore.getCertificate(alias)?.publicKey as? ECPublicKey ?: return false
        return pubKey.params.curve.field.fieldSize <= 256
    }

    fun ensureSigningAlias(existingAlias: String, newAlias: String): String {
        require(existingAlias != newAlias) { "New alias must differ from existing alias" }
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(newAlias) && !isLegacyP256Key(newAlias)) {
            if (keyStore.containsAlias(existingAlias) && isLegacyP256Key(existingAlias)) {
                keyStore.deleteEntry(existingAlias)
            }
            return newAlias
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN && hasKeyMint5Hardware()) {
            val kpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_ML_DSA,
                "AndroidKeyStore",
            )
            kpg.initialize(
                KeyGenParameterSpec.Builder(newAlias, KeyProperties.PURPOSE_SIGN).build(),
            )
            kpg.generateKeyPair()
        } else {
            val kpg = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_EC,
                "AndroidKeyStore",
            )
            kpg.initialize(
                KeyGenParameterSpec.Builder(
                    newAlias,
                    KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
                )
                    .setAlgorithmParameterSpec(ECGenParameterSpec("secp384r1"))
                    .setDigests(KeyProperties.DIGEST_SHA384)
                    .build(),
            )
            kpg.generateKeyPair()
        }

        if (keyStore.containsAlias(existingAlias)) {
            keyStore.deleteEntry(existingAlias)
        }
        return newAlias
    }
}
// [END android_security_crypto_p256_key_rotation]

// [START android_security_crypto_v32_partner_verifier]
class PartnerAppVerifier(private val packageManager: PackageManager) {

    @RequiresApi(Build.VERSION_CODES.P)
    fun isTrustedPartner(
        packageName: String,
        trustedCertSha256s: Collection<ByteArray>,
    ): Boolean {
        if (packageName.isBlank() || trustedCertSha256s.isEmpty()) return false
        return trustedCertSha256s.any { certDigest ->
            packageManager.hasSigningCertificate(
                packageName,
                certDigest,
                PackageManager.CERT_INPUT_SHA256,
            )
        }
    }
}
// [END android_security_crypto_v32_partner_verifier]
