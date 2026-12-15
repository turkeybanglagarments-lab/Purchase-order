package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class MoneyReceiptData(
    val receiptNo: String = "",
    val date: String = "",
    val receivedFrom: String = "",
    val address: String = "",
    val amountText: String = "",
    val amountInWords: String = "",
    val paymentMethod: String = "",
    val purpose: String = "",
    val referenceNo: String = "",
    val receivedBy: String = "",
    val includeSignatureAndSeal: Boolean = false
) {
    fun hasAnyContent(): Boolean =
        receiptNo.isNotBlank() ||
            date.isNotBlank() ||
            receivedFrom.isNotBlank() ||
            address.isNotBlank() ||
            amountText.isNotBlank() ||
            amountInWords.isNotBlank() ||
            paymentMethod.isNotBlank() ||
            purpose.isNotBlank() ||
            referenceNo.isNotBlank() ||
            receivedBy.isNotBlank() ||
            includeSignatureAndSeal
}

object TakaWordsConverter {

    val PAYMENT_METHODS = listOf("Cash", "Bank", "bKash", "Nagad", "Card", "Other")

    private val ONES = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )

    private val TENS = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    fun sanitizeNumericString(raw: String): String {
        val cleaned = raw.replace("৳", "")
            .replace("BDT", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        return cleaned
    }

    fun parseAmountOrNull(raw: String): BigDecimal? {
        val cleaned = sanitizeNumericString(raw)
        if (cleaned.isBlank()) return null
        return runCatching { BigDecimal(cleaned) }.getOrNull()?.takeIf { it >= BigDecimal.ZERO }
    }

    fun formatAmountDisplay(raw: String): String {
        val bd = parseAmountOrNull(raw) ?: return raw.trim()
        val scaled = bd.setScale(2, RoundingMode.HALF_UP)
        val hasFraction = scaled.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0
        val symbols = DecimalFormatSymbols(Locale.ENGLISH)
        val pattern = if (hasFraction) "#,##0.00" else "#,##0"
        return DecimalFormat(pattern, symbols).format(scaled)
    }

    fun toTakaWords(raw: String): String {
        val bd = parseAmountOrNull(raw) ?: return ""
        return toTakaWords(bd)
    }

    fun toTakaWords(amount: Double): String {
        if (!amount.isFinite() || amount <= 0.0) return ""
        return toTakaWords(BigDecimal.valueOf(amount))
    }

    fun toTakaWords(amount: BigDecimal): String {
        if (amount <= BigDecimal.ZERO) return ""
        val rounded = amount.setScale(2, RoundingMode.HALF_UP)
        val takaPart = rounded.toBigInteger().toLong()
        val paisaPart = rounded.remainder(BigDecimal.ONE)
            .movePointRight(2)
            .toInt()
            .coerceIn(0, 99)

        if (takaPart == 0L && paisaPart == 0) return ""

        val sb = StringBuilder()
        if (takaPart > 0L) {
            sb.append(convertWholeNumberBangladeshi(takaPart)).append(" Taka")
        }
        if (paisaPart > 0) {
            if (sb.isNotEmpty()) sb.append(" and ")
            sb.append(convertBelowThousand(paisaPart)).append(" Paisa")
        }
        sb.append(" Only")
        return sb.toString()
    }

    private fun convertWholeNumberBangladeshi(n: Long): String {
        if (n <= 0L) return ""
        val parts = mutableListOf<String>()
        val crores = n / 10_000_000L
        val remAfterCrore = n % 10_000_000L
        val lakhs = (remAfterCrore / 100_000L).toInt()
        val remAfterLakh = remAfterCrore % 100_000L
        val thousands = (remAfterLakh / 1_000L).toInt()
        val belowThousand = (remAfterLakh % 1_000L).toInt()

        if (crores > 0L) {
            val croreWords = if (crores >= 1000L) {
                convertWholeNumberBangladeshi(crores)
            } else {
                convertBelowThousand(crores.toInt())
            }
            parts += "$croreWords Crore"
        }
        if (lakhs > 0) {
            parts += "${convertBelowThousand(lakhs)} Lakh"
        }
        if (thousands > 0) {
            parts += "${convertBelowThousand(thousands)} Thousand"
        }
        if (belowThousand > 0) {
            parts += convertBelowThousand(belowThousand)
        }
        return parts.joinToString(" ")
    }

    private fun convertBelowThousand(num: Int): String {
        val parts = mutableListOf<String>()
        val hundreds = num / 100
        val rem = num % 100
        if (hundreds > 0) {
            parts += "${ONES[hundreds]} Hundred"
        }
        if (rem in 1..19) {
            parts += ONES[rem]
        } else if (rem >= 20) {
            val tensWord = TENS[rem / 10]
            val onesWord = ONES[rem % 10]
            parts += if (onesWord.isNotEmpty()) "$tensWord-$onesWord" else tensWord
        }
        return parts.joinToString(" ")
    }

    fun mapPaymentTermToReceiptMethod(rawTerm: String?): String {
        val cleaned = rawTerm?.trim().orEmpty()
        return when {
            cleaned.equals("Cash", ignoreCase = true) -> "Cash"
            cleaned.equals("Bank", ignoreCase = true) ||
                cleaned.equals("Bank Transfer", ignoreCase = true) ||
                cleaned.equals("Cheque", ignoreCase = true) -> "Bank"
            cleaned.equals("bKash", ignoreCase = true) ||
                cleaned.equals("Bkash", ignoreCase = true) -> "bKash"
            cleaned.equals("Nagad", ignoreCase = true) -> "Nagad"
            cleaned.equals("Card", ignoreCase = true) -> "Card"
            cleaned.isBlank() -> ""
            else -> "Other"
        }
    }
}
