package com.example.util

import java.net.URI
import java.util.Locale

/**
 * Validates and normalizes external URLs before storing in Firestore or opening external intents.
 * Blocks unsafe schemes (javascript:, data:, file:, intent:, etc.) and local/private hosts.
 */
object SafeUrlValidator {

    private val BLOCKED_HOSTS = setOf(
        "localhost",
        "127.0.0.1",
        "0.0.0.0",
        "::1",
        "[::1]",
        "169.254.169.254",
        "metadata.google.internal"
    )

    private val IPV4_REGEX = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")

    /**
     * Returns a normalized public https:// URL if valid and safe, or null if invalid/unsafe.
     */
    fun sanitizePublicHttpsUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 200) return null
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) return null

        val lower = trimmed.lowercase(Locale.US)
        if (lower.startsWith("javascript:") ||
            lower.startsWith("data:") ||
            lower.startsWith("file:") ||
            lower.startsWith("content:") ||
            lower.startsWith("intent:") ||
            lower.startsWith("tel:") ||
            lower.startsWith("mailto:") ||
            lower.startsWith("http://")
        ) {
            return null
        }

        val candidate = if (lower.startsWith("https://")) {
            trimmed
        } else if (!trimmed.contains("://") && !trimmed.contains(':')) {
            "https://$trimmed"
        } else {
            return null
        }

        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.userInfo != null) return null

        val host = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: return null
        if (host.isEmpty() || !host.contains('.')) return null
        if (host in BLOCKED_HOSTS || host.endsWith(".local") || host.endsWith(".internal")) return null
        if (isPrivateOrLoopbackIpv4(host)) return null

        return uri.toASCIIString().takeIf { it.length <= 200 }
    }

    private fun isPrivateOrLoopbackIpv4(host: String): Boolean {
        val match = IPV4_REGEX.matchEntire(host) ?: return false
        val octets = match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return true
        val (a, b) = octets[0] to octets[1]
        return a == 0 ||
            a == 10 ||
            a == 127 ||
            (a == 169 && b == 254) ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168) ||
            (a == 100 && b in 64..127)
    }
}
