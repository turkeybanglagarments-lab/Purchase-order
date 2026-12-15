package com.example

import com.example.util.CalendarFormatter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CalendarFormatterTest {

    @Test
    fun stackedDatesContainBanglaAndBanglaHijriWithoutArabic() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 15, 10, 30, 0)
        }
        val info = CalendarFormatter.formatStackedDates(cal.timeInMillis)

        assertTrue("English date should contain 2026", info.englishDate.contains("2026"))
        assertTrue("Bangla date should be ৩০ কার্তিক ১৪৩৩ বঙ্গাব্দ, was ${info.banglaDate}", info.banglaDate == "৩০ কার্তিক ১৪৩৩ বঙ্গাব্দ")
        assertTrue("Hijri date should end with হিজরি, was ${info.hijriDateBangla}", info.hijriDateBangla.endsWith("হিজরি"))

        val hasArabic = info.hijriDateBangla.any { it in '\u0600'..'\u06FF' }
        assertFalse("Hijri date must be in Bangla, not Arabic: ${info.hijriDateBangla}", hasArabic)
    }

    @Test
    fun amountInWordsFormatsCorrectly() {
        val words = CalendarFormatter.amountInWords(1250.50)
        assertTrue(words.contains("One Thousand Two Hundred Fifty Taka"))
        assertTrue(words.contains("Fifty Paisa Only"))
    }
}
