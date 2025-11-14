package com.example.recordtext.controller;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.recordtext.R;
import com.google.android.material.color.MaterialColors;

/**
 * 基础Activity类，统一处理状态栏和Toolbar样式
 */
public abstract class BaseActivity extends AppCompatActivity {
    
    private static final String TAG = "BaseActivity";
    
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 在加载布局之前进行基础窗口设置
        setupWindowBeforeSetContent();
    }
    
    /**
     * 设置窗口，在setContentView之前调用
     */
    protected void setupWindowBeforeSetContent() {
        try {
            // 设置状态栏颜色为主题色
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                
                // 获取主题中定义的 colorPrimary
                int colorPrimary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary, Color.BLACK);
                getWindow().setStatusBarColor(colorPrimary);
                
                // 内容延伸到状态栏
                WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            }
            
            // 设置状态栏图标颜色（白色，适应深色背景）
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                View decorView = getWindow().getDecorView();
                if (decorView != null) {
                    int flags = decorView.getSystemUiVisibility();
                    // 清除LIGHT状态标志位，确保图标为白色（适应深色背景）
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    // 添加LAYOUT_STABLE和LAYOUT_FULLSCREEN标志，使内容能够绘制到状态栏下方
                    flags |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
                    decorView.setSystemUiVisibility(flags);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "设置窗口属性失败", e);
        }
    }
    
    /**
     * 设置Toolbar，在setContentView之后调用
     * @param toolbar Toolbar实例
     */
    protected void setupToolbar(Toolbar toolbar) {
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            // 获取主题中定义的 colorPrimary
            int colorPrimary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary, Color.BLACK);
            toolbar.setBackgroundColor(colorPrimary);
        }
    }
    
    /**
     * 设置返回按钮
     */
    protected void enableBackButton() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeAsUpIndicator(R.drawable.ic_back);
        }
    }
    
    /**
     * 设置标题
     * @param title 标题文本
     */
    protected void setToolbarTitle(String title) {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
        }
    }
} 