package com.example.recordtext.model.dao;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.example.recordtext.model.Category;

import java.util.ArrayList;
import java.util.List;

/**
 * 笔记分类数据访问对象
 */
public class CategoryDao {
    private DBHelper dbHelper;
    private SQLiteDatabase db;
    private String TAG="分类";
    public CategoryDao(Context context) {
        dbHelper = new DBHelper(context);
    }

    /**
     * 添加分类
     * @param category 分类对象
     * @return 新增分类的ID
     */
    public long addCategory(Category category) {
        db = dbHelper.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(DBHelper.COLUMN_CATEGORY_NAME, category.getName());
        values.put(DBHelper.COLUMN_CATEGORY_COLOR, category.getColor());
        values.put(DBHelper.COLUMN_CATEGORY_ICON, category.getIconResId());
        
        // 添加用户ID，暂时使用默认值1，实际应从登录session获取
        values.put(DBHelper.COLUMN_CATEGORY_USER_ID, 1);
        
        long id = db.insert(DBHelper.TABLE_CATEGORY, null, values);
        db.close();
        
        return id;
    }

    /**
     * 更新分类
     * @param category 分类对象
     * @return 更新结果
     */
    public boolean updateCategory(Category category) {
        db = dbHelper.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(DBHelper.COLUMN_CATEGORY_NAME, category.getName());
        values.put(DBHelper.COLUMN_CATEGORY_COLOR, category.getColor());
        values.put(DBHelper.COLUMN_CATEGORY_ICON, category.getIconResId());
        
        int result = db.update(DBHelper.TABLE_CATEGORY, values, 
                DBHelper.COLUMN_CATEGORY_ID + " = ?", 
                new String[]{String.valueOf(category.getId())});
        db.close();
        
        return result > 0;
    }

    /**
     * 检查分类下是否有笔记
     * @param categoryId 分类ID
     * @return 是否有笔记
     */
    public boolean hasNotes(int categoryId) {
        boolean hasNotes = false;
        SQLiteDatabase db = null;
        Cursor cursor = null;
        
        try {
            db = dbHelper.getReadableDatabase();
            
            // 查询该分类下的笔记数量
            String query = "SELECT COUNT(*) FROM " + DBHelper.TABLE_NOTE + 
                    " WHERE " + DBHelper.COLUMN_NOTE_CATEGORY_ID + " = ?";
            cursor = db.rawQuery(query, new String[]{String.valueOf(categoryId)});
            
            if (cursor != null && cursor.moveToFirst()) {
                int count = cursor.getInt(0);
                hasNotes = count > 0;
                Log.d(TAG, "分类ID: " + categoryId + "下有 " + count + " 条笔记");
            }
        } catch (Exception e) {
            Log.e(TAG, "检查分类下是否有笔记时出错: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return hasNotes;
    }

    /**
     * 删除分类
     * @param categoryId 分类ID
     * @return 删除结果
     */
    public boolean deleteCategory(int categoryId) {
        // 检查分类下是否有笔记
        if (hasNotes(categoryId)) {
            Log.w(TAG, "分类ID: " + categoryId + "下有笔记，不能删除");
            return false;
        }
        
        db = dbHelper.getWritableDatabase();
        
        // 删除分类
        int result = db.delete(DBHelper.TABLE_CATEGORY, 
                DBHelper.COLUMN_CATEGORY_ID + " = ?", 
                new String[]{String.valueOf(categoryId)});
        
        db.close();
        return result > 0;
    }

    /**
     * 根据ID获取分类
     * @param categoryId 分类ID
     * @return 分类对象
     */
    @SuppressLint("Range")
    public Category getCategoryById(int categoryId) {
        Category category = null;
        SQLiteDatabase db = null;
        Cursor cursor = null;
        
        try {
            db = dbHelper.getReadableDatabase();
            cursor = db.query(
                    DBHelper.TABLE_CATEGORY,
                    null,
                    DBHelper.COLUMN_CATEGORY_ID + " = ?",
                    new String[] {String.valueOf(categoryId)},
                    null,
                    null,
                    null);
                    
            if (cursor != null && cursor.moveToFirst()) {
                category = new Category();
                category.setId(cursor.getInt(cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_ID)));
                category.setName(cursor.getString(cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_NAME)));
                category.setColor(cursor.getString(cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_COLOR)));
                
                int iconColumnIndex = cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_ICON);
                if (iconColumnIndex != -1 && !cursor.isNull(iconColumnIndex)) {
                    category.setIconResId(cursor.getInt(iconColumnIndex));
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "获取分类失败: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return category;
    }

    /**
     * 获取所有分类
     * @return 分类列表
     */
    public List<Category> getAllCategories() {
        List<Category> categoryList = new ArrayList<>();
        
        db = dbHelper.getReadableDatabase();
        
        Cursor cursor = db.query(DBHelper.TABLE_CATEGORY, null, 
                null, null, null, null, 
                DBHelper.COLUMN_CATEGORY_NAME + " ASC");
        
        if (cursor.moveToFirst()) {
            do {
                Category category = cursorToCategory(cursor);
                categoryList.add(category);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        db.close();
        
        return categoryList;
    }
    
    /**
     * 将Cursor转换为Category对象
     * @param cursor 数据库游标
     * @return Category对象
     */
    @SuppressLint("Range")
    private Category cursorToCategory(Cursor cursor) {
        Category category = new Category();
        
        category.setId(cursor.getInt(cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_ID)));
        category.setName(cursor.getString(cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_NAME)));
        category.setColor(cursor.getString(cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_COLOR)));
        category.setIconResId(cursor.getInt(cursor.getColumnIndex(DBHelper.COLUMN_CATEGORY_ICON)));
        
        return category;
    }
} 