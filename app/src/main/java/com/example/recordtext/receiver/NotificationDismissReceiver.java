package com.example.recordtext.receiver;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * 用于处理通知关闭的广播接收器
 */
public class NotificationDismissReceiver extends BroadcastReceiver {

    private static final String TAG = "NotificationDismissReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            String action = intent.getAction();
            if ("DISMISS_NOTIFICATION".equals(action)) {
                int notificationId = intent.getIntExtra("NOTIFICATION_ID", -1);
                
                if (notificationId != -1) {
                    // 获取NotificationManager
                    NotificationManager notificationManager = 
                            (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                    
                    // 取消通知
                    notificationManager.cancel(notificationId);
                    
                    Log.d(TAG, "通知已被取消: ID " + notificationId);
                }
                
                // 关闭正在显示的闹钟活动
                Intent closeIntent = new Intent("CLOSE_ALARM_ACTIVITY");
                context.sendBroadcast(closeIntent);
            }
        } catch (Exception e) {
            Log.e(TAG, "处理通知关闭时出错: " + e.getMessage(), e);
        }
    }
} 