package com.example.myapplication;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class NoteDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "snapnote.db";
    private static final int DATABASE_VERSION = 7;
    private static NoteDatabase instance;

    private static final String TABLE_NOTES = "notes";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_SUBJECT = "subject";
    private static final String COLUMN_TOPIC = "topic";
    private static final String COLUMN_IMAGE_PATH = "image_path";
    private static final String COLUMN_EXTRACTED_TEXT = "extracted_text";
    private static final String COLUMN_LATITUDE = "latitude";
    private static final String COLUMN_LONGITUDE = "longitude";
    private static final String COLUMN_FOLDER = "folder";
    private static final String COLUMN_USER_ID = "user_id";
    private static final String COLUMN_DATE_CREATED = "date_created";
    private static final String COLUMN_DATE_MODIFIED = "date_modified";

    private static final String TABLE_NOTE_IMAGES = "note_images";
    private static final String COLUMN_IMAGE_ID = "image_id";
    private static final String COLUMN_NOTE_ID = "note_id";
    private static final String COLUMN_IMG_PATH = "image_path";
    private static final String COLUMN_IMG_LAT = "latitude";
    private static final String COLUMN_IMG_LNG = "longitude";
    private static final String COLUMN_IMG_DATE_CREATED = "date_created";

    private static final String CREATE_TABLE_NOTES =
            "CREATE TABLE IF NOT EXISTS " + TABLE_NOTES + "("
            + COLUMN_ID            + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_TITLE         + " TEXT,"
            + COLUMN_SUBJECT       + " TEXT,"
            + COLUMN_TOPIC         + " TEXT,"
            + COLUMN_IMAGE_PATH    + " TEXT,"
            + COLUMN_EXTRACTED_TEXT+ " TEXT,"
            + COLUMN_LATITUDE      + " REAL DEFAULT 0,"
            + COLUMN_LONGITUDE     + " REAL DEFAULT 0,"
            + COLUMN_FOLDER        + " TEXT DEFAULT 'General',"
            + COLUMN_USER_ID       + " INTEGER,"
            + COLUMN_DATE_CREATED  + " INTEGER,"
            + COLUMN_DATE_MODIFIED + " INTEGER"
            + ")";

    private static final String CREATE_TABLE_NOTE_IMAGES =
            "CREATE TABLE IF NOT EXISTS " + TABLE_NOTE_IMAGES + "("
            + COLUMN_IMAGE_ID        + " INTEGER PRIMARY KEY AUTOINCREMENT,"
            + COLUMN_NOTE_ID         + " INTEGER,"
            + COLUMN_IMG_PATH        + " TEXT,"
            + COLUMN_IMG_LAT         + " REAL DEFAULT 0,"
            + COLUMN_IMG_LNG         + " REAL DEFAULT 0,"
            + COLUMN_IMG_DATE_CREATED+ " INTEGER"
            + ")";

    private NoteDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public static synchronized NoteDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new NoteDatabase(context.getApplicationContext());
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_NOTES);
        db.execSQL(CREATE_TABLE_NOTE_IMAGES);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE " + TABLE_NOTES
                    + " ADD COLUMN " + COLUMN_FOLDER + " TEXT DEFAULT 'General'");
        }
        if (oldVersion < 7) {
            db.execSQL(CREATE_TABLE_NOTE_IMAGES);
        }
    }

    

    public long insertNoteImage(long noteId, String imagePath, double lat, double lng) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_NOTE_ID, noteId);
        v.put(COLUMN_IMG_PATH, imagePath);
        v.put(COLUMN_IMG_LAT, lat);
        v.put(COLUMN_IMG_LNG, lng);
        v.put(COLUMN_IMG_DATE_CREATED, System.currentTimeMillis());
        long id = db.insert(TABLE_NOTE_IMAGES, null, v);
        return id;
    }

    public List<NoteImage> getNoteImages(long noteId) {
        List<NoteImage> images = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_NOTE_IMAGES,
                new String[]{COLUMN_IMAGE_ID, COLUMN_NOTE_ID, COLUMN_IMG_PATH,
                        COLUMN_IMG_LAT, COLUMN_IMG_LNG, COLUMN_IMG_DATE_CREATED},
                COLUMN_NOTE_ID + "=?", new String[]{String.valueOf(noteId)},
                null, null, COLUMN_IMAGE_ID + " ASC");
        if (c.moveToFirst()) {
            do {
                NoteImage img = new NoteImage();
                img.setId(c.getLong(c.getColumnIndexOrThrow(COLUMN_IMAGE_ID)));
                img.setNoteId(c.getLong(c.getColumnIndexOrThrow(COLUMN_NOTE_ID)));
                img.setImagePath(c.getString(c.getColumnIndexOrThrow(COLUMN_IMG_PATH)));
                img.setLatitude(c.getDouble(c.getColumnIndexOrThrow(COLUMN_IMG_LAT)));
                img.setLongitude(c.getDouble(c.getColumnIndexOrThrow(COLUMN_IMG_LNG)));
                img.setDateCreated(c.getLong(c.getColumnIndexOrThrow(COLUMN_IMG_DATE_CREATED)));
                images.add(img);
            } while (c.moveToNext());
        }
        c.close();
        return images;
    }

    
    public void deleteNoteImages(long noteId) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NOTE_IMAGES, COLUMN_NOTE_ID + "=?",
                new String[]{String.valueOf(noteId)});
    }

    

    public long insertNote(Note note) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = buildNoteValues(note);
        v.put(COLUMN_DATE_CREATED, note.getDateCreated());
        long id = db.insert(TABLE_NOTES, null, v);
        return id;
    }

    public int updateNote(Note note) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = buildNoteValues(note);
        int rows = db.update(TABLE_NOTES, v, COLUMN_ID + "=?",
                new String[]{String.valueOf(note.getId())});
        return rows;
    }

    public void deleteNote(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NOTES, COLUMN_ID + "=?", new String[]{String.valueOf(id)});
    }

    
    public void updateExtractedText(long noteId, String text) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put(COLUMN_EXTRACTED_TEXT, text);
        v.put(COLUMN_DATE_MODIFIED, System.currentTimeMillis());
        db.update(TABLE_NOTES, v, COLUMN_ID + "=?", new String[]{String.valueOf(noteId)});
    }

    public List<Note> getAllNotes(long userId) {
        return queryNotes("SELECT * FROM " + TABLE_NOTES
                + " WHERE " + COLUMN_USER_ID + "=?"
                + " ORDER BY " + COLUMN_DATE_MODIFIED + " DESC",
                new String[]{String.valueOf(userId)});
    }

    
    public List<Note> getRecentNotes(long userId, int limit) {
        return queryNotes("SELECT * FROM " + TABLE_NOTES
                + " WHERE " + COLUMN_USER_ID + "=?"
                + " ORDER BY " + COLUMN_DATE_MODIFIED + " DESC"
                + " LIMIT " + limit,
                new String[]{String.valueOf(userId)});
    }

    
    public List<String> getFolders(long userId) {
        List<String> folders = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT DISTINCT LOWER(" + COLUMN_FOLDER + ") FROM " + TABLE_NOTES
                        + " WHERE " + COLUMN_USER_ID + "=?"
                        + " ORDER BY LOWER(" + COLUMN_FOLDER + ") ASC",
                new String[]{String.valueOf(userId)});
        if (c.moveToFirst()) {
            do { folders.add(c.getString(0)); } while (c.moveToNext());
        }
        c.close();
        return folders;
    }

    
    public List<Note> getNotesByFolder(String folder, long userId) {
        return queryNotes("SELECT * FROM " + TABLE_NOTES
                + " WHERE LOWER(" + COLUMN_FOLDER + ")=LOWER(?) AND " + COLUMN_USER_ID + "=?"
                + " ORDER BY " + COLUMN_DATE_MODIFIED + " DESC",
                new String[]{folder, String.valueOf(userId)});
    }

    public Note getNoteById(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.query(TABLE_NOTES, null,
                COLUMN_ID + "=?", new String[]{String.valueOf(id)},
                null, null, null, null);
        Note note = null;
        if (c != null && c.moveToFirst()) { note = cursorToNote(c); c.close(); }
        return note;
    }

    public List<Note> searchNotes(String keyword, long userId) {
        String p = "%" + keyword + "%";
        return queryNotes("SELECT * FROM " + TABLE_NOTES
                + " WHERE " + COLUMN_USER_ID + "=? AND ("
                + COLUMN_TITLE + " LIKE ? OR "
                + COLUMN_SUBJECT + " LIKE ? OR "
                + COLUMN_TOPIC + " LIKE ? OR "
                + COLUMN_EXTRACTED_TEXT + " LIKE ? OR "
                + COLUMN_FOLDER + " LIKE ?)"
                + " ORDER BY " + COLUMN_DATE_MODIFIED + " DESC",
                new String[]{String.valueOf(userId), p, p, p, p, p});
    }

    public List<Note> getNotesBySubject(String subject, long userId) {
        return queryNotes("SELECT * FROM " + TABLE_NOTES
                + " WHERE " + COLUMN_SUBJECT + "=? AND " + COLUMN_USER_ID + "=?"
                + " ORDER BY " + COLUMN_DATE_MODIFIED + " DESC",
                new String[]{subject, String.valueOf(userId)});
    }

    public List<Note> getNotesByTopic(String topic, long userId) {
        return queryNotes("SELECT * FROM " + TABLE_NOTES
                + " WHERE " + COLUMN_TOPIC + "=? AND " + COLUMN_USER_ID + "=?"
                + " ORDER BY " + COLUMN_DATE_MODIFIED + " DESC",
                new String[]{topic, String.valueOf(userId)});
    }

    

    private ContentValues buildNoteValues(Note note) {
        ContentValues v = new ContentValues();
        v.put(COLUMN_TITLE,          note.getTitle());
        v.put(COLUMN_SUBJECT,        note.getSubject());
        v.put(COLUMN_TOPIC,          note.getTopic());
        v.put(COLUMN_IMAGE_PATH,     note.getImagePath());
        v.put(COLUMN_EXTRACTED_TEXT, note.getExtractedText());
        v.put(COLUMN_LATITUDE,       note.getLatitude());
        v.put(COLUMN_LONGITUDE,      note.getLongitude());
        v.put(COLUMN_FOLDER,         note.getFolder());
        v.put(COLUMN_USER_ID,        note.getUserId());
        v.put(COLUMN_DATE_MODIFIED,  System.currentTimeMillis());
        return v;
    }

    private List<Note> queryNotes(String sql, String[] args) {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(sql, args);
        if (c.moveToFirst()) {
            do { notes.add(cursorToNote(c)); } while (c.moveToNext());
        }
        c.close();
        return notes;
    }

    private Note cursorToNote(Cursor c) {
        Note note = new Note();
        note.setId(c.getLong(c.getColumnIndexOrThrow(COLUMN_ID)));
        note.setTitle(c.getString(c.getColumnIndexOrThrow(COLUMN_TITLE)));
        note.setSubject(c.getString(c.getColumnIndexOrThrow(COLUMN_SUBJECT)));
        note.setTopic(c.getString(c.getColumnIndexOrThrow(COLUMN_TOPIC)));
        note.setImagePath(c.getString(c.getColumnIndexOrThrow(COLUMN_IMAGE_PATH)));
        note.setExtractedText(c.getString(c.getColumnIndexOrThrow(COLUMN_EXTRACTED_TEXT)));
        int latIdx = c.getColumnIndex(COLUMN_LATITUDE);
        int lngIdx = c.getColumnIndex(COLUMN_LONGITUDE);
        int fldrIdx = c.getColumnIndex(COLUMN_FOLDER);
        int uidIdx = c.getColumnIndex(COLUMN_USER_ID);
        if (latIdx  >= 0) note.setLatitude(c.getDouble(latIdx));
        if (lngIdx  >= 0) note.setLongitude(c.getDouble(lngIdx));
        if (fldrIdx >= 0) note.setFolder(c.getString(fldrIdx));
        if (uidIdx  >= 0) note.setUserId(c.getLong(uidIdx));
        note.setDateCreated(c.getLong(c.getColumnIndexOrThrow(COLUMN_DATE_CREATED)));
        note.setDateModified(c.getLong(c.getColumnIndexOrThrow(COLUMN_DATE_MODIFIED)));
        return note;
    }
}
