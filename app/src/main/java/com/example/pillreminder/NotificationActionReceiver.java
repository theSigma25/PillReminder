package com.example.pillreminder;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import androidx.work.WorkManager;
import com.example.pillreminder.data.AppDatabase;
import com.example.pillreminder.data.IntakeRecord;
import java.util.Calendar;

public class NotificationActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent i) {
        final PendingResult pr = goAsync();
        String act = i.getAction();
        int nid = i.getIntExtra("notificationId", -1);
        String ids = i.getStringExtra("pillIds");
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nid != -1 && nm != null) nm.cancel(nid);
        if ("ACTION_TAKE".equals(act)) run(ctx, ids, "TAKEN", nid, pr);
        else if ("ACTION_SKIP".equals(act)) run(ctx, ids, "MISSED", nid, pr);
        else pr.finish();
    }

    private void run(Context ctx, String ids, String stat, int nid, PendingResult pr) {
        if (ids == null) { pr.finish(); return; }
        new Thread(() -> {
            try {
                Context app = ctx.getApplicationContext();
                AppDatabase db = AppDatabase.getInstance(app);
                Calendar cal = Calendar.getInstance();
                if (nid != -1) {
                    cal.setTimeInMillis((long) nid);
                }
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
                long s = cal.getTimeInMillis();
                cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59); cal.set(Calendar.MILLISECOND, 999);
                long e = cal.getTimeInMillis();
                String[] split = ids.split(",");
                long now = System.currentTimeMillis();
                for (String id : split) {
                    if (id.trim().isEmpty()) continue;
                    int pid = Integer.parseInt(id.trim());
                    IntakeRecord old = db.pillDao().today(pid, s, e);
                    if (old != null) {
                        old.status = stat; old.timestamp = now;
                        db.pillDao().updRec(old);
                    } else {
                        db.pillDao().addRec(new IntakeRecord(pid, now, stat));
                    }
                }
                if (nid != -1) WorkManager.getInstance(app).cancelUniqueWork("m_" + nid);
            } catch (Exception e) {
                Log.e("Act", "err", e);
            } finally {
                pr.finish();
            }
        }).start();
    }
}
