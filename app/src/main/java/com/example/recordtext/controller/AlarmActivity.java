package com.example.recordtext.controller;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.res.AssetFileDescriptor;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.recordtext.R;
import com.example.recordtext.receiver.AlarmReceiver;
import com.example.recordtext.model.dao.NoteDao;
import com.example.recordtext.controller.EditNoteActivity;

import java.lang.reflect.Method;

/**
 * 闹钟样式的全屏提醒活动
 */
public class AlarmActivity extends AppCompatActivity {

    private static final String TAG = "AlarmActivity";
    private PowerManager.WakeLock wakeLock;
    private static final int PERMISSION_REQUEST_CODE = 123;
    private TextView tvTitle;
    private TextView tvContent;
    private Button btnView;
    private Button btnDismiss;
    private ImageView ivAlarmIcon;
    private CardView contentCard;
    private LinearLayout buttonContainer;
    private long noteId;
    
    private BroadcastReceiver closeReceiver;
    private Handler handler;
    private Runnable stopAlarmRunnable;
    private boolean alreadyDismissed = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            
            Log.d(TAG, "开始创建闹钟活动");
            
            // 确保在锁屏上显示，添加更多标志
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true);
                setTurnScreenOn(true);
                
                KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
                if (keyguardManager != null) {
                    keyguardManager.requestDismissKeyguard(this, null);
                }
                
                // 额外设置窗口标志，以防API方法不生效
                getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON |
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                );
            } else {
                getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON |
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                );
            }
            
            // 确保屏幕亮起来
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.FULL_WAKE_LOCK |
                    PowerManager.ACQUIRE_CAUSES_WAKEUP |
                    PowerManager.ON_AFTER_RELEASE,
                    "RecordText:AlarmActivityWakeLock"
                );
                wakeLock.acquire(30*1000L); // 30秒后自动释放
                Log.d(TAG, "AlarmActivity已获取WakeLock");
            }
            
            // 设置最高优先级窗口
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            
            // 设置为最高亮度
            WindowManager.LayoutParams params = getWindow().getAttributes();
            params.screenBrightness = 1.0f;
            getWindow().setAttributes(params);
            
            // 检查并请求必要的权限
            checkAndRequestPermissions();
            
            try {
                // 创建Java绘制的界面
                createJavaLayout();
                
                // 获取传递的数据
                handleIntentData();
                
                // 应用动画效果
                applyAnimations();
                
            } catch (Exception e) {
                // 如果创建界面失败，尝试更简单的布局
                Log.e(TAG, "创建Java界面失败，使用备用布局: " + e.getMessage(), e);
                createSimpleLayout();
            }
            
            // 注册关闭接收器和设置自动关闭定时器
            setupAlarmControls();
            
            Log.d(TAG, "闹钟活动创建完成");
            
        } catch (Exception e) {
            Log.e(TAG, "创建闹钟活动时出错: " + e.getMessage(), e);
            Toast.makeText(this, "启动闹钟失败，请检查应用权限", Toast.LENGTH_LONG).show();
            finish();
        }
    }
    
    /**
     * 创建Java代码绘制的界面
     */
    private void createJavaLayout() {
        // 创建一个线性布局作为根布局
        LinearLayout rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setGravity(android.view.Gravity.CENTER);
        rootLayout.setBackgroundColor(getResources().getColor(R.color.colorPrimary));
        
        // 添加闹钟图标
        ivAlarmIcon = new ImageView(this);
        ivAlarmIcon.setImageResource(R.drawable.ic_notification);
        ivAlarmIcon.setColorFilter(Color.WHITE);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                dpToPx(80), 
                dpToPx(80));
        iconParams.setMargins(0, dpToPx(50), 0, dpToPx(20));
        ivAlarmIcon.setLayoutParams(iconParams);
        rootLayout.addView(ivAlarmIcon);
        
        // 添加当前时间文本
        TextView tvTime = new TextView(this);
        tvTime.setText(getCurrentTimeString());
        tvTime.setTextSize(24);
        tvTime.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, 
                LinearLayout.LayoutParams.WRAP_CONTENT);
        timeParams.setMargins(dpToPx(24), 0, dpToPx(24), dpToPx(16));
        tvTime.setLayoutParams(timeParams);
        rootLayout.addView(tvTime);
        
        // 添加标题文本
        tvTitle = new TextView(this);
        tvTitle.setText("提醒");
        tvTitle.setTextSize(28);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setGravity(android.view.Gravity.CENTER);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(dpToPx(32), 0, dpToPx(32), dpToPx(24));
        tvTitle.setLayoutParams(titleParams);
        rootLayout.addView(tvTitle);
        
        // 添加内容卡片
        CardView cardView = new CardView(this);
        cardView.setCardBackgroundColor(Color.WHITE);
        cardView.setRadius(dpToPx(16));
        cardView.setCardElevation(dpToPx(8));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                0);
        cardParams.weight = 1;
        cardParams.setMargins(dpToPx(24), 0, dpToPx(24), dpToPx(24));
        cardView.setLayoutParams(cardParams);
        
        // 添加滚动视图
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        scrollView.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
        scrollView.setClipToPadding(false);
        scrollView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 
                ViewGroup.LayoutParams.MATCH_PARENT));
        
        // 添加内容文本
        tvContent = new TextView(this);
        tvContent.setText("笔记内容");
        tvContent.setTextSize(18);
        tvContent.setTextColor(Color.BLACK);
        tvContent.setLineSpacing(dpToPx(6), 1.0f);
        tvContent.setPadding(0, dpToPx(4), 0, dpToPx(4));
        tvContent.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 
                ViewGroup.LayoutParams.WRAP_CONTENT));
        
        scrollView.addView(tvContent);
        cardView.addView(scrollView);
        rootLayout.addView(cardView);
        contentCard = cardView;
        
        // 添加按钮容器
        buttonContainer = new LinearLayout(this);
        buttonContainer.setOrientation(LinearLayout.HORIZONTAL);
        buttonContainer.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams btnContainerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                LinearLayout.LayoutParams.WRAP_CONTENT);
        btnContainerParams.setMargins(dpToPx(24), 0, dpToPx(24), dpToPx(24));
        buttonContainer.setLayoutParams(btnContainerParams);

        // 添加关闭按钮
        btnDismiss = new Button(this);
        btnDismiss.setText("关闭提醒");
        btnDismiss.setTextColor(Color.WHITE);
        btnDismiss.setTextSize(16);
        btnDismiss.setBackgroundResource(R.drawable.btn_dismiss);
        LinearLayout.LayoutParams dismissParams = new LinearLayout.LayoutParams(
                0, 
                dpToPx(56));
        dismissParams.weight = 1;
        dismissParams.setMargins(0, 0, dpToPx(8), 0);
        btnDismiss.setLayoutParams(dismissParams);
        buttonContainer.addView(btnDismiss);

        // 添加查看笔记按钮
        btnView = new Button(this);
        btnView.setText("查看笔记");
        btnView.setTextColor(getResources().getColor(R.color.colorPrimary));
        btnView.setTextSize(16);
        btnView.setBackgroundResource(R.drawable.btn_view);
        LinearLayout.LayoutParams viewParams = new LinearLayout.LayoutParams(
                0, 
                dpToPx(56));
        viewParams.weight = 1;
        viewParams.setMargins(dpToPx(8), 0, 0, 0);
        btnView.setLayoutParams(viewParams);
        buttonContainer.addView(btnView);

        // 设置按钮点击事件
        btnDismiss.setOnClickListener(v -> {
            if (!alreadyDismissed) {
                alreadyDismissed = true;
                // 停止所有声音和震动
                stopSound();
                // 同时发送广播停止声音
                Intent stopSoundIntent = new Intent(AlarmReceiver.ACTION_STOP_ALARM_SOUND);
                stopSoundIntent.setClass(AlarmActivity.this, AlarmReceiver.class);
                sendBroadcast(stopSoundIntent);
                AlarmReceiver.stopVibration(this);
                AlarmReceiver.stopSound(this);
                // 取消通知
                cancelAlarmNotification();
                // 发送重置闹钟状态的广播
                Intent resetIntent = new Intent(AlarmReceiver.ACTION_RESET_ALARM_STATE);
                resetIntent.setClass(AlarmActivity.this, AlarmReceiver.class);
                sendBroadcast(resetIntent);
                // 关闭活动
                dismissAlarm();
            }
        });

        // 直接启用"查看笔记"按钮，不考虑noteId的值
        btnView.setOnClickListener(v -> {
            if (!alreadyDismissed) {
                alreadyDismissed = true;
                // 停止所有声音和震动
                stopSound();
                Intent stopSoundIntent = new Intent(AlarmReceiver.ACTION_STOP_ALARM_SOUND);
                stopSoundIntent.setClass(AlarmActivity.this, AlarmReceiver.class);
                sendBroadcast(stopSoundIntent);
                AlarmReceiver.stopVibration(this);
                AlarmReceiver.stopSound(this);
                // 取消通知
                cancelAlarmNotification();
                
                // 尝试获取标题
                String noteTitle = tvTitle.getText().toString();
                Log.d(TAG, "点击查看笔记，当前标题: " + noteTitle);
                
                // 先尝试通过已有noteId打开
                if (noteId > 0) {
                    // 打开编辑笔记页面
                    Intent intent = new Intent(AlarmActivity.this, EditNoteActivity.class);
                    intent.putExtra("NOTE_ID", noteId);
                    startActivity(intent);
                    Log.d(TAG, "使用noteId打开笔记: " + noteId);
                } else {
                    // 尝试通过标题查找笔记
                    try {
                        NoteDao noteDao = new NoteDao(AlarmActivity.this);
                        long foundNoteId = noteDao.findNoteIdByTitle(noteTitle);
                        if (foundNoteId > 0) {
                            // 打开编辑笔记页面
                            Intent intent = new Intent(AlarmActivity.this, EditNoteActivity.class);
                            intent.putExtra("NOTE_ID", foundNoteId);
                            startActivity(intent);
                            Log.d(TAG, "使用查找到的ID打开笔记: " + foundNoteId);
                        } else {
                            Log.d(TAG, "未找到匹配的笔记，打开笔记列表");
                            // 如果找不到笔记，则打开笔记列表页面
                            Intent intent = new Intent(AlarmActivity.this, com.example.recordtext.MainActivity.class);
                            intent.putExtra("OPEN_NOTES_TAB", true);
                            startActivity(intent);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "尝试查找笔记失败: " + e.getMessage(), e);
                        // 出错时打开主界面
                        Intent intent = new Intent(AlarmActivity.this, com.example.recordtext.MainActivity.class);
                        startActivity(intent);
                    }
                }
                
                // 发送重置闹钟状态的广播
                Intent resetIntent = new Intent(AlarmReceiver.ACTION_RESET_ALARM_STATE);
                resetIntent.setClass(AlarmActivity.this, AlarmReceiver.class);
                sendBroadcast(resetIntent);
                
                // 关闭活动
                dismissAlarm();
            }
        });

        rootLayout.addView(buttonContainer);
        
        // 设置布局
        setContentView(rootLayout);
    }
    
    /**
     * 创建简单布局
     */
    private void createSimpleLayout() {
        // 创建一个简单的布局
        LinearLayout rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setGravity(android.view.Gravity.CENTER);
        rootLayout.setBackgroundColor(getResources().getColor(R.color.colorPrimary));

        // 添加一个标题
        tvTitle = new TextView(this);
        tvTitle.setText("闹钟提醒");
        tvTitle.setTextSize(28);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(0, 0, 0, dpToPx(20));
        tvTitle.setLayoutParams(titleParams);
        rootLayout.addView(tvTitle);

        // 添加内容
        tvContent = new TextView(this);
        tvContent.setText("您有一条提醒");
        tvContent.setTextSize(18);
        tvContent.setTextColor(Color.WHITE);
        tvContent.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        contentParams.setMargins(dpToPx(40), 0, dpToPx(40), dpToPx(40));
        tvContent.setLayoutParams(contentParams);
        rootLayout.addView(tvContent);

        // 添加关闭按钮
        btnDismiss = new Button(this);
        btnDismiss.setText("关闭");
        btnDismiss.setTextSize(16);
        btnDismiss.setOnClickListener(v -> dismissAlarm());
        rootLayout.addView(btnDismiss);

        // 设置该布局为内容视图
        setContentView(rootLayout);

        // 从Intent获取数据
        Intent intent = getIntent();
        noteId = intent.getLongExtra("NOTE_ID", -1);
    }

    private void applyAnimations() {
        try {
            // 为图标添加缩放和透明度动画
            if (ivAlarmIcon != null) {
                ivAlarmIcon.animate()
                    .scaleX(1.2f)
                    .scaleY(1.2f)
                    .alpha(0.8f)
                    .setDuration(1000)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            ivAlarmIcon.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .alpha(1.0f)
                                .setDuration(1000)
                                .withEndAction(this)
                                .start();
                        }
                    })
                    .start();
            }
            
            // 内容卡片上移并淡入
            if (contentCard != null) {
                contentCard.setTranslationY(50);
                contentCard.setAlpha(0);
                contentCard.animate()
                    .translationY(0)
                    .alpha(1)
                    .setDuration(500)
                    .start();
            }
            
            // 按钮容器从底部上移并淡入
            if (buttonContainer != null) {
                buttonContainer.setTranslationY(100);
                buttonContainer.setAlpha(0);
                buttonContainer.animate()
                    .translationY(0)
                    .alpha(1)
                    .setDuration(600)
                    .setStartDelay(300)
                    .start();
            }
        } catch (Exception e) {
            Log.e(TAG, "应用动画效果时出错: " + e.getMessage(), e);
        }
    }

    private void checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // 检查通知权限
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        PERMISSION_REQUEST_CODE);
            }
            
            // 检查精确闹铃权限
            if (!hasExactAlarmPermission()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intent);
            }
        }

        // 检查勿扰权限
        NotificationManager notificationManager = 
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (!notificationManager.isNotificationPolicyAccessGranted()) {
            Intent intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            startActivity(intent);
        }
    }

    private boolean hasExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            return alarmManager.canScheduleExactAlarms();
        }
        return true;
    }

    private void handleIntentData() {
        try {
            Intent intent = getIntent();
            noteId = intent.getLongExtra("NOTE_ID", -1);
            String noteTitle = intent.getStringExtra("NOTE_TITLE");
            String noteContent = intent.getStringExtra("NOTE_CONTENT");
            
            // 显示数据
            tvTitle.setText(noteTitle != null ? noteTitle : "提醒");
            tvContent.setText(noteContent != null ? noteContent : "");
            
            Log.d(TAG, "数据处理完成: ID=" + noteId + ", 标题=" + noteTitle);
            
            // 当noteId无效但有标题和内容时，尝试从数据库查找笔记
            if (noteId <= 0 && noteTitle != null && !noteTitle.equals("备忘提醒")) {
                Log.d(TAG, "noteId无效，尝试通过标题查找笔记: " + noteTitle);
                NoteDao noteDao = new NoteDao(this);
                // 通过标题尝试查找笔记
                long foundNoteId = noteDao.findNoteIdByTitle(noteTitle);
                if (foundNoteId > 0) {
                    noteId = foundNoteId;
                    Log.d(TAG, "成功通过标题找到笔记: ID=" + noteId);
                    
                    // 如果找到了笔记ID，启用"查看笔记"按钮
                    if (btnView != null && noteId > 0) {
                        btnView.setEnabled(true);
                        btnView.setAlpha(1.0f);
                        // 更新按钮点击事件
                        btnView.setOnClickListener(v -> {
                            if (!alreadyDismissed) {
                                alreadyDismissed = true;
                                // 停止所有声音和震动
                                stopSound();
                                Intent stopSoundIntent = new Intent(AlarmReceiver.ACTION_STOP_ALARM_SOUND);
                                stopSoundIntent.setClass(AlarmActivity.this, AlarmReceiver.class);
                                sendBroadcast(stopSoundIntent);
                                AlarmReceiver.stopVibration(this);
                                AlarmReceiver.stopSound(this);
                                // 取消通知
                                cancelAlarmNotification();
                                // 打开编辑笔记页面
                                Intent viewIntent = new Intent(AlarmActivity.this, EditNoteActivity.class);
                                viewIntent.putExtra("NOTE_ID", noteId);
                                startActivity(viewIntent);
                                // 发送重置闹钟状态的广播
                                Intent resetIntent = new Intent(AlarmReceiver.ACTION_RESET_ALARM_STATE);
                                resetIntent.setClass(AlarmActivity.this, AlarmReceiver.class);
                                sendBroadcast(resetIntent);
                                // 关闭活动
                                dismissAlarm();
                            }
                        });
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "处理Intent数据时出错: " + e.getMessage(), e);
        }
    }

    private void setupAlarmControls() {
        try {
            // 注册关闭广播接收器
            registerCloseReceiver();
            
            // 设置3分钟后自动停止闹钟
            handler = new Handler(Looper.getMainLooper());
            stopAlarmRunnable = () -> {
                Log.d(TAG, "闹钟超时，自动停止");
                Toast.makeText(AlarmActivity.this, "闹钟已自动停止", Toast.LENGTH_SHORT).show();
                dismissAlarm();
            };
            handler.postDelayed(stopAlarmRunnable, 3 * 60 * 1000); // 3分钟
            
            Log.d(TAG, "闹钟控制设置完成，将在3分钟后自动停止");
        } catch (Exception e) {
            Log.e(TAG, "设置闹钟控制时出错: " + e.getMessage(), e);
        }
    }

    /**
     * 获取当前时间字符串
     */
    private String getCurrentTimeString() {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault());
        return sdf.format(new java.util.Date());
    }

    /**
     * 注册关闭广播接收器
     */
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerCloseReceiver() {
        closeReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if ("CLOSE_ALARM_ACTIVITY".equals(intent.getAction())) {
                    dismissAlarm();
                }
            }
        };
        
        IntentFilter filter = new IntentFilter("CLOSE_ALARM_ACTIVITY");
        registerReceiver(closeReceiver, filter);
    }

    /**
     * 取消闹钟通知
     */
    private void cancelAlarmNotification() {
        try {
            NotificationManager notificationManager = 
                    (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            notificationManager.cancel(1); // 使用与AlarmReceiver中相同的通知ID
            Log.d(TAG, "已取消通知");
        } catch (Exception e) {
            Log.e(TAG, "取消通知失败: " + e.getMessage(), e);
        }
    }

    /**
     * 关闭闹钟
     */
    private void dismissAlarm() {
        try {
            Log.d(TAG, "正在关闭提醒...");
            
            // 立即停止震动
            AlarmReceiver.stopVibration(this);
            Log.d(TAG, "已直接停止震动");
            
            // 停止声音
            AlarmReceiver.stopSound(this);
            Log.d(TAG, "已停止所有声音");
            
            // 发送停止声音的广播
            Intent stopSoundIntent = new Intent(this, AlarmReceiver.class);
            stopSoundIntent.setAction(AlarmReceiver.ACTION_STOP_ALARM_SOUND);
            sendBroadcast(stopSoundIntent);
            Log.d(TAG, "已发送停止声音广播");
            
            // 发送重置闹钟状态的广播
            Intent resetIntent = new Intent(this, AlarmReceiver.class);
            resetIntent.setAction(AlarmReceiver.ACTION_RESET_ALARM_STATE);
            sendBroadcast(resetIntent);
            Log.d(TAG, "已发送重置闹钟状态广播");
            
            // 取消通知
            try {
                NotificationManager notificationManager = 
                        (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (notificationManager != null) {
                    notificationManager.cancel(AlarmReceiver.NOTIFICATION_ID);
                    Log.d(TAG, "已取消通知");
                }
            } catch (Exception e) {
                Log.e(TAG, "取消通知失败: " + e.getMessage(), e);
            }
            
            // 释放唤醒锁
            if (wakeLock != null && wakeLock.isHeld()) {
                try {
                    wakeLock.release();
                    Log.d(TAG, "已释放唤醒锁");
                } catch (Exception e) {
                    Log.e(TAG, "释放唤醒锁失败: " + e.getMessage(), e);
                }
            }
            
            // 结束Activity
            Log.d(TAG, "闹钟关闭完成，结束Activity");
            finish();
        } catch (Exception e) {
            Log.e(TAG, "关闭提醒过程中出错: " + e.getMessage(), e);
            // 确保Activity被关闭
            finish();
        }
    }
    
    /**
     * 重置闹钟接收器的状态，让它能够再次触发
     */
    private void resetAlarmReceiverState() {
        try {
            // 先发送停止音乐的广播
            Intent stopSoundIntent = new Intent("com.example.recordtext.STOP_ALARM_SOUND");
            sendBroadcast(stopSoundIntent);
            
            // 使用广播发送重置指令给AlarmReceiver
            Intent resetIntent = new Intent("com.example.recordtext.RESET_ALARM_STATE");
            sendBroadcast(resetIntent);
            Log.d(TAG, "已发送重置闹钟状态的广播");
        } catch (Exception e) {
            Log.e(TAG, "重置闹钟状态失败: " + e.getMessage(), e);
        }
    }

    /**
     * 直接停止声音
     */
    private void stopSound() {
        try {
            // 尝试直接停止音频
            AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (audioManager != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    audioManager.abandonAudioFocusRequest(
                        new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                            .build()
                    );
                } else {
                    audioManager.abandonAudioFocus(null);
                }
            }
            
            // 发送广播，通知AlarmReceiver停止声音
            sendBroadcast(new Intent("com.example.recordtext.STOP_ALARM_SOUND"));
        } catch (Exception e) {
            Log.e(TAG, "停止声音失败: " + e.getMessage(), e);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            wakeLock = null;  // 增加空指针保护
            Log.d(TAG, "WakeLock已释放");
        }
        
        // 取消注册广播接收器
        if (closeReceiver != null) {
            try {
                unregisterReceiver(closeReceiver);
            } catch (Exception e) {
                Log.e(TAG, "取消注册广播接收器失败: " + e.getMessage(), e);
            }
        }
        
        // 确保重置AlarmReceiver状态
        resetAlarmReceiverState();
    }

    // 辅助方法：dp转px
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}