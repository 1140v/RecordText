package com.example.recordtext.receiver;

import android.annotation.SuppressLint;
import android.app.KeyguardManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.WindowManager;

import androidx.core.app.NotificationCompat;

import com.example.recordtext.R;
import com.example.recordtext.controller.AlarmActivity;
import com.example.recordtext.model.Note;
import com.example.recordtext.model.dao.NoteDao;

/**
 * 闹钟广播接收器
 * 用于接收提醒闹钟，并启动闹钟界面
 */
public class AlarmReceiver extends BroadcastReceiver {

    private static final String TAG = "AlarmReceiver";
    private static final String CHANNEL_ID = "alarm_channel";
    public static final int NOTIFICATION_ID = 1;
    private static MediaPlayer mediaPlayer;
    private static Vibrator vibrator;
    private static Ringtone ringtone;
    // 添加一个静态变量，用于标记是否有闹钟正在播放
    private static boolean isAlarmPlaying = false;
    // 添加重置状态的广播Action常量
    public static final String ACTION_RESET_ALARM_STATE = "com.example.recordtext.RESET_ALARM_STATE";
    // 添加停止声音的广播Action常量
    public static final String ACTION_STOP_ALARM_SOUND = "com.example.recordtext.STOP_ALARM_SOUND";

    @SuppressLint("NotificationTrampoline")
    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "收到广播: " + intent.getAction());
        
        // 重置闹钟状态
        if (ACTION_RESET_ALARM_STATE.equals(intent.getAction())) {
            isAlarmPlaying = false;
            stopSound(context);
            return;
        }
        
        // 停止声音
        if (ACTION_STOP_ALARM_SOUND.equals(intent.getAction())) {
            Log.d(TAG, "收到停止声音广播");
            stopSound(context);
            // 确保震动被停止
            stopVibration(context);
            return;
        }
        
        try {
            // 检查是否为自己应用发送的闹钟广播
            if (intent.getAction() == null || !intent.getAction().startsWith("com.example.recordtext.ALARM")) {
                Log.d(TAG, "忽略非闹钟广播: " + intent.getAction());
                return;
            }
            
            Log.d(TAG, "确认这是闹钟提醒广播，准备处理...");
            
            // 检查是否已有闹钟在播放
            if (isAlarmPlaying) {
                Log.d(TAG, "已有闹钟正在播放，忽略此次闹钟");
                return;
            }
            
            // 标记闹钟开始播放
            isAlarmPlaying = true;
            
            // 唤醒屏幕
            PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            PowerManager.WakeLock wakeLock = powerManager.newWakeLock(
                PowerManager.FULL_WAKE_LOCK |
                PowerManager.ACQUIRE_CAUSES_WAKEUP |
                PowerManager.ON_AFTER_RELEASE,
                "RecordText:AlarmWakeLock"
            );
            wakeLock.acquire(10*60*1000L); // 10分钟后自动释放
            Log.d(TAG, "已获取WakeLock，准备唤醒设备");

            // 获取笔记ID
            long noteId = intent.getLongExtra("NOTE_ID", -1);
            String noteTitle = intent.getStringExtra("NOTE_TITLE");
            String noteContent = intent.getStringExtra("NOTE_CONTENT");
            
            Log.d(TAG, "接收到提醒数据: ID=" + noteId + ", 标题=" + noteTitle);
            
            // 如果没有直接传递标题和内容，则从数据库加载
            if ((noteTitle == null || noteContent == null) && noteId > 0) {
                Log.d(TAG, "尝试从数据库加载笔记 ID=" + noteId);
                NoteDao noteDao = new NoteDao(context);
                Note note = noteDao.getNoteById(noteId);
                if (note != null) {
                    noteTitle = note.getTitle();
                    noteContent = note.getContent();
                    // 确保使用数据库中的正确ID
                    noteId = note.getId();
                    Log.d(TAG, "从数据库加载笔记成功: 标题=" + noteTitle + ", ID=" + noteId);
                } else {
                    Log.w(TAG, "无法从数据库加载笔记 ID=" + noteId);
                }
            }
            
            // 如果无法获取笔记信息，使用默认值
            if (noteTitle == null) noteTitle = "备忘提醒";
            if (noteContent == null) noteContent = "您有一条备忘提醒";

            // 播放闹铃声音
            playAlarmSound(context);
            Log.d(TAG, "开始播放声音");

            // 开始震动
            startVibration(context);
            Log.d(TAG, "开始震动");

            // 创建通知渠道
            createNotificationChannel(context);
            
            // 创建打开闹钟活动的Intent
            Intent alarmIntent = new Intent(context, AlarmActivity.class);
            alarmIntent.putExtra("NOTE_ID", noteId);
            alarmIntent.putExtra("NOTE_TITLE", noteTitle);
            alarmIntent.putExtra("NOTE_CONTENT", noteContent);
            alarmIntent.putExtra("IS_ALARM", true);  // 标记这是一个闹钟通知
            alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | 
                             Intent.FLAG_ACTIVITY_CLEAR_TOP |
                             Intent.FLAG_ACTIVITY_SINGLE_TOP);
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION);
            }
            
            // 添加更多标志，确保能够在后台和锁屏上显示
            alarmIntent.addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);  // 不在最近任务中显示
            
            // 增加显示通知的操作按钮
            Intent dismissIntent = new Intent(context, AlarmReceiver.class);
            dismissIntent.setAction(ACTION_STOP_ALARM_SOUND);
            PendingIntent dismissPendingIntent = PendingIntent.getBroadcast(
                context, 
                (int)System.currentTimeMillis(), 
                dismissIntent, 
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            
            // 启动Activity
            try {
                Log.d(TAG, "准备启动AlarmActivity界面");
                
                // 构建通知
                NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(noteTitle)
                    .setContentText(noteContent)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setAutoCancel(false)
                    .setOngoing(true)
                    .setTimeoutAfter(60 * 60 * 1000) // 1小时后自动消失
                    .setFullScreenIntent(PendingIntent.getActivity(
                        context, 
                        (int)System.currentTimeMillis(),
                        alarmIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    ), true);
                
                // 添加关闭按钮
                builder.addAction(
                    R.drawable.ic_close, 
                    "关闭提醒", 
                    dismissPendingIntent
                );

                // 创建PendingIntent
                PendingIntent contentPendingIntent = PendingIntent.getActivity(
                    context,
                    (int) noteId,
                    alarmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                
                // 设置内容意图
                builder.setContentIntent(contentPendingIntent);

                // 发送通知
                NotificationManager notificationManager = 
                        (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                notificationManager.notify(NOTIFICATION_ID, builder.build());
                Log.d(TAG, "已发送全屏通知");
                
                // 直接启动Activity
                context.startActivity(alarmIntent);
                Log.d(TAG, "已直接启动AlarmActivity界面");
                
                // 使用多个延迟尝试确保界面始终显示
                for (int delay : new int[]{500, 1500, 3000}) {
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        try {
                            // 检查是否需要再次启动（如果界面没有显示）
                            if (isAlarmPlaying) {
                                Log.d(TAG, delay + "ms后再次尝试启动AlarmActivity");
                                alarmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                                context.startActivity(alarmIntent);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "延迟启动Activity失败: " + e.getMessage(), e);
                        }
                    }, delay);
                }
                
            } catch (Exception e) {
                Log.e(TAG, "启动Activity失败: " + e.getMessage(), e);
                
                // 如果无法启动Activity，至少确保通知显示
                try {
                    // 简化版通知，只包含必要的信息和操作
                    NotificationCompat.Builder fallbackBuilder = new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle("提醒: " + noteTitle)
                        .setContentText(noteContent)
                        .setPriority(NotificationCompat.PRIORITY_MAX)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(false)
                        .setOngoing(true)
                        .addAction(R.drawable.ic_close, "关闭提醒", dismissPendingIntent);
                    
                    NotificationManager notificationManager = 
                            (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                    notificationManager.notify(NOTIFICATION_ID, fallbackBuilder.build());
                    Log.d(TAG, "已发送备用通知");
                } catch (Exception e2) {
                    Log.e(TAG, "发送备用通知也失败: " + e2.getMessage(), e2);
                }
                
                // 重置闹钟播放状态，允许未来再次尝试
                isAlarmPlaying = false;
                stopSound(context);
            }
            
        } catch (Exception e) {
            Log.e(TAG, "处理提醒闹钟时出错: " + e.getMessage(), e);
            // 重置闹钟播放状态，允许未来再次尝试
            isAlarmPlaying = false;
            stopSound(context);
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "闹钟提醒",
                    NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("用于显示备忘录提醒");
                channel.enableVibration(true);
                channel.setVibrationPattern(new long[]{0, 500, 500, 500});
                channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
                channel.setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                );
                channel.setBypassDnd(true); // 绕过勿扰模式
                channel.enableLights(true); // 开启LED闪烁
                
                NotificationManager notificationManager = 
                        (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                notificationManager.createNotificationChannel(channel);
                Log.d(TAG, "已创建高优先级通知渠道");
            } catch (Exception e) {
                Log.e(TAG, "创建通知渠道失败: " + e.getMessage(), e);
            }
        }
    }

    private void playAlarmSound(Context context) {
        try {
            Log.d(TAG, "尝试播放闹铃声音");
            
            // 确保先停止已有的声音
            stopSound(context);
            
            // 直接使用raw资源中的铃声
            try {
                // 尝试使用备用音频资源
                try {
                    Log.d(TAG, "尝试直接使用包内原始铃声");
                    // 尝试多个可能的音频资源
                    int[] possibleSoundIds = {
                        R.raw.xzqah,
                    };
                    
                    for (int soundId : possibleSoundIds) {
                        try {
                            mediaPlayer = MediaPlayer.create(context, soundId);
                            if (mediaPlayer != null) {
                                mediaPlayer.setLooping(true);
                                mediaPlayer.setVolume(1.0f, 1.0f);
                                mediaPlayer.start();
                                Log.d(TAG, "使用内置铃声播放成功: ID=" + soundId);
                                return;
                            }
                        } catch (Exception ignored) {
                            // 尝试下一个音频资源
                        }
                    }
                    Log.d(TAG, "内置铃声均不可用，尝试其他方法");
                } catch (Exception e) {
                    Log.e(TAG, "使用内置铃声失败: " + e.getMessage());
                }
                
                // 尝试使用系统铃声
                Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (alarmUri == null) {
                    alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
                    if (alarmUri == null) {
                        alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                    }
                }
                Log.d(TAG, "尝试使用系统铃声: " + alarmUri);
                
                // 提高音量
                AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
                int currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
                int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                Log.d(TAG, "当前铃声音量: " + currentVolume + "/" + maxVolume);
                
                try {
                    if (currentVolume < maxVolume / 2) {
                        audioManager.setStreamVolume(
                            AudioManager.STREAM_ALARM, 
                            maxVolume / 2, 
                            0
                        );
                        Log.d(TAG, "调整音量为: " + maxVolume / 2);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "调整音量失败: " + e.getMessage());
                }
                
                // 使用Ringtone API播放（更可靠）
                ringtone = RingtoneManager.getRingtone(context, alarmUri);
                if (ringtone != null) {
                    AudioAttributes attributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                    ringtone.setAudioAttributes(attributes);
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ringtone.setLooping(true);
                    }
                    ringtone.play();
                    Log.d(TAG, "使用Ringtone API播放成功");
                    return;
                }
                
                Log.d(TAG, "尝试使用MediaPlayer播放铃声");
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(context, alarmUri);
                
                // 设置音频属性
                AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
                mediaPlayer.setAudioAttributes(audioAttributes);
                mediaPlayer.setLooping(true);
                
                // 设置音量到最大
                mediaPlayer.setVolume(1.0f, 1.0f);
                
                mediaPlayer.prepare();
                mediaPlayer.start();
                Log.d(TAG, "闹铃声音播放成功");
            } catch (Exception e) {
                Log.e(TAG, "播放铃声主方法失败: " + e.getMessage(), e);
                throw e; // 抛出异常，让备用方法继续尝试
            }
            
        } catch (Exception e) {
            Log.e(TAG, "播放闹铃声音失败: " + e.getMessage(), e);
            // 尝试最后的备用方法
            try {
                Log.d(TAG, "尝试最后备用方法播放铃声");
                Uri fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
                ringtone = RingtoneManager.getRingtone(context, fallbackUri);
                if (ringtone != null) {
                    AudioAttributes attributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                    ringtone.setAudioAttributes(attributes);
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ringtone.setLooping(true);
                    }
                    ringtone.play();
                    Log.d(TAG, "备用铃声播放成功");
                }
            } catch (Exception e2) {
                Log.e(TAG, "备用播放方法也失败: " + e2.getMessage(), e2);
            }
        }
    }

    private void startVibration(Context context) {
        try {
            // 确保先停止已有的震动
            if (vibrator != null) {
                vibrator.cancel();
            }
            
            vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(
                            new long[]{0, 500, 500, 500, 500, 500}, 
                            0  // 重复模式
                        )
                    );
                } else {
                    vibrator.vibrate(new long[]{0, 500, 500, 500, 500, 500}, 0);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "启动震动失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 直接停止震动
     */
    public static void stopVibration(Context context) {
        try {
            Log.d(TAG, "直接停止震动服务");
            // 先尝试使用成员变量
            if (vibrator != null) {
                try {
                    vibrator.cancel();
                    Log.d(TAG, "使用成员变量停止震动成功");
                } catch (Exception e) {
                    Log.e(TAG, "使用成员变量停止震动失败: " + e.getMessage(), e);
                } finally {
                    vibrator = null;
                }
            }
            
            // 再尝试获取新的震动器
            try {
                Vibrator systemVibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
                if (systemVibrator != null) {
                    systemVibrator.cancel();
                    Log.d(TAG, "使用系统服务停止震动成功");
                }
            } catch (Exception e) {
                Log.e(TAG, "使用系统服务停止震动失败: " + e.getMessage(), e);
            }
        } catch (Exception e) {
            Log.e(TAG, "停止震动过程中出错: " + e.getMessage(), e);
        }
    }

    /**
     * 停止所有声音和震动
     */
    public static void stopSound(Context context) {
        try {
            Log.d(TAG, "开始停止所有声音和震动");
            
            // 停止MediaPlayer
            if (mediaPlayer != null) {
                try {
                    if (mediaPlayer.isPlaying()) {
                        mediaPlayer.stop();
                        Log.d(TAG, "MediaPlayer已停止");
                    }
                    mediaPlayer.release();
                    Log.d(TAG, "MediaPlayer已释放");
                } catch (Exception e) {
                    Log.e(TAG, "停止MediaPlayer失败: " + e.getMessage(), e);
                } finally {
                    mediaPlayer = null;
                }
            }
            
            // 停止铃声
            if (ringtone != null) {
                try {
                    if (ringtone.isPlaying()) {
                        ringtone.stop();
                        Log.d(TAG, "Ringtone已停止");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "停止Ringtone失败: " + e.getMessage(), e);
                } finally {
                    ringtone = null;
                }
            }
            
            // 停止震动 - 使用专门的方法
            stopVibration(context);
            
            // 尝试使用AudioManager强制停止所有音频流
            try {
                AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
                if (audioManager != null) {
                    // 降低系统声音
                    audioManager.setStreamVolume(AudioManager.STREAM_ALARM, 0, 0);
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0);
                    
                    // 停止音频焦点
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        audioManager.abandonAudioFocusRequest(
                            new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                                .build()
                        );
                    } else {
                        audioManager.abandonAudioFocus(null);
                    }
                    Log.d(TAG, "已放弃音频焦点");
                }
            } catch (Exception e) {
                Log.e(TAG, "AudioManager停止失败: " + e.getMessage(), e);
            }
            
            // 重置播放状态
            isAlarmPlaying = false;
            
            Log.d(TAG, "所有声音和震动已停止");
        } catch (Exception e) {
            Log.e(TAG, "停止声音和震动时出错: " + e.getMessage(), e);
        }
    }
} 