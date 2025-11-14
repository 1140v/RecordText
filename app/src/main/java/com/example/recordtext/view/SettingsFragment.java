package com.example.recordtext.view;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.recordtext.MainActivity;
import com.example.recordtext.R;
import com.example.recordtext.controller.LoginActivity;
import com.example.recordtext.model.User;
import com.example.recordtext.model.dao.UserDao;
import com.example.recordtext.util.UserSession;
import com.example.recordtext.model.Note;
import com.example.recordtext.receiver.AlarmReceiver;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * 设置Fragment
 */
public class SettingsFragment extends Fragment {

    private static final String TAG = "SettingsFragment";
    private static final String PREF_THEME = "app_theme";
    private static final String PREF_ENABLE_THEME_SWITCH = "enable_theme_switch";
    private TextView tvUsername, tvEmail;
    private ImageView ivAvatar;
    private View layoutAvatar, layoutUsername, layoutEmail;
    private View itemChangePassword, itemAbout, itemLogout;

    private UserSession userSession;
    private UserDao userDao;
    private User currentUser;
    private View rootView;
    private SharedPreferences prefs;
    private ActivityResultLauncher<Intent> pickImageLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = requireActivity().getSharedPreferences("app_settings", Context.MODE_PRIVATE);
        
        // 注册图片选择结果处理器
        pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    handleSelectedImage(result.getData().getData());
                }
            }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_settings, container, false);
        
        // 初始化控件
        initViews();
        
        // 初始化UserSession和UserDao
        userSession = UserSession.getInstance(getContext());
        userDao = new UserDao(getContext());
        
        // 加载用户信息
        loadUserInfo();
        
        // 设置点击事件
        setupClickListeners();
        
        // 处理状态栏内边距
        applyWindowInsets();
        
        return rootView;
    }

    private void initViews() {
        tvUsername = rootView.findViewById(R.id.tv_username);
        tvEmail = rootView.findViewById(R.id.tv_email);
        ivAvatar = rootView.findViewById(R.id.iv_avatar);
        layoutAvatar = rootView.findViewById(R.id.layout_avatar);
        layoutUsername = rootView.findViewById(R.id.layout_username);
        layoutEmail = rootView.findViewById(R.id.layout_email);
        itemChangePassword = rootView.findViewById(R.id.item_change_password);
        itemAbout = rootView.findViewById(R.id.item_about);
        itemLogout = rootView.findViewById(R.id.item_logout);
    }

    private void setupClickListeners() {
        layoutAvatar.setOnClickListener(v -> showImagePickerDialog());
        layoutUsername.setOnClickListener(v -> showEditUsernameDialog());
        layoutEmail.setOnClickListener(v -> showEditEmailDialog());
        itemChangePassword.setOnClickListener(v -> showChangePasswordDialog());
        itemAbout.setOnClickListener(v -> showAboutDialog());
        itemLogout.setOnClickListener(v -> confirmLogout());
    }

    /**
     * 处理状态栏内边距
     */
    private void applyWindowInsets() {
        Log.d(TAG, "应用窗口内边距");
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            Log.d(TAG, "状态栏高度: " + statusBarHeight);
            
            // 设置内边距，避免内容被状态栏遮挡
            int paddingLeft = rootView.getPaddingLeft();
            int paddingRight = rootView.getPaddingRight();
            int paddingBottom = rootView.getPaddingBottom();
            rootView.setPadding(paddingLeft, statusBarHeight, paddingRight, paddingBottom);
            
            return insets;
        });
    }

    /**
     * 加载用户信息
     */
    private void loadUserInfo() {
        // 获取当前用户信息
        currentUser = userSession.getUserDetails();
        
        if (currentUser != null) {
            tvUsername.setText(currentUser.getUsername());
            tvEmail.setText(currentUser.getEmail());
            
            // 加载用户头像
            try {
                // 优先检查是否有头像数据
                if (currentUser.getAvatarData() != null && currentUser.getAvatarData().length > 0) {
                    Log.d(TAG, "从数据库加载头像数据，大小: " + currentUser.getAvatarData().length + " 字节");
                    Glide.with(this)
                        .load(currentUser.getAvatarData())
                        .skipMemoryCache(true)
                        .diskCacheStrategy(DiskCacheStrategy.NONE)
                        .placeholder(R.drawable.default_avatar)
                        .error(R.drawable.default_avatar)
                        .into(ivAvatar);
                }
                // 如果没有头像数据但有路径，则从文件加载
                else if (currentUser.getAvatarPath() != null && !currentUser.getAvatarPath().isEmpty()) {
                    File avatarFile = new File(currentUser.getAvatarPath());
                    if (avatarFile.exists()) {
                        Log.d(TAG, "从路径加载头像: " + avatarFile.getAbsolutePath());
                        Glide.with(this)
                            .load(avatarFile)
                            .skipMemoryCache(true)
                            .diskCacheStrategy(DiskCacheStrategy.NONE)
                            .placeholder(R.drawable.default_avatar)
                            .error(R.drawable.default_avatar)
                            .into(ivAvatar);
                    } else {
                        Log.w(TAG, "头像文件不存在: " + currentUser.getAvatarPath());
                        loadDefaultAvatar();
                    }
                } else {
                    Log.d(TAG, "用户没有设置头像，使用默认头像");
                    loadDefaultAvatar();
                }
            } catch (Exception e) {
                Log.e(TAG, "加载头像时出错: " + e.getMessage(), e);
                loadDefaultAvatar();
            }
        } else {
            Log.w(TAG, "当前用户为空，无法加载用户信息");
            tvUsername.setText(R.string.not_logged_in);
            tvEmail.setText("");
            loadDefaultAvatar();
        }
    }

    private void loadDefaultAvatar() {
        Glide.with(this)
            .load(R.drawable.default_avatar)
            .into(ivAvatar);
    }

    /**
     * 显示图片选择对话框
     */
    private void showImagePickerDialog() {
        String[] options = {"从相册选择", "取消"};
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("更换头像");
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                // 打开相册
                Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                pickImageLauncher.launch(intent);
            }
        });
        builder.show();
    }

    /**
     * 处理选择的图片
     */
    private void handleSelectedImage(Uri imageUri) {
        try {
            Log.d(TAG, "处理选择的图片: " + imageUri);
            // 将图片保存到应用私有目录
            Bitmap bitmap = MediaStore.Images.Media.getBitmap(requireActivity().getContentResolver(), imageUri);
            if (bitmap == null) {
                Log.e(TAG, "无法获取图片Bitmap");
                Toast.makeText(getContext(), "无法获取图片", Toast.LENGTH_SHORT).show();
                return;
            }

            // 确保用户ID有效
            if (currentUser == null || currentUser.getId() <= 0) {
                Log.e(TAG, "用户ID无效: " + (currentUser == null ? "null" : currentUser.getId()));
                Toast.makeText(getContext(), "用户信息不完整，无法更新头像", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 生成唯一的头像文件名（添加时间戳）
            String fileName = "avatar_" + currentUser.getId() + "_" + System.currentTimeMillis() + ".jpg";
            File avatarFile = new File(requireContext().getFilesDir(), fileName);
            Log.d(TAG, "保存头像到文件: " + avatarFile.getAbsolutePath());
            
            try (FileOutputStream out = new FileOutputStream(avatarFile)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
                Log.d(TAG, "图片压缩并保存成功");
            }
            
            // 更新用户头像路径
            currentUser.setAvatarPath(avatarFile.getAbsolutePath());
            Log.d(TAG, "设置用户头像路径: " + currentUser.getAvatarPath());
            
            // 将图片转换为字节数组并保存到用户对象
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
            byte[] byteArray = stream.toByteArray();
            currentUser.setAvatarData(byteArray);
            Log.d(TAG, "设置用户头像数据，大小: " + byteArray.length + " 字节");
            
            if (userDao.updateUser(currentUser)) {
                // 清理Glide缓存
                Glide.get(requireContext()).clearMemory();
                new Thread(() -> {
                    Glide.get(requireContext()).clearDiskCache();
                }).start();
                
                // 更新头像显示，不使用内存缓存
                Log.d(TAG, "用户信息更新成功，刷新头像显示");
                Glide.with(this)
                    .load(avatarFile)
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(ivAvatar);
                Toast.makeText(getContext(), "头像更新成功", Toast.LENGTH_SHORT).show();
            } else {
                Log.e(TAG, "更新用户信息失败");
                Toast.makeText(getContext(), "头像更新失败", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Log.e(TAG, "保存头像失败: " + e.getMessage(), e);
            Toast.makeText(getContext(), "保存头像失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "处理头像过程中出现未知错误: " + e.getMessage(), e);
            Toast.makeText(getContext(), "更新头像失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 显示编辑用户名对话框
     */
    private void showEditUsernameDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_edit_text, null);
        EditText etUsername = dialogView.findViewById(R.id.et_input);
        etUsername.setHint("输入新用户名");
        etUsername.setText(currentUser.getUsername());
        
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("修改用户名");
        builder.setView(dialogView);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String newUsername = etUsername.getText().toString().trim();
            if (newUsername.isEmpty()) {
                Toast.makeText(getContext(), "用户名不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            
            currentUser.setUsername(newUsername);
            if (userDao.updateUser(currentUser)) {
                tvUsername.setText(newUsername);
                Toast.makeText(getContext(), "用户名修改成功", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "用户名修改失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示编辑邮箱对话框
     */
    private void showEditEmailDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_edit_text, null);
        EditText etEmail = dialogView.findViewById(R.id.et_input);
        etEmail.setHint("输入新邮箱");
        etEmail.setText(currentUser.getEmail());
        
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("修改邮箱");
        builder.setView(dialogView);
        builder.setPositiveButton("保存", (dialog, which) -> {
            String newEmail = etEmail.getText().toString().trim();
            if (newEmail.isEmpty()) {
                Toast.makeText(getContext(), "邮箱不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            
            currentUser.setEmail(newEmail);
            if (userDao.updateUser(currentUser)) {
                tvEmail.setText(newEmail);
                Toast.makeText(getContext(), "邮箱修改成功", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "邮箱修改失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示修改密码对话框
     */
    private void showChangePasswordDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_change_password, null);
        EditText etCurrentPassword = dialogView.findViewById(R.id.et_current_password);
        EditText etNewPassword = dialogView.findViewById(R.id.et_new_password);
        EditText etConfirmPassword = dialogView.findViewById(R.id.et_confirm_password);
        
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("修改密码");
        builder.setView(dialogView);
        builder.setPositiveButton("确定", (dialog, which) -> {
            String currentPassword = etCurrentPassword.getText().toString().trim();
            String newPassword = etNewPassword.getText().toString().trim();
            String confirmPassword = etConfirmPassword.getText().toString().trim();
            
            // 验证输入
            if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                Toast.makeText(getContext(), "所有字段都必须填写", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (!newPassword.equals(confirmPassword)) {
                Toast.makeText(getContext(), "两次输入的新密码不一致", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (newPassword.length() < 6) {
                Toast.makeText(getContext(), "新密码长度至少为6位", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 验证当前密码
            if (!currentUser.getPassword().equals(currentPassword)) {
                Toast.makeText(getContext(), "当前密码不正确", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 更新密码
            boolean result = userDao.changePassword(currentUser.getId(), newPassword);
            if (result) {
                Toast.makeText(getContext(), "密码修改成功", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(getContext(), "密码修改失败", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示关于对话框
     */
    private void showAboutDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("关于");
        builder.setMessage("记事本 v1.0\n\n一个简单易用的记事本应用，帮助您记录生活中的点滴。");
        builder.setPositiveButton("确定", null);
        builder.show();
    }

    /**
     * 确认退出登录
     */
    private void confirmLogout() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("退出登录");
        builder.setMessage("确定要退出登录吗？");
        builder.setPositiveButton("确定", (dialog, which) -> {
            // 清除会话
            userSession.logout();
            
            // 跳转到登录界面
            Intent intent = new Intent(getContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            getActivity().finish();
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }
} 