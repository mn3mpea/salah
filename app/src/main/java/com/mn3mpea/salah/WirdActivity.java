package com.mn3mpea.salah;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Calendar;

/**
 * ورد اليوم: بيوريك نصيب الصلاة الحالية بس (٤ صفحات في اليوم العادي)،
 * وفيه شريط فوق تختار منه نصيب أي صلاة تانية، بدل ما العشرين صفحة يتفتحوا كلهم مرة واحدة.
 */
public class WirdActivity extends Activity {

    private static final String[] PRAYERS = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int[] ORDER = {PrayerTimes.FAJR, PrayerTimes.DHUHR, PrayerTimes.ASR,
            PrayerTimes.MAGHRIB, PrayerTimes.ISHA};

    private int day;
    private int selected = 0;
    private LinearLayout pagesBox;
    private TextView sliceTitle;
    private final TextView[] chips = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        day = Math.max(1, getIntent().getIntExtra("day", 1));
        selected = currentPrayer();

        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        box.setPadding(pad, pad, pad, pad);

        int days = Math.max(1, Khatma.days(this));
        TextView title = new TextView(this);
        title.setText("ورد اليوم " + Quran.arabicNum(day) + " - اليوم " + Quran.arabicNum(day)
                + " من " + Quran.arabicNum(days));
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Ui.col(this, R.attr.appFg));
        box.addView(title);

        int startPage = Khatma.targetByDay(this, day - 1) + 1;
        int endPage = Math.max(startPage, Khatma.targetByDay(this, day));
        TextView sub = new TextView(this);
        sub.setText("ورد النهاردة كله: صفحة " + Quran.arabicNum(startPage)
                + " إلى " + Quran.arabicNum(endPage));
        sub.setTextSize(13);
        sub.setGravity(Gravity.CENTER);
        sub.setTextColor(Ui.col(this, R.attr.appDim));
        sub.setPadding(0, dp(4), 0, dp(12));
        box.addView(sub);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        for (int k = 0; k < 5; k++) {
            final int idx = k;
            TextView chip = new TextView(this);
            chip.setText(PRAYERS[k]);
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(8), dp(8), dp(8), dp(8));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selected = idx;
                    renderSlice();
                }
            });
            chips[k] = chip;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), 0, dp(3), 0);
            bar.addView(chip, lp);
        }
        box.addView(bar);

        sliceTitle = new TextView(this);
        sliceTitle.setText("");
        sliceTitle.setTextSize(15);
        sliceTitle.setTypeface(null, Typeface.BOLD);
        sliceTitle.setGravity(Gravity.CENTER);
        sliceTitle.setTextColor(Ui.col(this, R.attr.appFg));
        sliceTitle.setPadding(0, dp(12), 0, dp(8));
        box.addView(sliceTitle);

        pagesBox = new LinearLayout(this);
        pagesBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(pagesBox);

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
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Khatma.markDay(WirdActivity.this, day);
                Toast.makeText(WirdActivity.this, "تم ✓ ربنا يتقبل", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        box.addView(done, lp);

        sc.addView(box);
        setContentView(sc);
        renderSlice();
    }

    /** الصلاة الحالية حسب وقت التليفون: آخر صلاة عدّت، وقبل الفجر يبقى العشاء. */
    private int currentPrayer() {
        try {
            android.content.SharedPreferences p = getSharedPreferences(Ui.PREFS, MODE_PRIVATE);
            int city = p.getInt("city", 0);
            int method = p.getInt("method", 0);
            if (city >= Cities.NAMES.length) city = 0;
            if (method < 0 || method >= PrayerTimes.METHOD_NAMES.length) method = 0;
            Calendar now = Calendar.getInstance();
            double tz = now.getTimeZone().getOffset(now.getTimeInMillis()) / 3600000.0;
            double[] t = PrayerTimes.times(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                    now.get(Calendar.DAY_OF_MONTH), Cities.LAT[city], Cities.LNG[city], tz, method);
            double cur = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0;
            int last = -1;
            for (int i = 0; i < 5; i++) {
                if (!Double.isNaN(t[ORDER[i]]) && cur >= t[ORDER[i]]) last = i;
            }
            return last < 0 ? 4 : last;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** يرسم نصيب الصلاة المختارة بس. */
    private void renderSlice() {
        for (int k = 0; k < 5; k++) {
            TextView chip = chips[k];
            if (chip == null) continue;
            boolean on = k == selected;
            chip.setBackgroundResource(on ? R.drawable.bg_button : R.drawable.bg_card);
            chip.setTextColor(on ? Ui.col(this, R.attr.appOnFg) : Ui.col(this, R.attr.appFg));
            chip.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        }
        int[] sl = Khatma.slice(this, day, selected);
        sliceTitle.setText(sl == null ? "مفيش نصيب للصلاة دي"
                : PRAYERS[selected] + ": صفحة " + Quran.arabicNum(sl[0]) + " إلى " + Quran.arabicNum(sl[1]));
        pagesBox.removeAllViews();
        if (sl == null) return;
        renderPages(pagesBox, sl[0], sl[1]);
    }

    private void renderPages(final LinearLayout box, int from, int to) {
        for (int page = from; page <= to; page++) {
            final int p = page;
            final LinearLayout holder = new LinearLayout(this);
            holder.setOrientation(LinearLayout.VERTICAL);
            holder.setPadding(0, 0, 0, dp(10));
            final TextView note = new TextView(this);
            note.setText("صفحة " + Quran.arabicNum(p) + " - بتتحمّل…");
            note.setTextSize(13);
            note.setTextColor(Ui.col(this, R.attr.appDim));
            holder.addView(note);
            box.addView(holder);
            Pages.load(this, p, new Pages.Cb() {
                @Override
                public void onPage(int pageNo, android.graphics.Bitmap bmp) {
                    if (bmp != null) {
                        holder.removeAllViews();
                        android.widget.ImageView iv = new android.widget.ImageView(WirdActivity.this);
                        iv.setImageBitmap(bmp);
                        iv.setAdjustViewBounds(true);
                        holder.addView(iv);
                    } else {
                        holder.removeAllViews();
                        note.setText("صفحة " + Quran.arabicNum(pageNo) + " محتاجة نت أول مرة - وده نصها:");
                        holder.addView(note);
                        pageText(box, pageNo);
                    }
                }
            });
        }
    }

    /** نص صفحة واحدة، لو الصورة مش متاحة. */
    private void pageText(LinearLayout box, int page) {
        String[] keys = readPages();
        if (keys == null || page > keys.length) return;
        int[] from = key(keys[page - 1]);
        int[] to = page < keys.length ? key(keys[page]) : null;
        if (from == null) return;
        int surah = from[0], ayah = from[1];
        int guard = 0;
        while (guard++ < 60) {
            if (to != null && (surah > to[0] || (surah == to[0] && ayah >= to[1]))) break;
            String line = ayahText(surah, ayah);
            if (line == null) break;
            TextView tv = text(line + "  ﴿" + Quran.arabicNum(ayah) + "﴾", 19);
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
