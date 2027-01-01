package com.mn3mpea.salah;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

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

    private String dayLabel(int offset) {
        if (offset == 0) return "اليوم";
        if (offset == 1) return "أمس";
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -offset);
        String name = new SimpleDateFormat("EEEE", new Locale("ar")).format(c.getTime());
        String day = new SimpleDateFormat("d MMM", new Locale("ar")).format(c.getTime());
        return name + " · " + day;
    }

    private void render() {
        list.removeAllViews();
        for (int d = 0; d < 7; d++) {
            final int day = d;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));

            TextView label = new TextView(this);
            label.setText(dayLabel(d));
            label.setTextSize(15);
            label.setTextColor(d == 0 ? Ui.col(this, R.attr.appFg) : Ui.col(this, R.attr.appDim));
            card.addView(label, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            for (int i = 0; i < 5; i++) {
                final int idx = i;
                final boolean on = p.getBoolean(key(day, idx), false);
                TextView tick = new TextView(this);
                tick.setText(on ? "✓" : "○");
                tick.setTextSize(17);
                tick.setGravity(Gravity.CENTER);
                tick.setTextColor(on ? Ui.col(this, R.attr.appGreen) : Ui.col(this, R.attr.appDim));
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(34), dp(34));
                tick.setLayoutParams(tp);
                tick.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        p.edit().putBoolean(key(day, idx), !p.getBoolean(key(day, idx), false)).apply();
                        render();
                    }
                });
                card.addView(tick);
            }

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(10));
            list.addView(card, lp);
        }

        int done = 0, total = 35;
        for (int d = 0; d < 7; d++) {
            for (int i = 0; i < 5; i++) if (p.getBoolean(key(d, i), false)) done++;
        }
        summary.setText(Quran.arabicNum(done) + " من " + Quran.arabicNum(total) + " صلاة  ·  آخر ٧ أيام");
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
