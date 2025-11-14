package com.example.recordtext;

import com.example.recordtext.model.DatabaseHelper;
import com.example.recordtext.model.Note;
import com.example.recordtext.model.dao.NoteDao;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.recordtext.controller.BaseActivity;
import com.example.recordtext.receiver.AlarmReceiver;
import com.example.recordtext.service.NotificationService;
import com.example.recordtext.view.CategoriesFragment;
import com.example.recordtext.view.NotesFragment;
import com.example.recordtext.view.SettingsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import androidx.core.app.NotificationCompat;
import android.app.AlarmManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;

import android.content.SharedPreferences;
import java.util.List;

/**
 * 主界面
 */
public class MainActivity extends BaseActivity {

    private static final String TAG = "MainActivity";
    private BottomNavigationView bottomNavigationView;
    private View statusBarBackground;
    private View constraintLayout;
    private NotesFragment notesFragment;
    private CategoriesFragment categoriesFragment;
    private SettingsFragment settingsFragment;
    private PowerManager.WakeLock wakeLock;
    private DatabaseHelper dbHelper;
    private NoteDao noteDao;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            setContentView(R.layout.activity_main);
            
            // 初始化控件
            initViews();
            
            // 初始化数据库
            dbHelper = new DatabaseHelper(this);
            noteDao = new NoteDao(this);
            
            // 初始化Fragment
            initFragments();
            
            // 设置底部导航
            setupBottomNavigation();
            
            // 设置状态栏背景
            setupStatusBar();
            
            // 加载默认Fragment（笔记列表）
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, notesFragment)
                    .commit();
            
            // 检查并请求权限
            checkPermissions();
            
            // 检查应用是否是首次运行，如果是则忽略过期闹钟
            checkFirstRun();
        } catch (Exception e) {
            Log.e(TAG, "onCreate失败: " + e.getMessage(), e);
            Toast.makeText(this, "初始化失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
    }
    
    /**
     * 设置状态栏背景和内容区域
     */
    private void setupStatusBar() {
        Log.d(TAG, "设置状态栏背景");
        ViewCompat.setOnApplyWindowInsetsListener(getWindow().getDecorView(), (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            Log.d(TAG, "状态栏高度: " + statusBarHeight);
            
            // 设置状态栏背景高度
            if (statusBarBackground != null) {
                ViewGroup.LayoutParams params = statusBarBackground.getLayoutParams();
                params.height = statusBarHeight;
                statusBarBackground.setLayoutParams(params);
                Log.d(TAG, "已设置状态栏背景高度");
            }
            
            // 增加主内容区域的顶部内边距，为顶部工具栏腾出空间
            if (constraintLayout != null) {
                int paddingLeft = constraintLayout.getPaddingLeft();
                int paddingRight = constraintLayout.getPaddingRight();
                int paddingBottom = constraintLayout.getPaddingBottom();
                constraintLayout.setPadding(paddingLeft, statusBarHeight, paddingRight, paddingBottom);
                Log.d(TAG, "已设置内容区域内边距");
            }
            
            return insets;
        });
    }
    
    /**
     * 初始化视图组件
     */
    private void initViews() {
        bottomNavigationView = findViewById(R.id.bottomNavigation);
        statusBarBackground = findViewById(R.id.status_bar_background);
        constraintLayout = findViewById(R.id.main_constraint_layout);
        
        // 设置排序按钮点击事件
        View btnSort = findViewById(R.id.btnSort);
        btnSort.setOnClickListener(v -> {
            // 如果当前显示的是笔记列表，则调用其排序方法
            Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            if (currentFragment instanceof NotesFragment) {
                ((NotesFragment) currentFragment).showSortOptionsDialog();
            }
        });
        
        // 更新标题文本
        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("记事本");
        
        Log.d(TAG, "视图组件初始化完成");
    }
    
    /**
     * 初始化Fragment
     */
    private void initFragments() {
        notesFragment = new NotesFragment();
        categoriesFragment = new CategoriesFragment();
        settingsFragment = new SettingsFragment();
    }
    
    /**
     * 设置底部导航
     */
    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                Fragment selectedFragment = null;
                int itemId = item.getItemId();

                if (itemId == R.id.nav_notes) {
                    selectedFragment = notesFragment;
                } else if (itemId == R.id.nav_categories) {
                    selectedFragment = categoriesFragment;
                } else if (itemId == R.id.nav_settings) {
                    selectedFragment = settingsFragment;
                }

                if (selectedFragment != null) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, selectedFragment)
                            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                            .commit();
                    return true;
                }
                return false;
            }
        });
    }
    
    /**
     * 检查权限
     */
    private void checkPermissions() {
        // 请求通知权限
        requestNotificationPermission();
        
        // 请求电池优化豁免
        requestIgnoreBatteryOptimization();
        
        // 获取唤醒锁
        acquireWakeLock();
    }
    
    /**
     * 请求通知权限
     */
    private void requestNotificationPermission() {
        // 仅在Android 13及以上版本需要动态请求通知权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // 检查是否已有权限
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) 
                    != PackageManager.PERMISSION_GRANTED) {
                // 请求权限
                ActivityCompat.requestPermissions(this, 
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 
                        100);
                Log.d(TAG, "请求通知权限");
            } else {
                Log.d(TAG, "已有通知权限");
            }
        }
        
        // 检查是否有精确闹钟权限（Android 12及以上）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                try {
                    // 打开请求精确闹钟权限的系统设置页面
                    Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    Log.d(TAG, "请求精确闹钟权限");
                } catch (Exception e) {
                    Log.e(TAG, "打开精确闹钟权限设置页面失败: " + e.getMessage());
                }
            } else {
                Log.d(TAG, "已有精确闹钟权限");
            }
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            // 处理通知权限请求结果
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "通知权限获取成功");
                // 权限获取成功后重启服务
                startReminderService();
            } else {
                Log.d(TAG, "通知权限被拒绝");
                Toast.makeText(this, "通知权限被拒绝，您将无法收到提醒", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    /**
     * 启动提醒服务
     */
    public void startReminderService() {
        try {
            // 检查用户是否想要启用提醒
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            boolean enableReminders = prefs.getBoolean("enable_reminders", true);
            
            if (!enableReminders) {
                Log.d(TAG, "用户已禁用提醒功能，不启动提醒服务");
                return;
            }
            
            Intent serviceIntent = new Intent(this, NotificationService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
            Log.d(TAG, "启动提醒服务");
        } catch (Exception e) {
            Log.e(TAG, "启动提醒服务失败: " + e.getMessage(), e);
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        
        // 检查通知渠道是否已创建
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            
            // 检查提醒通知渠道是否存在
            if (notificationManager.getNotificationChannel("reminder") == null) {
                Log.d(TAG, "创建提醒通知渠道");
                testNotification();
            }
        }
    }
    
    private void testNotification() {
        try {
            // 创建通知渠道（Android 8.0+）
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                
                // 创建提醒通知渠道
                NotificationChannel reminderChannel = new NotificationChannel(
                        "reminder", 
                        "提醒通知", 
                        NotificationManager.IMPORTANCE_HIGH);
                reminderChannel.setDescription("用于显示笔记提醒的通知");
                reminderChannel.enableLights(true);
                reminderChannel.enableVibration(true);
                reminderChannel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
                
                // 设置声音
                Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                AudioAttributes audioAttributes = new AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .build();
                reminderChannel.setSound(defaultSoundUri, audioAttributes);
                
                notificationManager.createNotificationChannel(reminderChannel);
                Log.d(TAG, "创建提醒通知渠道成功");
                
                // 创建普通通知渠道
                NotificationChannel normalChannel = new NotificationChannel(
                        "normal", 
                        "普通通知", 
                        NotificationManager.IMPORTANCE_DEFAULT);
                normalChannel.setDescription("用于显示普通通知");
                normalChannel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
                
                notificationManager.createNotificationChannel(normalChannel);
                Log.d(TAG, "创建普通通知渠道成功");
                
                // 创建服务通知渠道
                NotificationChannel serviceChannel = new NotificationChannel(
                        "service", 
                        "服务通知", 
                        NotificationManager.IMPORTANCE_LOW);
                serviceChannel.setDescription("用于显示服务运行的通知");
                serviceChannel.setSound(null, null);
                serviceChannel.setLockscreenVisibility(NotificationCompat.VISIBILITY_SECRET);
                
                notificationManager.createNotificationChannel(serviceChannel);
                Log.d(TAG, "创建服务通知渠道成功");
            }
        } catch (Exception e) {
            Log.e(TAG, "创建通知渠道失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 请求忽略电池优化
     */
    private void requestIgnoreBatteryOptimization() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
                String packageName = getPackageName();
                if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse("package:" + packageName));
                    startActivity(intent);
                    Log.d(TAG, "请求忽略电池优化");
                } else {
                    Log.d(TAG, "已忽略电池优化");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "请求忽略电池优化失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 获取唤醒锁
     */
    private void acquireWakeLock() {
        try {
            if (wakeLock == null) {
                PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
                wakeLock = powerManager.newWakeLock(
                        PowerManager.PARTIAL_WAKE_LOCK,
                        "RecordText:WakeLock");
                
                if (!wakeLock.isHeld()) {
                    wakeLock.acquire();
                    Log.d(TAG, "获取唤醒锁成功");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "获取唤醒锁失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 检查应用是否首次运行
     */
    private void checkFirstRun() {
        try {
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            boolean isFirstRun = prefs.getBoolean("is_first_run", true);
            
            if (isFirstRun) {
                // 首次运行，取消所有过期闹钟
                cancelExpiredAlarms();
                
                // 更新首次运行标志
                prefs.edit().putBoolean("is_first_run", false).apply();
                Log.d(TAG, "应用首次运行");
            }
        } catch (Exception e) {
            Log.e(TAG, "检查首次运行失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 取消过期的闹钟提醒
     */
    private void cancelExpiredAlarms() {
        try {
            // 获取所有带有提醒的笔记
            List<Note> reminderNotes = noteDao.getNotesWithReminders();
            
            long currentTime = System.currentTimeMillis();
            int cancelCount = 0;
            
            for (Note note : reminderNotes) {
                if (note.getReminderTime() < currentTime) {
                    // 如果提醒时间已过期，更新笔记取消提醒
                    note.setReminder(false);
                    note.setReminderTime(0);
                    noteDao.updateNote(note);
                    cancelCount++;
                }
            }
            
            Log.d(TAG, "已取消 " + cancelCount + " 个过期提醒");
        } catch (Exception e) {
            Log.e(TAG, "取消过期提醒失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 清除所有闹钟提醒
     * 在特殊情况下使用，如用户禁用提醒或测试
     */
    public void clearAllAlarms() {
        try {
            // 获取所有带有提醒的笔记
            List<Note> reminderNotes = noteDao.getNotesWithReminders();
            
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) {
                Log.e(TAG, "无法获取AlarmManager服务");
                return;
            }
            
            int cancelCount = 0;
            
            for (Note note : reminderNotes) {
                try {
                    // 为每个提醒创建相同的PendingIntent并取消
                    Intent intent = new Intent(this, AlarmReceiver.class);
                    intent.setAction("com.example.recordtext.ALARM_ACTION");
                    intent.putExtra("NOTE_ID", note.getId());
                    
                    PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            this,
                            (int) note.getId(),
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );
                    
                    // 取消闹钟
                    alarmManager.cancel(pendingIntent);
                    
                    // 取消提醒标志
                    note.setReminder(false);
                    note.setReminderTime(0);
                    noteDao.updateNote(note);
                    
                    cancelCount++;
                } catch (Exception e) {
                    Log.e(TAG, "取消提醒失败: ID=" + note.getId() + ", 错误: " + e.getMessage());
                }
            }
            
            // 发送广播重置所有闹钟状态
            sendBroadcast(new Intent("com.example.recordtext.RESET_ALARM_STATE"));
            
            Log.d(TAG, "已清除 " + cancelCount + " 个提醒");
            Toast.makeText(this, "已清除 " + cancelCount + " 个提醒", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "清除所有提醒失败: " + e.getMessage(), e);
        }
    }
}