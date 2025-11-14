package com.example.recordtext.model.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import android.annotation.SuppressLint;

import com.example.recordtext.model.Note;
import com.example.recordtext.util.UserSession;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 笔记数据访问对象
 */
public class NoteDao {
    private static final String TAG = "NoteDao";
    private DBHelper dbHelper;
    private SQLiteDatabase db;
    
    private Context context;

    public NoteDao(Context context) {
        this.context = context;
        dbHelper = new DBHelper(context);
    }

    /**
     * 添加笔记
     * @param note 笔记对象
     * @return 新增笔记的ID
     */
    public long addNote(Note note) {
        long id = -1;
        try {
            db = dbHelper.getWritableDatabase();
            
            ContentValues values = new ContentValues();
            values.put(DBHelper.COLUMN_NOTE_TITLE, note.getTitle());
            values.put(DBHelper.COLUMN_NOTE_CONTENT, note.getContent());
            values.put(DBHelper.COLUMN_NOTE_CREATE_TIME, note.getCreateTime().getTime());
            values.put(DBHelper.COLUMN_NOTE_UPDATE_TIME, note.getUpdateTime().getTime());
            values.put(DBHelper.COLUMN_NOTE_CATEGORY_ID, note.getCategoryId());
            values.put(DBHelper.COLUMN_NOTE_IS_REMINDER, note.isReminder() ? 1 : 0);
            values.put(DBHelper.COLUMN_NOTE_REMINDER_TIME, note.getReminderTime());
            values.put(DBHelper.COLUMN_NOTE_PRIORITY, note.getPriority());
            values.put(DBHelper.COLUMN_NOTE_IMAGE_URI, note.getImageUri());
            values.put(DBHelper.COLUMN_NOTE_AUDIO_URI, note.getAudioUri());
            values.put(DBHelper.COLUMN_NOTE_IS_TODO, note.isTodo() ? 1 : 0);
            values.put(DBHelper.COLUMN_NOTE_COMPLETED, note.isCompleted() ? 1 : 0);
            
            // 添加图片数据的处理
            if (note.hasImageData()) {
                values.put(DBHelper.COLUMN_NOTE_IMAGE_DATA, note.getImageData());
            }
            
            // 获取当前用户ID
            long userId = getUserId();
            values.put(DBHelper.COLUMN_NOTE_USER_ID, userId);
            
            id = db.insert(DBHelper.TABLE_NOTE, null, values);
            Log.d(TAG, "添加笔记成功，ID: " + id);
        } catch (Exception e) {
            Log.e(TAG, "添加笔记失败", e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return id;
    }

    /**
     * 更新笔记
     * @param note 笔记对象
     * @return 更新结果
     */
    public boolean updateNote(Note note) {
        boolean result = false;
        try {
            db = dbHelper.getWritableDatabase();
            
            ContentValues values = new ContentValues();
            values.put(DBHelper.COLUMN_NOTE_TITLE, note.getTitle());
            values.put(DBHelper.COLUMN_NOTE_CONTENT, note.getContent());
            values.put(DBHelper.COLUMN_NOTE_UPDATE_TIME, new Date().getTime());
            values.put(DBHelper.COLUMN_NOTE_CATEGORY_ID, note.getCategoryId());
            values.put(DBHelper.COLUMN_NOTE_IS_REMINDER, note.isReminder() ? 1 : 0);
            values.put(DBHelper.COLUMN_NOTE_REMINDER_TIME, note.getReminderTime());
            values.put(DBHelper.COLUMN_NOTE_PRIORITY, note.getPriority());
            values.put(DBHelper.COLUMN_NOTE_IMAGE_URI, note.getImageUri());
            values.put(DBHelper.COLUMN_NOTE_AUDIO_URI, note.getAudioUri());
            values.put(DBHelper.COLUMN_NOTE_IS_TODO, note.isTodo() ? 1 : 0);
            values.put(DBHelper.COLUMN_NOTE_COMPLETED, note.isCompleted() ? 1 : 0);
            
            // 添加图片数据的处理
            if (note.hasImageData()) {
                values.put(DBHelper.COLUMN_NOTE_IMAGE_DATA, note.getImageData());
            } else {
                // 如果没有图片数据，将字段设为null
                values.putNull(DBHelper.COLUMN_NOTE_IMAGE_DATA);
            }
            
            int updateCount = db.update(DBHelper.TABLE_NOTE, values, 
                    DBHelper.COLUMN_NOTE_ID + " = ?", 
                    new String[]{String.valueOf(note.getId())});
            result = updateCount > 0;
            Log.d(TAG, "更新笔记结果: " + result);
        } catch (Exception e) {
            Log.e(TAG, "更新笔记失败", e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return result;
    }

    /**
     * 删除笔记
     * @param noteId 笔记ID
     * @return 删除结果
     */
    public boolean deleteNote(long noteId) {
        boolean result = false;
        try {
            db = dbHelper.getWritableDatabase();
            int deleteCount = db.delete(DBHelper.TABLE_NOTE, 
                    DBHelper.COLUMN_NOTE_ID + " = ?", 
                    new String[]{String.valueOf(noteId)});
            result = deleteCount > 0;
            Log.d(TAG, "删除笔记结果: " + result);
        } catch (Exception e) {
            Log.e(TAG, "删除笔记失败", e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        return result;
    }

    /**
     * 根据ID获取笔记
     * @param noteId 笔记ID
     * @return 笔记对象
     */
    public Note getNoteById(long noteId) {
        Note note = null;
        Cursor cursor = null;
        try {
            Log.d(TAG, "开始获取笔记，ID: " + noteId);
            db = dbHelper.getReadableDatabase();
            
            // 确保数据库已经打开
            if (db == null || !db.isOpen()) {
                Log.e(TAG, "数据库未打开");
                return null;
            }
            
            cursor = db.query(DBHelper.TABLE_NOTE, null, 
                    DBHelper.COLUMN_NOTE_ID + " = ?", 
                    new String[]{String.valueOf(noteId)}, 
                    null, null, null);
            
            // 检查cursor
            if (cursor == null) {
                Log.e(TAG, "查询结果为空");
                return null;
            }
            
            Log.d(TAG, "查询到记录数: " + cursor.getCount());
            
            if (cursor.moveToFirst()) {
                note = cursorToNote(cursor);
                Log.d(TAG, "成功获取笔记: " + note.getTitle());
            } else {
                Log.e(TAG, "未找到ID为 " + noteId + " 的笔记记录");
            }
        } catch (Exception e) {
            Log.e(TAG, "获取笔记失败: " + e.getMessage(), e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return note;
    }

    /**
     * 获取所有笔记
     * @return 笔记列表
     */
    public List<Note> getAllNotes() {
        List<Note> noteList = new ArrayList<>();
        
        try {
            db = dbHelper.getReadableDatabase();
            
            // 获取当前用户的ID
            long userId = getUserId();
            
            // 查询当前用户的笔记，按修改时间降序排列
            Cursor cursor = db.query(DBHelper.TABLE_NOTE, null, 
                    DBHelper.COLUMN_NOTE_USER_ID + " = ?", 
                    new String[]{String.valueOf(userId)}, 
                    null, null, 
                    DBHelper.COLUMN_NOTE_UPDATE_TIME + " DESC");
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    Note note = cursorToNote(cursor);
                    noteList.add(note);
                } while (cursor.moveToNext());
            }
            
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "获取所有笔记失败", e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return noteList;
    }

    /**
     * 根据分类ID获取笔记
     * @param categoryId 分类ID
     * @return 笔记列表
     */
    public List<Note> getNotesByCategory(int categoryId) {
        List<Note> noteList = new ArrayList<>();
        
        db = dbHelper.getReadableDatabase();
        
        Cursor cursor = db.query(DBHelper.TABLE_NOTE, null, 
                DBHelper.COLUMN_NOTE_CATEGORY_ID + " = ?", 
                new String[]{String.valueOf(categoryId)}, 
                null, null, 
                DBHelper.COLUMN_NOTE_UPDATE_TIME + " DESC");
        
        if (cursor.moveToFirst()) {
            do {
                Note note = cursorToNote(cursor);
                noteList.add(note);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        db.close();
        
        return noteList;
    }

    /**
     * 根据关键词搜索笔记
     * @param keyword 搜索关键词
     * @return 笔记列表
     */
    public List<Note> searchNotes(String keyword) {
        List<Note> noteList = new ArrayList<>();
        
        db = dbHelper.getReadableDatabase();
        
        String searchQuery = "%" + keyword + "%";
        String selection = DBHelper.COLUMN_NOTE_TITLE + " LIKE ? OR " + 
                DBHelper.COLUMN_NOTE_CONTENT + " LIKE ?";
        String[] selectionArgs = {searchQuery, searchQuery};
        
        Cursor cursor = db.query(DBHelper.TABLE_NOTE, null, 
                selection, selectionArgs, null, null, 
                DBHelper.COLUMN_NOTE_UPDATE_TIME + " DESC");
        
        if (cursor.moveToFirst()) {
            do {
                Note note = cursorToNote(cursor);
                noteList.add(note);
            } while (cursor.moveToNext());
        }
        
        cursor.close();
        db.close();
        
        return noteList;
    }
    
    /**
     * 获取待办事项列表
     * @return 待办事项列表
     */
    public List<Note> getTodoNotes() {
        List<Note> todoList = new ArrayList<>();
        
        try {
            db = dbHelper.getReadableDatabase();
            
            // 获取当前用户的ID
            long userId = getUserId();
            
            // 查询当前用户的待办事项，按优先级排序（高优先级在前）
            Cursor cursor = db.query(DBHelper.TABLE_NOTE, null, 
                    DBHelper.COLUMN_NOTE_USER_ID + " = ? AND " + 
                    DBHelper.COLUMN_NOTE_IS_TODO + " = 1", 
                    new String[]{String.valueOf(userId)}, 
                    null, null, 
                    DBHelper.COLUMN_NOTE_PRIORITY + " DESC, " + 
                    DBHelper.COLUMN_NOTE_UPDATE_TIME + " DESC");
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    Note note = cursorToNote(cursor);
                    todoList.add(note);
                } while (cursor.moveToNext());
            }
            
            if (cursor != null) {
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "获取待办事项失败", e);
        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return todoList;
    }

    /**
     * 获取当前用户ID
     * @return 用户ID
     */
    private long getUserId() {
        // 从UserSession获取当前用户ID
        UserSession userSession = UserSession.getInstance(context);
        if (userSession.isLoggedIn()) {
            return userSession.getUserId();
        }
        return 1; // 默认用户ID
    }
    
    /**
     * 将Cursor转换为Note对象
     * @param cursor 数据库游标
     * @return Note对象
     */
    @SuppressLint("Range")
    private Note cursorToNote(Cursor cursor) {
        Note note = new Note();
        
        try {
            int idIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_ID);
            int titleIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_TITLE);
            int contentIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_CONTENT);
            int createTimeIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_CREATE_TIME);
            int updateTimeIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_UPDATE_TIME);
            int categoryIdIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_CATEGORY_ID);
            int isReminderIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_IS_REMINDER);
            int reminderTimeIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_REMINDER_TIME);
            int priorityIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_PRIORITY);
            int imageUriIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_IMAGE_URI);
            int audioUriIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_AUDIO_URI);
            int isTodoIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_IS_TODO);
            int completedIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_COMPLETED);
            int imageDataIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_IMAGE_DATA);
            
            if (idIndex != -1) note.setId(cursor.getLong(idIndex));
            if (titleIndex != -1) note.setTitle(cursor.getString(titleIndex));
            if (contentIndex != -1) note.setContent(cursor.getString(contentIndex));
            
            if (createTimeIndex != -1) {
                long createTime = cursor.getLong(createTimeIndex);
                note.setCreateTime(new Date(createTime));
            }
            
            if (updateTimeIndex != -1) {
                long updateTime = cursor.getLong(updateTimeIndex);
                note.setUpdateTime(new Date(updateTime));
            }
            
            if (categoryIdIndex != -1) note.setCategoryId(cursor.getInt(categoryIdIndex));
            
            if (isReminderIndex != -1) {
                int isReminder = cursor.getInt(isReminderIndex);
                note.setReminder(isReminder == 1);
            }
            
            if (reminderTimeIndex != -1 && !cursor.isNull(reminderTimeIndex)) {
                long reminderTime = cursor.getLong(reminderTimeIndex);
                note.setReminderTime(reminderTime);
            }
            
            if (priorityIndex != -1) note.setPriority(cursor.getInt(priorityIndex));
            
            if (imageUriIndex != -1) note.setImageUri(cursor.getString(imageUriIndex));
            if (audioUriIndex != -1) note.setAudioUri(cursor.getString(audioUriIndex));
            
            // 读取图片数据
            if (imageDataIndex != -1 && !cursor.isNull(imageDataIndex)) {
                note.setImageData(cursor.getBlob(imageDataIndex));
            }
            
            if (isTodoIndex != -1) {
                int isTodo = cursor.getInt(isTodoIndex);
                note.setTodo(isTodo == 1);
            }
            
            if (completedIndex != -1) {
                int completed = cursor.getInt(completedIndex);
                note.setCompleted(completed == 1);
            }
        } catch (Exception e) {
            Log.e(TAG, "解析笔记数据失败: " + e.getMessage(), e);
        }
        
        return note;
    }

    /**
     * 获取所有设置了提醒的笔记
     * @return 设置了提醒的笔记列表
     */
    public List<Note> getNotesWithReminders() {
        List<Note> reminderNotes = new ArrayList<>();
        Cursor cursor = null;
        
        try {
            db = dbHelper.getReadableDatabase();
            
            // 获取当前用户的ID
            long userId = getUserId();
            
            // 查询当前用户设置了提醒的笔记
            String selection = DBHelper.COLUMN_NOTE_USER_ID + " = ? AND " 
                    + DBHelper.COLUMN_NOTE_IS_REMINDER + " = ? AND "
                    + DBHelper.COLUMN_NOTE_REMINDER_TIME + " > ?";
            
            String[] selectionArgs = new String[]{
                    String.valueOf(userId),
                    "1",  // 1表示提醒已启用
                    "0"   // 确保提醒时间大于0
            };
            
            cursor = db.query(
                    DBHelper.TABLE_NOTE,
                    null,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    DBHelper.COLUMN_NOTE_REMINDER_TIME + " ASC" // 按提醒时间升序排列
            );
            
            if (cursor != null && cursor.moveToFirst()) {
                do {
                    Note note = cursorToNote(cursor);
                    reminderNotes.add(note);
                } while (cursor.moveToNext());
            }
            
            Log.d(TAG, "获取到" + (reminderNotes.size()) + "个设置了提醒的笔记");
        } catch (Exception e) {
            Log.e(TAG, "获取提醒笔记失败: " + e.getMessage(), e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return reminderNotes;
    }

    /**
     * 通过标题查找笔记ID
     * @param title 笔记标题
     * @return 找到的笔记ID，如果未找到则返回-1
     */
    public long findNoteIdByTitle(String title) {
        long noteId = -1;
        Cursor cursor = null;
        try {
            Log.d(TAG, "尝试通过标题查找笔记: " + title);
            db = dbHelper.getReadableDatabase();
            
            if (db == null || !db.isOpen()) {
                Log.e(TAG, "数据库未打开");
                return -1;
            }
            
            // 模糊查询，查找标题包含输入标题的笔记
            String selection = DBHelper.COLUMN_NOTE_TITLE + " LIKE ?";
            String[] selectionArgs = new String[]{"%" + title + "%"};
            
            cursor = db.query(
                DBHelper.TABLE_NOTE, 
                new String[]{DBHelper.COLUMN_NOTE_ID}, 
                selection, 
                selectionArgs, 
                null, 
                null, 
                DBHelper.COLUMN_NOTE_UPDATE_TIME + " DESC",  // 按更新时间降序
                "1"  // 只取1条记录
            );
            
            if (cursor != null && cursor.moveToFirst()) {
                int idIndex = cursor.getColumnIndex(DBHelper.COLUMN_NOTE_ID);
                if (idIndex != -1) {
                    noteId = cursor.getLong(idIndex);
                    Log.d(TAG, "找到匹配标题的笔记: ID=" + noteId);
                }
            } else {
                Log.d(TAG, "未找到匹配标题的笔记");
            }
        } catch (Exception e) {
            Log.e(TAG, "通过标题查找笔记失败: " + e.getMessage(), e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
        
        return noteId;
    }
} 