package com.example.recordtext.model.dao;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

/**
 * 数据库帮助类
 */
public class DBHelper extends SQLiteOpenHelper {
    private static final String TAG = "DBHelper";
    
    // 数据库名称和版本
    public static final String DATABASE_NAME = "recordtext.db";
    public static final int DATABASE_VERSION = 5; // 版本号为5

    // 表名
    public static final String TABLE_USER = "users";
    public static final String TABLE_NOTE = "notes";
    public static final String TABLE_CATEGORY = "categories";

    // 用户表字段
    public static final String COLUMN_USER_ID = "id";
    public static final String COLUMN_USER_USERNAME = "username";
    public static final String COLUMN_USER_PASSWORD = "password";
    public static final String COLUMN_USER_EMAIL = "email";
    public static final String COLUMN_USER_AVATAR = "avatar";
    public static final String COLUMN_USER_AVATAR_PATH = "avatar_path"; // 新增头像路径字段
    public static final String COLUMN_USER_AVATAR_DATA = "avatar_data"; // 新增头像数据字段
    public static final String COLUMN_USER_CREATED_TIME = "created_time";

    // 笔记表字段
    public static final String COLUMN_NOTE_ID = "id";
    public static final String COLUMN_NOTE_TITLE = "title";
    public static final String COLUMN_NOTE_CONTENT = "content";
    public static final String COLUMN_NOTE_CREATE_TIME = "create_time";
    public static final String COLUMN_NOTE_UPDATE_TIME = "update_time";
    public static final String COLUMN_NOTE_CATEGORY_ID = "category_id";
    public static final String COLUMN_NOTE_IS_REMINDER = "is_reminder";
    public static final String COLUMN_NOTE_REMINDER_TIME = "reminder_time";
    public static final String COLUMN_NOTE_PRIORITY = "priority";
    public static final String COLUMN_NOTE_IMAGE_URI = "image_uri";
    public static final String COLUMN_NOTE_IMAGE_DATA = "image_data"; // 新增图片数据字段
    public static final String COLUMN_NOTE_AUDIO_URI = "audio_uri";
    public static final String COLUMN_NOTE_USER_ID = "user_id";
    public static final String COLUMN_NOTE_IS_TODO = "is_todo";
    public static final String COLUMN_NOTE_COMPLETED = "completed";

    // 分类表字段
    public static final String COLUMN_CATEGORY_ID = "id";
    public static final String COLUMN_CATEGORY_NAME = "name";
    public static final String COLUMN_CATEGORY_COLOR = "color";
    public static final String COLUMN_CATEGORY_ICON = "icon";
    public static final String COLUMN_CATEGORY_USER_ID = "user_id";

    // 用户表创建SQL
    private static final String SQL_CREATE_USER_TABLE =
            "CREATE TABLE " + TABLE_USER + " (" +
                    COLUMN_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_USER_USERNAME + " TEXT NOT NULL UNIQUE, " +
                    COLUMN_USER_PASSWORD + " TEXT NOT NULL, " +
                    COLUMN_USER_EMAIL + " TEXT, " +
                    COLUMN_USER_AVATAR + " TEXT, " +
                    COLUMN_USER_AVATAR_PATH + " TEXT, " +
                    COLUMN_USER_AVATAR_DATA + " BLOB, " +
                    COLUMN_USER_CREATED_TIME + " INTEGER NOT NULL)";

    // 笔记表创建SQL
    private static final String SQL_CREATE_NOTE_TABLE =
            "CREATE TABLE " + TABLE_NOTE + " (" +
                    COLUMN_NOTE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_NOTE_TITLE + " TEXT, " +
                    COLUMN_NOTE_CONTENT + " TEXT, " +
                    COLUMN_NOTE_CREATE_TIME + " INTEGER, " +
                    COLUMN_NOTE_UPDATE_TIME + " INTEGER, " +
                    COLUMN_NOTE_CATEGORY_ID + " INTEGER, " +
                    COLUMN_NOTE_IS_REMINDER + " INTEGER DEFAULT 0, " +
                    COLUMN_NOTE_REMINDER_TIME + " INTEGER, " +
                    COLUMN_NOTE_PRIORITY + " INTEGER DEFAULT 1, " +
                    COLUMN_NOTE_IMAGE_URI + " TEXT, " +
                    COLUMN_NOTE_IMAGE_DATA + " BLOB, " + // 添加BLOB类型字段
                    COLUMN_NOTE_AUDIO_URI + " TEXT, " +
                    COLUMN_NOTE_USER_ID + " INTEGER, " +
                    COLUMN_NOTE_IS_TODO + " INTEGER DEFAULT 0, " +
                    COLUMN_NOTE_COMPLETED + " INTEGER DEFAULT 0, " +
                    "FOREIGN KEY(" + COLUMN_NOTE_CATEGORY_ID + ") REFERENCES " + TABLE_CATEGORY + "(" + COLUMN_CATEGORY_ID + "), " +
                    "FOREIGN KEY(" + COLUMN_NOTE_USER_ID + ") REFERENCES " + TABLE_USER + "(" + COLUMN_USER_ID + "))";

    // 分类表创建SQL
    private static final String SQL_CREATE_CATEGORY_TABLE =
            "CREATE TABLE " + TABLE_CATEGORY + " (" +
                    COLUMN_CATEGORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_CATEGORY_NAME + " TEXT NOT NULL, " +
                    COLUMN_CATEGORY_COLOR + " TEXT, " +
                    COLUMN_CATEGORY_ICON + " INTEGER, " +
                    COLUMN_CATEGORY_USER_ID + " INTEGER, " +
                    "FOREIGN KEY(" + COLUMN_CATEGORY_USER_ID + ") REFERENCES " + TABLE_USER + "(" + COLUMN_USER_ID + "))";

    // 初始分类数据
    private static final String SQL_INSERT_DEFAULT_CATEGORIES =
            "INSERT INTO " + TABLE_CATEGORY + " (" + COLUMN_CATEGORY_NAME + ", " + COLUMN_CATEGORY_COLOR + ") VALUES " +
                    "('工作', '#FFA500'), " +
                    "('学习', '#4CAF50'), " +
                    "('生活', '#2196F3'), " +
                    "('重要', '#F44336')";

    private static final String SQL_INSERT_DEFAULT_USER =
            "INSERT INTO " + TABLE_USER + " (" + 
                    COLUMN_USER_USERNAME + ", " + 
                    COLUMN_USER_PASSWORD + ", " + 
                    COLUMN_USER_EMAIL + ", " + 
                    COLUMN_USER_CREATED_TIME + ") VALUES " +
                    "('admin', 'admin123', 'admin@example.com', " + System.currentTimeMillis() + ")";
                    
    // 数据库升级 - 添加新列
    private static final String SQL_ALTER_TABLE_ADD_IS_TODO = 
            "ALTER TABLE " + TABLE_NOTE + " ADD COLUMN " + COLUMN_NOTE_IS_TODO + " INTEGER DEFAULT 0";
            
    private static final String SQL_ALTER_TABLE_ADD_COMPLETED = 
            "ALTER TABLE " + TABLE_NOTE + " ADD COLUMN " + COLUMN_NOTE_COMPLETED + " INTEGER DEFAULT 0";

    // 添加图片数据字段的SQL
    private static final String SQL_ALTER_TABLE_ADD_IMAGE_DATA = 
            "ALTER TABLE " + TABLE_NOTE + " ADD COLUMN " + COLUMN_NOTE_IMAGE_DATA + " BLOB";

    // 添加用户头像路径字段的SQL
    private static final String SQL_ALTER_TABLE_ADD_USER_AVATAR_PATH = 
            "ALTER TABLE " + TABLE_USER + " ADD COLUMN " + COLUMN_USER_AVATAR_PATH + " TEXT";

    // 添加用户头像数据字段的SQL
    private static final String SQL_ALTER_TABLE_ADD_USER_AVATAR_DATA = 
            "ALTER TABLE " + TABLE_USER + " ADD COLUMN " + COLUMN_USER_AVATAR_DATA + " BLOB";

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 创建表
        db.execSQL(SQL_CREATE_USER_TABLE);
        db.execSQL(SQL_CREATE_CATEGORY_TABLE);
        db.execSQL(SQL_CREATE_NOTE_TABLE);
        
        // 插入初始数据
        db.execSQL(SQL_INSERT_DEFAULT_USER);
        db.execSQL(SQL_INSERT_DEFAULT_CATEGORIES);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "数据库升级: " + oldVersion + " -> " + newVersion);
        
        if (oldVersion < 2) {
            // 添加待办事项相关字段
            try {
                db.execSQL(SQL_ALTER_TABLE_ADD_IS_TODO);
                db.execSQL(SQL_ALTER_TABLE_ADD_COMPLETED);
                Log.d(TAG, "已添加待办事项字段");
            } catch (Exception e) {
                Log.e(TAG, "添加待办事项字段失败", e);
            }
        }
        
        if (oldVersion < 3) {
            // 添加图片数据字段
            try {
                db.execSQL(SQL_ALTER_TABLE_ADD_IMAGE_DATA);
                Log.d(TAG, "已添加图片数据字段");
            } catch (Exception e) {
                Log.e(TAG, "添加图片数据字段失败", e);
            }
        }
        
        if (oldVersion < 4) {
            // 添加用户头像路径字段
            try {
                db.execSQL(SQL_ALTER_TABLE_ADD_USER_AVATAR_PATH);
                Log.d(TAG, "已添加用户头像路径字段");
            } catch (Exception e) {
                Log.e(TAG, "添加用户头像路径字段失败", e);
            }
        }
        
        if (oldVersion < 5) {
            // 添加用户头像数据字段
            try {
                db.execSQL(SQL_ALTER_TABLE_ADD_USER_AVATAR_DATA);
                Log.d(TAG, "已添加用户头像数据字段");
            } catch (Exception e) {
                Log.e(TAG, "添加用户头像数据字段失败", e);
            }
        }
    }

    // 增加一个配置方法，移除SQLite对BLOB大小的限制
    public void removeImageSizeLimit(SQLiteDatabase db) {
        if (db != null && db.isOpen()) {
            // 移除默认的大小限制
            db.execSQL("PRAGMA max_page_count = 2147483646;"); // 设置最大页数
            db.execSQL("PRAGMA page_size = 65536;"); // 增大页大小为64KB
            db.execSQL("PRAGMA journal_mode = WAL;"); // 使用WAL模式提高性能
            Log.d(TAG, "已移除SQLite图片大小限制");
        }
    }
} 