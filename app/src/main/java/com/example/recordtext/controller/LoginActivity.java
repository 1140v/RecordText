package com.example.recordtext.controller;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.recordtext.MainActivity;
import com.example.recordtext.R;
import com.example.recordtext.model.User;
import com.example.recordtext.model.dao.UserDao;
import com.example.recordtext.util.UserSession;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * 登录活动
 */
public class LoginActivity extends BaseActivity {

    private static final String TAG = "LoginActivity";
    private TextInputLayout username_layout, password_layout;
    private TextInputEditText username_input, password_input;
    private Button btnLogin;
    private TextView tvRegister;
    private UserDao userDao;
    private UserSession userSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // 初始化控件
        initViews();
        
        // 初始化DAO和UserSession
        userDao = new UserDao(this);
        userSession = UserSession.getInstance(getApplicationContext());
        
        // 检查是否已登录
        if (userSession.isLoggedIn()) {
            gotoMainActivity();
            return;
        }

        // 设置登录按钮点击事件
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 验证输入
                if (validateInput()) {
                    // 执行登录
                    login();
                }
            }
        });

        // 设置注册文本点击事件
        tvRegister.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 跳转到注册页面
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            }
        });
        
        // 为根视图设置内边距处理，以避免状态栏重叠
        applyWindowInsets();
    }
    
    /**
     * 为根视图设置内边距
     */
    private void applyWindowInsets() {
        try {
            View rootView = findViewById(android.R.id.content);
            if (rootView != null) {
                ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
                    int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                    v.setPadding(0, 0, 0, 0); // 移除内边距，因为我们已经在布局中设置了合适的内边距
                    return insets;
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "设置窗口内边距失败", e);
        }
    }

    /**
     * 初始化控件
     */
    private void initViews() {
        username_layout = findViewById(R.id.username_layout);
        password_layout = findViewById(R.id.password_layout);
        username_input = findViewById(R.id.username_input);
        password_input = findViewById(R.id.password_input);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);
    }

    /**
     * 验证输入
     * @return 是否验证通过
     */
    private boolean validateInput() {
        boolean isValid = true;

        // 验证用户名
        String username = username_input.getText().toString().trim();
        if (username.isEmpty()) {
            username_layout.setError("请输入用户名");
            isValid = false;
        } else {
            username_layout.setError(null);
        }

        // 验证密码
        String password = password_input.getText().toString().trim();
        if (password.isEmpty()) {
            password_layout.setError("请输入密码");
            isValid = false;
        } else {
            password_layout.setError(null);
        }

        return isValid;
    }

    /**
     * 执行登录
     */
    private void login() {
        String username = username_input.getText().toString().trim();
        String password = password_input.getText().toString().trim();

        // 调用DAO进行登录
        User user = userDao.login(username, password);

        if (user != null) {
            // 创建登录会话
            userSession.createLoginSession(user);
            
            // 登录成功，跳转到主页面
            Toast.makeText(this, "登录成功", Toast.LENGTH_SHORT).show();
            gotoMainActivity();
        } else {
            // 登录失败
            Toast.makeText(this, "用户名或密码错误", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 跳转到主页面
     */
    private void gotoMainActivity() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        // 清除返回栈，防止用户按返回键返回到登录页面
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
} 