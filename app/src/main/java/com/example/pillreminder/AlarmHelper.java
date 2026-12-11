package com.example.pillreminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.example.pillreminder.data.Pill;
import java.util.Calendar;

public class AlarmHelper {
    public static void set(Context ctx, Pill p) {
        if (p == null || p.time == null || !p.time.contains(":")) {
            return;
        }

        String[] t = p.time.split(":");
        int targetHour = Integer.parseInt(t[0]);
        int targetMinute = Integer.parseInt(t[1]);

        Calendar now = Calendar.getInstance();
        Calendar c = Calendar.getInstance();

        c.set(Calendar.HOUR_OF_DAY, targetHour);
        c.set(Calendar.MINUTE, targetMinute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);

        c.set(Calendar.DAY_OF_WEEK, p.dayOfWeek);

        if (c.getTimeInMillis() <= now.getTimeInMillis()) {
            c.add(Calendar.DAY_OF_YEAR, 7);
        }

        Intent i = new Intent(ctx, PillReceiver.class);
        i.putExtra("time", p.time);
        i.putExtra("dayOfWeek", p.dayOfWeek);

        PendingIntent pi = PendingIntent.getBroadcast(
                ctx,
                p.id,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
                }
            } catch (SecurityException e) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), pi);
            }
        }
    }
}
