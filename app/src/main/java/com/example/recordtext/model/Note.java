package com.example.recordtext.model;

import java.io.Serializable;
import java.util.Date;

/**
 * 笔记实体类
 */
public class Note implements Serializable {
    private long id;
    private String title;
    private String content;
    private Date createTime;
    private Date updateTime;
    private int categoryId;
    private boolean isReminder;
    private long reminderTime; // 改为long类型，存储毫秒时间戳
    private int priority; // 优先级 1-低, 2-中, 3-高
    private String imageUri; // 图片路径
    private byte[] imageData; // 图片数据，直接存储到数据库
    private String audioUri; // 语音路径
    private boolean isTodo; // 是否为待办事项
    private boolean completed; // 待办事项是否已完成

    public Note() {
        this.createTime = new Date();
        this.updateTime = new Date();
        this.priority = 1;
        this.reminderTime = 0;
        this.isTodo = false;
        this.completed = false;
    }

    public Note(String title, String content) {
        this();
        this.title = title;
        this.content = content;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public boolean isReminder() {
        return isReminder;
    }

    public void setReminder(boolean reminder) {
        isReminder = reminder;
    }

    public long getReminderTime() {
        return reminderTime;
    }

    public void setReminderTime(long reminderTime) {
        this.reminderTime = reminderTime;
        this.isReminder = reminderTime > 0;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public String getImageUri() {
        return imageUri;
    }

    public void setImageUri(String imageUri) {
        this.imageUri = imageUri;
    }
    
    public byte[] getImageData() {
        return imageData;
    }
    
    public void setImageData(byte[] imageData) {
        this.imageData = imageData;
    }
    
    public boolean hasImageData() {
        return imageData != null && imageData.length > 0;
    }

    public String getAudioUri() {
        return audioUri;
    }

    public void setAudioUri(String audioUri) {
        this.audioUri = audioUri;
    }
    
    public boolean isTodo() {
        return isTodo;
    }
    
    public void setTodo(boolean todo) {
        isTodo = todo;
    }
    
    public boolean isCompleted() {
        return completed;
    }
    
    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
} 