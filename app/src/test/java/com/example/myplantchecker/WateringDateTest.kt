package com.example.myplantchecker

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class WateringDateTest {
    @Test
    fun wateringLateAtNightIsDueAtMidnightOnTheNextDay() {
        val watered = GregorianCalendar(2026, Calendar.DECEMBER, 31, 23, 59)
        val due = GregorianCalendar(2027, Calendar.JANUARY, 1)
        assertEquals(due.timeInMillis, nextWateringDay(watered.timeInMillis, 1))
    }

    @Test
    fun leapDayCountsAsAWateringDay() {
        val watered = GregorianCalendar(2028, Calendar.FEBRUARY, 27)
        val due = GregorianCalendar(2028, Calendar.FEBRUARY, 29)
        assertEquals(due.timeInMillis, nextWateringDay(watered.timeInMillis, 2))
    }

    @Test
    fun daylightSavingChangesKeepTheDueDateAtLocalMidnight() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Dublin"))
            for (month in listOf(Calendar.MARCH, Calendar.OCTOBER)) {
                val watered = GregorianCalendar(2026, month, 24)
                val due = GregorianCalendar(2026, month, 31)
                assertEquals(due.timeInMillis, nextWateringDay(watered.timeInMillis, 7))
            }
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
