package com.mwn.yhble.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.mwn.yhble.MainActivity;
import com.mwn.yhble.R;

/**
 * 通知帮助类
 * 负责创建和管理应用通知
 */
public class NotificationHelper {
    private static final String CHANNEL_ID = "medication_reminder";
    private static final String CHANNEL_NAME = "服药提醒";
    private static final String CHANNEL_DESCRIPTION = "药盒服药时间提醒通知";
    
    /**
     * 创建通知渠道 (Android 8.0+)
     * 应用启动时调用一次即可
     */
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESCRIPTION);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{1000, 1000, 1000, 1000, 1000});
            
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
    
    /**
     * 显示服药提醒通知
     * @param context 上下文
     * @param pillBoxId 药盒ID
     * @param timeName 时间段名称 (如 "早餐后")
     */
    public static void showMedicationReminder(Context context, String pillBoxId, String timeName) {
        // 创建点击通知时的Intent
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra("openPillBox", pillBoxId);
        
        PendingIntent pendingIntent = PendingIntent.getActivity(
            context, 
            0, 
            intent, 
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        
        // 构建通知
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications) // 需要添加这个图标
            .setContentTitle("服药提醒")
            .setContentText(timeName + " - 请记得服药")
            .setStyle(new NotificationCompat.BigTextStyle()
                .bigText("现在是 " + timeName + " 时间，请记得按时服用您的药物。"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(new long[]{1000, 1000, 1000, 1000, 1000})
            .setDefaults(NotificationCompat.DEFAULT_SOUND);
        
        // 发送通知
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        try {
            // 使用药盒ID和时间名称的哈希值作为通知ID，确保每个时间段有独立的通知
            int notificationId = (pillBoxId + "_" + timeName).hashCode();
            notificationManager.notify(notificationId, builder.build());
        } catch (SecurityException e) {
            // 用户可能禁用了通知权限
            android.util.Log.w("NotificationHelper", "无法发送通知: 权限不足", e);
        }
    }
    
    /**
     * 取消指定药盒的所有通知
     * @param context 上下文
     * @param pillBoxId 药盒ID
     */
    public static void cancelMedicationReminders(Context context, String pillBoxId) {
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        
        // 取消该药盒的所有可能的通知
        String[] timeNames = {"早餐前", "早餐后", "午餐前", "午餐后", "晚餐前", "晚餐后"};
        for (String timeName : timeNames) {
            int notificationId = (pillBoxId + "_" + timeName).hashCode();
            notificationManager.cancel(notificationId);
        }
    }
    
    /**
     * 显示一般信息通知
     * @param context 上下文
     * @param title 标题
     * @param message 消息内容
     */
    public static void showInfoNotification(Context context, String title, String message) {
        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            context, 
            0, 
            intent, 
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent);
        
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        try {
            notificationManager.notify((int)(System.currentTimeMillis() % Integer.MAX_VALUE), builder.build());
        } catch (SecurityException e) {
            android.util.Log.w("NotificationHelper", "无法发送信息通知", e);
        }
    }
}
