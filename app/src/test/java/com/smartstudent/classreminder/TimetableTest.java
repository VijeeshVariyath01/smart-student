package com.smartstudent.classreminder;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class TimetableTest {

    @Test
    public void getNextClass_beforeFirstMondayClass_returnsMondayFirstClass() {
        // 2026-11-23 is a Monday
        LocalDateTime now = LocalDateTime.of(2026, 11, 23, 8, 30);
        Timetable.NextClassResult result = Timetable.getNextClass(now);

        assertNotNull(result);
        assertEquals("Data Structures", result.getPeriod().getSubject());
        assertEquals(DayOfWeek.MONDAY, result.getPeriod().getDayOfWeek());
        assertEquals(30, result.getMinutesUntilStart());
    }

    @Test
    public void getNextClass_betweenMondayClasses_returnsSecondClass() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 23, 10, 15);
        Timetable.NextClassResult result = Timetable.getNextClass(now);

        assertNotNull(result);
        assertEquals("Database Systems", result.getPeriod().getSubject());
        assertEquals("Room 108", result.getPeriod().getRoom());
        assertEquals(45, result.getMinutesUntilStart());
    }

    @Test
    public void getNextClass_afterFridayLastClass_wrapsToMonday() {
        // 2026-11-27 is a Friday
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 16, 0);
        Timetable.NextClassResult result = Timetable.getNextClass(now);

        assertNotNull(result);
        assertEquals(DayOfWeek.MONDAY, result.getPeriod().getDayOfWeek());
        assertEquals("Data Structures", result.getPeriod().getSubject());
    }

    @Test
    public void getNextClass_onSunday_wrapsToMonday() {
        // 2026-11-29 is a Sunday
        LocalDateTime now = LocalDateTime.of(2026, 11, 29, 12, 0);
        Timetable.NextClassResult result = Timetable.getNextClass(now);

        assertNotNull(result);
        assertEquals(DayOfWeek.MONDAY, result.getPeriod().getDayOfWeek());
        assertEquals("Data Structures", result.getPeriod().getSubject());
    }
}
