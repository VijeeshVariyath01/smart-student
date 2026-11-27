package com.smartstudent.classreminder;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Main screen showing the next upcoming class, today's timetable, and reminder controls.
 */
public class MainActivity extends AppCompatActivity {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault());
    private static final DateTimeFormatter DAY_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault());

    private TextView tvCurrentDate;
    private TextView tvNextSubject;
    private TextView tvNextDetails;
    private TextView tvNextCountdown;
    private TextView tvReminderStatus;
    private TextView tvNoClassesToday;
    private LinearLayout containerTimetable;

    private MaterialCardView cardPermissionWarning;
    private TextView tvPermissionWarning;
    private MaterialButton btnGrantPermission;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                updatePermissionBanner();
                if (granted) {
                    scheduleAndShowStatus();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NotificationHelper.createNotificationChannel(this);
        bindViews();
        setupListeners();
        requestNotificationPermissionIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshScreen();
    }

    private void bindViews() {
        tvCurrentDate = findViewById(R.id.tvCurrentDate);
        tvNextSubject = findViewById(R.id.tvNextSubject);
        tvNextDetails = findViewById(R.id.tvNextDetails);
        tvNextCountdown = findViewById(R.id.tvNextCountdown);
        tvReminderStatus = findViewById(R.id.tvReminderStatus);
        tvNoClassesToday = findViewById(R.id.tvNoClassesToday);
        containerTimetable = findViewById(R.id.containerTimetable);

        cardPermissionWarning = findViewById(R.id.cardPermissionWarning);
        tvPermissionWarning = findViewById(R.id.tvPermissionWarning);
        btnGrantPermission = findViewById(R.id.btnGrantPermission);
    }

    private void setupListeners() {
        MaterialButton btnTestNotification = findViewById(R.id.btnTestNotification);
        MaterialButton btnReschedule = findViewById(R.id.btnReschedule);

        btnTestNotification.setOnClickListener(v -> sendTestNotification());
        btnReschedule.setOnClickListener(v -> {
            refreshScreen();
            Toast.makeText(this, tvReminderStatus.getText(), Toast.LENGTH_SHORT).show();
        });
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.hasNotificationPermission(this)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void refreshScreen() {
        LocalDateTime now = LocalDateTime.now();
        tvCurrentDate.setText(now.toLocalDate().format(DATE_FORMATTER));

        updatePermissionBanner();
        renderNextClass(now);
        renderTodaysTimetable(now.toLocalDate());
        scheduleAndShowStatus();
    }

    private void updatePermissionBanner() {
        if (!NotificationHelper.hasNotificationPermission(this)) {
            cardPermissionWarning.setVisibility(View.VISIBLE);
            tvPermissionWarning.setText(R.string.notification_permission_missing);
            btnGrantPermission.setOnClickListener(v -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
            });
            return;
        }

        if (!ReminderScheduler.canScheduleExactAlarms(this)
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            cardPermissionWarning.setVisibility(View.VISIBLE);
            tvPermissionWarning.setText(R.string.exact_alarm_permission_missing);
            btnGrantPermission.setOnClickListener(v -> {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            });
            return;
        }

        cardPermissionWarning.setVisibility(View.GONE);
    }

    private void renderNextClass(LocalDateTime now) {
        Timetable.NextClassResult next = Timetable.getNextClass(now);
        if (next == null) {
            tvNextSubject.setText("No upcoming classes");
            tvNextDetails.setText("Add periods in Timetable.java");
            tvNextCountdown.setVisibility(View.GONE);
            return;
        }

        ClassPeriod period = next.getPeriod();
        tvNextSubject.setText(period.getSubject());
        tvNextDetails.setText(period.getRoom() + " \u2022 " + period.getTeacher()
                + " \u2022 " + period.getFormattedTimeRange());

        tvNextCountdown.setVisibility(View.VISIBLE);
        tvNextCountdown.setText(formatCountdown(now.toLocalDate(), next));
    }

    private String formatCountdown(LocalDate today, Timetable.NextClassResult next) {
        long mins = next.getMinutesUntilStart();
        if (next.getStartDateTime().toLocalDate().equals(today)) {
            if (mins < 60) {
                return "Starts in " + mins + " min";
            }
            long hours = mins / 60;
            long remMins = mins % 60;
            return "Starts in " + hours + "h " + remMins + "m";
        }
        return "Next: " + next.getStartDateTime().format(DAY_TIME_FORMATTER);
    }

    private void renderTodaysTimetable(LocalDate today) {
        containerTimetable.removeAllViews();
        List<ClassPeriod> todayClasses = Timetable.getClassesForDay(today.getDayOfWeek());

        if (todayClasses.isEmpty()) {
            tvNoClassesToday.setVisibility(View.VISIBLE);
            return;
        }

        tvNoClassesToday.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (ClassPeriod period : todayClasses) {
            View itemView = inflater.inflate(R.layout.item_class_period, containerTimetable, false);
            TextView tvTime = itemView.findViewById(R.id.tvPeriodTime);
            TextView tvSubject = itemView.findViewById(R.id.tvPeriodSubject);
            TextView tvMeta = itemView.findViewById(R.id.tvPeriodMeta);

            tvTime.setText(period.getFormattedStartTime());
            tvSubject.setText(period.getSubject());
            tvMeta.setText(period.getRoom() + " \u2022 " + period.getTeacher()
                    + " (" + period.getFormattedTimeRange() + ")");
            containerTimetable.addView(itemView);
        }
    }

    private void scheduleAndShowStatus() {
        String status = ReminderScheduler.scheduleNextReminder(this);
        tvReminderStatus.setText(status);
    }

    private void sendTestNotification() {
        if (!NotificationHelper.hasNotificationPermission(this)) {
            requestNotificationPermissionIfNeeded();
            Toast.makeText(this, R.string.notification_permission_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        Timetable.NextClassResult next = Timetable.getNextClass(LocalDateTime.now());
        if (next != null) {
            ClassPeriod p = next.getPeriod();
            NotificationHelper.showClassReminder(
                    this, p.getSubject(), p.getFormattedStartTime(), p.getRoom(), true);
        } else {
            NotificationHelper.showClassReminder(
                    this, "Data Structures", "11:00", "Room 204", true);
        }
        Toast.makeText(this, "Test notification sent!", Toast.LENGTH_SHORT).show();
    }
}
