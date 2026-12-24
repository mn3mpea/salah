package com.mn3mpea.salah;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** سبحة وعداد: دوس في أي مكان في الشاشة يزيد واحد. */
public class TasbeehActivity extends Activity {

    private TextView count, target;
    private int n;
    private int goal = 33;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        final SharedPreferences p = getSharedPreferences(Ui.PREFS, MODE_PRIVATE);
        n = p.getInt("tasbeeh", 0);
        goal = p.getInt("tasbeeh_goal", 33);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        int pad = dp(24);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("سبحة");
        title.setTextSize(22);
        title.setTextColor(Ui.col(this, R.attr.appFg));
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        count = new TextView(this);
        count.setTextSize(96);
        count.setGravity(Gravity.CENTER);
        count.setTextColor(Ui.col(this, R.attr.appFg));
        box.addView(count);

        target = new TextView(this);
        target.setTextSize(15);
        target.setGravity(Gravity.CENTER);
        target.setTextColor(Ui.col(this, R.attr.appDim));
        box.addView(target);

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setGravity(Gravity.CENTER);
        chips.setPadding(0, dp(20), 0, 0);
        for (final int g : new int[]{33, 99, 100}) {
            TextView chip = new TextView(this);
            chip.setText(Quran.arabicNum(g));
            chip.setTextSize(16);
            chip.setPadding(dp(18), dp(10), dp(18), dp(10));
            chip.setTextColor(Ui.col(this, R.attr.appFg));
            chip.setBackgroundResource(R.drawable.bg_chip);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(6), 0, dp(6), 0);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    goal = g;
                    p.edit().putInt("tasbeeh_goal", g).apply();
                    render();
                }
            });
            chips.addView(chip, lp);
        }
        box.addView(chips);

        TextView reset = new TextView(this);
        reset.setText("تصفير");
        reset.setTextSize(15);
        reset.setGravity(Gravity.CENTER);
        reset.setPadding(0, dp(26), 0, 0);
        reset.setTextColor(Ui.col(this, R.attr.appDim));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                n = 0;
                p.edit().putInt("tasbeeh", 0).apply();
                render();
            }
        });
        box.addView(reset);

        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                n++;
                p.edit().putInt("tasbeeh", n).apply();
                try {
                    Vibrator vb = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                    if (vb != null) vb.vibrate(n % goal == 0 ? 120 : 18);
                } catch (Throwable ignored) {
                }
                render();
            }
        });

        setContentView(box);
        render();
    }

    private void render() {
        if (n == 0) {
            count.setTextSize(34);
            count.setText("دوس في أي مكان تسبّح");
        } else {
            count.setTextSize(96);
            count.setText(Quran.arabicNum(n));
        }
        int left = goal - (n % goal);
        target.setText("الهدف " + Quran.arabicNum(goal) + " — فاضل " + Quran.arabicNum(left));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
