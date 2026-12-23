package pl.oemunlock.assistant.device

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import pl.oemunlock.assistant.domain.AttestationParser
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec

/**
 * Tworzy tymczasowy klucz w Android Keystore i czyta z jego certyfikatu stan bootloadera.
 * Łańcuch certyfikatów nie jest weryfikowany względem serwerów Google (aplikacja działa offline),
 * więc na zmodyfikowanym systemie wynik może być sfałszowany.
 */
object AttestationReader {

    private const val ALIAS = "oem_assistant_attestation"
    private const val PROVIDER = "AndroidKeyStore"

    fun read(): AttestationParser.Result? {
        return try {
            val challenge = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setAttestationChallenge(challenge)
                .build()
            val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, PROVIDER)
            generator.initialize(spec)
            generator.generateKeyPair()

            val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
            val leaf = store.getCertificateChain(ALIAS)?.firstOrNull() as? X509Certificate
            val extension = leaf?.getExtensionValue(AttestationParser.OID)
            extension?.let { AttestationParser.parse(it) }
                ?.takeIf { it.challenge.contentEquals(challenge) }
        } catch (e: Exception) {
            // Brak obsługi atestacji na części urządzeń – wtedy stan pozostaje nieznany.
            null
        } finally {
            try {
                KeyStore.getInstance(PROVIDER).apply { load(null) }.deleteEntry(ALIAS)
            } catch (e: Exception) {
                // Klucz mógł w ogóle nie powstać.
            }
        }
    }
}
