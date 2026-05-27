package com.example.zaloraapplication.utils

import at.favre.lib.crypto.bcrypt.BCrypt

/**
 * BCrypt helper to verify passwords hashed by PHP's password_hash on the web server.
 * PHP's standard bcrypt algorithm starts with $2y$, but Java libraries typically expect $2a$.
 * This helper normalizes PHP bcrypt hashes for Java's BCrypt verifier.
 */
object BCryptHelper {

    /**
     * Checks if a plain text password matches a BCrypt hash.
     * Handles standard PHP $2y$ prefix mapping to $2a$.
     */
    fun verifyPassword(plain: String, hash: String): Boolean {
        if (hash.isEmpty()) return false
        
        // PHP password_hash standard uses $2y$ prefix. jBCrypt expects $2a$ or $2y$.
        // Let's normalize $2y$ to $2a$ if needed (favre bcrypt handles most natively, but we ensure safety here).
        val normalizedHash = if (hash.startsWith("$2y$")) {
            hash.replaceFirst("$2y$", "$2a$")
        } else {
            hash
        }
        
        return try {
            val result = BCrypt.verifyer().verify(plain.toCharArray(), normalizedHash)
            result.verified
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Hash a password (useful for mobile customer registration).
     * Generates a standard bcrypt hash that PHP can verify on the web.
     */
    fun hashPassword(plain: String): String {
        return BCrypt.withDefaults().hashToString(10, plain.toCharArray())
    }
}
