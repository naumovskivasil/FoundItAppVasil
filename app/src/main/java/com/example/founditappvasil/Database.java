package com.example.founditappvasil;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class Database extends SQLiteOpenHelper {

    private static final String DB_NAME = "found_it.db";
    private static final int DB_VERSION = 4;

    public static final String TABLE_ITEMS = "items";
    public static final String COL_ID = "id";
    public static final String COL_TITLE = "title";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_CATEGORY = "category";
    public static final String COL_DATE = "date";
    public static final String COL_LOCATION = "location";
    public static final String COL_IMAGE_URI = "image_uri";
    public static final String COL_CONTACT = "contact";
    public static final String COL_OWNER_EMAIL = "owner_email";
    public static final String COL_IS_RESOLVED = "is_resolved";

    public static final String TABLE_USERS = "users";
    public static final String COL_USER_ID = "id";
    public static final String COL_FNAME = "fname";
    public static final String COL_LNAME = "lname";
    public static final String COL_EMAIL = "email";
    public static final String COL_PASSWORD = "password";

    public static final String TABLE_SAVED_ITEMS = "saved_items";
    public static final String COL_SAVED_ID = "id";
    public static final String COL_SAVED_USER_EMAIL = "user_email";
    public static final String COL_SAVED_ITEM_ID = "item_id";

    public static class User {
        public final long id;
        public final String fname;
        public final String lname;
        public final String email;

        public User(long id, String fname, String lname, String email) {
            this.id = id;
            this.fname = fname;
            this.lname = lname;
            this.email = email;
        }
    }

    public Database(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createItemsTable = "CREATE TABLE " + TABLE_ITEMS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_DESCRIPTION + " TEXT, "
                + COL_CATEGORY + " TEXT, "
                + COL_DATE + " TEXT, "
                + COL_LOCATION + " TEXT, "
                + COL_IMAGE_URI + " TEXT, "
                + COL_CONTACT + " TEXT, "
                + COL_OWNER_EMAIL + " TEXT, "
                + COL_IS_RESOLVED + " INTEGER NOT NULL DEFAULT 0)";
        db.execSQL(createItemsTable);

        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_FNAME + " TEXT NOT NULL, "
                + COL_LNAME + " TEXT NOT NULL, "
                + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_PASSWORD + " TEXT NOT NULL)";
        db.execSQL(createUsersTable);

        createSavedItemsTable(db);
        seedInitialData(db);
    }

    private void createSavedItemsTable(SQLiteDatabase db) {
        String createSavedTable = "CREATE TABLE IF NOT EXISTS " + TABLE_SAVED_ITEMS + " ("
                + COL_SAVED_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_SAVED_USER_EMAIL + " TEXT NOT NULL, "
                + COL_SAVED_ITEM_ID + " INTEGER NOT NULL, "
                + "UNIQUE(" + COL_SAVED_USER_EMAIL + ", " + COL_SAVED_ITEM_ID + "), "
                + "FOREIGN KEY(" + COL_SAVED_ITEM_ID + ") REFERENCES " + TABLE_ITEMS + "(" + COL_ID + ") ON DELETE CASCADE)";
        db.execSQL(createSavedTable);
    }

    private void seedInitialData(SQLiteDatabase db) {
        insertSeedUser(db, "Korisnik", "1", "korisnik1@foundit.com", "123");
        insertSeedUser(db, "Korisnik", "2", "korisnik2@foundit.com", "123");
        insertSeedUser(db, "Korisnik", "3", "korisnik3@gmail.com", "123");

        long id1 = insertSeedItem(db,
                "Ранец",
                "црн ранец со многу џебови,  бренд  The North Face",
                "Изгубено",
                "21.11.2026",
                "Лихнида, Ѓорче Петров, Скопје",
                "android.resource://com.example.founditappvasil/drawable/black_backpack",
                "Е-адреса: korisnik1@gmail.com | Телефон: 071111111",
                "korisnik1@foundit.com",
                0);

        long id2 = insertSeedItem(db,
                "Прибор со моливи",
                "Црн прибор со моливи за цртање",
                "Најдено",
                "28.11.2026",
                "Руѓер Бошковиќ, Карпош, Скопје",
                "android.resource://com.example.founditappvasil/drawable/pencil_kit",
                "Е-адреса: korisnik1@gmail.com | Телефон: 0721111111",
                "korisnik1@foundit.com",
                0);

        long id3 = insertSeedItem(db,
                "Привезок",
                "изгубив привезок во форма на срце и со маче на сликата",
                "Изгубено",
                "29.11.2026",
                "1-5/7, Никола Русински, Карпош, Скопје",
                "android.resource://com.example.founditappvasil/drawable/keychain_heart",
                "Е-адреса: korisnik2@gmail.com | Телефон: 070999999",
                "korisnik2@foundit.com",
                1);

        long id4 = insertSeedItem(db,
                "Часовник",
                "Часовник со виолина на сликата, следи награда ако го најде некој",
                "Најдено",
                "30.11.2026",
                "Транспортен Центар, Скопје",
                "android.resource://com.example.founditappvasil/drawable/watch_violin",
                "Е-адреса: korisnik3@gmail.com | Телефон: 078111222",
                "korisnik3@gmail.com",
                0);

        long id5 = insertSeedItem(db,
                "Метално шише",
                "Метално шише, празно е",
                "Изгубено",
                "30.11.2026",
                "Медицински факултет, Скопје",
                "android.resource://com.example.founditappvasil/drawable/bottle_metal",
                "Е-адреса: korisnik3@gmail.com | Телефон: 078111222",
                "korisnik3@gmail.com",
                0);

        long id6 = insertSeedItem(db,
                "Зимска капа",
                "Зимска капа како на сликата",
                "Изгубено",
                "18.11.2026",
                "20-ти Октомври, Скопје",
                "android.resource://com.example.founditappvasil/drawable/winter_hat",
                "Е-адреса: korisnik2@foundit.com",
                "korisnik2@foundit.com",
                0);

        long id7 = insertSeedItem(db,
                "Судоку",
                "книга со судоку, со недели ми ја нема",
                "Изгубено",
                "03.11.2026",
                "42a, Улица Миле Попјорданов, Карпош, Скопје",
                "android.resource://com.example.founditappvasil/drawable/book_sudoku",
                "Е-адреса: korisnik1@gmail.com.com | Телефон: 071111111",
                "korisnik1@foundit.com",
                0);

        long id8 = insertSeedItem(db,
                "Фотоапарат",
                "стара sony cybershot 12.1MP камера, сива",
                "Најдено",
                "01.12.2026",
                "Булевар Јане Сандански, Аеродром, Скопје",
                "android.resource://com.example.founditappvasil/drawable/digital_camera",
                "Е-адреса: korisnik3@gmail.com | Телефон: 076111000",
                "korisnik3@gmail.com",
                1);

        insertSeedSavedItem(db, "korisnik2@foundit.com", id3);
        insertSeedSavedItem(db, "korisnik3@gmail.com", id5);
        insertSeedSavedItem(db, "korisnik3@gmail.com", id2);
        insertSeedSavedItem(db, "korisnik2@foundit.com", id1);
    }

    private void insertSeedUser(SQLiteDatabase db, String fname, String lname, String email, String password) {
        ContentValues values = new ContentValues();
        values.put(COL_FNAME, fname);
        values.put(COL_LNAME, lname);
        values.put(COL_EMAIL, email);
        values.put(COL_PASSWORD, password);
        db.insertWithOnConflict(TABLE_USERS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private long insertSeedItem(SQLiteDatabase db, String title, String description, String category,
                                String date, String location, String imageUri, String contact,
                                String ownerEmail, int isResolved) {
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, title);
        values.put(COL_DESCRIPTION, description);
        values.put(COL_CATEGORY, category);
        values.put(COL_DATE, date);
        values.put(COL_LOCATION, location);
        values.put(COL_IMAGE_URI, imageUri);
        values.put(COL_CONTACT, contact);
        values.put(COL_OWNER_EMAIL, ownerEmail);
        values.put(COL_IS_RESOLVED, isResolved);
        return db.insert(TABLE_ITEMS, null, values);
    }

    private void insertSeedSavedItem(SQLiteDatabase db, String userEmail, long itemId) {
        if (itemId <= 0) return;
        ContentValues values = new ContentValues();
        values.put(COL_SAVED_USER_EMAIL, userEmail);
        values.put(COL_SAVED_ITEM_ID, itemId);
        db.insertWithOnConflict(TABLE_SAVED_ITEMS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_ITEMS + " ADD COLUMN " + COL_OWNER_EMAIL + " TEXT");
            String createUsersTable = "CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " ("
                    + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_FNAME + " TEXT NOT NULL, "
                    + COL_LNAME + " TEXT NOT NULL, "
                    + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                    + COL_PASSWORD + " TEXT NOT NULL)";
            db.execSQL(createUsersTable);
        }
        if (oldVersion < 3) {
            createSavedItemsTable(db);
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + TABLE_ITEMS + " ADD COLUMN " + COL_IS_RESOLVED + " INTEGER NOT NULL DEFAULT 0");
        }
        if (oldVersion > 4) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_SAVED_ITEMS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ITEMS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            onCreate(db);
        }
    }

    public boolean isEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                "LOWER(" + COL_EMAIL + ") = LOWER(?)",
                new String[]{email.trim()},
                null,
                null,
                null
        );
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public long registerUser(String fname, String lname, String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_FNAME, fname.trim());
        values.put(COL_LNAME, lname.trim());
        values.put(COL_EMAIL, email.trim());
        values.put(COL_PASSWORD, password);
        return db.insert(TABLE_USERS, null, values);
    }

    public User loginUser(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                null,
                "LOWER(" + COL_EMAIL + ") = LOWER(?) AND " + COL_PASSWORD + " = ?",
                new String[]{email.trim(), password},
                null,
                null,
                null
        );

        User user = null;
        if (cursor.moveToFirst()) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID));
            String fname = cursor.getString(cursor.getColumnIndexOrThrow(COL_FNAME));
            String lname = cursor.getString(cursor.getColumnIndexOrThrow(COL_LNAME));
            String userEmail = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL));
            user = new User(id, fname, lname, userEmail);
        }
        cursor.close();
        return user;
    }

    public User getUserByEmail(String email) {
        if (email == null || email.trim().isEmpty()) return null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_USERS,
                null,
                "LOWER(" + COL_EMAIL + ") = LOWER(?)",
                new String[]{email.trim()},
                null,
                null,
                null
        );

        User user = null;
        if (cursor.moveToFirst()) {
            long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID));
            String fname = cursor.getString(cursor.getColumnIndexOrThrow(COL_FNAME));
            String lname = cursor.getString(cursor.getColumnIndexOrThrow(COL_LNAME));
            String userEmail = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL));
            user = new User(id, fname, lname, userEmail);
        }
        cursor.close();
        return user;
    }

    public boolean updateUserName(String email, String newFname, String newLname) {
        if (email == null || email.trim().isEmpty()) return false;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_FNAME, newFname.trim());
        values.put(COL_LNAME, newLname.trim());

        int rows = db.update(
                TABLE_USERS,
                values,
                "LOWER(" + COL_EMAIL + ") = LOWER(?)",
                new String[]{email.trim()}
        );
        return rows > 0;
    }

    private ContentValues toItemContentValues(Item item) {
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, item.getTitle());
        values.put(COL_DESCRIPTION, item.getDescription());
        values.put(COL_CATEGORY, item.getCategory());
        values.put(COL_DATE, item.getDate());
        values.put(COL_LOCATION, item.getLocation());
        values.put(COL_IMAGE_URI, item.getImageUri() != null ? item.getImageUri() : "");
        values.put(COL_CONTACT, item.getContact());
        values.put(COL_OWNER_EMAIL, item.getOwnerEmail() != null ? item.getOwnerEmail() : "");
        values.put(COL_IS_RESOLVED, item.isResolved() ? 1 : 0);
        return values;
    }

    public void insertItem(Item item) {
        SQLiteDatabase db = this.getWritableDatabase();
        long id = db.insert(TABLE_ITEMS, null, toItemContentValues(item));
        item.setId(id);
    }

    public Item getItemById(long id) {
        if (id <= 0) return null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS,
                null,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        );
        Item found = null;
        if (cursor.moveToFirst()) {
            found = itemFromCursor(cursor);
        }
        cursor.close();
        return found;
    }

    public List<Item> getAllItems() {
        List<Item> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_ITEMS, null, null, null, null, null, COL_ID + " DESC");
        while (cursor.moveToNext()) {
            list.add(itemFromCursor(cursor));
        }
        cursor.close();
        return list;
    }

    public List<Item> getItemsByCategory(String category) {
        List<Item> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS,
                null,
                COL_CATEGORY + " = ? AND " + COL_IS_RESOLVED + " = 0",
                new String[]{category},
                null,
                null,
                COL_ID + " DESC"
        );
        while (cursor.moveToNext()) {
            list.add(itemFromCursor(cursor));
        }
        cursor.close();
        return list;
    }

    public List<Item> getResolvedItems() {
        List<Item> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS,
                null,
                COL_IS_RESOLVED + " = 1",
                null,
                null,
                null,
                COL_ID + " DESC"
        );
        while (cursor.moveToNext()) {
            list.add(itemFromCursor(cursor));
        }
        cursor.close();
        return list;
    }

    public void setItemResolved(long itemId, boolean resolved) {
        if (itemId <= 0) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_IS_RESOLVED, resolved ? 1 : 0);
        db.update(
                TABLE_ITEMS,
                values,
                COL_ID + " = ?",
                new String[]{String.valueOf(itemId)}
        );
    }

    public List<Item> getItemsByOwnerEmail(String ownerEmail) {
        List<Item> list = new ArrayList<>();
        if (ownerEmail == null || ownerEmail.trim().isEmpty()) return list;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_ITEMS,
                null,
                "LOWER(" + COL_OWNER_EMAIL + ") = LOWER(?)",
                new String[]{ownerEmail.trim()},
                null,
                null,
                COL_ID + " DESC"
        );
        while (cursor.moveToNext()) {
            list.add(itemFromCursor(cursor));
        }
        cursor.close();
        return list;
    }

    public boolean isItemSaved(String userEmail, long itemId) {
        if (userEmail == null || userEmail.trim().isEmpty() || itemId <= 0) return false;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_SAVED_ITEMS,
                new String[]{COL_SAVED_ID},
                "LOWER(" + COL_SAVED_USER_EMAIL + ") = LOWER(?) AND " + COL_SAVED_ITEM_ID + " = ?",
                new String[]{userEmail.trim(), String.valueOf(itemId)},
                null,
                null,
                null
        );
        boolean saved = cursor.getCount() > 0;
        cursor.close();
        return saved;
    }

    public boolean toggleSavedItem(String userEmail, long itemId) {
        if (userEmail == null || userEmail.trim().isEmpty() || itemId <= 0) return false;
        SQLiteDatabase db = this.getWritableDatabase();
        String cleanEmail = userEmail.trim();

        if (isItemSaved(cleanEmail, itemId)) {
            db.delete(
                    TABLE_SAVED_ITEMS,
                    "LOWER(" + COL_SAVED_USER_EMAIL + ") = LOWER(?) AND " + COL_SAVED_ITEM_ID + " = ?",
                    new String[]{cleanEmail, String.valueOf(itemId)}
            );
            return false;
        } else {
            ContentValues values = new ContentValues();
            values.put(COL_SAVED_USER_EMAIL, cleanEmail);
            values.put(COL_SAVED_ITEM_ID, itemId);
            long rowId = db.insertWithOnConflict(TABLE_SAVED_ITEMS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
            return rowId != -1;
        }
    }

    public List<Item> getSavedItemsByUserEmail(String userEmail) {
        List<Item> list = new ArrayList<>();
        if (userEmail == null || userEmail.trim().isEmpty()) return list;

        SQLiteDatabase db = this.getReadableDatabase();
        String sql = "SELECT i.* FROM " + TABLE_ITEMS + " i "
                + "INNER JOIN " + TABLE_SAVED_ITEMS + " s ON i." + COL_ID + " = s." + COL_SAVED_ITEM_ID + " "
                + "WHERE LOWER(s." + COL_SAVED_USER_EMAIL + ") = LOWER(?) "
                + "ORDER BY s." + COL_SAVED_ID + " DESC";

        Cursor cursor = db.rawQuery(sql, new String[]{userEmail.trim()});
        while (cursor.moveToNext()) {
            list.add(itemFromCursor(cursor));
        }
        cursor.close();
        return list;
    }

    public void updateItem(Item item) {
        if (item == null || item.getId() <= 0) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = toItemContentValues(item);

        Item existing = getItemById(item.getId());
        if (existing != null) {
            values.put(COL_IS_RESOLVED, existing.isResolved() ? 1 : 0);
        }

        db.update(
                TABLE_ITEMS,
                values,
                COL_ID + " = ?",
                new String[]{String.valueOf(item.getId())}
        );
    }

    public void deleteItem(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_SAVED_ITEMS, COL_SAVED_ITEM_ID + " = ?", new String[]{String.valueOf(id)});
        db.delete(
                TABLE_ITEMS,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    private Item itemFromCursor(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION));
        String category = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY));
        String date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE));
        String location = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOCATION));
        String imageUri = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE_URI));
        String contact = cursor.getString(cursor.getColumnIndexOrThrow(COL_CONTACT));
        int ownerIdx = cursor.getColumnIndex(COL_OWNER_EMAIL);
        String ownerEmail = ownerIdx != -1 ? cursor.getString(ownerIdx) : "";
        int resolvedIdx = cursor.getColumnIndex(COL_IS_RESOLVED);
        boolean resolved = resolvedIdx != -1 && cursor.getInt(resolvedIdx) == 1;
        return new Item(id, title, category, location, date, description, contact, imageUri, ownerEmail, resolved);
    }

    public void deleteUserAccount(String userEmail) {
        if (userEmail == null || userEmail.trim().isEmpty()) return;
        String cleanEmail = userEmail.trim();
        SQLiteDatabase db = this.getWritableDatabase();

        db.beginTransaction();
        try {
            db.delete(
                    TABLE_SAVED_ITEMS,
                    "LOWER(" + COL_SAVED_USER_EMAIL + ") = LOWER(?)",
                    new String[]{cleanEmail}
            );

            db.delete(
                    TABLE_ITEMS,
                    "LOWER(" + COL_OWNER_EMAIL + ") = LOWER(?)",
                    new String[]{cleanEmail}
            );

            db.delete(
                    TABLE_USERS,
                    "LOWER(" + COL_EMAIL + ") = LOWER(?)",
                    new String[]{cleanEmail}
            );

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}