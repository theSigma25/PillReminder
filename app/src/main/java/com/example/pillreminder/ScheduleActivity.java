package com.example.pillreminder;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.example.pillreminder.data.AppDatabase;
import com.example.pillreminder.data.Pill;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScheduleActivity extends AppCompatActivity {
    private final ExecutorService tasker = Executors.newSingleThreadExecutor();
    private Uri pic;
    private ImageView pre;
    private AppDatabase db;
    private ActivityResultLauncher<Intent> getPic;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_schedule);
        db = AppDatabase.getInstance(getApplicationContext());
        perms();
        getPic = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
            if (r.getResultCode() == RESULT_OK && r.getData() != null) {
                pic = r.getData().getData();
                if (pic != null) {
                    getContentResolver().takePersistableUriPermission(pic, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    if (pre != null) {
                        pre.setImageURI(pic);
                        pre.setVisibility(View.VISIBLE);
                    }
                }
            }
        });
        btns();
        findViewById(R.id.btnCloseSchedule).setOnClickListener(v -> out());
        load();
    }

    private void perms() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
            }
        }
    }

    private void btns() {
        int[] ids = {R.id.btnAddMon, R.id.btnAddTue, R.id.btnAddWed, R.id.btnAddThu, R.id.btnAddFri, R.id.btnAddSat, R.id.btnAddSun};
        int[] days = {2,3,4,5,6,7,1};
        for (int i = 0; i < ids.length; i++) {
            final int d = days[i];
            findViewById(ids[i]).setOnClickListener(v -> box(null, d));
        }
    }

    private void load() {
        tasker.execute(() -> {
            int[] days = {2,3,4,5,6,7,1};
            int[] ids = {R.id.containerMon, R.id.containerTue, R.id.containerWed, R.id.containerThu, R.id.containerFri, R.id.containerSat, R.id.containerSun};
            List<List<Pill>> list = new ArrayList<>();
            for (int d : days) list.add(db.pillDao().getByDay(d));
            runOnUiThread(() -> {
                if (isFinishing()) return;
                for (int i = 0; i < ids.length; i++) {
                    LinearLayout l = findViewById(ids[i]);
                    if (l != null) {
                        l.removeAllViews();
                        for (Pill p : list.get(i)) addRow(p, l);
                    }
                }
            });
        });
    }

    private void box(Pill p, int d) {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(p == null ? "Добавить" : "Изменить");
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(50, 20, 50, 10);
        final EditText input = new EditText(this);
        input.setHint("Название");
        if (p != null) input.setText(p.name);
        l.addView(input);
        final String[] t = {p == null ? "08:00" : p.time};
        final Button bt = new Button(this);
        bt.setText("Время: " + t[0]);
        bt.setOnClickListener(v -> {
            new TimePickerDialog(this, (view, h, m) -> {
                t[0] = String.format(Locale.getDefault(), "%02d:%02d", h, m);
                bt.setText("Время: " + t[0]);
            }, 8, 0, true).show();
        });
        l.addView(bt);
        final Button bi = new Button(this);
        bi.setText("Фото");
        pre = new ImageView(this);
        pre.setLayoutParams(new LinearLayout.LayoutParams(250, 250));
        if (p != null && p.imageUri != null) {
            pic = Uri.parse(p.imageUri);
            pre.setImageURI(pic);
        } else {
            pic = null;
            pre.setVisibility(View.GONE);
        }
        bi.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            getPic.launch(i);
        });
        l.addView(bi);
        l.addView(pre);
        b.setView(l);
        b.setPositiveButton("ОК", (dia, w) -> {
            String n = input.getText().toString().trim();
            if (!n.isEmpty()) save(p, n, t[0], d, pic);
        });
        b.setNegativeButton("Отмена", null);
        if (p != null) b.setNeutralButton("Удалить", (dia, w) -> del(p));
        b.show();
    }

    private void del(Pill p) {
        tasker.execute(() -> {
            db.pillDao().rem(p);
            runOnUiThread(this::load);
        });
    }

    private void save(Pill old, String n, String t, int d, Uri u) {
        tasker.execute(() -> {
            String s = u != null ? u.toString() : null;
            if (old == null) {
                Pill p = new Pill(n, t, d, s);
                p.id = (int) db.pillDao().add(p);
                AlarmHelper.set(this, p);
            } else {
                old.name = n; old.time = t; old.imageUri = s;
                db.pillDao().upd(old);
                AlarmHelper.set(this, old);
            }
            runOnUiThread(this::load);
        });
    }

    private void addRow(Pill p, LinearLayout l) {
        TextView tv = new TextView(this);
        tv.setText("⏰ " + p.time + " — " + p.name);
        tv.setPadding(10, 20, 10, 20);
        tv.setOnClickListener(v -> box(p, p.dayOfWeek));
        l.addView(tv);
    }

    private void out() {
        finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    @Override
    public void onBackPressed() {
        out();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        tasker.shutdownNow();
    }
}
