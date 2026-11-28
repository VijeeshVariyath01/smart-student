package com.smartstudent.classreminder;

import org.junit.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class TimetableTest {

    @Test
    public void getNextClass_beforeFirstMondayClass_returnsMondayFirstClass() {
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
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 16, 0);
        Timetable.NextClassResult result = Timetable.getNextClass(now);

        assertNotNull(result);
        assertEquals(DayOfWeek.MONDAY, result.getPeriod().getDayOfWeek());
        assertEquals("Data Structures", result.getPeriod().getSubject());
    }

    @Test
    public void getNextClass_onSunday_wrapsToMonday() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 29, 12, 0);
        Timetable.NextClassResult result = Timetable.getNextClass(now);

        assertNotNull(result);
        assertEquals(DayOfWeek.MONDAY, result.getPeriod().getDayOfWeek());
        assertEquals("Data Structures", result.getPeriod().getSubject());
    }

    @Test
    public void getNextClass_skipsCancelledAndHolidays() {
        List<ClassPeriod> custom = Arrays.asList(
                new ClassPeriod(1, "MCA-A", DayOfWeek.MONDAY, "Cancelled Subject", "Room 101",
                        "Prof. A", 9, 0, 10, 0, ClassPeriod.STATUS_CANCELLED, "Teacher absent"),
                new ClassPeriod(2, "MCA-A", DayOfWeek.TUESDAY, "Active Tuesday Subject", "Room 102",
                        "Prof. B", 9, 0, 10, 0, ClassPeriod.STATUS_ACTIVE, "")
        );
        // Monday 2026-11-23 is not a holiday, but its only class is cancelled -> should pick Tuesday
        LocalDateTime mondayMorning = LocalDateTime.of(2026, 11, 23, 8, 0);
        Timetable.NextClassResult r1 = Timetable.getNextClass(custom, mondayMorning, Collections.emptySet());
        assertNotNull(r1);
        assertEquals("Active Tuesday Subject", r1.getPeriod().getSubject());

        // If Tuesday 2026-11-24 is a holiday, it should skip to next Tuesday 2026-12-01
        Set<LocalDate> holidays = Collections.singleton(LocalDate.of(2026, 11, 24));
        Timetable.NextClassResult r2 = Timetable.getNextClass(custom, mondayMorning, holidays);
        assertNotNull(r2);
        assertEquals(LocalDate.of(2026, 12, 1), r2.getStartDateTime().toLocalDate());
    }
}
