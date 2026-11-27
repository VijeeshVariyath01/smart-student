package com.smartstudent.classreminder;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Represents a single scheduled class period in the weekly timetable.
 */
public class ClassPeriod {
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    private final DayOfWeek dayOfWeek;
    private final String subject;
    private final String room;
    private final String teacher;
    private final LocalTime startTime;
    private final LocalTime endTime;

    public ClassPeriod(
            DayOfWeek dayOfWeek,
            String subject,
            String room,
            String teacher,
            int startHour,
            int startMinute,
            int endHour,
            int endMinute) {
        this.dayOfWeek = dayOfWeek;
        this.subject = subject;
        this.room = room;
        this.teacher = teacher;
        this.startTime = LocalTime.of(startHour, startMinute);
        this.endTime = LocalTime.of(endHour, endMinute);
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public String getSubject() {
        return subject;
    }

    public String getRoom() {
        return room;
    }

    public String getTeacher() {
        return teacher;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getFormattedStartTime() {
        return startTime.format(TIME_FORMATTER);
    }

    public String getFormattedTimeRange() {
        return startTime.format(TIME_FORMATTER) + " - " + endTime.format(TIME_FORMATTER);
    }
}
