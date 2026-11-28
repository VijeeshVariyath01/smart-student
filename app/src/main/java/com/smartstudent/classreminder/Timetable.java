package com.smartstudent.classreminder;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Weekly timetable helper and next-class lookup logic (with holiday & cancellation support).
 */
public final class Timetable {

    public static final int REMINDER_LEAD_MINUTES = 5;

    private static final List<ClassPeriod> SAMPLE_PERIODS = buildSampleTimetable();

    private Timetable() {
    }

    public static final class NextClassResult {
        private final ClassPeriod period;
        private final LocalDateTime startDateTime;
        private final long minutesUntilStart;

        public NextClassResult(ClassPeriod period, LocalDateTime startDateTime, long minutesUntilStart) {
            this.period = period;
            this.startDateTime = startDateTime;
            this.minutesUntilStart = minutesUntilStart;
        }

        public ClassPeriod getPeriod() {
            return period;
        }

        public LocalDateTime getStartDateTime() {
            return startDateTime;
        }

        public long getMinutesUntilStart() {
            return minutesUntilStart;
        }
    }

    public static List<ClassPeriod> getSamplePeriods() {
        return SAMPLE_PERIODS;
    }

    private static List<ClassPeriod> buildSampleTimetable() {
        List<ClassPeriod> list = new ArrayList<>();

        // Monday
        list.add(new ClassPeriod(DayOfWeek.MONDAY, "Data Structures", "Room 204", "Prof. Sharma", 9, 0, 10, 0));
        list.add(new ClassPeriod(DayOfWeek.MONDAY, "Database Systems", "Room 108", "Prof. Verma", 11, 0, 12, 0));
        list.add(new ClassPeriod(DayOfWeek.MONDAY, "Operating Systems", "Lab 2", "Prof. Nair", 14, 0, 15, 0));

        // Tuesday
        list.add(new ClassPeriod(DayOfWeek.TUESDAY, "Computer Networks", "Room 302", "Prof. Iyer", 9, 30, 10, 30));
        list.add(new ClassPeriod(DayOfWeek.TUESDAY, "Software Engineering", "Room 204", "Prof. Rao", 11, 0, 12, 0));
        list.add(new ClassPeriod(DayOfWeek.TUESDAY, "Data Structures Lab", "Lab 1", "Prof. Sharma", 14, 0, 16, 0));

        // Wednesday
        list.add(new ClassPeriod(DayOfWeek.WEDNESDAY, "Database Systems", "Room 108", "Prof. Verma", 9, 0, 10, 0));
        list.add(new ClassPeriod(DayOfWeek.WEDNESDAY, "Java Programming", "Room 201", "Prof. Kulkarni", 11, 0, 12, 0));
        list.add(new ClassPeriod(DayOfWeek.WEDNESDAY, "Discrete Mathematics", "Room 105", "Prof. Das", 13, 30, 14, 30));

        // Thursday
        list.add(new ClassPeriod(DayOfWeek.THURSDAY, "Operating Systems", "Room 204", "Prof. Nair", 9, 0, 10, 0));
        list.add(new ClassPeriod(DayOfWeek.THURSDAY, "Computer Networks", "Room 302", "Prof. Iyer", 11, 0, 12, 0));
        list.add(new ClassPeriod(DayOfWeek.THURSDAY, "Web Technologies", "Lab 3", "Prof. Mehta", 14, 0, 15, 30));

        // Friday
        list.add(new ClassPeriod(DayOfWeek.FRIDAY, "Software Engineering", "Room 204", "Prof. Rao", 9, 30, 10, 30));
        list.add(new ClassPeriod(DayOfWeek.FRIDAY, "Java Programming", "Room 201", "Prof. Kulkarni", 11, 0, 12, 0));
        list.add(new ClassPeriod(DayOfWeek.FRIDAY, "Project Seminar", "Seminar Hall", "Prof. Sharma", 14, 0, 15, 0));

        return Collections.unmodifiableList(list);
    }

    public static List<ClassPeriod> getClassesForDay(DayOfWeek dayOfWeek) {
        return getClassesForDay(SAMPLE_PERIODS, dayOfWeek);
    }

    public static List<ClassPeriod> getClassesForDay(List<ClassPeriod> allPeriods, DayOfWeek dayOfWeek) {
        List<ClassPeriod> result = new ArrayList<>();
        for (ClassPeriod period : allPeriods) {
            if (period.getDayOfWeek() == dayOfWeek) {
                result.add(period);
            }
        }
        result.sort(Comparator.comparing(ClassPeriod::getStartTime));
        return result;
    }

    public static NextClassResult getNextClass(LocalDateTime now) {
        return getNextClass(SAMPLE_PERIODS, now, Collections.emptySet());
    }

    /**
     * Finds the next upcoming non-cancelled class strictly after {@code now},
     * skipping any dates present in {@code holidayDates}.
     */
    public static NextClassResult getNextClass(
            List<ClassPeriod> allPeriods, LocalDateTime now, Set<LocalDate> holidayDates) {
        LocalDate baseDate = now.toLocalDate();
        for (int dayOffset = 0; dayOffset <= 14; dayOffset++) {
            LocalDate candidateDate = baseDate.plusDays(dayOffset);
            if (holidayDates != null && holidayDates.contains(candidateDate)) {
                continue;
            }
            List<ClassPeriod> dayClasses = getClassesForDay(allPeriods, candidateDate.getDayOfWeek());
            for (ClassPeriod period : dayClasses) {
                if (period.isCancelled()) {
                    continue;
                }
                LocalDateTime startDateTime = LocalDateTime.of(candidateDate, period.getStartTime());
                if (startDateTime.isAfter(now)) {
                    long minutesUntil = Duration.between(now, startDateTime).toMinutes();
                    return new NextClassResult(period, startDateTime, minutesUntil);
                }
            }
        }
        return null;
    }
}
