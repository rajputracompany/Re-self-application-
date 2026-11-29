package com.example

import com.example.data.prefs.SettingsDataStore
import com.example.domain.model.FocusSchedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ScheduleLogicTest {

    @Test
    fun `study schedule daytime and overnight windows evaluate accurately`() {
        val monday10am = LocalDateTime.of(2026, 11, 30, 10, 0) // Monday
        val monday8pm = LocalDateTime.of(2026, 11, 30, 20, 0)
        val sunday10am = LocalDateTime.of(2026, 11, 29, 10, 0) // Sunday

        val daytime = FocusSchedule(
            enabled = true,
            startHour = 9,
            startMinute = 0,
            endHour = 17,
            endMinute = 0,
            activeDays = setOf(1, 2, 3, 4, 5)
        )
        assertTrue(SettingsDataStore.isScheduleActiveNow(daytime, monday10am))
        assertFalse(SettingsDataStore.isScheduleActiveNow(daytime, monday8pm))
        assertFalse(SettingsDataStore.isScheduleActiveNow(daytime, sunday10am))

        val overnight = FocusSchedule(
            enabled = true,
            startHour = 22,
            startMinute = 0,
            endHour = 6,
            endMinute = 0,
            activeDays = setOf(1, 7)
        )
        val monday11pm = LocalDateTime.of(2026, 11, 30, 23, 0)
        assertTrue(SettingsDataStore.isScheduleActiveNow(overnight, monday11pm))
        assertFalse(SettingsDataStore.isScheduleActiveNow(overnight, monday10am))
    }
}
