package com.smartstudent.classreminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Schedules the next 5-minute-before-class alarm using AlarmManager,
 * respecting the logged-in user's batch, cancelled classes, and holidays.
 */
public final class ReminderScheduler {

    public static final String EXTRA_SUBJECT = "extra_subject";
    public static final String EXTRA_START_TIME = "extra_start_time";
    public static final String EXTRA_ROOM = "extra_room";

    private static final int REQUEST_CODE_REMINDER = 2001;
    private static final DateTimeFormatter TRIGGER_FORMATTER =
            DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault());

    private ReminderScheduler() {
    }

    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            return alarmManager != null && alarmManager.canScheduleExactAlarms();
        }
        return true;
    }

    /**
     * Schedules an alarm 5 minutes before the next upcoming active class.
     */
    public static String scheduleNextReminder(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return "Alarm service unavailable.";
        }

        SessionManager session = new SessionManager(context);
        AppDatabaseHelper db = new AppDatabaseHelper(context);
        List<ClassPeriod> periods = db.getPeriodsForBatch(session.getBatch(), session.isAdmin());
        Set<LocalDate> holidays = db.getHolidayDates();

        LocalDateTime now = LocalDateTime.now();
        Timetable.NextClassResult target = Timetable.getNextClass(periods, now, holidays);
        if (target == null) {
            return "No upcoming classes in timetable.";
        }

        LocalDateTime triggerTime = target.getStartDateTime()
                .minusMinutes(Timetable.REMINDER_LEAD_MINUTES);

        // If we are already within the 5-minute window of this class, schedule the one after it.
        if (!triggerTime.isAfter(now)) {
            target = Timetable.getNextClass(periods, target.getStartDateTime(), holidays);
            if (target == null) {
                return "No upcoming classes in timetable.";
            }
            triggerTime = target.getStartDateTime().minusMinutes(Timetable.REMINDER_LEAD_MINUTES);
        }

        ClassPeriod period = target.getPeriod();
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_SUBJECT, period.getSubject());
        intent.putExtra(EXTRA_START_TIME, period.getFormattedStartTime());
        intent.putExtra(EXTRA_ROOM, period.getRoom());

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_REMINDER,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        long triggerAtMillis = triggerTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        } else {
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
        }

        return "Reminder set for " + period.getSubject()
                + " at " + triggerTime.format(TRIGGER_FORMATTER);
    }
}
