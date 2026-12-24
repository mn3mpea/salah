package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/** ورد اليوم: بيفتح صفحات الختمة نفسها جوه التطبيق، ومن هنا يعلّم اليوم كامل. */
public class WirdActivity extends Activity {

    private int day;
    private int startPage, endPage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        day = Math.max(1, getIntent().getIntExtra("day", 1));
        startPage = Khatma.targetByDay(this, day - 1) + 1;
        endPage = Math.max(startPage, Khatma.targetByDay(this, day));

        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("ورد اليوم " + Quran.arabicNum(day));
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Ui.col(this, R.attr.appFg));
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("صفحة " + Quran.arabicNum(startPage) + " إلى " + Quran.arabicNum(endPage));
        sub.setTextSize(13);
        sub.setGravity(Gravity.CENTER);
        sub.setTextColor(Ui.col(this, R.attr.appDim));
        sub.setPadding(0, dp(4), 0, dp(14));
        box.addView(sub);

        render(box);

        TextView done = new TextView(this);
        done.setText("خلصت ورد النهاردة ✓");
        done.setTextSize(16);
        done.setTypeface(null, Typeface.BOLD);
        done.setGravity(Gravity.CENTER);
        done.setPadding(dp(16), dp(16), dp(16), dp(16));
        done.setBackgroundResource(R.drawable.bg_button);
        done.setTextColor(Ui.col(this, R.attr.appOnFg));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        done.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                Khatma.markDay(WirdActivity.this, day);
                Toast.makeText(WirdActivity.this, "تم ✓ ربنا يتقبل", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        box.addView(done, lp);

        sc.addView(box);
        setContentView(sc);
    }

    private void render(LinearLayout box) {
        String[] keys = readPages();
        if (keys == null || keys.length < endPage) {
            box.addView(text("مفيش بيانات صفحات محفوظة.", 14));
            return;
        }
        int[] from = key(keys[startPage - 1]);
        int[] to = key(keys[Math.min(endPage, keys.length - 1)]);
        if (from == null) {
            box.addView(text("مش قادرين نحدد الصفحة.", 14));
            return;
        }
        int surah = from[0], ayah = from[1];
        int guard = 0;
        while (guard++ < 400) {
            if (to != null && (surah > to[0] || (surah == to[0] && ayah >= to[1]))) break;
            String line = ayahText(surah, ayah);
            if (line == null) break;
            TextView tv = text(line + "  ﴿" + Quran.arabicNum(ayah) + "﴾", 20);
            tv.setLineSpacing(dp(8), 1f);
            box.addView(tv);
            ayah++;
            int count = ayatInSurah(surah);
            if (ayah > count) {
                surah++;
                ayah = 1;
                if (surah > 114) break;
            }
        }
    }

    private TextView text(String s, int size) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(Ui.col(this, R.attr.appFg));
        tv.setPadding(0, 0, 0, dp(10));
        return tv;
    }

    private String[] readPages() {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    getAssets().open("quran/pages.txt"), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            return sb.toString().split("\n");
        } catch (Exception e) {
            return null;
        }
    }

    private int[] key(String s) {
        try {
            String[] p = s.trim().split(":");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])};
        } catch (Exception e) {
            return null;
        }
    }

    private String ayahText(int surah, int ayah) {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    getAssets().open(String.format(java.util.Locale.US, "quran/%03d.txt", surah)), "UTF-8"));
            String line;
            int i = 0;
            while ((line = r.readLine()) != null) {
                i++;
                if (i == ayah) {
                    r.close();
                    return line;
                }
            }
            r.close();
        } catch (Exception ignored) {
        }
        return null;
    }

    private int ayatInSurah(int surah) {
        for (Quran.Surah s : Quran.surahs(this)) if (s.number == surah) return s.ayat;
        return 0;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
