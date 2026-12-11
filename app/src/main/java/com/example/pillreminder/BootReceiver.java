package com.example.pillreminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.example.pillreminder.data.AppDatabase;
import com.example.pillreminder.data.Pill;
import java.util.List;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            new Thread(() -> {
                AppDatabase db = AppDatabase.getInstance(context.getApplicationContext());
                List<Pill> allPills = db.pillDao().all();
                for (Pill p : allPills) {
                    AlarmHelper.set(context, p);
                }
            }).start();
        }
    }
}
