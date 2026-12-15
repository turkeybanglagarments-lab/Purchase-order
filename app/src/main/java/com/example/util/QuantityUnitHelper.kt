package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

data class SubUnitSpec(
    val parentUnit: String,
    val subUnitLabel: String,
    val subUnitShort: String,
    val factorPerParent: Double
)

object QuantityUnitHelper {

    val STANDARD_UNITS: List<String> = listOf(
        "Pcs",
        "Box",
        "Carton",
        "Pack",
        "Bag",
        "Kg",
        "Gram",
        "Litre",
        "ml",
        "Dozen"
    )

    private val SUB_UNIT_SPECS = listOf(
        SubUnitSpec(parentUnit = "Kg", subUnitLabel = "Gram", subUnitShort = "g", factorPerParent = 1000.0),
        SubUnitSpec(parentUnit = "Litre", subUnitLabel = "ml", subUnitShort = "ml", factorPerParent = 1000.0),
        SubUnitSpec(parentUnit = "Dozen", subUnitLabel = "Pcs", subUnitShort = "pcs", factorPerParent = 12.0)
    )

    fun subUnitFor(unit: String): SubUnitSpec? {
        val clean = unit.trim()
        return SUB_UNIT_SPECS.firstOrNull { spec ->
            spec.parentUnit.equals(clean, ignoreCase = true)
        }
    }

    /**
     * Formats numeric quantities cleanly up to 3 decimals (e.g. 1.5, 1.25, 0.125, 2)
     * without losing gram/ml precision.
     */
    fun formatExact(value: Double): String {
        val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
        val rounded = BigDecimal.valueOf(safe)
            .setScale(3, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val plain = rounded.toPlainString()
        return if (plain == "-0") "0" else plain
    }

    /**
     * Formats a quantity with human-friendly fractional sub-unit breakdown when applicable:
     * - (1.5, "Kg") -> "1 Kg 500 Gram"
     * - (0.5, "Kg") -> "500 Gram"
     * - (1.25, "Litre") -> "1 Litre 250 ml"
     * - (1.5, "Dozen") -> "1 Dozen 6 Pcs"
     * - (2.5, "Box") -> "2.5 Box"
     */
    fun formatWithCompound(value: Double, unit: String): String {
        val cleanUnit = unit.trim().ifBlank { "Pcs" }
        val spec = subUnitFor(cleanUnit) ?: return "${formatExact(value)} $cleanUnit"
        val whole = kotlin.math.floor(value + 1e-9).toLong()
        val frac = (value - whole).coerceAtLeast(0.0)
        val subRaw = frac * spec.factorPerParent
        val subRounded = kotlin.math.round(subRaw)
        if (kotlin.math.abs(subRaw - subRounded) <= 0.05) {
            val subInt = subRounded.toLong()
            if (subInt <= 0L) return "$whole $cleanUnit"
            if (subInt >= spec.factorPerParent.toLong()) return "${whole + 1} $cleanUnit"
            return if (whole <= 0L) {
                "$subInt ${spec.subUnitLabel}"
            } else {
                "$whole $cleanUnit $subInt ${spec.subUnitLabel}"
            }
        }
        return "${formatExact(value)} $cleanUnit"
    }

    /**
     * Returns an optional concise sub-unit breakdown string only when fractional & compoundable,
     * e.g. (1.5, "Kg") -> "1 Kg 500g", (2.0, "Kg") -> null.
     */
    fun compoundHintOrNull(value: Double, unit: String): String? {
        val spec = subUnitFor(unit) ?: return null
        if (value <= 0.0) return null
        val whole = kotlin.math.floor(value + 1e-9).toLong()
        val frac = (value - whole).coerceAtLeast(0.0)
        val subRaw = frac * spec.factorPerParent
        val subRounded = kotlin.math.round(subRaw).toLong()
        if (subRounded <= 0L || subRounded >= spec.factorPerParent.toLong()) return null
        return if (whole <= 0L) {
            "$subRounded${spec.subUnitShort}"
        } else {
            "$whole ${spec.parentUnit} $subRounded${spec.subUnitShort}"
        }
    }

    /**
     * Splits a decimal quantity in [unit] into (wholeMainText, subUnitText) for dual inputs.
     * E.g. (1.5, "Kg") -> ("1", "500"); (2.5, "Box") -> ("2.5", "").
     */
    fun splitToMainAndSub(value: Double, unit: String): Pair<String, String> {
        val spec = subUnitFor(unit) ?: return formatExact(value) to ""
        val whole = kotlin.math.floor(value + 1e-9).toLong()
        val frac = (value - whole).coerceAtLeast(0.0)
        val subRaw = frac * spec.factorPerParent
        val subRounded = kotlin.math.round(subRaw)
        return if (kotlin.math.abs(subRaw - subRounded) <= 0.05 && subRounded.toLong() in 1 until spec.factorPerParent.toLong()) {
            whole.toString() to subRounded.toLong().toString()
        } else {
            formatExact(value) to ""
        }
    }

    /**
     * Combines main input + sub-unit input into a single quantity in [unit].
     */
    fun combineMainAndSub(mainText: String, subText: String, unit: String): Double? {
        val spec = subUnitFor(unit)
        val cleanSub = subText.trim()
        if (spec != null && cleanSub.isNotEmpty()) {
            val subVal = cleanSub.toDoubleOrNull() ?: return null
            if (subVal < 0.0) return null
            val mainVal = if (mainText.trim().isEmpty()) 0.0 else (parseFlexibleQuantity(mainText, unit) ?: return null)
            if (mainVal < 0.0) return null
            val total = mainVal + (subVal / spec.factorPerParent)
            return if (total > 0.0) total else null
        }
        return parseFlexibleQuantity(mainText, unit)
    }

    /**
     * Parses decimals ("1.5"), fractions ("1/2", "1 1/2"), and compound weights/volumes
     * ("1 kg 500 gram", "500 gram", "1 litre 250 ml", "1 dozen 6 pcs").
     */
    fun parseFlexibleQuantity(raw: String, currentUnit: String = ""): Double? {
        val text = raw.trim().lowercase(Locale.ENGLISH)
        if (text.isEmpty()) return null

        // 1. Direct decimal
        text.toDoubleOrNull()?.let { return it }

        // 2. Mixed fraction e.g. "1 1/2" or simple fraction "1/2"
        val mixedMatch = Regex("^(\\d+(?:\\.\\d+)?)\\s+(\\d+)\\s*/\\s*(\\d+)$").matchEntire(text)
        if (mixedMatch != null) {
            val whole = mixedMatch.groupValues[1].toDoubleOrNull() ?: return null
            val num = mixedMatch.groupValues[2].toDoubleOrNull() ?: return null
            val den = mixedMatch.groupValues[3].toDoubleOrNull() ?: return null
            if (den != 0.0) return whole + (num / den)
        }
        val fracMatch = Regex("^(\\d+(?:\\.\\d+)?)\\s*/\\s*(\\d+(?:\\.\\d+)?)$").matchEntire(text)
        if (fracMatch != null) {
            val num = fracMatch.groupValues[1].toDoubleOrNull() ?: return null
            val den = fracMatch.groupValues[2].toDoubleOrNull() ?: return null
            if (den != 0.0) return num / den
        }

        // 3. Compound unit expressions e.g. "1 kg 500 gram", "500 gm", "1 litre 250 ml", "1 dozen 6 pcs"
        val kgGram = Regex("^(\\d+(?:\\.\\d+)?)\\s*(?:kg|kilo|kgs)\\s*[+,&]?\\s*(\\d+(?:\\.\\d+)?)\\s*(?:g|gm|gms|gram|grams)?$").matchEntire(text)
        if (kgGram != null) {
            val kg = kgGram.groupValues[1].toDoubleOrNull() ?: return null
            val gm = kgGram.groupValues[2].toDoubleOrNull() ?: return null
            return kg + (gm / 1000.0)
        }
        val onlyGram = Regex("^(\\d+(?:\\.\\d+)?)\\s*(?:g|gm|gms|gram|grams)$").matchEntire(text)
        if (onlyGram != null) {
            val gm = onlyGram.groupValues[1].toDoubleOrNull() ?: return null
            return if (currentUnit.equals("Kg", ignoreCase = true)) gm / 1000.0 else gm
        }

        val litreMl = Regex("^(\\d+(?:\\.\\d+)?)\\s*(?:l|ltr|litre|litres|liter|liters)\\s*[+,&]?\\s*(\\d+(?:\\.\\d+)?)\\s*(?:ml)?$").matchEntire(text)
        if (litreMl != null) {
            val l = litreMl.groupValues[1].toDoubleOrNull() ?: return null
            val ml = litreMl.groupValues[2].toDoubleOrNull() ?: return null
            return l + (ml / 1000.0)
        }
        val onlyMl = Regex("^(\\d+(?:\\.\\d+)?)\\s*(?:ml)$").matchEntire(text)
        if (onlyMl != null) {
            val ml = onlyMl.groupValues[1].toDoubleOrNull() ?: return null
            return if (currentUnit.equals("Litre", ignoreCase = true)) ml / 1000.0 else ml
        }

        val dozenPcs = Regex("^(\\d+(?:\\.\\d+)?)\\s*(?:doz|dozen)\\s*[+,&]?\\s*(\\d+(?:\\.\\d+)?)\\s*(?:pcs|pc|p)?$").matchEntire(text)
        if (dozenPcs != null) {
            val doz = dozenPcs.groupValues[1].toDoubleOrNull() ?: return null
            val pcs = dozenPcs.groupValues[2].toDoubleOrNull() ?: return null
            return doz + (pcs / 12.0)
        }

        return null
    }
}
