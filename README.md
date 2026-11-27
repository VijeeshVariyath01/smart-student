# Smart Class Reminder App (Phase 1)

A Java Android app that shows your next upcoming class, displays today's timetable, and sends a phone notification **5 minutes before each period** (with automatic rescheduling after a phone restart).

## Features in Phase 1
- **Next Class Card**: Shows subject, room, teacher, time, and live countdown.
- **Today's Timetable**: Lists all periods scheduled for the current day.
- **5-Minute Reminders**: Uses `AlarmManager` (`setExactAndAllowWhileIdle`) + `NotificationCompat`.
- **Test Notification Button**: Instantly preview the reminder notification.
- **Reboot Persistence**: `BootReceiver` restores the next reminder after device restart.
- **GitHub Actions APK Build**: Builds `app-debug.apk` in the cloud without needing Android Studio locally.

## How to Build the APK using VS Code + GitHub
1. Open this folder (`smart student`) in **VS Code**.
2. Open **Source Control** (`Ctrl+Shift+G`), initialize/stage all files, and click **Publish to GitHub** (make sure `.github/workflows/build-apk.yml` is included).
3. On GitHub, go to **Actions → Build APK** and wait for the workflow run to finish.
4. Download the **`class-reminder-apk`** artifact, unzip it, and install `app-debug.apk` on an Android 8.0+ phone.

## Customizing Your Timetable
Edit `app/src/main/java/com/smartstudent/classreminder/Timetable.java` (`buildSampleTimetable()`), commit, and push to GitHub to generate an updated APK.
