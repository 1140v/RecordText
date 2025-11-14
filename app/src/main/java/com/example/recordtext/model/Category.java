package com.example.recordtext.model;

import java.io.Serializable;

/**
 * 笔记分类实体类
 */
public class Category implements Serializable {
    private int id;
    private String name;
    private String color; // 分类颜色
    private int iconResId; // 图标资源ID

    public Category() {
    }

    public Category(String name, String color) {
        this.name = name;
        this.color = color;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public int getIconResId() {
        return iconResId;
    }

    public void setIconResId(int iconResId) {
        this.iconResId = iconResId;
    }
} 