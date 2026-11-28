package com.smartstudent.classreminder;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Represents a single scheduled class period in the weekly timetable.
 */
public class ClassPeriod {
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_ROOM_CHANGED = "ROOM_CHANGED";

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    private final long id;
    private final String batch;
    private final DayOfWeek dayOfWeek;
    private final String subject;
    private final String room;
    private final String teacher;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String status;
    private final String note;

    public ClassPeriod(
            DayOfWeek dayOfWeek,
            String subject,
            String room,
            String teacher,
            int startHour,
            int startMinute,
            int endHour,
            int endMinute) {
        this(0, "MCA-A", dayOfWeek, subject, room, teacher,
                startHour, startMinute, endHour, endMinute, STATUS_ACTIVE, "");
    }

    public ClassPeriod(
            long id,
            String batch,
            DayOfWeek dayOfWeek,
            String subject,
            String room,
            String teacher,
            int startHour,
            int startMinute,
            int endHour,
            int endMinute,
            String status,
            String note) {
        this.id = id;
        this.batch = batch == null ? "MCA-A" : batch;
        this.dayOfWeek = dayOfWeek;
        this.subject = subject;
        this.room = room;
        this.teacher = teacher;
        this.startTime = LocalTime.of(startHour, startMinute);
        this.endTime = LocalTime.of(endHour, endMinute);
        this.status = status == null ? STATUS_ACTIVE : status;
        this.note = note == null ? "" : note;
    }

    public long getId() {
        return id;
    }

    public String getBatch() {
        return batch;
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

    public String getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public boolean isCancelled() {
        return STATUS_CANCELLED.equalsIgnoreCase(status);
    }

    public String getFormattedStartTime() {
        return startTime.format(TIME_FORMATTER);
    }

    public String getFormattedTimeRange() {
        return startTime.format(TIME_FORMATTER) + " - " + endTime.format(TIME_FORMATTER);
    }
}
