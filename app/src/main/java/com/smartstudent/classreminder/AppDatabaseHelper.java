package com.smartstudent.classreminder;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Local SQLite database storing users (Admin & Student), timetable periods, and holidays.
 */
public class AppDatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "smart_class_reminder.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_USERS = "users";
    private static final String TABLE_PERIODS = "periods";
    private static final String TABLE_HOLIDAYS = "holidays";

    public static final class UserRecord {
        public final long id;
        public final String name;
        public final String email;
        public final String role;
        public final String batch;

        public UserRecord(long id, String name, String email, String role, String batch) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.role = role;
            this.batch = batch;
        }
    }

    public static final class HolidayRecord {
        public final long id;
        public final String date;
        public final String reason;

        public HolidayRecord(long id, String date, String reason) {
            this.id = id;
            this.date = date;
            this.reason = reason;
        }
    }

    public AppDatabaseHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "email TEXT NOT NULL UNIQUE,"
                + "password_hash TEXT NOT NULL,"
                + "role TEXT NOT NULL,"
                + "batch TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_PERIODS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "batch TEXT NOT NULL,"
                + "day_of_week INTEGER NOT NULL,"
                + "subject TEXT NOT NULL,"
                + "room TEXT NOT NULL,"
                + "teacher TEXT NOT NULL,"
                + "start_hour INTEGER NOT NULL,"
                + "start_minute INTEGER NOT NULL,"
                + "end_hour INTEGER NOT NULL,"
                + "end_minute INTEGER NOT NULL,"
                + "status TEXT NOT NULL DEFAULT 'ACTIVE',"
                + "note TEXT DEFAULT '')");

        db.execSQL("CREATE TABLE " + TABLE_HOLIDAYS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "date TEXT NOT NULL UNIQUE,"
                + "reason TEXT NOT NULL)");

        seedInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PERIODS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HOLIDAYS);
        onCreate(db);
    }

    private void seedInitialData(SQLiteDatabase db) {
        // Default demo accounts
        insertUserRaw(db, "Department Admin", "admin@college.edu",
                hashPassword("admin123"), SessionManager.ROLE_ADMIN, "ALL");
        insertUserRaw(db, "Demo Student", "student@college.edu",
                hashPassword("student123"), SessionManager.ROLE_STUDENT, "MCA-A");

        // Seed weekly sample timetable for MCA-A
        for (ClassPeriod p : Timetable.getSamplePeriods()) {
            ContentValues cv = new ContentValues();
            cv.put("batch", "MCA-A");
            cv.put("day_of_week", p.getDayOfWeek().getValue());
            cv.put("subject", p.getSubject());
            cv.put("room", p.getRoom());
            cv.put("teacher", p.getTeacher());
            cv.put("start_hour", p.getStartTime().getHour());
            cv.put("start_minute", p.getStartTime().getMinute());
            cv.put("end_hour", p.getEndTime().getHour());
            cv.put("end_minute", p.getEndTime().getMinute());
            cv.put("status", ClassPeriod.STATUS_ACTIVE);
            cv.put("note", "");
            db.insert(TABLE_PERIODS, null, cv);
        }
    }

    private long insertUserRaw(SQLiteDatabase db, String name, String email,
                               String passwordHash, String role, String batch) {
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("email", email.trim().toLowerCase());
        cv.put("password_hash", passwordHash);
        cv.put("role", role);
        cv.put("batch", batch.trim());
        return db.insert(TABLE_USERS, null, cv);
    }

    public static String hashPassword(String plain) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return plain;
        }
    }

    public long registerUser(String name, String email, String password, String role, String batch) {
        SQLiteDatabase db = getWritableDatabase();
        String normalizedEmail = email.trim().toLowerCase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{"id"},
                "email = ?", new String[]{normalizedEmail}, null, null, null)) {
            if (c.moveToFirst()) {
                return -1; // Email already exists
            }
        }
        return insertUserRaw(db, name, normalizedEmail, hashPassword(password), role, batch);
    }

    public UserRecord loginUser(String email, String password) {
        SQLiteDatabase db = getReadableDatabase();
        String normalizedEmail = email.trim().toLowerCase();
        String hash = hashPassword(password);
        try (Cursor c = db.query(
                TABLE_USERS,
                new String[]{"id", "name", "email", "role", "batch"},
                "email = ? AND password_hash = ?",
                new String[]{normalizedEmail, hash},
                null, null, null)) {
            if (c.moveToFirst()) {
                return new UserRecord(
                        c.getLong(0),
                        c.getString(1),
                        c.getString(2),
                        c.getString(3),
                        c.getString(4));
            }
        }
        return null;
    }

    public List<ClassPeriod> getPeriodsForBatch(String batch, boolean isAdmin) {
        SQLiteDatabase db = getReadableDatabase();
        List<ClassPeriod> list = new ArrayList<>();
        String selection = isAdmin ? null : "batch = ?";
        String[] selectionArgs = isAdmin ? null : new String[]{batch};

        try (Cursor c = db.query(
                TABLE_PERIODS,
                new String[]{"id", "batch", "day_of_week", "subject", "room", "teacher",
                        "start_hour", "start_minute", "end_hour", "end_minute", "status", "note"},
                selection, selectionArgs, null, null,
                "day_of_week ASC, start_hour ASC, start_minute ASC")) {
            while (c.moveToNext()) {
                list.add(new ClassPeriod(
                        c.getLong(0),
                        c.getString(1),
                        DayOfWeek.of(c.getInt(2)),
                        c.getString(3),
                        c.getString(4),
                        c.getString(5),
                        c.getInt(6),
                        c.getInt(7),
                        c.getInt(8),
                        c.getInt(9),
                        c.getString(10),
                        c.getString(11)));
            }
        }
        return list;
    }

    public ClassPeriod getPeriodById(long id) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(
                TABLE_PERIODS,
                new String[]{"id", "batch", "day_of_week", "subject", "room", "teacher",
                        "start_hour", "start_minute", "end_hour", "end_minute", "status", "note"},
                "id = ?", new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return new ClassPeriod(
                        c.getLong(0),
                        c.getString(1),
                        DayOfWeek.of(c.getInt(2)),
                        c.getString(3),
                        c.getString(4),
                        c.getString(5),
                        c.getInt(6),
                        c.getInt(7),
                        c.getInt(8),
                        c.getInt(9),
                        c.getString(10),
                        c.getString(11));
            }
        }
        return null;
    }

    public long savePeriod(ClassPeriod period) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("batch", period.getBatch());
        cv.put("day_of_week", period.getDayOfWeek().getValue());
        cv.put("subject", period.getSubject());
        cv.put("room", period.getRoom());
        cv.put("teacher", period.getTeacher());
        cv.put("start_hour", period.getStartTime().getHour());
        cv.put("start_minute", period.getStartTime().getMinute());
        cv.put("end_hour", period.getEndTime().getHour());
        cv.put("end_minute", period.getEndTime().getMinute());
        cv.put("status", period.getStatus());
        cv.put("note", period.getNote());

        if (period.getId() > 0) {
            db.update(TABLE_PERIODS, cv, "id = ?", new String[]{String.valueOf(period.getId())});
            return period.getId();
        }
        return db.insert(TABLE_PERIODS, null, cv);
    }

    public void deletePeriod(long id) {
        getWritableDatabase().delete(TABLE_PERIODS, "id = ?", new String[]{String.valueOf(id)});
    }

    public long addHoliday(String dateIso, String reason) {
        ContentValues cv = new ContentValues();
        cv.put("date", dateIso.trim());
        cv.put("reason", reason.trim());
        return getWritableDatabase().insertWithOnConflict(
                TABLE_HOLIDAYS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteHoliday(long id) {
        getWritableDatabase().delete(TABLE_HOLIDAYS, "id = ?", new String[]{String.valueOf(id)});
    }

    public List<HolidayRecord> getAllHolidays() {
        List<HolidayRecord> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                TABLE_HOLIDAYS,
                new String[]{"id", "date", "reason"},
                null, null, null, null, "date ASC")) {
            while (c.moveToNext()) {
                list.add(new HolidayRecord(c.getLong(0), c.getString(1), c.getString(2)));
            }
        }
        return list;
    }

    public Map<LocalDate, String> getHolidayMap() {
        Map<LocalDate, String> map = new HashMap<>();
        for (HolidayRecord h : getAllHolidays()) {
            try {
                map.put(LocalDate.parse(h.date), h.reason);
            } catch (Exception ignored) {
            }
        }
        return map;
    }

    public Set<LocalDate> getHolidayDates() {
        return new HashSet<>(getHolidayMap().keySet());
    }
}
