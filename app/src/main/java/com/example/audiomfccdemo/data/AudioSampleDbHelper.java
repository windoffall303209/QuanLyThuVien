package com.example.audiomfccdemo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.audiomfccdemo.dsp.AudioConfig;
import com.example.audiomfccdemo.dsp.FeatureMatrix;
import com.example.audiomfccdemo.dsp.FeatureSerializer;

import java.util.ArrayList;
import java.util.List;

public final class AudioSampleDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "audio_feature_demo.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE = "audio_samples";

    public AudioSampleDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL UNIQUE," +
                "group_name TEXT NOT NULL," +
                "created_at INTEGER NOT NULL," +
                "duration_ms INTEGER NOT NULL," +
                "frames INTEGER NOT NULL," +
                "dims INTEGER NOT NULL," +
                "feature_version INTEGER NOT NULL," +
                "feature_blob BLOB NOT NULL" +
                ")");
        db.execSQL("CREATE INDEX idx_audio_samples_group ON " + TABLE + "(group_name)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public long insertOrReplace(String name, int durationMs, FeatureMatrix matrix) {
        String normalizedName = NameUtils.normalizeName(name);
        String groupName = NameUtils.groupFromName(normalizedName);
        ContentValues values = new ContentValues();
        values.put("name", normalizedName);
        values.put("group_name", groupName);
        values.put("created_at", System.currentTimeMillis());
        values.put("duration_ms", durationMs);
        values.put("frames", matrix.frames);
        values.put("dims", matrix.dims);
        values.put("feature_version", AudioConfig.FEATURE_VERSION);
        values.put("feature_blob", FeatureSerializer.toBytes(matrix));
        return getWritableDatabase().insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<AudioSample> getAllSamples() {
        ArrayList<AudioSample> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(TABLE, null, null, null, null, null, "name ASC")) {
            while (cursor.moveToNext()) {
                out.add(readSample(cursor));
            }
        }
        return out;
    }

    public int countSamples() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE, null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public void deleteAll() {
        getWritableDatabase().delete(TABLE, null, null);
    }

    private static AudioSample readSample(Cursor c) {
        long id = c.getLong(c.getColumnIndexOrThrow("id"));
        String name = c.getString(c.getColumnIndexOrThrow("name"));
        String groupName = c.getString(c.getColumnIndexOrThrow("group_name"));
        long createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        int durationMs = c.getInt(c.getColumnIndexOrThrow("duration_ms"));
        int frames = c.getInt(c.getColumnIndexOrThrow("frames"));
        int dims = c.getInt(c.getColumnIndexOrThrow("dims"));
        int featureVersion = c.getInt(c.getColumnIndexOrThrow("feature_version"));
        byte[] blob = c.getBlob(c.getColumnIndexOrThrow("feature_blob"));
        FeatureMatrix matrix = FeatureSerializer.fromBytes(blob, frames, dims);
        return new AudioSample(id, name, groupName, createdAt, durationMs, frames, dims, featureVersion, matrix);
    }
}
