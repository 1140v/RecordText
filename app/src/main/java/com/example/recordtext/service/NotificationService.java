package com.example.recordtext.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.recordtext.MainActivity;
import com.example.recordtext.R;
import com.example.recordtext.model.Note;
import com.example.recordtext.model.dao.NoteDao;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 提醒服务
 * 用于检查笔记提醒时间
 */
public class NotificationService extends Service {
    private static final String TAG = "NotificationService";
    private static final int NOTIFICATION_ID = 1;
    private static final String CHANNEL_ID = "reminder_service_channel";
    private NoteDao noteDao;
    private boolean isRunning = false;
    private Thread checkThread;

    @Override
    public void onCreate() {
        super.onCreate();
        noteDao = new NoteDao(this);
        Log.d(TAG, "提醒服务已创建");
        
        // 创建通知渠道
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!isRunning) {
            isRunning = true;
            
            // 创建并显示前台服务通知
            startForeground(NOTIFICATION_ID, createNotification());
            
            // 启动检查线程
            startCheckingReminders();
            Log.d(TAG, "提醒服务已启动");
        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (checkThread != null) {
            checkThread.interrupt();
        }
        Log.d(TAG, "提醒服务已停止");
    }

    /**
     * 创建通知渠道
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "提醒服务",
                NotificationManager.IMPORTANCE_LOW);
            
            channel.setDescription("用于保持提醒服务运行的通知");
            
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
            Log.d(TAG, "已创建通知渠道");
        }
    }

    /**
     * 创建前台服务通知
     */
    private Notification createNotification() {
        // 创建打开应用的PendingIntent
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this,
            0,
            notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        );

        // 构建通知
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("记事本提醒服务")
            .setContentText("正在运行中...")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true);

        return builder.build();
    }

    /**
     * 启动提醒检查线程
     */
    private void startCheckingReminders() {
        checkThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {  // 修改循环条件
                try {
                    checkReminders();
                    Thread.sleep(300000);
                } catch (InterruptedException e) {
                    Log.d(TAG, "提醒检查线程被中断");
                    Thread.currentThread().interrupt();  // 重新设置中断状态
                    break;
                } catch (Exception e) {
                    Log.e(TAG, "检查提醒时出错: " + e.getMessage(), e);
                }
            }
            Log.d(TAG, "提醒检查线程已退出");  // 增加状态日志
        });
        checkThread.start();
    }

    /**
     * 检查需要提醒的笔记
     */
    private void checkReminders() {
        try {
            List<Note> notes = noteDao.getNotesWithReminders(); // 只获取设置了提醒的笔记
            
            // 不进行提醒处理，因为所有提醒已由 AlarmReceiver 处理
            Log.d(TAG, "检查完成，但不处理提醒，因为已由 AlarmReceiver 处理");
            
            // 记录当前有哪些提醒在等待中
            if (!notes.isEmpty()) {
                Log.d(TAG, "当前有 " + notes.size() + " 个提醒等待中");
                for (Note note : notes) {
                    if (note.getReminderTime() > 0) {
                        Log.d(TAG, "提醒：ID=" + note.getId() + 
                              ", 标题=" + note.getTitle() + 
                              ", 时间=" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(note.getReminderTime())));
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "检查提醒时出错: " + e.getMessage(), e);
        }
    }
}