package com.example.pillreminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import com.example.pillreminder.data.AppDatabase;
import com.example.pillreminder.data.Pill;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class PillReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        final PendingResult res = goAsync();
        String t = intent.getStringExtra("time");
        int d = intent.getIntExtra("dayOfWeek", -1);
        new Thread(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(context.getApplicationContext());
                List<Pill> list = db.pillDao().find(t, d);
                if (list != null && !list.isEmpty()) {
                    for (Pill p : list) {
                        push(context, p);
                        miss(context, p);
                    }
                }
            } catch (Exception e) {
                Log.e("Recv", "err", e);
            } finally {
                res.finish();
            }
        }).start();
    }

    private void push(Context ctx, Pill p) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(new NotificationChannel("Pills", "Reminder", NotificationManager.IMPORTANCE_HIGH));
        }
        int id = p.id;
        String ids = String.valueOf(p.id);

        Intent iT = new Intent(ctx, NotificationActionReceiver.class).setAction("ACTION_TAKE").putExtra("notificationId", id).putExtra("pillIds", ids);
        PendingIntent piT = PendingIntent.getBroadcast(ctx, id + 1, iT, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent iS = new Intent(ctx, NotificationActionReceiver.class).setAction("ACTION_SKIP").putExtra("notificationId", id).putExtra("pillIds", ids);
        PendingIntent piS = PendingIntent.getBroadcast(ctx, id + 2, iS, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, "Pills")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Примите лекарство")
                .setContentText(p.name)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .addAction(android.R.drawable.checkbox_on_background, "Принять", piT)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Пропустить", piS);
        if (p.imageUri != null) {
            try {
                Uri uri = Uri.parse(p.imageUri);
                try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
                    Bitmap bmp = BitmapFactory.decodeStream(is);
                    if (bmp != null) {
                        b.setStyle(new NotificationCompat.BigPictureStyle().bigPicture(bmp).setSummaryText(p.name));
                    }
                }
            } catch (Exception ignored) {}
        }
        nm.notify(id, b.build());
    }
    private void miss(Context ctx, Pill p) {
        Data data = new Data.Builder().putString("pillIds", String.valueOf(p.id)).putInt("notificationId", p.id).build();
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(AutoMissWorker.class).setInitialDelay(1, TimeUnit.HOURS).setInputData(data).build();
        WorkManager.getInstance(ctx.getApplicationContext()).enqueueUniqueWork("m_" + p.id, ExistingWorkPolicy.REPLACE, req);
    }
}