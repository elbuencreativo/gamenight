package com.gamenight.tv.pairing

import com.gamenight.shared.protocol.Auth
import com.gamenight.shared.protocol.PROTOCOL_VERSION
import com.gamenight.shared.protocol.RejectReason
import java.security.SecureRandom
import java.util.Base64

sealed interface AuthResult {
    data class Accepted(val deviceToken: String) : AuthResult
    data object NeedsConfirmation : AuthResult
    data class Rejected(val reason: RejectReason) : AuthResult
}

/**
 * Credenciales de la TV: un token largo (QR) y un código de 4 dígitos para emparejar, y el token del único
 * celular emparejado. Tras cada emparejamiento el QR y el código cambian.
 */
class PairingState(
    storedDeviceToken: String?,
    private val random: SecureRandom = SecureRandom(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var failures = 0
    private var lockedUntil = 0L

    var deviceToken: String? = storedDeviceToken
        private set
    var pairToken: String = newToken()
        private set
    var code: String = newCode()
        private set

    @Synchronized
    fun verify(auth: Auth): AuthResult {
        if (auth.protocolVersion != PROTOCOL_VERSION) return AuthResult.Rejected(RejectReason.PROTOCOL_MISMATCH)
        val known = deviceToken
        if (known != null && auth.deviceToken == known) return AuthResult.Accepted(known)
        // Contra adivinar el código: tras MAX_FAILURES intentos fallidos cambia el código y se bloquea un rato.
        if (clock() < lockedUntil) return AuthResult.Rejected(RejectReason.BAD_CREDENTIALS)
        val validNew = (auth.pairToken != null && auth.pairToken == pairToken) || (auth.code != null && auth.code == code)
        if (!validNew) {
            if (++failures >= MAX_FAILURES) {
                failures = 0; lockedUntil = clock() + LOCKOUT_MS
                pairToken = newToken(); code = newCode()
            }
            return AuthResult.Rejected(RejectReason.BAD_CREDENTIALS)
        }
        failures = 0
        return when {
            known != null -> AuthResult.NeedsConfirmation
            else -> AuthResult.Accepted(issue())
        }
    }

    /** Tras OK en el control: el celular nuevo reemplaza al anterior. */
    @Synchronized
    fun confirmReplace(): String = issue()

    private fun issue(): String {
        val t = newToken()
        deviceToken = t
        pairToken = newToken()
        code = newCode()
        return t
    }

    private fun newToken(): String = ByteArray(16).also(random::nextBytes).let { Base64.getUrlEncoder().withoutPadding().encodeToString(it) }
    private fun newCode(): String = "%04d".format(random.nextInt(10_000))

    companion object {
        const val MAX_FAILURES = 5
        const val LOCKOUT_MS = 30_000L
    }
}
