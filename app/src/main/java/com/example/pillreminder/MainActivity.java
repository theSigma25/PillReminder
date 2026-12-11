package com.example.pillreminder;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pillreminder.data.AppDatabase;
import com.example.pillreminder.data.IntakeRecord;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private final ExecutorService runner = Executors.newSingleThreadExecutor();
    private TextView strk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        View sBtn = findViewById(R.id.btnStats);
        View pBtn = findViewById(R.id.btnSchedule);
        strk = findViewById(R.id.tvMainStreak);
        if (pBtn != null) {
            pBtn.setOnClickListener(v -> {
                startActivity(new Intent(this, ScheduleActivity.class));
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            });
        }
        if (sBtn != null) {
            sBtn.setOnClickListener(v -> {
                startActivity(new Intent(this, StatsActivity.class));
                overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        sync();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        runner.shutdownNow();
    }

    private void sync() {
        runner.execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(getApplicationContext());
                long ago = System.currentTimeMillis() - (365L * 24 * 60 * 60 * 1000);
                List<IntakeRecord> data = db.pillDao().recent(ago);
                int n = getStrk(data);
                runOnUiThread(() -> {
                    if (!isFinishing() && strk != null) {
                        strk.setText(String.valueOf(n));
                    }
                });
            } catch (Exception e) {
                Log.e("Main", "err", e);
            }
        });
    }

    private int getStrk(List<IntakeRecord> history) {
        if (history == null || history.isEmpty()) return 0;
        Map<String, Boolean> map = new HashMap<>();
        for (IntakeRecord r : history) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(r.timestamp);
            String k = c.get(Calendar.YEAR) + "_" + c.get(Calendar.DAY_OF_YEAR);
            boolean ok = "TAKEN".equals(r.status);
            if (map.containsKey(k)) {
                if (!ok) map.put(k, false);
            } else {
                map.put(k, ok);
            }
        }
        Calendar cal = Calendar.getInstance();
        String today = cal.get(Calendar.YEAR) + "_" + cal.get(Calendar.DAY_OF_YEAR);
        if (Boolean.FALSE.equals(map.get(today))) return 0;
        if (!map.containsKey(today)) cal.add(Calendar.DAY_OF_YEAR, -1);
        int count = 0;
        while (true) {
            String key = cal.get(Calendar.YEAR) + "_" + cal.get(Calendar.DAY_OF_YEAR);
            if (Boolean.TRUE.equals(map.get(key))) {
                count++;
                cal.add(Calendar.DAY_OF_YEAR, -1);
            } else {
                break;
            }
        }
        return count;
    }
}
