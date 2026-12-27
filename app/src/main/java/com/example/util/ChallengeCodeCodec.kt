package com.example.util

import com.example.data.FallbackBillsDataset
import com.example.data.model.BillRecord

/**
 * Privacy-preserving challenge code codec.
 *
 * Encodes ONLY an ordered list of bill IDs — never a user's Yea/Nay votes,
 * district, or personal details — so two friends can take the exact same blind
 * ballot and compare results on their own devices.
 */
object ChallengeCodeCodec {

    private const val CODE_PREFIX = "RR-"
    const val DEEP_LINK_SCHEME = "repreceipts"
    const val DEEP_LINK_HOST = "challenge"
    const val DOWNLOAD_URL = "https://rep-receipts.eli-4c5.workers.dev/"

    // Stable 1-character token per built-in bill ID (order-independent across app updates).
    // A to L belonged to the first 12 bills, which were replaced in December 2026. An old code must
    // never open a different bill, so give a new bill an unused letter before reusing a retired one.
    private val billIdToToken: Map<String, Char> = mapOf(
        "s_1353_119" to 'M',
        "s_4668_119" to 'N',
        "hr_11270_119" to 'O',
        "hr_2347_119" to 'P',
        "hr_5334_119" to 'Q',
        "hr_6500_119" to 'R',
        "hr_6644_119" to 'S',
        "s_2_119" to 'T',
        "hr_7148_119" to 'U',
        "hr_6938_119" to 'V',
        "s_1071_119" to 'W',
        "hr_5371_119" to 'X'
    )

    private val tokenToBillId: Map<Char, String> =
        billIdToToken.entries.associate { (id, token) -> token to id }

    /**
     * Encodes the given bill IDs (bill IDs only, never user votes) into a compact code like "RR-ABCDE".
     */
    fun encodeCode(billIds: List<String>): String {
        val tokens = billIds
            .distinct()
            .mapNotNull { billIdToToken[it] }
            .ifEmpty {
                FallbackBillsDataset.bills.take(5).mapNotNull { billIdToToken[it.id] }
            }
        return "$CODE_PREFIX${tokens.joinToString("")}"
    }

    fun buildDeepLink(billIds: List<String>): String {
        val rawTokens = encodeCode(billIds).removePrefix(CODE_PREFIX)
        return "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST?bills=$rawTokens"
    }

    /**
     * Parses either a deep link ("repreceipts://challenge?bills=ABCDE"),
     * a bare code ("RR-ABCDE" or "ABCDE"), or a full pasted share message containing one.
     * Returns the ordered list of matching bill IDs, or emptyList() if invalid.
     */
    fun decodeBillIds(rawInput: String?): List<String> {
        if (rawInput.isNullOrBlank()) return emptyList()
        val trimmed = rawInput.trim()

        val tokenPayload: String = when {
            trimmed.contains("bills=", ignoreCase = true) -> {
                Regex("bills=([A-Za-z]{1,20})", RegexOption.IGNORE_CASE)
                    .find(trimmed)
                    ?.groupValues
                    ?.getOrNull(1)
                    .orEmpty()
            }
            trimmed.contains(CODE_PREFIX, ignoreCase = true) -> {
                Regex("RR-([A-Za-z]{1,20})", RegexOption.IGNORE_CASE)
                    .find(trimmed)
                    ?.groupValues
                    ?.getOrNull(1)
                    .orEmpty()
            }
            trimmed.matches(Regex("^[A-Za-z]{1,20}$")) -> trimmed
            else -> ""
        }.uppercase()

        if (tokenPayload.isEmpty()) return emptyList()

        return tokenPayload
            .mapNotNull { tokenToBillId[it] }
            .distinct()
    }

    /**
     * Builds the shareable challenge message. Contains ONLY the bill set code & link —
     * never includes how the sender voted.
     */
    fun buildChallengeShareText(
        billIds: List<String>,
        allBills: List<BillRecord> = FallbackBillsDataset.bills
    ): String {
        val validIds = billIds.filter { id -> allBills.any { it.id == id } }
            .ifEmpty { allBills.take(5).map { it.id } }
        val code = encodeCode(validIds)
        val deepLink = buildDeepLink(validIds)
        val count = validIds.size

        return buildString {
            appendLine("Take the same $count-bill blind ballot on RepReceipts — no party labels, then compare your results on your own device.")
            appendLine()
            appendLine("Challenge code: $code")
            appendLine("Open in app: $deepLink")
            appendLine("Get RepReceipts free: $DOWNLOAD_URL")
            appendLine()
            append("Vote blind. Check the receipts. (Only the bill list is shared — votes stay private on each phone.)")
        }
    }
}
