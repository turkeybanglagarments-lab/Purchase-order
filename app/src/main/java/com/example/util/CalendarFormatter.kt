package com.example.util

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import android.os.Build
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor

data class StackedDateInfo(
    val liveTime: String,
    val englishDate: String,
    val banglaDate: String,
    val hijriDateBangla: String
)

object CalendarFormatter {

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val banglaMonths = listOf(
        "বৈশাখ",
        "জ্যৈষ্ঠ",
        "আষাঢ়",
        "শ্রাবণ",
        "ভাদ্র",
        "আশ্বিন",
        "কার্তিক",
        "অগ্রহায়ণ",
        "পৌষ",
        "মাঘ",
        "ফাল্গুন",
        "চৈত্র"
    )

    // Hijri months written strictly in Bangla script (NOT Arabic)
    private val hijriMonthsBangla = listOf(
        "মহররম",
        "সফর",
        "রবিউল আউয়াল",
        "রবিউস সানি",
        "জমাদিউল আউয়াল",
        "জমাদিউস সানি",
        "রজব",
        "শাবান",
        "রমজান",
        "শাওয়াল",
        "জিলকদ",
        "জিলহজ"
    )

    private val timeFormatThreadLocal = ThreadLocal.withInitial {
        SimpleDateFormat("hh:mm:ss a", Locale.ENGLISH)
    }
    private val engDateFormatThreadLocal = ThreadLocal.withInitial {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.ENGLISH)
    }
    private val shortDateFormatThreadLocal = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    }

    @Volatile
    private var cachedDayKey: Long = -1L
    @Volatile
    private var cachedEngDate: String = ""
    @Volatile
    private var cachedBanglaDate: String = ""
    @Volatile
    private var cachedHijriDateBangla: String = ""

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatStackedDates(millis: Long = System.currentTimeMillis()): StackedDateInfo {
        val date = Date(millis)
        val liveTime = timeFormatThreadLocal.get()!!.format(date)

        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayKey = cal.get(Calendar.YEAR) * 1000L + cal.get(Calendar.DAY_OF_YEAR)

        if (dayKey == cachedDayKey && cachedEngDate.isNotEmpty()) {
            return StackedDateInfo(
                liveTime = liveTime,
                englishDate = cachedEngDate,
                banglaDate = cachedBanglaDate,
                hijriDateBangla = cachedHijriDateBangla
            )
        }

        val engDate = engDateFormatThreadLocal.get()!!.format(date)
        val bangla = calculateBanglaDate(cal)
        val hijriBangla = calculateHijriBanglaDate(millis)

        cachedEngDate = engDate
        cachedBanglaDate = bangla
        cachedHijriDateBangla = hijriBangla
        cachedDayKey = dayKey

        return StackedDateInfo(
            liveTime = liveTime,
            englishDate = engDate,
            banglaDate = bangla,
            hijriDateBangla = hijriBangla
        )
    }

    /**
     * Revised Bangladesh Bangla Academy calendar (Bangabda):
     * Boishakh 1 = April 14.
     * Months 1..6 (Boishakh..Ashwin) = 31 days each.
     * Months 7..10 (Kartik..Magh) = 30 days each.
     * Month 11 (Falgun) = 30 days in Gregorian leap year (containing Feb 29), else 29 days.
     * Month 12 (Chaitra) = 30 days.
     */
    private fun calculateBanglaDate(cal: Calendar): String {
        val gYear = cal.get(Calendar.YEAR)
        val gMonth = cal.get(Calendar.MONTH) + 1 // 1..12
        val gDay = cal.get(Calendar.DAY_OF_MONTH)

        val isAfterPohelaBoishakh = (gMonth > 4) || (gMonth == 4 && gDay >= 14)
        val banglaYear = if (isAfterPohelaBoishakh) gYear - 593 else gYear - 594
        val startGregorianYear = if (isAfterPohelaBoishakh) gYear else gYear - 1
        val leapRefYear = startGregorianYear + 1
        val isLeap = (leapRefYear % 4 == 0 && leapRefYear % 100 != 0) || (leapRefYear % 400 == 0)

        val startCal = Calendar.getInstance().apply {
            clear()
            set(startGregorianYear, Calendar.APRIL, 14)
        }
        val targetCal = Calendar.getInstance().apply {
            clear()
            set(gYear, gMonth - 1, gDay)
        }

        val diffMillis = targetCal.timeInMillis - startCal.timeInMillis
        var dayOfBanglaYear = floor(diffMillis / 86_400_000.0 + 0.5).toInt() + 1

        val monthLengths = intArrayOf(
            31, 31, 31, 31, 31, 31, // Boishakh .. Ashwin
            30, 30, 30, 30,         // Kartik .. Magh
            if (isLeap) 30 else 29, // Falgun
            30                      // Chaitra
        )

        var monthIndex = 0
        while (monthIndex < 11 && dayOfBanglaYear > monthLengths[monthIndex]) {
            dayOfBanglaYear -= monthLengths[monthIndex]
            monthIndex++
        }

        val dayStr = toBanglaDigits(dayOfBanglaYear.toString())
        val yearStr = toBanglaDigits(banglaYear.toString())
        return "$dayStr ${banglaMonths[monthIndex]} $yearStr বঙ্গাব্দ"
    }

    /**
     * Hijri date rendered strictly in Bengali script (NOT Arabic).
     */
    private fun calculateHijriBanglaDate(millis: Long): String {
        val (hDay, hMonthIndex, hYear) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O || Build.VERSION.SDK_INT == 0) {
            val localDate = Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val hijrah = HijrahDate.from(localDate)
            Triple(
                hijrah.get(ChronoField.DAY_OF_MONTH),
                hijrah.get(ChronoField.MONTH_OF_YEAR) - 1,
                hijrah.get(ChronoField.YEAR)
            )
        } else {
            val islamicCal = IslamicCalendar(ULocale("@calendar=islamic-umalqura")).apply {
                timeInMillis = millis
            }
            Triple(
                islamicCal.get(IslamicCalendar.DAY_OF_MONTH),
                islamicCal.get(IslamicCalendar.MONTH),
                islamicCal.get(IslamicCalendar.YEAR)
            )
        }

        val safeMonthIdx = hMonthIndex.coerceIn(0, 11)
        val dayStr = toBanglaDigits(hDay.toString())
        val yearStr = toBanglaDigits(hYear.toString())
        return "$dayStr ${hijriMonthsBangla[safeMonthIdx]} $yearStr হিজরি"
    }

    fun formatShortDate(millis: Long = System.currentTimeMillis()): String {
        return shortDateFormatThreadLocal.get()!!.format(Date(millis))
    }

    fun formatCurrency(amount: Double): String {
        return String.format(Locale.ENGLISH, "৳ %,.2f", amount)
    }

    fun amountInWords(amount: Double): String {
        val whole = amount.toLong()
        val paisa = ((amount - whole) * 100).toInt()
        val wholeWords = convertWholeToWords(whole)
        return if (paisa > 0) {
            "$wholeWords Taka and ${convertWholeToWords(paisa.toLong())} Paisa Only"
        } else {
            "$wholeWords Taka Only"
        }
    }

    private fun convertWholeToWords(n: Long): String {
        if (n == 0L) return "Zero"
        val units = arrayOf(
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
            "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"
        )
        val tens = arrayOf(
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
        )

        fun helper(num: Long): String {
            return when {
                num == 0L -> ""
                num < 20L -> units[num.toInt()]
                num < 100L -> "${tens[(num / 10).toInt()]}${if (num % 10 != 0L) " ${units[(num % 10).toInt()]}" else ""}"
                num < 1000L -> "${units[(num / 100).toInt()]} Hundred${if (num % 100 != 0L) " ${helper(num % 100)}" else ""}"
                num < 100000L -> "${helper(num / 1000)} Thousand${if (num % 1000 != 0L) " ${helper(num % 1000)}" else ""}"
                num < 10000000L -> "${helper(num / 100000)} Lakh${if (num % 100000 != 0L) " ${helper(num % 100000)}" else ""}"
                else -> "${helper(num / 10000000)} Crore${if (num % 10000000 != 0L) " ${helper(num % 10000000)}" else ""}"
            }
        }
        return helper(n).trim()
    }
}
