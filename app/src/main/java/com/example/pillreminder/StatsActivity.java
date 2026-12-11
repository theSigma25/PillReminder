package com.example.pillreminder;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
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

public class StatsActivity extends AppCompatActivity {
    private AppDatabase db;
    private final ExecutorService tasker = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_stats);
        db = AppDatabase.getInstance(getApplicationContext());
        findViewById(R.id.btnCloseStats).setOnClickListener(v -> out());
        load();
    }

    private void load() {
        tasker.execute(() -> {
            try {
                long since = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000);
                List<IntakeRecord> list = db.pillDao().recent(since);
                int s = getS(list);
                int p = getP(list);
                runOnUiThread(() -> {
                    if (!isFinishing()) {
                        draw(s, p);
                        line(list);
                    }
                });
            } catch (Exception e) {
                Log.e("Stats", "err", e);
            }
        });
    }

    private void draw(int s, int p) {
        ProgressBar bar = findViewById(R.id.statsProgressBar);
        TextView tvP = findViewById(R.id.tvProgressPercent);
        TextView tvS = findViewById(R.id.tvStreakCount);
        if (bar != null) bar.setProgress(p);
        if (tvP != null) tvP.setText(p + "%");
        if (tvS != null) tvS.setText(getResources().getQuantityString(R.plurals.streak_days, s, s));
    }

    private void line(List<IntakeRecord> list) {
        LinearLayout l = findViewById(R.id.timelineContainer);
        if (l == null) return;
        l.removeAllViews();
        long t = System.currentTimeMillis() - (3L * 24 * 60 * 60 * 1000);
        float den = getResources().getDisplayMetrics().density;
        int sz = (int) (35 * den);
        for (IntakeRecord r : list) {
            if (r.timestamp < t) continue;
            View v = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
            lp.setMargins(10, 0, 10, 0);
            v.setLayoutParams(lp);
            v.setBackgroundColor("TAKEN".equals(r.status) ? 0xFF4CAF50 : 0xFFF44336);
            l.addView(v);
        }
    }

    private int getS(List<IntakeRecord> list) {
        if (list == null || list.isEmpty()) return 0;
        Map<String, Boolean> map = new HashMap<>();
        Calendar c = Calendar.getInstance();
        for (IntakeRecord r : list) {
            c.setTimeInMillis(r.timestamp);
            String k = c.get(Calendar.YEAR) + "_" + c.get(Calendar.DAY_OF_YEAR);
            boolean ok = "TAKEN".equals(r.status);
            if (map.containsKey(k)) {
                if (!ok) map.put(k, false);
            } else map.put(k, ok);
        }
        Calendar cal = Calendar.getInstance();
        String today = cal.get(Calendar.YEAR) + "_" + cal.get(Calendar.DAY_OF_YEAR);
        if (Boolean.FALSE.equals(map.get(today))) return 0;
        if (!map.containsKey(today)) cal.add(Calendar.DAY_OF_YEAR, -1);
        int n = 0;
        while (true) {
            String key = cal.get(Calendar.YEAR) + "_" + cal.get(Calendar.DAY_OF_YEAR);
            if (Boolean.TRUE.equals(map.get(key))) {
                n++;
                cal.add(Calendar.DAY_OF_YEAR, -1);
            } else break;
        }
        return n;
    }

    private int getP(List<IntakeRecord> list) {
        if (list == null || list.isEmpty()) return 0;
        long w = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000);
        int ok = 0, total = 0;
        for (IntakeRecord r : list) {
            if (r.timestamp >= w) {
                total++;
                if ("TAKEN".equals(r.status)) ok++;
            }
        }
        return total == 0 ? 0 : (ok * 100) / total;
    }

    @Override
    public void onBackPressed() {
        out();
    }

    private void out() {
        finish();
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        tasker.shutdownNow();
    }
}
