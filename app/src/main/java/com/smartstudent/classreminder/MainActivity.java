package com.smartstudent.classreminder;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Role-aware main dashboard:
 * - Admin: full control (add/edit/cancel/delete classes, manage holidays)
 * - Student: read-only timetable for their batch + reminders & test notifications
 */
public class MainActivity extends AppCompatActivity {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault());
    private static final DateTimeFormatter DAY_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("EEE HH:mm", Locale.getDefault());

    private TextView tvUserBadge;
    private TextView tvCurrentDate;
    private TextView tvNextSubject;
    private TextView tvNextDetails;
    private TextView tvNextCountdown;
    private TextView tvReminderStatus;
    private TextView tvNoClassesToday;
    private TextView tvAdminEditHint;
    private TextView tvHolidayBanner;
    private LinearLayout containerTimetable;
    private LinearLayout layoutAdminControls;

    private MaterialCardView cardPermissionWarning;
    private MaterialCardView cardHolidayBanner;
    private TextView tvPermissionWarning;
    private MaterialButton btnGrantPermission;

    private SessionManager sessionManager;
    private AppDatabaseHelper dbHelper;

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

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_main);
        dbHelper = new AppDatabaseHelper(this);

        NotificationHelper.createNotificationChannel(this);
        bindViews();
        configureRoleUi();
        setupListeners();
        requestNotificationPermissionIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sessionManager != null && sessionManager.isLoggedIn()) {
            refreshScreen();
        }
    }

    private void bindViews() {
        tvUserBadge = findViewById(R.id.tvUserBadge);
        tvCurrentDate = findViewById(R.id.tvCurrentDate);
        tvNextSubject = findViewById(R.id.tvNextSubject);
        tvNextDetails = findViewById(R.id.tvNextDetails);
        tvNextCountdown = findViewById(R.id.tvNextCountdown);
        tvReminderStatus = findViewById(R.id.tvReminderStatus);
        tvNoClassesToday = findViewById(R.id.tvNoClassesToday);
        tvAdminEditHint = findViewById(R.id.tvAdminEditHint);
        tvHolidayBanner = findViewById(R.id.tvHolidayBanner);
        containerTimetable = findViewById(R.id.containerTimetable);
        layoutAdminControls = findViewById(R.id.layoutAdminControls);

        cardPermissionWarning = findViewById(R.id.cardPermissionWarning);
        cardHolidayBanner = findViewById(R.id.cardHolidayBanner);
        tvPermissionWarning = findViewById(R.id.tvPermissionWarning);
        btnGrantPermission = findViewById(R.id.btnGrantPermission);
    }

    private void configureRoleUi() {
        if (sessionManager.isAdmin()) {
            tvUserBadge.setText(sessionManager.getName() + " \u2022 ADMIN");
            layoutAdminControls.setVisibility(View.VISIBLE);
            tvAdminEditHint.setVisibility(View.VISIBLE);
        } else {
            tvUserBadge.setText(sessionManager.getName()
                    + " \u2022 STUDENT (" + sessionManager.getBatch() + ")");
            layoutAdminControls.setVisibility(View.GONE);
            tvAdminEditHint.setVisibility(View.GONE);
        }
    }

    private void setupListeners() {
        MaterialButton btnLogout = findViewById(R.id.btnLogout);
        MaterialButton btnTestNotification = findViewById(R.id.btnTestNotification);
        MaterialButton btnReschedule = findViewById(R.id.btnReschedule);
        MaterialButton btnAddClass = findViewById(R.id.btnAddClass);
        MaterialButton btnManageHolidays = findViewById(R.id.btnManageHolidays);

        btnLogout.setOnClickListener(v -> {
            sessionManager.logout();
            goToLogin();
        });

        btnTestNotification.setOnClickListener(v -> sendTestNotification());
        btnReschedule.setOnClickListener(v -> {
            refreshScreen();
            Toast.makeText(this, tvReminderStatus.getText(), Toast.LENGTH_SHORT).show();
        });

        btnAddClass.setOnClickListener(v ->
                startActivity(new Intent(this, ManageClassActivity.class)));

        btnManageHolidays.setOnClickListener(v -> showHolidaysDialog());
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.hasNotificationPermission(this)) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void refreshScreen() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        tvCurrentDate.setText(today.format(DATE_FORMATTER));

        List<ClassPeriod> periods = dbHelper.getPeriodsForBatch(
                sessionManager.getBatch(), sessionManager.isAdmin());
        Map<LocalDate, String> holidayMap = dbHelper.getHolidayMap();

        if (holidayMap.containsKey(today)) {
            cardHolidayBanner.setVisibility(View.VISIBLE);
            tvHolidayBanner.setText("Holiday Today: " + holidayMap.get(today)
                    + " \u2022 Reminders skipped");
        } else {
            cardHolidayBanner.setVisibility(View.GONE);
        }

        updatePermissionBanner();
        renderNextClass(periods, now, holidayMap);
        renderTodaysTimetable(periods, today);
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

    private void renderNextClass(
            List<ClassPeriod> periods, LocalDateTime now, Map<LocalDate, String> holidayMap) {
        Timetable.NextClassResult next = Timetable.getNextClass(periods, now, holidayMap.keySet());
        if (next == null) {
            tvNextSubject.setText("No upcoming classes");
            tvNextDetails.setText(sessionManager.isAdmin()
                    ? "Tap + Add Class to schedule periods"
                    : "No active periods for your batch");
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

    private void renderTodaysTimetable(List<ClassPeriod> periods, LocalDate today) {
        containerTimetable.removeAllViews();
        List<ClassPeriod> todayClasses = Timetable.getClassesForDay(periods, today.getDayOfWeek());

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
            TextView tvStatus = itemView.findViewById(R.id.tvPeriodStatus);
            TextView tvMeta = itemView.findViewById(R.id.tvPeriodMeta);

            tvTime.setText(period.getFormattedStartTime());
            tvSubject.setText(period.getSubject());

            if (!ClassPeriod.STATUS_ACTIVE.equalsIgnoreCase(period.getStatus())) {
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(period.getStatus().replace('_', ' '));
            } else {
                tvStatus.setVisibility(View.GONE);
            }

            String meta = period.getRoom() + " \u2022 " + period.getTeacher()
                    + " (" + period.getFormattedTimeRange() + ")";
            if (sessionManager.isAdmin()) {
                meta += " [" + period.getBatch() + "]";
            }
            if (!TextUtils.isEmpty(period.getNote())) {
                meta += "\n" + period.getNote();
            }
            tvMeta.setText(meta);

            if (sessionManager.isAdmin()) {
                itemView.setOnClickListener(v -> {
                    Intent intent = new Intent(this, ManageClassActivity.class);
                    intent.putExtra(ManageClassActivity.EXTRA_PERIOD_ID, period.getId());
                    startActivity(intent);
                });
            }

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

        List<ClassPeriod> periods = dbHelper.getPeriodsForBatch(
                sessionManager.getBatch(), sessionManager.isAdmin());
        Timetable.NextClassResult next = Timetable.getNextClass(
                periods, LocalDateTime.now(), dbHelper.getHolidayDates());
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

    private void showHolidaysDialog() {
        List<AppDatabaseHelper.HolidayRecord> holidays = dbHelper.getAllHolidays();
        String[] items = new String[holidays.size()];
        for (int i = 0; i < holidays.size(); i++) {
            items[i] = holidays.get(i).date + " \u2014 " + holidays.get(i).reason + " (tap to remove)";
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Manage Holidays")
                .setPositiveButton("Add Holiday", (d, w) -> showAddHolidayDialog())
                .setNegativeButton("Close", null);

        if (holidays.isEmpty()) {
            builder.setMessage("No holidays added yet. Tap 'Add Holiday' to mark a day off.");
        } else {
            builder.setItems(items, (d, which) -> {
                dbHelper.deleteHoliday(holidays.get(which).id);
                refreshScreen();
                Toast.makeText(this, "Holiday removed", Toast.LENGTH_SHORT).show();
            });
        }
        builder.show();
    }

    private void showAddHolidayDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, 0);

        EditText etDate = new EditText(this);
        etDate.setHint("Date (YYYY-MM-DD)");
        etDate.setText(LocalDate.now().toString());
        layout.addView(etDate);

        EditText etReason = new EditText(this);
        etReason.setHint("Reason (e.g. Public Holiday)");
        layout.addView(etReason);

        new AlertDialog.Builder(this)
                .setTitle("Add Holiday")
                .setView(layout)
                .setPositiveButton("Save", (d, w) -> {
                    String dateStr = etDate.getText().toString().trim();
                    String reason = etReason.getText().toString().trim();
                    if (TextUtils.isEmpty(reason)) {
                        reason = "Holiday";
                    }
                    try {
                        LocalDate.parse(dateStr);
                        dbHelper.addHoliday(dateStr, reason);
                        refreshScreen();
                        Toast.makeText(this, "Holiday added", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Invalid date format (use YYYY-MM-DD)", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
