package com.smartstudent.classreminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Receives the scheduled alarm, shows the class notification, and schedules the next reminder.
 */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String subject = intent.getStringExtra(ReminderScheduler.EXTRA_SUBJECT);
        String startTime = intent.getStringExtra(ReminderScheduler.EXTRA_START_TIME);
        String room = intent.getStringExtra(ReminderScheduler.EXTRA_ROOM);

        if (subject != null && startTime != null && room != null) {
            NotificationHelper.showClassReminder(context, subject, startTime, room, false);
        }

        ReminderScheduler.scheduleNextReminder(context);
    }
}
