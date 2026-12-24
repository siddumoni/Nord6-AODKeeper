package app.siddu.aodkeeper

import android.content.Context
import android.os.Build
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import org.conscrypt.Conscrypt
import java.io.File
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Security
import java.security.cert.Certificate
import java.security.cert.CertificateFactory
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Date

/**
 * ADB client identity (RSA key + self-signed cert), created once and kept in app storage.
 * Pairing is remembered by the phone against this key, so it must persist.
 */
class AdbManager private constructor(dir: File) : AbsAdbConnectionManager() {

    private val keyFile = File(dir, "adb_key.pk8")
    private val certFile = File(dir, "adb_cert.der")
    private val key: PrivateKey
    private val cert: Certificate

    init {
        setApi(Build.VERSION.SDK_INT)
        if (!keyFile.exists() || !certFile.exists()) generateIdentity()
        key = KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(keyFile.readBytes()))
        cert = certFile.inputStream().use {
            CertificateFactory.getInstance("X.509").generateCertificate(it)
        }
    }

    private fun generateIdentity() {
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val pair = kpg.generateKeyPair()
        val name = X500Name("CN=AodKeeper")
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val builder = JcaX509v3CertificateBuilder(
            name,
            BigInteger.valueOf(now),
            Date(now - day),
            Date(now + 3650L * day),
            name,
            pair.public
        )
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(pair.private)
        val certificate = JcaX509CertificateConverter().getCertificate(builder.build(signer))
        keyFile.writeBytes(pair.private.encoded)
        certFile.writeBytes(certificate.encoded)
    }

    public override fun getPrivateKey(): PrivateKey = key

    public override fun getCertificate(): Certificate = cert

    public override fun getDeviceName(): String = "AodKeeper"

    companion object {
        @Volatile
        private var instance: AdbManager? = null

        init {
            // Bundled Conscrypt provides the TLS 1.3 / key-export support that Wireless debugging needs.
            Security.insertProviderAt(Conscrypt.newProvider(), 1)
        }

        fun get(context: Context): AdbManager =
            instance ?: synchronized(this) {
                instance ?: AdbManager(context.applicationContext.filesDir).also { instance = it }
            }
    }
}
