package com.example.recordtext.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.recordtext.model.Note;
import com.example.recordtext.model.dao.NoteDao;
import com.example.recordtext.service.NotificationService;

import java.util.List;

/**
 * 系统启动完成接收器
 * 用于重启设备后恢复提醒
 */
public class BootCompletedReceiver extends BroadcastReceiver {

    private static final String TAG = "BootCompletedReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getAction() != null && intent.getAction().equals(Intent.ACTION_BOOT_COMPLETED)) {
            Log.d(TAG, "系统启动完成，恢复提醒服务");
            
            // 启动提醒服务
            Intent serviceIntent = new Intent(context, NotificationService.class);
            context.startService(serviceIntent);
        }
    }
} 