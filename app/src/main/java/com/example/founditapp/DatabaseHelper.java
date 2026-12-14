package com.example.founditapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "found_it.db";
    private static final int DATABASE_VERSION = 5;

    public static final String TABLE_ITEMS = "items";
    public static final String COL_ID = "id";
    public static final String COL_TITLE = "title";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_CATEGORY = "category";
    public static final String COL_DATE = "date";
    public static final String COL_LOCATION = "location";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_TYPE = "type";
    public static final String COL_CONTACT = "contact_info";
    public static final String COL_IMAGE_URI = "image_uri";
    public static final String COL_OWNER_EMAIL = "owner_email";
    public static final String COL_STATUS = "status";

    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NAME = "full_name";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD = "password";

    public static final String TABLE_SAVED = "saved_items";
    public static final String COL_SAVED_EMAIL = "user_email";
    public static final String COL_SAVED_ITEM_ID = "item_id";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createItemsTable = "CREATE TABLE IF NOT EXISTS " + TABLE_ITEMS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_DESCRIPTION + " TEXT, "
                + COL_CATEGORY + " TEXT, "
                + COL_DATE + " TEXT, "
                + COL_LOCATION + " TEXT, "
                + COL_LATITUDE + " REAL DEFAULT 0.0, "
                + COL_LONGITUDE + " REAL DEFAULT 0.0, "
                + COL_TYPE + " TEXT, "
                + COL_CONTACT + " TEXT, "
                + COL_IMAGE_URI + " TEXT, "
                + COL_OWNER_EMAIL + " TEXT, "
                + COL_STATUS + " TEXT DEFAULT 'АКТИВНО'"
                + ")";
        db.execSQL(createItemsTable);

        String createUsersTable = "CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_NAME + " TEXT NOT NULL, "
                + COL_USER_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_USER_PASSWORD + " TEXT NOT NULL"
                + ")";
        db.execSQL(createUsersTable);

        String createSavedTable = "CREATE TABLE IF NOT EXISTS " + TABLE_SAVED + " ("
                + COL_SAVED_EMAIL + " TEXT NOT NULL, "
                + COL_SAVED_ITEM_ID + " INTEGER NOT NULL, "
                + "PRIMARY KEY (" + COL_SAVED_EMAIL + ", " + COL_SAVED_ITEM_ID + ")"
                + ")";
        db.execSQL(createSavedTable);

        seedInitialData(db);
    }

    private void seedInitialData(SQLiteDatabase db) {
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_ITEMS, null)) {
            if (c.moveToFirst() && c.getInt(0) > 0) {
                return;
            }
        }
        insertSeedUser(db, "Лиана Наумовска", "lilitheprincess@gmail.com", "12345678");
        insertSeedUser(db, "Бриана Наумовска", "bribrithequeen@gmail.com", "12345678");
        insertSeedUser(db, "Оливера Наумовска", "kti82024@feit.ukim.edu.mk", "12345678");
        insertSeedUser(db, "Марко Петковски", "marko123@yahoo.com", "12345678");
        insertSeedUser(db, "Ана Петкоска", "ana123@yahoo.com", "12345678");
        insertSeedUser(db, "Маја Петковска", "maja123@yahoo.com", "12345678");

        long id1 = insertSeedItem(db, "Кафена чанта", "мала кафена женска чанта", "Чанти", "27-11-2026", "Скопје - Кисела Вода", 41.9765, 21.441, "ИЗГУБЕНО", "071222222 | lilitheprincess@gmail.com", "drawable:kafenacanta", "lilitheprincess@gmail.com", "АКТИВНО");
        long id2 = insertSeedItem(db, "ранец", "бел женски ранец", "Чанти", "29-11-2026", "Скопје - Карпош (ФЕИТ)", 42.0047, 21.4096, "НАЈДЕНО", "071222222 | lilitheprincess@gmail.com", "drawable:ranec", "lilitheprincess@gmail.com", "РЕШЕНО");
        long id3 = insertSeedItem(db, "стаклено шише за вода", "стаклено шарено шише за вода", "Разно", "30-11-2026", "2947+98H, Скопје 1000, Северна Македонија", 42.0061343, 21.363721, "ИЗГУБЕНО", "071222222 | lilitheprincess@gmail.com", "drawable:staklenosisezavoda", "lilitheprincess@gmail.com", "АКТИВНО");
        long id4 = insertSeedItem(db, "штипка за коса", "шарена штипка во форма на ѕвезда", "Облека", "10-11-2026", "Франклин Рузвелт, Скопје", 42.00123561976639, 21.41320480324336, "НАЈДЕНО", "071333333 | bribrithequeen@gmail.com", "drawable:stipkazakosa", "bribrithequeen@gmail.com", "РЕШЕНО");
        long id5 = insertSeedItem(db, "тетратка", "црвена тетратка со линии", "Разно", "29-11-2026", "2947+98H, Скопје 1000, Северна Македонија", 42.0061431, 21.3637057, "ИЗГУБЕНО", "071333333 | bribrithequeen@gmail.com", "drawable:tetratka", "bribrithequeen@gmail.com", "РЕШЕНО");
        long id6 = insertSeedItem(db, "лаптоп MacBook", "сив лаптоп 13 инчен", "Електроника", "29-11-2026", "Љубљанска, Скопје", 42.004219299999995, 21.3917118, "НАЈДЕНО", "071333333 | bribrithequeen@gmail.com", "drawable:macbook", "bribrithequeen@gmail.com", "АКТИВНО");
        long id7 = insertSeedItem(db, "торба за лаптоп", "бела чанта за лаптоп", "Електроника", "15-10-2026", "Булевар Партизански Одреди, Скопје", 42.00241489206188, 21.404240134074882, "ИЗГУБЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:torbazalaptop", "kti82024@feit.ukim.edu.mk", "РЕШЕНО");
        long id8 = insertSeedItem(db, "телефон iPhone 16 pro max", "бел телефон со бордо маска", "Електроника", "30-11-2026", "Народен Фронт, Скопје", 41.99404871072679, 21.4195333507233, "НАЈДЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:iphone16promax", "kti82024@feit.ukim.edu.mk", "АКТИВНО");
        long id9 = insertSeedItem(db, "кожна јакна", "кожна бордо јакна", "Облека", "29-11-2026", "Скопје - Аеродром", 41.9854, 21.4648, "ИЗГУБЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:koznajakna", "kti82024@feit.ukim.edu.mk", "АКТИВНО");
        long id10 = insertSeedItem(db, "капа со штитник", "кафена капа со штитник", "Облека", "29-11-2026", "Крагуевска, Скопје", 42.004876476185835, 21.415857422887285, "НАЈДЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:kapasostitnik", "kti82024@feit.ukim.edu.mk", "АКТИВНО");
        long id11 = insertSeedItem(db, "очила за сонце", "кафени очила за сонце со златни рамки", "Облека", "29-11-2026", "2947+CMC, Скопје 1000, Северна Македонија", 42.0061739, 21.3638877, "ИЗГУБЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:ocilazasonce", "kti82024@feit.ukim.edu.mk", "АКТИВНО");
        long id12 = insertSeedItem(db, "женски паричник", "црвен женски паричник", "Паричници", "10-09-2026", "Козле, Скопје", 41.99384357370712, 21.403219821859494, "НАЈДЕНО", "071333333 | bribrithequeen@gmail.com", "drawable:zenskiparicnik", "bribrithequeen@gmail.com", "АКТИВНО");
        long id13 = insertSeedItem(db, "привезок со цвеќиња", "розев привезок за клучеви со цвеќиња", "Клучеви", "29-11-2026", "Скопје - Ѓорче Петров", 42.0076, 21.3518, "ИЗГУБЕНО", "071333333 | bribrithequeen@gmail.com", "drawable:privezoksocvekjinja", "bribrithequeen@gmail.com", "АКТИВНО");
        long id14 = insertSeedItem(db, "скрипти за учење", "папка со решени задачи по електротехника и лабораториски вежби по електротехника", "Документи", "01-12-2026", "Скопје - Карпош (ФЕИТ)", 42.0047, 21.4096, "ИЗГУБЕНО", "071222222 | lilitheprincess@gmail.com", "drawable:skriptizaucenje", "lilitheprincess@gmail.com", "АКТИВНО");
        long id15 = insertSeedItem(db, "мал паричник", "мал паричник, кожен, зелен,  со кредитни картички и малку пари", "Паричници", "12-11-2026", "Козле 4, Скопје - Карпош", 42.00014376787822, 21.37813748427078, "НАЈДЕНО", "071555555 | marko123@yahoo.com", "drawable:malparicnik", "marko123@yahoo.com", "АКТИВНО");
        long id16 = insertSeedItem(db, "црвен паричник за картички", "мал црвен паричник со златен патент", "Паричници", "20-11-2026", "Скопје - Рампа", 41.9886, 21.4342, "ИЗГУБЕНО", "071444444 | ana123@yahoo.com", "drawable:crvenparicnikzakarticki", "ana123@yahoo.com", "АКТИВНО");
        long id17 = insertSeedItem(db, "слушалки со С приклучок", "бели слушалки како за стар iPhone но со С приклучок", "Електроника", "21-11-2026", "2947+98H, Скопје 1000, Северна Македонија", 42.006147, 21.363705, "ИЗГУБЕНО", "071444444 | ana123@yahoo.com", "drawable:slusalkisocpriklucok", "ana123@yahoo.com", "АКТИВНО");
        long id18 = insertSeedItem(db, "привезок со панделка", "мал бел привезок со панделка", "Клучеви", "30-11-2026", "Панче Пешев, Скопје", 41.999260886866736, 21.40644675730678, "ИЗГУБЕНО", "071444444 | ana123@yahoo.com", "drawable:privezoksopandelka", "ana123@yahoo.com", "АКТИВНО");
        long id19 = insertSeedItem(db, "кариран есенски шал", "кариран волнен шал", "Облека", "30-11-2026", "Јосиф Јосифовски - Свештарот, Скопје", 41.99052119617793, 21.43729363366512, "НАЈДЕНО", "071444444 | ana123@yahoo.com", "drawable:kariranesenskisal", "ana123@yahoo.com", "АКТИВНО");
        long id20 = insertSeedItem(db, "headphones црвени", "изгубени се црвени безжични headphones", "Електроника", "23-09-2026", "Народен Фронт, Скопје", 41.993759087997745, 21.416976082702917, "ИЗГУБЕНО", "071555555 | marko123@yahoo.com", "drawable:headphonescrveni", "marko123@yahoo.com", "АКТИВНО");
        long id21 = insertSeedItem(db, "проѕирен чадор за дожд", "проѕирен чадор пронајден покрај клупа", "Разно", "01-12-2026", "294P+8VV, Трифун Бузев б.б., Скопје 1000, Северна Македонија", 42.00658492272083, 21.387857057107936, "НАЈДЕНО", "071555555 | marko123@yahoo.com", "drawable:clearcador", "marko123@yahoo.com", "АКТИВНО");
        long id22 = insertSeedItem(db, "проект за архитектура", "папка со листови од проект за архитектонска градба", "Документи", "26-08-2026", "Скопје - Карпош", 42.0052, 21.4083, "ИЗГУБЕНО", "071555555 | marko123@yahoo.com", "drawable:proektzaarh", "marko123@yahoo.com", "АКТИВНО");
        long id23 = insertSeedItem(db, "мали безжични слушалки", "безжични слушаки со силиконска футрола", "Електроника", "08-11-2026", "Булевар Митрополит Теодосиј Гологанов, Скопје", 41.99613863171404, 21.403946070321126, "ИЗГУБЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:malibezzicnislusalki", "kti82024@feit.ukim.edu.mk", "АКТИВНО");
        long id24 = insertSeedItem(db, "венче за коса", "црвено венче со цвеќе", "Облека", "12-08-2026", "Јосиф Јосифовски - Свештарот, Скопје", 41.9905281, 21.437824199999998, "НАЈДЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:vence", "kti82024@feit.ukim.edu.mk", "АКТИВНО");
        long id25 = insertSeedItem(db, "златно ланче", "златно ланче со црвен циркон", "Облека", "30-11-2026", "Скопје - Центар", 41.9965, 21.4314, "ИЗГУБЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:zlatnolance", "kti82024@feit.ukim.edu.mk", "АКТИВНО");
        long id26 = insertSeedItem(db, "плишано зајаче", "плишано зајаче со панделки", "Разно", "01-12-2026", "2947+98H, Скопје 1000, Северна Македонија", 42.006142, 21.3637264, "НАЈДЕНО", "071444444 | ana123@yahoo.com", "drawable:plisanozajace", "ana123@yahoo.com", "РЕШЕНО");
        long id27 = insertSeedItem(db, "ID картичка", "пластично", "Документи", "11-12-2026", "Никола Русински, Скопје", 42.00409123884456, 21.39353423935566, "ИЗГУБЕНО", "071444444 | ana123@yahoo.com", "drawable:idkarticka", "ana123@yahoo.com", "АКТИВНО");
        long id28 = insertSeedItem(db, "Елка", "украс за Нова година", "Разно", "10-12-2026", "Орце Николов, Скопје", 42.0054228, 21.4097386, "НАЈДЕНО", "071111111 | kti82024@feit.ukim.edu.mk", "drawable:elka", "kti82024@feit.ukim.edu.mk", "АКТИВНО");

        insertSeedSavedItem(db, "bribrithequeen@gmail.com", id3);
        insertSeedSavedItem(db, "lilitheprincess@gmail.com", id5);
        insertSeedSavedItem(db, "lilitheprincess@gmail.com", id4);
        insertSeedSavedItem(db, "lilitheprincess@gmail.com", id6);
        insertSeedSavedItem(db, "kti82024@feit.ukim.edu.mk", id6);
        insertSeedSavedItem(db, "bribrithequeen@gmail.com", id9);
        insertSeedSavedItem(db, "ana123@yahoo.com", id15);
        insertSeedSavedItem(db, "ana123@yahoo.com", id1);
        insertSeedSavedItem(db, "ana123@yahoo.com", id13);
        insertSeedSavedItem(db, "marko123@yahoo.com", id19);
        insertSeedSavedItem(db, "marko123@yahoo.com", id3);
        insertSeedSavedItem(db, "marko123@yahoo.com", id11);
        insertSeedSavedItem(db, "ana123@yahoo.com", id22);
        insertSeedSavedItem(db, "maja123@yahoo.com", id27);
        insertSeedSavedItem(db, "maja123@yahoo.com", id28);
    }

    private void insertSeedUser(SQLiteDatabase db, String fullName, String email, String password) {
        ContentValues values = new ContentValues();
        values.put(COL_USER_NAME, fullName.trim());
        values.put(COL_USER_EMAIL, email.trim());
        values.put(COL_USER_PASSWORD, password);
        db.insertWithOnConflict(TABLE_USERS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private long insertSeedItem(SQLiteDatabase db, String title, String description, String category,
                                String date, String location, double lat, double lng,
                                String type, String contact, String imageUri,
                                String ownerEmail, String status) {
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, title);
        values.put(COL_DESCRIPTION, description);
        values.put(COL_CATEGORY, category);
        values.put(COL_DATE, date);
        values.put(COL_LOCATION, location);
        values.put(COL_LATITUDE, lat);
        values.put(COL_LONGITUDE, lng);
        values.put(COL_TYPE, type);
        values.put(COL_CONTACT, contact);
        values.put(COL_IMAGE_URI, imageUri);
        values.put(COL_OWNER_EMAIL, ownerEmail);
        values.put(COL_STATUS, status);
        return db.insert(TABLE_ITEMS, null, values);
    }

    private void insertSeedSavedItem(SQLiteDatabase db, String userEmail, long itemId) {
        if (itemId <= 0) return;
        ContentValues values = new ContentValues();
        values.put(COL_SAVED_EMAIL, userEmail.trim().toLowerCase());
        values.put(COL_SAVED_ITEM_ID, itemId);
        db.insertWithOnConflict(TABLE_SAVED, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onCreate(db);
        syncSchemaColumns(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) {
            syncSchemaColumns(db);
        }
    }

    private void syncSchemaColumns(SQLiteDatabase db) {
        ensureColumnExists(db, TABLE_ITEMS, COL_ID, "INTEGER");
        ensureColumnExists(db, TABLE_ITEMS, COL_TITLE, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_DESCRIPTION, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_CATEGORY, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_DATE, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_LOCATION, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_LATITUDE, "REAL DEFAULT 0.0");
        ensureColumnExists(db, TABLE_ITEMS, COL_LONGITUDE, "REAL DEFAULT 0.0");
        ensureColumnExists(db, TABLE_ITEMS, COL_TYPE, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_CONTACT, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_IMAGE_URI, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_OWNER_EMAIL, "TEXT");
        ensureColumnExists(db, TABLE_ITEMS, COL_STATUS, "TEXT DEFAULT 'АКТИВНО'");

        ensureColumnExists(db, TABLE_USERS, COL_USER_ID, "INTEGER");
        ensureColumnExists(db, TABLE_USERS, COL_USER_NAME, "TEXT");
        ensureColumnExists(db, TABLE_USERS, COL_USER_EMAIL, "TEXT");
        ensureColumnExists(db, TABLE_USERS, COL_USER_PASSWORD, "TEXT");

        ensureColumnExists(db, TABLE_SAVED, COL_SAVED_EMAIL, "TEXT");
        ensureColumnExists(db, TABLE_SAVED, COL_SAVED_ITEM_ID, "INTEGER");
    }

    public void ensureColumnExists(SQLiteDatabase db, String tableName, String columnName, String columnDefinition) {
        if (db == null || tableName == null || columnName == null) return;
        Set<String> existingColumns = new HashSet<>();
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + tableName + ")", null)) {
            int nameIdx = cursor.getColumnIndex("name");
            while (cursor.moveToNext()) {
                if (nameIdx >= 0) {
                    existingColumns.add(cursor.getString(nameIdx).toLowerCase());
                }
            }
        }

        if (!existingColumns.contains(columnName.toLowerCase())) {
            db.execSQL("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnDefinition);
        }
    }

    public boolean isEmailExists(String email) {
        if (email == null || email.trim().isEmpty()) return false;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS, new String[]{COL_USER_ID},
                "LOWER(" + COL_USER_EMAIL + ") = LOWER(?)", new String[]{email.trim()},
                null, null, null);
        boolean exists = cursor.moveToFirst();
        cursor.close();
        db.close();
        return exists;
    }

    public boolean registerUser(String fullName, String email, String password) {
        if (fullName == null || email == null || password == null) return false;
        String cleanEmail = email.trim();
        if (isEmailExists(cleanEmail)) return false;

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_NAME, fullName.trim());
        values.put(COL_USER_EMAIL, cleanEmail);
        values.put(COL_USER_PASSWORD, password);

        long res = db.insert(TABLE_USERS, null, values);
        db.close();
        return res != -1;
    }

    public User loginUser(String email, String password) {
        if (email == null || password == null) return null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS, null,
                "LOWER(" + COL_USER_EMAIL + ") = LOWER(?) AND " + COL_USER_PASSWORD + " = ?",
                new String[]{email.trim(), password}, null, null, null);

        User user = null;
        if (cursor.moveToFirst()) {
            String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME));
            String mail = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_EMAIL));
            user = new User(name, mail);
        }
        cursor.close();
        db.close();
        return user;
    }

    public boolean updateUserFullName(String email, String newFullName) {
        if (email == null || email.trim().isEmpty() || newFullName == null || newFullName.trim().isEmpty()) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_NAME, newFullName.trim());
        int rows = db.update(
                TABLE_USERS,
                values,
                "LOWER(" + COL_USER_EMAIL + ") = LOWER(?)",
                new String[]{email.trim()}
        );
        db.close();
        return rows > 0;
    }

    public boolean verifyUserPassword(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null) return false;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                "LOWER(" + COL_USER_EMAIL + ") = LOWER(?) AND " + COL_USER_PASSWORD + " = ?",
                new String[]{email.trim(), password},
                null, null, null
        );
        boolean valid = cursor.moveToFirst();
        cursor.close();
        db.close();
        return valid;
    }

    public boolean updateUserPassword(String email, String newPassword) {
        if (email == null || email.trim().isEmpty() || newPassword == null || newPassword.isEmpty()) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_PASSWORD, newPassword);
        int rows = db.update(
                TABLE_USERS,
                values,
                "LOWER(" + COL_USER_EMAIL + ") = LOWER(?)",
                new String[]{email.trim()}
        );
        db.close();
        return rows > 0;
    }

    public boolean isItemSaved(String userEmail, int itemId) {
        if (userEmail == null || userEmail.trim().isEmpty() || itemId <= 0) return false;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_SAVED, new String[]{COL_SAVED_ITEM_ID},
                "LOWER(" + COL_SAVED_EMAIL + ") = LOWER(?) AND " + COL_SAVED_ITEM_ID + " = ?",
                new String[]{userEmail.trim(), String.valueOf(itemId)},
                null, null, null);
        boolean saved = cursor.moveToFirst();
        cursor.close();
        db.close();
        return saved;
    }

    public boolean toggleSavedItem(String userEmail, int itemId) {
        if (userEmail == null || userEmail.trim().isEmpty() || itemId <= 0) return false;
        String cleanEmail = userEmail.trim().toLowerCase();
        boolean currentlySaved = isItemSaved(cleanEmail, itemId);
        SQLiteDatabase db = this.getWritableDatabase();

        boolean nowSaved;
        if (currentlySaved) {
            db.delete(
                    TABLE_SAVED, "LOWER(" + COL_SAVED_EMAIL + ") = LOWER(?) AND " + COL_SAVED_ITEM_ID + " = ?",
                    new String[]{cleanEmail, String.valueOf(itemId)});
            nowSaved = false;
        } else {
            ContentValues values = new ContentValues();
            values.put(COL_SAVED_EMAIL, cleanEmail);
            values.put(COL_SAVED_ITEM_ID, itemId);
            db.insertWithOnConflict(TABLE_SAVED, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            nowSaved = true;
        }
        db.close();
        return nowSaved;
    }

    public List<Item> getSavedItemsByUser(String userEmail) {
        List<Item> list = new ArrayList<>();
        if (userEmail == null || userEmail.trim().isEmpty()) return list;
        SQLiteDatabase db = this.getReadableDatabase();

        String query = "SELECT i.* FROM " + TABLE_ITEMS + " i "
                + "INNER JOIN " + TABLE_SAVED + " s ON i." + COL_ID + " = s." + COL_SAVED_ITEM_ID + " "
                + "WHERE LOWER(s." + COL_SAVED_EMAIL + ") = LOWER(?) "
                + "ORDER BY i." + COL_ID + " DESC";

        Cursor cursor = db.rawQuery(query, new String[]{userEmail.trim()});
        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public long insertItem(Item item) {
        if (item == null) return -1;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = itemToContentValues(item);
        long id = db.insert(TABLE_ITEMS, null, values);
        db.close();
        return id;
    }

    public Item getItemById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_ITEMS, null, COL_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null);
        Item item = null;
        if (cursor.moveToFirst()) {
            item = cursorToItem(cursor);
        }
        cursor.close();
        db.close();
        return item;
    }

    public List<Item> getAllItems() {
        List<Item> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS, null, null, null, null, null, COL_ID + " DESC"
        );
        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public List<Item> getResolvedItems() {
        List<Item> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS, null, COL_STATUS + " = ?",
                new String[]{Item.STATUS_RESOLVED}, null, null, COL_ID + " DESC");
        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public List<Item> getResolvedItemsByOwner(String ownerEmail) {
        List<Item> list = new ArrayList<>();
        if (ownerEmail == null || ownerEmail.trim().isEmpty()) return list;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS, null, "LOWER(" + COL_OWNER_EMAIL + ") = LOWER(?) AND " + COL_STATUS + " = ?",
                new String[]{ownerEmail.trim(), Item.STATUS_RESOLVED},
                null, null, COL_ID + " DESC");
        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public List<Item> getItemsByOwner(String ownerEmail) {
        List<Item> list = new ArrayList<>();
        if (ownerEmail == null || ownerEmail.trim().isEmpty()) return list;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS, null, "LOWER(" + COL_OWNER_EMAIL + ") = LOWER(?)",
                new String[]{ownerEmail.trim()}, null, null, COL_ID + " DESC");
        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public List<Item> searchAndFilter(String query, String category, String date, String type) {
        List<Item> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        StringBuilder selection = new StringBuilder(COL_STATUS + " != ?");
        List<String> args = new ArrayList<>();
        args.add(Item.STATUS_RESOLVED);

        if (type != null && !type.isEmpty() && !"ALL".equalsIgnoreCase(type)) {
            selection.append(" AND ").append(COL_TYPE).append(" = ?");
            args.add(type);
        }

        if (category != null && !category.trim().isEmpty() && !"СИТЕ".equalsIgnoreCase(category.trim())) {
            selection.append(" AND LOWER(").append(COL_CATEGORY).append(") = LOWER(?)");
            args.add(category.trim());
        }

        if (date != null && !date.trim().isEmpty()) {
            selection.append(" AND ").append(COL_DATE).append(" LIKE ?");
            args.add("%" + date.trim() + "%");
        }

        if (query != null && !query.trim().isEmpty()) {
            String q = "%" + query.trim().toLowerCase() + "%";
            selection.append(" AND (LOWER(").append(COL_TITLE).append(") LIKE ? OR LOWER(")
                    .append(COL_DESCRIPTION).append(") LIKE ? OR LOWER(")
                    .append(COL_LOCATION).append(") LIKE ?)");
            args.add(q);
            args.add(q);
            args.add(q);
        }

        Cursor cursor = db.query(
                TABLE_ITEMS,
                null,
                selection.toString(),
                args.toArray(new String[0]),
                null, null, COL_ID + " DESC"
        );

        while (cursor.moveToNext()) {
            list.add(cursorToItem(cursor));
        }
        cursor.close();
        db.close();
        return list;
    }

    public void updateItem(Item item) {
        if (item == null) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = itemToContentValues(item);
        db.update(
                TABLE_ITEMS,
                values,
                COL_ID + " = ?",
                new String[]{String.valueOf(item.getId())}
        );
        db.close();
    }

    public void markItemResolved(int id, boolean resolved) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, resolved ? Item.STATUS_RESOLVED : Item.STATUS_ACTIVE);
        db.update(
                TABLE_ITEMS,
                values,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
        db.close();
    }

    public void deleteItem(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_SAVED, COL_SAVED_ITEM_ID + " = ?", new String[]{String.valueOf(id)});
        db.delete(
                TABLE_ITEMS,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
        db.close();
    }

    public boolean deleteAccountAndPosts(String email) {
        if (email == null || email.trim().isEmpty()) return false;
        String cleanEmail = email.trim();
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(
                    TABLE_SAVED,
                    "LOWER(" + COL_SAVED_EMAIL + ") = LOWER(?) OR " + COL_SAVED_ITEM_ID + " IN ("
                            + "SELECT " + COL_ID + " FROM " + TABLE_ITEMS + " WHERE LOWER(" + COL_OWNER_EMAIL + ") = LOWER(?))",
                    new String[]{cleanEmail, cleanEmail});
            db.delete(
                    TABLE_ITEMS, "LOWER(" + COL_OWNER_EMAIL + ") = LOWER(?)", new String[]{cleanEmail});

            int deletedUsers = db.delete(
                    TABLE_USERS, "LOWER(" + COL_USER_EMAIL + ") = LOWER(?)", new String[]{cleanEmail});

            db.setTransactionSuccessful();
            return deletedUsers > 0;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    private ContentValues itemToContentValues(Item item) {
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, item.getTitle());
        values.put(COL_DESCRIPTION, item.getDescription());
        values.put(COL_CATEGORY, item.getCategory());
        values.put(COL_DATE, item.getDate());
        values.put(COL_LOCATION, item.getLocation());
        values.put(COL_LATITUDE, item.getLatitude());
        values.put(COL_LONGITUDE, item.getLongitude());
        values.put(COL_TYPE, item.getType());
        values.put(COL_CONTACT, item.getContactInfo());
        values.put(COL_IMAGE_URI, item.getImageUri());
        values.put(COL_OWNER_EMAIL, item.getOwnerEmail());
        values.put(COL_STATUS, item.getStatus() != null ? item.getStatus() : Item.STATUS_ACTIVE);
        return values;
    }

    private Item cursorToItem(Cursor cursor) {
        int id = getIntSafe(cursor);
        String title = getStringSafe(cursor, COL_TITLE, "");
        String description = getStringSafe(cursor, COL_DESCRIPTION, "");
        String category = getStringSafe(cursor, COL_CATEGORY, "");
        String date = getStringSafe(cursor, COL_DATE, "");
        String location = getStringSafe(cursor, COL_LOCATION, "");
        double lat = getDoubleSafe(cursor, COL_LATITUDE);
        double lng = getDoubleSafe(cursor, COL_LONGITUDE);
        String type = getStringSafe(cursor, COL_TYPE, "");
        String contact = getStringSafe(cursor, COL_CONTACT, "");
        String imageUri = getStringSafe(cursor, COL_IMAGE_URI, "");
        String ownerEmail = getStringSafe(cursor, COL_OWNER_EMAIL, "");
        String status = getStringSafe(cursor, COL_STATUS, Item.STATUS_ACTIVE);

        return new Item(id, title, description, category, date, location, lat, lng, type, contact, imageUri, ownerEmail, status);
    }

    private int getIntSafe(Cursor cursor) {
        int idx = cursor.getColumnIndex(DatabaseHelper.COL_ID);
        return (idx >= 0 && !cursor.isNull(idx)) ? cursor.getInt(idx) : 0;
    }

    private double getDoubleSafe(Cursor cursor, String colName) {
        int idx = cursor.getColumnIndex(colName);
        return (idx >= 0 && !cursor.isNull(idx)) ? cursor.getDouble(idx) : 0.0;
    }

    private String getStringSafe(Cursor cursor, String colName, String fallback) {
        int idx = cursor.getColumnIndex(colName);
        return (idx >= 0 && !cursor.isNull(idx)) ? cursor.getString(idx) : fallback;
    }

    public static class User {
        public final String fullName;
        public final String email;

        public User(String fullName, String email) {
            this.fullName = fullName;
            this.email = email;
        }
    }
}