package com.example

import com.example.domain.DateUtils
import com.example.domain.PoliticalRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun hiddenRankThresholds_areStrictlyIncreasingAndInRange() {
        val thresholds = PoliticalRank.generateHiddenThresholds()
        assertEquals(9, thresholds.size)
        for (i in 1 until thresholds.size) {
            assertTrue(
                "Rank ${i + 1} threshold must exceed previous rank threshold",
                thresholds[i].requiredSemesterCoins > thresholds[i - 1].requiredSemesterCoins
            )
        }
        assertTrue(thresholds.last().requiredSemesterCoins <= 780)
    }

    @Test
    fun formatMmSs_formatsCorrectly() {
        assertEquals("00:00", DateUtils.formatMmSs(0))
        assertEquals("07:42", DateUtils.formatMmSs(7 * 60L + 42))
        assertEquals("01:05:09", DateUtils.formatMmSs(3600L + 5 * 60L + 9))
    }

    @Test
    fun lateNightWindow_matchesSpec() {
        val late = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 45)
        }.timeInMillis
        val earlyMorning = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 2)
            set(Calendar.MINUTE, 30)
        }.timeInMillis
        val afternoon = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
        }.timeInMillis

        assertTrue(DateUtils.isLateNightWindow(late))
        assertTrue(DateUtils.isLateNightWindow(earlyMorning))
        assertTrue(!DateUtils.isLateNightWindow(afternoon))
    }
}
