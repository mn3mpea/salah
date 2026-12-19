package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** شاشة الختمة: الخطة، ورد اليوم، والباقي. */
public class KhatmaActivity extends Activity {

    private TextView tvState, tvPortion, tvProgress, tvLeft, btnDone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_khatma);

        tvState = findViewById(R.id.tvKhState);
        tvPortion = findViewById(R.id.tvKhPortion);
        tvProgress = findViewById(R.id.tvKhProgress);
        tvLeft = findViewById(R.id.tvKhLeft);
        btnDone = findViewById(R.id.btnKhDone);

        btnDone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Khatma.active(KhatmaActivity.this)) {
                    chooseDays();
                    return;
                }
                if (Khatma.markedToday(KhatmaActivity.this)) {
                    Toast.makeText(KhatmaActivity.this, "ورد اليوم متسجل خلاص", Toast.LENGTH_SHORT).show();
                    return;
                }
                Khatma.markToday(KhatmaActivity.this);
                Toast.makeText(KhatmaActivity.this, "تم ✓ ربنا يتقبل", Toast.LENGTH_SHORT).show();
                render();
            }
        });

        findViewById(R.id.btnKhPlan).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseDays();
            }
        });
        findViewById(R.id.btnKhReset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Khatma.reset(KhatmaActivity.this);
                render();
            }
        });
    }

    private void chooseDays() {
        final String[] items = {"٣٠ يوم", "٦٠ يوم", "٩٠ يوم", "عدد تاني"};
        new AlertDialog.Builder(this)
                .setTitle("الختمة في كام يوم؟")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which < 3) {
                            Khatma.start(KhatmaActivity.this, which == 0 ? 30 : which == 1 ? 60 : 90);
                            render();
                        } else {
                            askCustom();
                        }
                    }
                })
                .show();
    }

    private void askCustom() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("مثال: 45");
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(input);
        new AlertDialog.Builder(this)
                .setTitle("عدد الأيام")
                .setView(box)
                .setPositiveButton("ابدأ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            int d = Integer.parseInt(input.getText().toString().trim());
                            if (d < 1) d = 1;
                            if (d > 604) d = 604;
                            Khatma.start(KhatmaActivity.this, d);
                            render();
                        } catch (Exception ignored) {
                        }
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void render() {
        if (!Khatma.active(this)) {
            tvState.setText("مفيش ختمة شغالة");
            tvPortion.setText("اختار الختمة في كام يوم وابدأ.");
            tvProgress.setText("");
            tvLeft.setText("");
            btnDone.setText("ابدأ ختمة");
            return;
        }
        int day = Khatma.dayIndex(this);
        int days = Khatma.days(this);
        tvState.setText("الختمة في " + Quran.arabicNum(days) + " يوم — إنت في اليوم " + Quran.arabicNum(Math.min(day, days)));
        int portion = Khatma.todayPortion(this);
        int daily = (int) Math.round(Khatma.TOTAL_PAGES / (double) days);
        if (Khatma.markedToday(this)) {
            tvPortion.setText("ورد اليوم متسجل ✓ — ورد بكرة حوالي " + Quran.arabicNum(daily) + " صفحة");
        } else if (portion > daily) {
            tvPortion.setText("ورد النهاردة " + Quran.arabicNum(portion) + " صفحة (فيه " + Quran.arabicNum(portion - daily) + " صفحة متأخرة)");
        } else {
            tvPortion.setText("ورد النهاردة " + Quran.arabicNum(portion) + " صفحة");
        }
        int done = Khatma.done(this);
        int pct = (int) Math.round(done * 100.0 / Khatma.TOTAL_PAGES);
        tvProgress.setText("خلصت " + Quran.arabicNum(done) + " من " + Quran.arabicNum(Khatma.TOTAL_PAGES) + " صفحة (" + Quran.arabicNum(pct) + "٪)");
        int left = Khatma.left(this);
        int daysLeft = Math.max(0, days - day + 1);
        tvLeft.setText("الباقي " + Quran.arabicNum(left) + " صفحة في " + Quran.arabicNum(daysLeft) + " يوم");
        btnDone.setText(Khatma.markedToday(this) ? "ورد اليوم متسجل ✓" : "خلصت ورد النهاردة");
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
