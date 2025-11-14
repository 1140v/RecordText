package com.example.recordtext.model;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.recordtext.model.dao.DBHelper;

/**
 * 数据库帮助类，包装DBHelper以保持向后兼容性
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "DatabaseHelper";
    private DBHelper dbHelper;

    public DatabaseHelper(Context context) {
        super(context, DBHelper.DATABASE_NAME, null, DBHelper.DATABASE_VERSION);
        dbHelper = new DBHelper(context);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        Log.d(TAG, "创建数据库表 - 委托给DBHelper");
        dbHelper.onCreate(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "升级数据库 - 委托给DBHelper");
        dbHelper.onUpgrade(db, oldVersion, newVersion);
    }
    
    @Override
    public SQLiteDatabase getWritableDatabase() {
        return dbHelper.getWritableDatabase();
    }
    
    @Override
    public SQLiteDatabase getReadableDatabase() {
        return dbHelper.getReadableDatabase();
    }
    
    /**
     * 移除图片大小限制
     */
    public void removeImageSizeLimit() {
        dbHelper.removeImageSizeLimit(getWritableDatabase());
    }
}