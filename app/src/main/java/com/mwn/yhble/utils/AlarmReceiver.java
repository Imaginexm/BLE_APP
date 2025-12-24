package com.mwn.yhble.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import java.util.Calendar;

/**
 * 闹钟接收器
 * 接收系统闹钟广播并发送服药提醒通知
 */
public class AlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "AlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String pillBoxId = intent.getStringExtra("pillBoxId");
        String timeName = intent.getStringExtra("timeName");
        String timeStr = intent.getStringExtra("timeStr");

        Log.d(TAG, "收到闹钟: " + pillBoxId + " - " + timeName + " at " + timeStr);

        // 发送通知提醒用户服药
        NotificationHelper.showMedicationReminder(context, pillBoxId, timeName);

        // 设置下一天的同一时间闹钟（因为setExactAndAllowWhileIdle不支持重复）
        scheduleNextDayAlarm(context, pillBoxId, timeName, timeStr);
    }

    /**
     * 设置下一天同一时间的闹钟
     */
    private void scheduleNextDayAlarm(Context context, String pillBoxId, String timeName, String timeStr) {
        if (timeStr == null || pillBoxId == null || timeName == null) {
            return;
        }

        try {
            String[] parts = timeStr.split(":");
            if (parts.length != 2) return;

            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            // 设置明天的同一时间
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_YEAR, 1);
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) return;

            Intent alarmIntent = new Intent(context, AlarmReceiver.class);
            alarmIntent.putExtra("pillBoxId", pillBoxId);
            alarmIntent.putExtra("timeName", timeName);
            alarmIntent.putExtra("timeStr", timeStr);

            int requestCode = pillBoxId.hashCode() + timeName.hashCode();
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    alarmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            }

            Log.d(TAG, "已设置明天的闹钟: " + pillBoxId + " - " + timeName + " at " + timeStr);

        } catch (NumberFormatException e) {
            Log.e(TAG, "时间格式错误: " + timeStr, e);
        }
    }
}
