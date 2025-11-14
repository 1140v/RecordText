package com.example.recordtext.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.recordtext.model.User;
import com.example.recordtext.model.dao.UserDao;

/**
 * 用户会话管理工具类
 */
public class UserSession {
    private static final String PREF_NAME = "UserSessionPref";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_EMAIL = "email";
    
    private SharedPreferences pref;
    private SharedPreferences.Editor editor;
    private Context context;
    
    private static UserSession instance;
    
    // 单例模式获取实例
    public static synchronized UserSession getInstance(Context context) {
        if (instance == null) {
            instance = new UserSession(context);
        }
        return instance;
    }
    
    private UserSession(Context context) {
        this.context = context;
        pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }
    
    /**
     * 创建登录会话
     * @param user 用户对象
     */
    public void createLoginSession(User user) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putLong(KEY_USER_ID, user.getId());
        editor.putString(KEY_USERNAME, user.getUsername());
        editor.putString(KEY_EMAIL, user.getEmail());
        editor.commit();
    }
    
    /**
     * 获取当前登录用户ID
     * @return 用户ID，如果未登录返回-1
     */
    public long getUserId() {
        return pref.getLong(KEY_USER_ID, -1);
    }
    
    /**
     * 获取当前登录用户名
     * @return 用户名
     */
    public String getUsername() {
        return pref.getString(KEY_USERNAME, "");
    }
    
    /**
     * 获取当前登录用户邮箱
     * @return 邮箱
     */
    public String getUserEmail() {
        return pref.getString(KEY_EMAIL, "");
    }
    
    /**
     * 检查用户是否已登录
     * @return 是否已登录
     */
    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    /**
     * 获取当前登录用户的完整信息
     * @return 用户对象，如果未登录返回null
     */
    public User getUserDetails() {
        if (!isLoggedIn()) {
            return null;
        }
        
        long userId = getUserId();
        if (userId <= 0) {
            return null;
        }
        
        // 从数据库中获取完整的用户信息
        UserDao userDao = new UserDao(context);
        return userDao.getUserById(userId);
    }
    
    /**
     * 退出登录
     */
    public void logout() {
        editor.clear();
        editor.commit();
    }
} 