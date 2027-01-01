package com.mn3mpea.salah;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.List;

/**
 * ورد اليوم بالنص مش بالصور: بيعرض نص صفحة المصحف (١..٦٠٤) بخط المصحف،
 * وبيفتح على نصيب الصلاة الحالية بس، وفيه شريط تختار منه صلاة تانية.
 */
public class WirdActivity extends Activity {

    private static final String[] PRAYERS = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int[] ORDER = {PrayerTimes.FAJR, PrayerTimes.DHUHR, PrayerTimes.ASR,
            PrayerTimes.MAGHRIB, PrayerTimes.ISHA};
    private static final int MIN_SIZE = 16, MAX_SIZE = 34;

    private int day;
    private int selected = 0;
    private int textSize;
    private LinearLayout pagesBox;
    private TextView sliceTitle;
    private final TextView[] chips = new TextView[5];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        day = Math.max(1, getIntent().getIntExtra("day", 1));
        selected = currentPrayer();
        textSize = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("quran_size", 22);

        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        box.setPadding(pad, pad, pad, pad);

        int days = Math.max(1, Khatma.days(this));
        TextView title = new TextView(this);
        title.setText("ورد اليوم " + Quran.arabicNum(day) + " - اليوم " + Quran.arabicNum(day)
                + " من " + Quran.arabicNum(days));
        title.setTextSize(24);
        title.setTypeface(Type.display(this));
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Ui.col(this, R.attr.appGold));
        box.addView(title);

        int startPage = Khatma.targetByDay(this, day - 1) + 1;
        int endPage = Math.max(startPage, Khatma.targetByDay(this, day));
        TextView sub = new TextView(this);
        sub.setText("ورد النهاردة كله: صفحة " + Quran.arabicNum(startPage)
                + " إلى " + Quran.arabicNum(endPage));
        sub.setTextSize(13);
        sub.setGravity(Gravity.CENTER);
        sub.setTextColor(Ui.col(this, R.attr.appDim));
        sub.setPadding(0, dp(4), 0, dp(10));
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
            chip.setPadding(dp(6), dp(8), dp(6), dp(8));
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

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, dp(6));

        TextView smaller = new TextView(this);
        smaller.setText("أ-");
        smaller.setTextSize(14);
        smaller.setGravity(Gravity.CENTER);
        smaller.setPadding(dp(10), dp(6), dp(10), dp(6));
        smaller.setBackgroundResource(R.drawable.bg_card);
        smaller.setTextColor(Ui.col(this, R.attr.appFg));
        smaller.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                changeSize(-2);
            }
        });
        row.addView(smaller);

        sliceTitle = new TextView(this);
        sliceTitle.setText("");
        sliceTitle.setTextSize(15);
        sliceTitle.setTypeface(null, Typeface.BOLD);
        sliceTitle.setGravity(Gravity.CENTER);
        sliceTitle.setTextColor(Ui.col(this, R.attr.appFg));
        row.addView(sliceTitle, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView bigger = new TextView(this);
        bigger.setText("أ+");
        bigger.setTextSize(14);
        bigger.setGravity(Gravity.CENTER);
        bigger.setPadding(dp(10), dp(6), dp(10), dp(6));
        bigger.setBackgroundResource(R.drawable.bg_card);
        bigger.setTextColor(Ui.col(this, R.attr.appFg));
        bigger.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                changeSize(2);
            }
        });
        row.addView(bigger);
        box.addView(row);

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
        lp.topMargin = dp(16);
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

    private void changeSize(int delta) {
        textSize = Math.max(MIN_SIZE, Math.min(MAX_SIZE, textSize + delta));
        getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putInt("quran_size", textSize).apply();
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
        for (int page = sl[0]; page <= sl[1]; page++) {
            pagesBox.addView(pageView(page));
        }
    }

    /** صفحة مصحف كنص: عنوان الصفحة، واسم السورة لو بدأت فيها، وآياتها بأرقامها. */
    private View pageView(int page) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(14), dp(10), dp(14), dp(14));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);

        TextView head = new TextView(this);
        head.setText("صفحة " + Quran.arabicNum(page));
        head.setTextSize(12);
        head.setTextColor(Ui.col(this, R.attr.appDim));
        head.setGravity(Gravity.CENTER);
        head.setPadding(0, 0, 0, dp(8));
        card.addView(head);

        List<int[]> ayat = QuranText.pageAyahs(this, page);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        int currentSurah = -1;
        for (int[] ref : ayat) {
            int surah = ref[0], ayah = ref[1];
            // عنوان السورة والبسملة بيظهروا بس لو السورة فعلا بادئة في الصفحة دي
            if (surah != currentSurah) {
                currentSurah = surah;
                if (ayah == 1) {
                    Quran.Surah s = Quran.surah(this, surah);
                    sb.append("سورة ").append(s == null ? "" : s.name).append("\n");
                    if (Quran.hasBismillah(surah)) {
                        sb.append("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ\n");
                    }
                }
            }
            String text = QuranText.ayahText(this, surah, ayah);
            sb.append(text);
            int numStart = sb.length();
            sb.append(" ﴿").append(Quran.arabicNum(ayah)).append("﴾ ");
            sb.setSpan(new ForegroundColorSpan(Ui.col(this, R.attr.appDim)), numStart, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new RelativeSizeSpan(0.7f), numStart, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        TextView body = new TextView(this);
        body.setText(sb);
        body.setTextSize(textSize);
        body.setTypeface(QuranText.font(this));
        body.setTextColor(Ui.col(this, R.attr.appFg));
        body.setLineSpacing(dp(10), 1.05f);
        body.setTextDirection(View.TEXT_DIRECTION_RTL);
        card.addView(body);
        return card;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
