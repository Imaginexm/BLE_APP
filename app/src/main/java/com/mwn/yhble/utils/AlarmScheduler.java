package com.mwn.yhble.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import java.util.Calendar;
import java.util.Map;

/**
 * 闹钟调度器
 * 负责设置和管理系统闹钟
 */
public class AlarmScheduler {
    private static final String TAG = "AlarmScheduler";
    
    /**
     * 为指定药盒设置闹钟
     * @param context 上下文
     * @param pillBoxId 药盒ID
     * @param alarmTimes 闹钟时间映射 {"早餐": "08:00", "晚餐": "18:00"}
     */
    public static void scheduleAlarms(Context context, String pillBoxId, Map<String, String> alarmTimes) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager not available");
            return;
        }

        // 首先取消该药盒的所有现有闹钟
        cancelAlarms(context, pillBoxId);

        int requestCode = pillBoxId.hashCode(); // 使用药盒ID的哈希值作为基础请求码
        
        for (Map.Entry<String, String> entry : alarmTimes.entrySet()) {
            String timeName = entry.getKey();
            String timeStr = entry.getValue();
            
            try {
                String[] parts = timeStr.split(":");
                if (parts.length != 2) continue;
                
                int hour = Integer.parseInt(parts[0]);
                int minute = Integer.parseInt(parts[1]);
                
                // 创建闹钟时间
                Calendar calendar = Calendar.getInstance();
                calendar.set(Calendar.HOUR_OF_DAY, hour);
                calendar.set(Calendar.MINUTE, minute);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);
                
                // 如果时间已过，设置为明天
                if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1);
                }
                
                // 创建PendingIntent
                Intent intent = new Intent(context, AlarmReceiver.class);
                intent.putExtra("pillBoxId", pillBoxId);
                intent.putExtra("timeName", timeName);
                intent.putExtra("timeStr", timeStr);
                
                int uniqueRequestCode = requestCode + timeName.hashCode();
                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context, 
                    uniqueRequestCode, 
                    intent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                
                // 设置重复闹钟
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                    );
                } else {
                    alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        AlarmManager.INTERVAL_DAY,
                        pendingIntent
                    );
                }
                
                Log.d(TAG, "设置闹钟: " + pillBoxId + " - " + timeName + " at " + timeStr);
                
            } catch (NumberFormatException e) {
                Log.e(TAG, "Invalid time format: " + timeStr, e);
            }
        }
    }
    
    /**
     * 取消指定药盒的所有闹钟
     * @param context 上下文
     * @param pillBoxId 药盒ID
     */
    public static void cancelAlarms(Context context, String pillBoxId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        
        // 这里简化处理，实际项目中可能需要记录所有设置的闹钟ID
        // 暂时使用固定的时间段名称来取消
        String[] timeNames = {"早餐前", "早餐后", "午餐前", "午餐后", "晚餐前", "晚餐后"};
        int requestCode = pillBoxId.hashCode();
        
        for (String timeName : timeNames) {
            Intent intent = new Intent(context, AlarmReceiver.class);
            int uniqueRequestCode = requestCode + timeName.hashCode();
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, 
                uniqueRequestCode, 
                intent, 
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );
            
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent);
                pendingIntent.cancel();
                Log.d(TAG, "取消闹钟: " + pillBoxId + " - " + timeName);
            }
        }
    }
    
    /**
     * 检查是否有精确闹钟权限 (Android 12+)
     * @param context 上下文
     * @return 是否有权限
     */
    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            return alarmManager != null && alarmManager.canScheduleExactAlarms();
        }
        return true; // 旧版本默认有权限
    }
}
