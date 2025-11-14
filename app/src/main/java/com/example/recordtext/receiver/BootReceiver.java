package com.example.recordtext.receiver;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

import com.example.recordtext.service.NotificationService;

/**
 * 开机广播接收器
 * 用于在设备启动后自动启动提醒服务
 */
public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";
    private static final long INITIAL_DELAY = 60 * 1000; // 启动后1分钟执行第一次检查
    
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getAction() != null && intent.getAction().equals(Intent.ACTION_BOOT_COMPLETED)) {
            Log.d(TAG, "设备启动完成，准备安排提醒服务");
            
            // 创建服务的Intent
            Intent serviceIntent = new Intent(context, NotificationService.class);
            PendingIntent pendingIntent = PendingIntent.getService(
                    context, 0, serviceIntent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            
            // 使用AlarmManager安排服务运行
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager != null) {
                try {
                    // 根据Android版本选择不同的设置方式
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        // Android 12及以上，检查是否有权限设置精确闹钟
                        if (alarmManager.canScheduleExactAlarms()) {
                            alarmManager.setExactAndAllowWhileIdle(
                                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                                    SystemClock.elapsedRealtime() + INITIAL_DELAY,
                                    pendingIntent
                            );
                        } else {
                            // 没有权限，使用不精确的闹钟
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                if (!alarmManager.canScheduleExactAlarms()) {
                                    Log.w(TAG, "精确闹钟权限未授予，提醒可能不准确");
                                    // 可以在此处添加通知用户需要权限的逻辑
                                    alarmManager.set(
                                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                                        SystemClock.elapsedRealtime() + INITIAL_DELAY,
                                        pendingIntent
                                    );
                                }
                            }
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        // Android 6.0 到 Android 11
                        alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                                SystemClock.elapsedRealtime() + INITIAL_DELAY,
                                pendingIntent
                        );
                    } else {
                        // 更早版本
                        alarmManager.setExact(
                                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                                SystemClock.elapsedRealtime() + INITIAL_DELAY,
                                pendingIntent
                        );
                    }
                    Log.d(TAG, "已安排提醒服务在设备启动后运行");
                } catch (SecurityException e) {
                    // 权限问题，回退到非精确闹钟
                    Log.w(TAG, "无法设置精确闹钟，使用常规闹钟代替: " + e.getMessage());
                    alarmManager.set(
                            AlarmManager.ELAPSED_REALTIME_WAKEUP,
                            SystemClock.elapsedRealtime() + INITIAL_DELAY,
                            pendingIntent
                    );
                } catch (Exception e) {
                    Log.e(TAG, "设置闹钟时出错: " + e.getMessage());
                }
            }
        }
    }
}