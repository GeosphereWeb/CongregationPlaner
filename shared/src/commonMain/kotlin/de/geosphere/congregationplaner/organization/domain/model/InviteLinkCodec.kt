package de.geosphere.congregationplaner.organization.domain.model

import dev.whyoleg.cryptography.BinarySize.Companion.bits
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.AES
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Encrypts the congregation path of an invitation link with AES-GCM so that it is not readable in plain text.
 *
 * The key lies in the app because the links are opened without a server. This hides the path from onlookers but is no
 * access protection: whoever takes the app apart can decrypt links.
 */
@OptIn(ExperimentalEncodingApi::class)
internal object InviteLinkCodec {
    private const val KEY_HEX = "f4a35509d84777bea4d7ed7ea8bb40f89ac2d626a49efbda31ce605d9a6f6a9f"
    private val associatedData = "congregationplaner-invite-v1".encodeToByteArray()
    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    private val cipher by lazy {
        CryptographyProvider.Default
            .get(AES.GCM)
            .keyDecoder()
            .decodeFromByteArrayBlocking(AES.Key.Format.RAW, KEY_HEX.hexToByteArray())
            .cipher(tagSize = 128.bits)
    }

    /**
     * Returns the URL-safe text for [path]; the nonce is random, so every call yields a different text.
     */
    fun encrypt(path: String): String = base64.encode(cipher.encryptBlocking(path.encodeToByteArray(), associatedData))

    /** Returns the path for [token] or `null` if the text was not produced by the app. */
    fun decrypt(token: String): String? = runCatching {
        cipher.decryptBlocking(base64.decode(token), associatedData).decodeToString()
    }.getOrNull()
}
