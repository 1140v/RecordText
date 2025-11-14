package com.example.recordtext.model.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.recordtext.model.User;

/**
 * 用户数据访问对象
 */
public class UserDao {
    private static final String TAG = "UserDao";
    private DBHelper dbHelper;
    private SQLiteDatabase db;

    public UserDao(Context context) {
        dbHelper = new DBHelper(context);
    }

    /**
     * 用户注册
     * @param user 用户对象
     * @return 注册结果，返回用户ID，失败返回-1
     */
    public long register(User user) {
        long id = -1;
        try {
            Log.d(TAG, "开始注册用户: " + user.getUsername());
            
            // 检查用户名是否已存在
            if (isUsernameExists(user.getUsername())) {
                Log.d(TAG, "用户名已存在: " + user.getUsername());
                return -1;
            }
            
            db = dbHelper.getWritableDatabase();
            
            ContentValues values = new ContentValues();
            values.put(DBHelper.COLUMN_USER_USERNAME, user.getUsername());
            values.put(DBHelper.COLUMN_USER_PASSWORD, user.getPassword());
            values.put(DBHelper.COLUMN_USER_EMAIL, user.getEmail());
            values.put(DBHelper.COLUMN_USER_AVATAR, user.getAvatar());
            
            // 添加头像路径
            if (user.getAvatarPath() != null) {
                values.put(DBHelper.COLUMN_USER_AVATAR_PATH, user.getAvatarPath());
                Log.d(TAG, "用户注册时设置头像路径: " + user.getAvatarPath());
            }
            
            // 添加头像数据
            if (user.getAvatarData() != null) {
                values.put(DBHelper.COLUMN_USER_AVATAR_DATA, user.getAvatarData());
                Log.d(TAG, "用户注册时设置头像数据，大小: " + user.getAvatarData().length + " 字节");
            }
            
            values.put(DBHelper.COLUMN_USER_CREATED_TIME, System.currentTimeMillis());
            
            Log.d(TAG, "准备插入数据库: " + values.toString());
            id = db.insert(DBHelper.TABLE_USER, null, values);
            Log.d(TAG, "插入结果ID: " + id);
        } catch (Exception e) {
            Log.e(TAG, "注册过程中出现异常: " + e.getMessage(), e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return id;
    }

    /**
     * 用户登录
     * @param username 用户名
     * @param password 密码
     * @return 登录成功返回用户对象，失败返回null
     */
    public User login(String username, String password) {
        User user = null;
        try {
            Log.d(TAG, "尝试登录用户: " + username);
            db = dbHelper.getReadableDatabase();
            
            String selection = DBHelper.COLUMN_USER_USERNAME + " = ? AND " + 
                    DBHelper.COLUMN_USER_PASSWORD + " = ?";
            String[] selectionArgs = {username, password};
            
            Cursor cursor = db.query(DBHelper.TABLE_USER, null, 
                    selection, selectionArgs, null, null, null);
            
            if (cursor != null && cursor.moveToFirst()) {
                user = cursorToUser(cursor);
                Log.d(TAG, "登录成功，用户ID: " + user.getId());
            } else {
                Log.d(TAG, "登录失败，用户名或密码错误");
            }
            
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "登录过程中出现异常: " + e.getMessage(), e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return user;
    }

    /**
     * 检查用户名是否已存在
     * @param username 用户名
     * @return 是否存在
     */
    public boolean isUsernameExists(String username) {
        boolean exists = false;
        try {
            Log.d(TAG, "检查用户名是否存在: " + username);
            db = dbHelper.getReadableDatabase();
            
            String selection = DBHelper.COLUMN_USER_USERNAME + " = ?";
            String[] selectionArgs = {username};
            
            Cursor cursor = db.query(DBHelper.TABLE_USER, null, 
                    selection, selectionArgs, null, null, null);
            
            exists = cursor != null && cursor.getCount() > 0;
            Log.d(TAG, "用户名存在结果: " + exists);
            
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "检查用户名过程中出现异常: " + e.getMessage(), e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return exists;
    }

    /**
     * 根据ID获取用户
     * @param userId 用户ID
     * @return 用户对象
     */
    public User getUserById(long userId) {
        db = dbHelper.getReadableDatabase();
        
        String selection = DBHelper.COLUMN_USER_ID + " = ?";
        String[] selectionArgs = {String.valueOf(userId)};
        
        Cursor cursor = db.query(DBHelper.TABLE_USER, null, 
                selection, selectionArgs, null, null, null);
        
        User user = null;
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor);
        }
        
        cursor.close();
        db.close();
        
        return user;
    }

    /**
     * 更新用户信息
     * @param user 用户对象
     * @return 更新结果
     */
    public boolean updateUser(User user) {
        db = dbHelper.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        // 不更新用户名和密码
        values.put(DBHelper.COLUMN_USER_EMAIL, user.getEmail());
        values.put(DBHelper.COLUMN_USER_AVATAR, user.getAvatar());
        values.put(DBHelper.COLUMN_USER_AVATAR_PATH, user.getAvatarPath());
        
        // 更新头像数据
        if (user.getAvatarData() != null) {
            values.put(DBHelper.COLUMN_USER_AVATAR_DATA, user.getAvatarData());
            Log.d(TAG, "更新用户头像数据，大小: " + user.getAvatarData().length + " 字节");
        }
        
        Log.d(TAG, "更新用户信息: ID=" + user.getId() + ", 邮箱=" + user.getEmail() 
            + ", 头像=" + user.getAvatar() + ", 头像路径=" + user.getAvatarPath());
        
        int result = db.update(DBHelper.TABLE_USER, values, 
                DBHelper.COLUMN_USER_ID + " = ?", 
                new String[]{String.valueOf(user.getId())});
        
        Log.d(TAG, "更新用户结果: " + (result > 0 ? "成功" : "失败"));
        
        db.close();
        return result > 0;
    }

    /**
     * 修改密码
     * @param userId 用户ID
     * @param newPassword 新密码
     * @return 修改结果
     */
    public boolean changePassword(long userId, String newPassword) {
        db = dbHelper.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(DBHelper.COLUMN_USER_PASSWORD, newPassword);
        
        int result = db.update(DBHelper.TABLE_USER, values, 
                DBHelper.COLUMN_USER_ID + " = ?", 
                new String[]{String.valueOf(userId)});
        
        db.close();
        return result > 0;
    }
    
    /**
     * 将Cursor转换为User对象
     * @param cursor 数据库游标
     * @return User对象
     */
    private User cursorToUser(Cursor cursor) {
        User user = new User();
        
        int idIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_ID);
        int usernameIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_USERNAME);
        int passwordIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_PASSWORD);
        int emailIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_EMAIL);
        int avatarIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_AVATAR);
        int avatarPathIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_AVATAR_PATH);
        int avatarDataIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_AVATAR_DATA);
        int createdTimeIndex = cursor.getColumnIndex(DBHelper.COLUMN_USER_CREATED_TIME);
        
        if (idIndex != -1) user.setId(cursor.getLong(idIndex));
        if (usernameIndex != -1) user.setUsername(cursor.getString(usernameIndex));
        if (passwordIndex != -1) user.setPassword(cursor.getString(passwordIndex));
        if (emailIndex != -1) user.setEmail(cursor.getString(emailIndex));
        if (avatarIndex != -1) user.setAvatar(cursor.getString(avatarIndex));
        if (avatarPathIndex != -1) {
            String path = cursor.getString(avatarPathIndex);
            if (path != null && !path.isEmpty()) {
                user.setAvatarPath(path);
                Log.d(TAG, "从数据库读取到头像路径: " + path);
            }
        }
        if (avatarDataIndex != -1) {
            byte[] avatarData = cursor.getBlob(avatarDataIndex);
            if (avatarData != null && avatarData.length > 0) {
                user.setAvatarData(avatarData);
                Log.d(TAG, "从数据库读取到头像数据，大小: " + avatarData.length + " 字节");
            }
        }
        if (createdTimeIndex != -1) user.setCreatedTime(cursor.getLong(createdTimeIndex));
        
        return user;
    }
} 