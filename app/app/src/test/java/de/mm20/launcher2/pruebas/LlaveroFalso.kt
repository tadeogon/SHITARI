package de.mm20.launcher2.pruebas

import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStoreSpi
import java.security.Provider
import java.security.SecureRandom
import java.security.Security
import java.security.cert.Certificate
import java.security.spec.AlgorithmParameterSpec
import java.util.Collections
import java.util.Date
import javax.crypto.KeyGenerator
import javax.crypto.KeyGeneratorSpi
import javax.crypto.SecretKey

private val claves = Collections.synchronizedMap(mutableMapOf<String, Key>())

/** El llavero de Android (donde se guardan las sesiones) no existe en la PC: este lo imita. */
class LlaveroFalso : Provider("AndroidKeyStore", 1.0, "Llavero de prueba") {
    init {
        put("KeyStore.AndroidKeyStore", Llaves::class.java.name)
        put("KeyGenerator.AES", Generador::class.java.name)
    }

    class Llaves : KeyStoreSpi() {
        override fun engineGetKey(alias: String, password: CharArray?) = claves[alias]
        override fun engineContainsAlias(alias: String) = alias in claves
        override fun engineIsKeyEntry(alias: String) = alias in claves
        override fun engineAliases() = Collections.enumeration(claves.keys.toList())
        override fun engineSize() = claves.size
        override fun engineDeleteEntry(alias: String) { claves.remove(alias) }
        override fun engineGetEntry(
            alias: String, param: java.security.KeyStore.ProtectionParameter?
        ) = (claves[alias] as? SecretKey)?.let { java.security.KeyStore.SecretKeyEntry(it) }
        override fun engineLoad(stream: InputStream?, password: CharArray?) {}
        override fun engineStore(stream: OutputStream?, password: CharArray?) {}
        override fun engineGetCertificateChain(alias: String): Array<Certificate>? = null
        override fun engineGetCertificate(alias: String): Certificate? = null
        override fun engineGetCreationDate(alias: String) = Date()
        override fun engineSetKeyEntry(a: String, k: Key, p: CharArray?, c: Array<out Certificate>?) { claves[a] = k }
        override fun engineSetKeyEntry(a: String, k: ByteArray?, c: Array<out Certificate>?) {}
        override fun engineSetCertificateEntry(alias: String, cert: Certificate?) {}
        override fun engineIsCertificateEntry(alias: String) = false
        override fun engineGetCertificateAlias(cert: Certificate?): String? = null
    }

    class Generador : KeyGeneratorSpi() {
        private var alias = ""
        override fun engineInit(params: AlgorithmParameterSpec, random: SecureRandom?) {
            alias = (params as android.security.keystore.KeyGenParameterSpec).keystoreAlias
        }
        override fun engineInit(random: SecureRandom?) {}
        override fun engineInit(keysize: Int, random: SecureRandom?) {}
        override fun engineGenerateKey(): SecretKey =
            KeyGenerator.getInstance("AES", "SunJCE").apply { init(256) }.generateKey()
                .also { claves[alias] = it }
    }

    companion object {
        fun instalar() {
            if (Security.getProvider("AndroidKeyStore") == null) Security.addProvider(LlaveroFalso())
        }
    }
}
