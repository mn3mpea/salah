package com.mn3mpea.salah;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;

/** سجل الصلوات: علّم على كل صلاة صليتها، وشوف آخر أسبوع. */
public class PrayerLogActivity extends Activity {

    private static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    private LinearLayout list;
    private TextView summary;
    private SharedPreferences p;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        p = getSharedPreferences("salah", MODE_PRIVATE);

        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("سجل الصلوات");
        title.setTextSize(22);
        title.setTextColor(Ui.col(this, R.attr.appFg));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, dp(6));
        box.addView(title);

        summary = new TextView(this);
        summary.setTextSize(14);
        summary.setTextColor(Ui.col(this, R.attr.appDim));
        summary.setGravity(Gravity.CENTER);
        summary.setPadding(0, 0, 0, dp(16));
        box.addView(summary);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        box.addView(list);

        sc.addView(box);
        setContentView(sc);
        render();
    }

    private String key(int dayOffset, int i) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -dayOffset);
        return "prayed_" + c.get(Calendar.YEAR) + "-" + (c.get(Calendar.MONTH) + 1) + "-"
                + c.get(Calendar.DAY_OF_MONTH) + "_" + i;
    }

    private void render() {
        list.removeAllViews();
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            final boolean on = p.getBoolean(key(0, i), false);
            TextView row = new TextView(this);
            row.setText((on ? "✓  " : "○  ") + NAMES[i]);
            row.setTextSize(19);
            row.setPadding(dp(16), dp(16), dp(16), dp(16));
            row.setTextColor(on ? 0xFF3DDC84 : Ui.col(this, R.attr.appFg));
            row.setBackgroundResource(R.drawable.bg_card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(10));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    p.edit().putBoolean(key(0, idx), !p.getBoolean(key(0, idx), false)).apply();
                    render();
                }
            });
            list.addView(row, lp);
        }
        int done = 0, total = 35;
        for (int d = 0; d < 7; d++) {
            for (int i = 0; i < 5; i++) if (p.getBoolean(key(d, i), false)) done++;
        }
        summary.setText("آخر ٧ أيام: " + Quran.arabicNum(done) + " من " + Quran.arabicNum(total) + " صلاة");
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
