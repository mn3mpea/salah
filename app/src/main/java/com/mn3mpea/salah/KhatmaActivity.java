package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

/** شاشة الختمة: الخطة، ورد اليوم، والباقي. */
public class KhatmaActivity extends Activity {

    private TextView tvState, tvPortion, tvProgress, tvLeft, btnDone;
    private GridLayout grid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_khatma);

        if (getIntent().getBooleanExtra("demo", false) && !Khatma.active(this)) {
            Khatma.start(this, 30);
            Khatma.markDay(this, 5);
        }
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
        buildGrid(days);
        tvState.setText("الختمة في " + Quran.arabicNum(days) + " يوم — إنت في اليوم " + Quran.arabicNum(Math.min(day, days)));
        int portion = Khatma.todayPortion(this);
        if (Khatma.markedToday(this)) {
            tvPortion.setText("خلصت ورد النهاردة ✓ — دوس على أي يوم في الشبكة يعلّمه");
        } else {
            tvPortion.setText("ورد النهاردة " + Quran.arabicNum(portion) + " صفحة — دوس على اليوم تقرأ ورده");
        }
        int done = Khatma.done(this);
        int pct = (int) Math.round(done * 100.0 / Khatma.TOTAL_PAGES);
        tvProgress.setText("خلصت " + Quran.arabicNum(done) + " من " + Quran.arabicNum(Khatma.TOTAL_PAGES) + " صفحة (" + Quran.arabicNum(pct) + "٪)");
        int left = Khatma.left(this);
        int daysLeft = Math.max(0, days - day + 1);
        tvLeft.setText("الباقي " + Quran.arabicNum(left) + " صفحة في " + Quran.arabicNum(daysLeft) + " يوم");
        btnDone.setText(Khatma.markedToday(this) ? "ورد اليوم متسجل ✓" : "خلصت ورد النهاردة");
    }

    /** شبكة الأيام: كل مربع يوم، الأخضر يعني خلصت يومه. */
    private void buildGrid(int days) {
        if (days <= 0) {
            if (grid != null) grid.setVisibility(View.GONE);
            return;
        }
        if (grid == null) {
            grid = new GridLayout(this);
            grid.setColumnCount(6);
            android.view.ViewGroup parent = (android.view.ViewGroup) tvPortion.getParent();
            int idx = parent.indexOfChild(tvPortion);
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(14);
            parent.addView(grid, idx + 1, lp);
        }
        grid.setVisibility(View.VISIBLE);
        grid.removeAllViews();
        int donePages = Khatma.done(this);
        int today = Math.min(Khatma.dayIndex(this), days);
        for (int d = 1; d <= days; d++) {
            final int dayNo = d;
            boolean done = donePages >= Khatma.targetByDay(this, d);
            TextView cell = new TextView(this);
            cell.setText(Quran.arabicNum(d));
            cell.setTextSize(13);
            cell.setGravity(android.view.Gravity.CENTER);
            int size = dp(42);
            android.widget.GridLayout.LayoutParams lp = new android.widget.GridLayout.LayoutParams();
            lp.width = size;
            lp.height = size;
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(dp(10));
            bg.setColor(done ? 0xFF1B5E20 : Ui.col(this, R.attr.appLine));
            cell.setBackground(bg);
            cell.setTextColor(done ? 0xFFFFFFFF : Ui.col(this, R.attr.appFg));
            if (d == today && !done) bg.setStroke(dp(2), 0xFF3DDC84);
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    android.content.Intent i = new android.content.Intent(KhatmaActivity.this, WirdActivity.class);
                    i.putExtra("day", dayNo);
                    startActivity(i);
                }
            });
            grid.addView(cell, lp);
        }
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
