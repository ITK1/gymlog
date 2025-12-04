package com.example.gymlog;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar; // Cần thêm import này cho biểu đồ
import java.util.Date;
import java.util.Locale;

public class GymDatabaseHelper extends SQLiteOpenHelper {

    // NÂNG CẤP LÊN VERSION 10 ĐỂ HỖ TRỢ AVATAR
    public GymDatabaseHelper(Context context) {
        super(context, "GymLogFinalV10.db", null, 10);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Bảng User: Thêm cột avatar (BLOB)
        db.execSQL("CREATE TABLE User (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT, password TEXT, role TEXT, weight INTEGER, height INTEGER, avatar BLOB)");

        // 2. Bảng Exercise
        db.execSQL("CREATE TABLE Exercise (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, reps TEXT, image BLOB, videoUrl TEXT, category TEXT)");

        // 3. Bảng History
        db.execSQL("CREATE TABLE History (id INTEGER PRIMARY KEY AUTOINCREMENT, userId INTEGER, exerciseId INTEGER, date TEXT, duration INTEGER, status TEXT)");

        // 4. Bảng Favorites
        db.execSQL("CREATE TABLE Favorites (id INTEGER PRIMARY KEY AUTOINCREMENT, userId INTEGER, exerciseId INTEGER)");

        // Admin mặc định
        db.execSQL("INSERT INTO User (username, password, role) VALUES ('admin', '123', 'admin')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int i, int i1) {
        db.execSQL("DROP TABLE IF EXISTS User");
        db.execSQL("DROP TABLE IF EXISTS Exercise");
        db.execSQL("DROP TABLE IF EXISTS History");
        db.execSQL("DROP TABLE IF EXISTS Favorites");
        onCreate(db);
    }

    // --- [MỚI] CÁC HÀM XỬ LÝ AVATAR ---
    public void updateUserAvatar(int userId, byte[] avatarImage) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("avatar", avatarImage);
        db.update("User", cv, "id=?", new String[]{String.valueOf(userId)});
    }

    public byte[] getUserAvatar(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT avatar FROM User WHERE id=?", new String[]{String.valueOf(userId)});
        byte[] image = null;
        if (c.moveToFirst()) {
            image = c.getBlob(0);
        }
        c.close();
        return image;
    }

    // --- [MỚI] HÀM LẤY DỮ LIỆU BIỂU ĐỒ (7 NGÀY) ---
    public ArrayList<Integer> getCaloriesLast7Days(int userId) {
        ArrayList<Integer> data = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (int i = 6; i >= 0; i--) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DATE, -i);
            String date = sdf.format(cal.getTime());

            Cursor c = getReadableDatabase().rawQuery(
                    "SELECT SUM(duration) FROM History WHERE userId=? AND date=?",
                    new String[]{String.valueOf(userId), date});

            int totalSec = 0;
            if (c.moveToFirst()) totalSec = c.getInt(0);
            c.close();

            int calo = (int)((totalSec / 60.0) * 5);
            data.add(calo);
        }
        return data;
    }

    // ==========================================
    // CÁC HÀM CŨ GIỮ NGUYÊN BÊN DƯỚI
    // ==========================================

    public boolean registerUser(String user, String pass) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("username", user);
        cv.put("password", pass);
        cv.put("role", "user");
        return db.insert("User", null, cv) != -1;
    }

    public String checkLogin(String user, String pass) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT role FROM User WHERE username=? AND password=?", new String[]{user, pass});
        if (c.moveToFirst()) {
            String r = c.getString(0); c.close(); return r;
        }
        return null;
    }

    public int getUserId(String user) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id FROM User WHERE username=?", new String[]{user});
        if (c.moveToFirst()) { int id = c.getInt(0); c.close(); return id; }
        return -1;
    }

    public boolean changePassword(String username, String oldPass, String newPass) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM User WHERE username=? AND password=?", new String[]{username, oldPass});
        if (c.getCount() > 0) {
            ContentValues cv = new ContentValues();
            cv.put("password", newPass);
            db.update("User", cv, "username=?", new String[]{username});
            c.close();
            return true;
        }
        c.close();
        return false;
    }

    public boolean addExercise(String name, String reps, byte[] imgByte, String videoUrl, String category) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("reps", reps);
        cv.put("image", imgByte);
        cv.put("videoUrl", videoUrl);
        cv.put("category", category);
        return db.insert("Exercise", null, cv) != -1;
    }

    public void deleteExercise(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("Exercise", "id=?", new String[]{String.valueOf(id)});
    }

    public ArrayList<Exercise> getExercisesByCategory(String categoryFilter, int userId, boolean onlyFavorites) {
        ArrayList<Exercise> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query;
        String[] args = null;

        if (onlyFavorites) {
            query = "SELECT e.* FROM Exercise e JOIN Favorites f ON e.id = f.exerciseId WHERE f.userId = ?";
            args = new String[]{String.valueOf(userId)};
        } else if (categoryFilter.equals("Tất cả")) {
            query = "SELECT * FROM Exercise ORDER BY category ASC";
        } else {
            query = "SELECT * FROM Exercise WHERE category=?";
            args = new String[]{categoryFilter};
        }

        Cursor c = db.rawQuery(query, args);
        if (c.moveToFirst()) {
            do {
                list.add(new Exercise(c.getInt(0), c.getString(1), c.getString(2), c.getBlob(3), c.getString(4), c.getString(5)));
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public ArrayList<Exercise> searchExercises(String keyword) {
        ArrayList<Exercise> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM Exercise WHERE name LIKE ? ORDER BY name ASC", new String[]{"%" + keyword + "%"});
        if (c.moveToFirst()) {
            do {
                list.add(new Exercise(c.getInt(0), c.getString(1), c.getString(2), c.getBlob(3), c.getString(4), c.getString(5)));
            } while (c.moveToNext());
        }
        c.close();
        return list;
    }

    public boolean isFavorite(int userId, int exerciseId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM Favorites WHERE userId=? AND exerciseId=?", new String[]{String.valueOf(userId), String.valueOf(exerciseId)});
        boolean exists = c.getCount() > 0; c.close(); return exists;
    }

    public void addFavorite(int userId, int exerciseId) {
        ContentValues cv = new ContentValues();
        cv.put("userId", userId);
        cv.put("exerciseId", exerciseId);
        getWritableDatabase().insert("Favorites", null, cv);
    }

    public void removeFavorite(int userId, int exerciseId) {
        getWritableDatabase().delete("Favorites", "userId=? AND exerciseId=?", new String[]{String.valueOf(userId), String.valueOf(exerciseId)});
    }

    public void saveHistory(int userId, int exerciseId, int durationSeconds) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("userId", userId);
        cv.put("exerciseId", exerciseId);
        cv.put("date", new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date()));
        cv.put("duration", durationSeconds);
        cv.put("status", "DONE");
        db.insert("History", null, cv);
    }

    public boolean isDoneToday(int userId, int exerciseId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        Cursor c = db.rawQuery("SELECT * FROM History WHERE userId=? AND exerciseId=? AND date=?", new String[]{String.valueOf(userId), String.valueOf(exerciseId), today});
        boolean exists = c.getCount() > 0; c.close(); return exists;
    }

    public int getTotalWorkouts(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM History WHERE userId=?", new String[]{String.valueOf(userId)});
        int count = 0; if(c.moveToFirst()) count = c.getInt(0); c.close(); return count;
    }

    public int getTotalDuration(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT SUM(duration) FROM History WHERE userId=?", new String[]{String.valueOf(userId)});
        int total = 0; if(c.moveToFirst()) total = c.getInt(0); c.close(); return total;
    }

    public boolean checkAttendanceDate(int userId, String date) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM History WHERE userId=? AND date=?", new String[]{String.valueOf(userId), date});
        int count = 0; if (c.moveToFirst()) { count = c.getInt(0); } c.close(); return count > 0;
    }

    public void updateBodyStats(int userId, int weight, int height) {
        ContentValues cv = new ContentValues();
        cv.put("weight", weight);
        cv.put("height", height);
        getWritableDatabase().update("User", cv, "id=?", new String[]{String.valueOf(userId)});
    }

    public int[] getBodyStats(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT weight, height FROM User WHERE id=?", new String[]{String.valueOf(userId)});
        int[] stats = {0, 0};
        if (c.moveToFirst()) { stats[0] = c.getInt(0); stats[1] = c.getInt(1); }
        c.close(); return stats;
    }

    public ArrayList<String> getHistoryDetailsByDate(int userId, String date) {
        ArrayList<String> details = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT e.name, h.duration FROM History h JOIN Exercise e ON h.exerciseId = e.id WHERE h.userId = ? AND h.date = ?";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(userId), date});
        if (c.moveToFirst()) {
            do {
                String name = c.getString(0);
                int seconds = c.getInt(1);
                String timeStr = (seconds < 60) ? seconds + "s" : (seconds / 60) + "p " + (seconds % 60) + "s";
                int cal = (int) ((seconds / 60.0) * 5);
                details.add("★ " + name + " (" + timeStr + ") - 🔥 " + cal + " kcal");
            } while (c.moveToNext());
        }
        c.close();
        return details;
    }
}