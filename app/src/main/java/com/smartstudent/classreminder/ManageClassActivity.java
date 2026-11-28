package com.smartstudent.classreminder;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.time.DayOfWeek;
import java.util.Locale;

/**
 * Admin-only screen to add, edit, cancel, or delete a timetable class period.
 */
public class ManageClassActivity extends AppCompatActivity {

    public static final String EXTRA_PERIOD_ID = "extra_period_id";

    private static final String[] DAYS = {
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };
    private static final String[] STATUSES = {
            ClassPeriod.STATUS_ACTIVE,
            ClassPeriod.STATUS_ROOM_CHANGED,
            ClassPeriod.STATUS_CANCELLED
    };

    private TextInputEditText etSubject;
    private TextInputEditText etRoom;
    private TextInputEditText etTeacher;
    private TextInputEditText etBatch;
    private TextInputEditText etNote;
    private Spinner spDayOfWeek;
    private Spinner spStatus;
    private MaterialButton btnStartTime;
    private MaterialButton btnEndTime;

    private int startHour = 9;
    private int startMinute = 0;
    private int endHour = 10;
    private int endMinute = 0;
    private long editingPeriodId = 0;

    private AppDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager session = new SessionManager(this);
        if (!session.isAdmin()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_manage_class);
        dbHelper = new AppDatabaseHelper(this);

        TextView tvTitle = findViewById(R.id.tvManageTitle);
        etSubject = findViewById(R.id.etSubject);
        etRoom = findViewById(R.id.etRoom);
        etTeacher = findViewById(R.id.etTeacher);
        etBatch = findViewById(R.id.etBatch);
        etNote = findViewById(R.id.etNote);
        spDayOfWeek = findViewById(R.id.spDayOfWeek);
        spStatus = findViewById(R.id.spStatus);
        btnStartTime = findViewById(R.id.btnStartTime);
        btnEndTime = findViewById(R.id.btnEndTime);
        MaterialButton btnSave = findViewById(R.id.btnSavePeriod);
        MaterialButton btnDelete = findViewById(R.id.btnDeletePeriod);

        spDayOfWeek.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, DAYS));
        spStatus.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, STATUSES));

        editingPeriodId = getIntent().getLongExtra(EXTRA_PERIOD_ID, 0);
        if (editingPeriodId > 0) {
            ClassPeriod existing = dbHelper.getPeriodById(editingPeriodId);
            if (existing != null) {
                tvTitle.setText("Edit Class Period");
                btnDelete.setVisibility(View.VISIBLE);
                populateExisting(existing);
            }
        }

        updateTimeButtons();

        btnStartTime.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
            startHour = h;
            startMinute = m;
            updateTimeButtons();
        }, startHour, startMinute, true).show());

        btnEndTime.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
            endHour = h;
            endMinute = m;
            updateTimeButtons();
        }, endHour, endMinute, true).show());

        btnSave.setOnClickListener(v -> savePeriod());
        btnDelete.setOnClickListener(v -> {
            dbHelper.deletePeriod(editingPeriodId);
            ReminderScheduler.scheduleNextReminder(this);
            Toast.makeText(this, "Class deleted", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void populateExisting(ClassPeriod period) {
        etSubject.setText(period.getSubject());
        etRoom.setText(period.getRoom());
        etTeacher.setText(period.getTeacher());
        etBatch.setText(period.getBatch());
        etNote.setText(period.getNote());
        spDayOfWeek.setSelection(period.getDayOfWeek().getValue() - 1);

        for (int i = 0; i < STATUSES.length; i++) {
            if (STATUSES[i].equalsIgnoreCase(period.getStatus())) {
                spStatus.setSelection(i);
                break;
            }
        }

        startHour = period.getStartTime().getHour();
        startMinute = period.getStartTime().getMinute();
        endHour = period.getEndTime().getHour();
        endMinute = period.getEndTime().getMinute();
    }

    private void updateTimeButtons() {
        btnStartTime.setText(String.format(Locale.getDefault(), "Start: %02d:%02d", startHour, startMinute));
        btnEndTime.setText(String.format(Locale.getDefault(), "End: %02d:%02d", endHour, endMinute));
    }

    private void savePeriod() {
        String subject = textOf(etSubject);
        String room = textOf(etRoom);
        String teacher = textOf(etTeacher);
        String batch = textOf(etBatch);
        String note = textOf(etNote);

        if (TextUtils.isEmpty(subject) || TextUtils.isEmpty(room) || TextUtils.isEmpty(teacher)) {
            Toast.makeText(this, "Subject, room, and teacher are required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(batch)) {
            batch = "MCA-A";
        }
        if (endHour * 60 + endMinute <= startHour * 60 + startMinute) {
            Toast.makeText(this, "End time must be after start time", Toast.LENGTH_SHORT).show();
            return;
        }

        DayOfWeek day = DayOfWeek.of(spDayOfWeek.getSelectedItemPosition() + 1);
        String status = STATUSES[spStatus.getSelectedItemPosition()];

        ClassPeriod period = new ClassPeriod(
                editingPeriodId, batch, day, subject, room, teacher,
                startHour, startMinute, endHour, endMinute, status, note);
        dbHelper.savePeriod(period);
        ReminderScheduler.scheduleNextReminder(this);
        Toast.makeText(this, "Class saved", Toast.LENGTH_SHORT).show();
        finish();
    }

    private String textOf(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
