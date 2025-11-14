package com.example.recordtext.controller;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.cardview.widget.CardView;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.recordtext.MainActivity;
import com.example.recordtext.R;
import com.example.recordtext.model.User;
import com.example.recordtext.model.dao.UserDao;
import com.example.recordtext.util.UserSession;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * 注册活动
 */
public class RegisterActivity extends BaseActivity {

    private static final String TAG = "RegisterActivity";
    private TextInputLayout username_layout, email_layout, password_layout, confirm_password_layout;
    private TextInputEditText username_input, email_input, password_input, confirm_password_input;
    private Button btnRegister;
    private TextView tvLogin, tvChooseAvatar;
    private ImageView btnBack, ivAvatar;
    private CardView cardAvatar;
    private UserDao userDao;
    private UserSession userSession;
    private Uri selectedImageUri;
    private File avatarFile;
    private ActivityResultLauncher<Intent> pickImageLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        
        // 初始化控件
        initViews();
        
        // 初始化DAO和UserSession
        userDao = new UserDao(this);
        userSession = UserSession.getInstance(getApplicationContext());

        // 注册图片选择结果处理器
        pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    handleSelectedImage(result.getData().getData());
                }
            }
        );

        // 设置返回按钮点击事件
        btnBack.setOnClickListener(v -> {
            Log.d(TAG, "返回按钮点击");
            finish();
        });

        // 设置头像选择点击事件
        cardAvatar.setOnClickListener(v -> showImagePickerDialog());
        ivAvatar.setOnClickListener(v -> showImagePickerDialog());
        tvChooseAvatar.setOnClickListener(v -> showImagePickerDialog());

        // 设置注册按钮点击事件
        btnRegister.setOnClickListener(v -> {
            Log.d(TAG, "注册按钮点击");
            // 验证输入
            if (validateInput()) {
                // 执行注册
                register();
            }
        });

        // 设置登录文本点击事件
        tvLogin.setOnClickListener(v -> {
            Log.d(TAG, "登录文本点击");
            finish();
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
        Log.d(TAG, "初始化视图控件");
        username_layout = findViewById(R.id.username_layout);
        email_layout = findViewById(R.id.email_layout);
        password_layout = findViewById(R.id.password_layout);
        confirm_password_layout = findViewById(R.id.confirm_password_layout);
        username_input = findViewById(R.id.username_input);
        email_input = findViewById(R.id.email_input);
        password_input = findViewById(R.id.password_input);
        confirm_password_input = findViewById(R.id.confirm_password_input);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);
        btnBack = findViewById(R.id.btnBack);
        cardAvatar = findViewById(R.id.cardAvatar);
        ivAvatar = findViewById(R.id.ivAvatar);
        tvChooseAvatar = findViewById(R.id.tvChooseAvatar);
    }

    /**
     * 验证输入
     * @return 是否验证通过
     */
    private boolean validateInput() {
        Log.d(TAG, "验证输入开始");
        boolean isValid = true;

        // 验证用户名
        String username = username_input.getText().toString().trim();
        if (username.isEmpty()) {
            username_layout.setError("请输入用户名");
            isValid = false;
            Log.d(TAG, "用户名为空");
        } else {
            // 检查用户名是否已存在
            if (userDao.isUsernameExists(username)) {
                username_layout.setError("该用户名已被注册");
                isValid = false;
                Log.d(TAG, "用户名已存在: " + username);
            } else {
                username_layout.setError(null);
            }
        }

        // 验证邮箱
        String email = email_input.getText().toString().trim();
        if (email.isEmpty()) {
            email_layout.setError("请输入邮箱");
            isValid = false;
            Log.d(TAG, "邮箱为空");
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            email_layout.setError("请输入有效的邮箱地址");
            isValid = false;
            Log.d(TAG, "邮箱格式无效: " + email);
        } else {
            email_layout.setError(null);
        }

        // 验证密码
        String password = password_input.getText().toString().trim();
        if (password.isEmpty()) {
            password_layout.setError("请输入密码");
            isValid = false;
            Log.d(TAG, "密码为空");
        } else if (password.length() < 6) {
            password_layout.setError("密码长度至少为6位");
            isValid = false;
            Log.d(TAG, "密码长度不足");
        } else {
            password_layout.setError(null);
        }

        // 验证确认密码
        String confirmPassword = confirm_password_input.getText().toString().trim();
        if (confirmPassword.isEmpty()) {
            confirm_password_layout.setError("请确认密码");
            isValid = false;
            Log.d(TAG, "确认密码为空");
        } else if (!confirmPassword.equals(password)) {
            confirm_password_layout.setError("两次输入的密码不一致");
            isValid = false;
            Log.d(TAG, "密码不一致");
        } else {
            confirm_password_layout.setError(null);
        }

        Log.d(TAG, "验证输入结果: " + isValid);
        return isValid;
    }

    /**
     * 执行注册
     */
    private void register() {
        Log.d(TAG, "执行注册");
        String username = username_input.getText().toString().trim();
        String email = email_input.getText().toString().trim();
        String password = password_input.getText().toString().trim();

        // 创建用户对象
        User user = new User(username, password, email);
        Log.d(TAG, "准备注册用户: " + username + ", 邮箱: " + email);
        
        // 设置头像路径
        if (avatarFile != null && avatarFile.exists()) {
            user.setAvatarPath(avatarFile.getAbsolutePath());
            Log.d(TAG, "设置用户头像路径: " + avatarFile.getAbsolutePath());
            
            // 转换并设置头像数据
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImageUri);
                ByteArrayOutputStream stream = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
                byte[] byteArray = stream.toByteArray();
                user.setAvatarData(byteArray);
                Log.d(TAG, "设置用户头像数据，大小: " + byteArray.length + " 字节");
            } catch (Exception e) {
                Log.e(TAG, "转换头像数据失败: " + e.getMessage(), e);
            }
        }

        try {
            // 调用DAO进行注册
            long userId = userDao.register(user);
            Log.d(TAG, "注册结果ID: " + userId);

            if (userId > 0) {
                // 注册成功，创建登录会话
                user.setId(userId);
                userSession.createLoginSession(user);
                
                // 跳转到主页面
                Toast.makeText(this, "注册成功", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "注册成功，跳转到MainActivity");
                gotoMainActivity();
            } else {
                // 注册失败
                Toast.makeText(this, "注册失败，请稍后再试", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "注册失败，userId <= 0");
            }
        } catch (Exception e) {
            Log.e(TAG, "注册过程中出现异常: " + e.getMessage(), e);
            Toast.makeText(this, "注册出错: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 跳转到主页面
     */
    private void gotoMainActivity() {
        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
        // 清除返回栈，防止用户按返回键返回到注册页面
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * 显示图片选择对话框
     */
    private void showImagePickerDialog() {
        Log.d(TAG, "打开图片选择对话框");
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        pickImageLauncher.launch(intent);
    }
    
    /**
     * 处理选择的图片
     */
    private void handleSelectedImage(Uri imageUri) {
        try {
            Log.d(TAG, "处理选择的图片: " + imageUri);
            selectedImageUri = imageUri;
            
            // 先显示选择的图片
            ivAvatar.setImageURI(imageUri);
            
            // 将图片保存到应用私有目录
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
            if (bitmap == null) {
                Log.e(TAG, "无法获取图片Bitmap");
                Toast.makeText(this, "无法获取图片", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 创建临时文件，等用户注册后再正式保存
            avatarFile = new File(getFilesDir(), "temp_avatar.jpg");
            Log.d(TAG, "保存头像到临时文件: " + avatarFile.getAbsolutePath());
            
            try (FileOutputStream out = new FileOutputStream(avatarFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
                Log.d(TAG, "头像临时保存成功");
            }
            
        } catch (IOException e) {
            Log.e(TAG, "保存头像失败: " + e.getMessage(), e);
            Toast.makeText(this, "保存头像失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "处理头像过程中出现未知错误: " + e.getMessage(), e);
            Toast.makeText(this, "更新头像失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
} 