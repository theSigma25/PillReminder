package com.example.pillreminder;

import android.app.NotificationManager;
import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.pillreminder.data.AppDatabase;
import com.example.pillreminder.data.IntakeRecord;
import java.util.Calendar;

public class AutoMissWorker extends Worker {
    public AutoMissWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        String idsStr = getInputData().getString("pillIds");
        int nid = getInputData().getInt("notificationId", -1);
        if (idsStr == null) return Result.failure();
        Context ctx = getApplicationContext();
        AppDatabase db = AppDatabase.getInstance(ctx);
        Calendar cal = Calendar.getInstance();
        if (nid != -1) {
            cal.setTimeInMillis((long) nid);
        }
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        long s = cal.getTimeInMillis();
        cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59); cal.set(Calendar.MILLISECOND, 999);
        long e = cal.getTimeInMillis();
        String[] ids = idsStr.split(",");
        long now = System.currentTimeMillis();
        for (String id : ids) {
            if (id.trim().isEmpty()) continue;
            int pid = Integer.parseInt(id.trim());
            if (db.pillDao().today(pid, s, e) == null) {
                db.pillDao().addRec(new IntakeRecord(pid, now, "MISSED"));
            }
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nid != -1) nm.cancel(nid);
        return Result.success();
    }
}
