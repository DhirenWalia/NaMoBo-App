package com.example.security

import com.example.data.prefs.PreferencesStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.min

sealed class PasskeyCheckResult {
    data object Success : PasskeyCheckResult()
    data class Wrong(val attemptsLeftBeforeLock: Int, val remainingLockSeconds: Long = 0) : PasskeyCheckResult()
    data class LockedOut(val remainingSeconds: Long) : PasskeyCheckResult()
}

class PasskeyManager(
    private val prefs: PreferencesStore,
    private val clock: Clock
) {
    private val iterations = 100_000
    private val keyLengthBits = 256
    private val maxTriesBeforeLock = 5
    private val baseLockMs = 60_000L
    private val maxLockMs = 15 * 60_000L

    suspend fun hasPasskey(): Boolean = prefs.current().passkeyHash.isNotEmpty()

    suspend fun setPasskey(pin: String) {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2(pin, salt)
        prefs.setPasskey(
            hash = Base64.getEncoder().encodeToString(hash),
            salt = Base64.getEncoder().encodeToString(salt)
        )
    }

    suspend fun remainingLockoutSeconds(): Long {
        val now = clock.millis()
        val until = prefs.current().lockoutUntilMs
        return if (until > now) ((until - now) + 999L) / 1000L else 0L
    }

    suspend fun verify(pin: String): PasskeyCheckResult {
        val p = prefs.current()
        val now = clock.millis()
        if (p.lockoutUntilMs > now) {
            val secs = ((p.lockoutUntilMs - now) + 999L) / 1000L
            return PasskeyCheckResult.LockedOut(secs)
        }
        if (p.passkeyHash.isEmpty() || p.passkeySalt.isEmpty()) {
            return PasskeyCheckResult.Wrong(maxTriesBeforeLock)
        }

        val salt = Base64.getDecoder().decode(p.passkeySalt)
        val expected = Base64.getDecoder().decode(p.passkeyHash)
        val actual = pbkdf2(pin, salt)

        return if (MessageDigest.isEqual(expected, actual)) {
            prefs.updateLockout(failedTries = 0, lockoutUntilMs = 0L, lockoutStage = 0)
            PasskeyCheckResult.Success
        } else {
            val newTries = p.failedPasskeyTries + 1
            if (newTries >= maxTriesBeforeLock) {
                val lockMs = min(baseLockMs shl p.lockoutStage.coerceAtMost(4), maxLockMs)
                prefs.updateLockout(
                    failedTries = 0,
                    lockoutUntilMs = now + lockMs,
                    lockoutStage = p.lockoutStage + 1
                )
                PasskeyCheckResult.LockedOut(lockMs / 1000L)
            } else {
                prefs.updateLockout(failedTries = newTries, lockoutUntilMs = 0L, lockoutStage = p.lockoutStage)
                PasskeyCheckResult.Wrong(maxTriesBeforeLock - newTries)
            }
        }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, keyLengthBits)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }
}
