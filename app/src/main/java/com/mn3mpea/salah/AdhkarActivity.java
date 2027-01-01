package com.mn3mpea.salah;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * أذكار الصباح والمساء كاملة، كقسم لوحده: كل ذكر بنصه وعدده ومصدره،
 * وعدّاد بيرجع لورا لحد ما يخلص، والعدّاد محفوظ بيومه.
 */
public class AdhkarActivity extends Activity {

    public static final String EXTRA_SET = "set";

    private LinearLayout container;
    private ScrollView scroll;
    private TextView tvTabMorning, tvTabEvening, tvWindow, tvProgress, tvReset;
    private View indMorning, indEvening, barFill;
    private String section;
    private List<Adhkar.Item> items;
    private int[] counts;
    private final TextView[] countViews = new TextView[200];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_adhkar);

        container = findViewById(R.id.adhkarContainer);
        scroll = findViewById(R.id.adhkarScroll);
        tvTabMorning = findViewById(R.id.tvTabMorning);
        tvTabEvening = findViewById(R.id.tvTabEvening);
        tvWindow = findViewById(R.id.tvWindow);
        tvProgress = findViewById(R.id.tvProgress);
        tvReset = findViewById(R.id.tvReset);
        indMorning = findViewById(R.id.indMorning);
        indEvening = findViewById(R.id.indEvening);
        barFill = findViewById(R.id.barFill);

        String want = getIntent().getStringExtra(EXTRA_SET);
        section = (want != null) ? want : Adhkar.currentSet(this);

        tvTabMorning.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(Adhkar.MORNING);
            }
        });
        tvTabEvening.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                show(Adhkar.EVENING);
            }
        });
        tvReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Adhkar.reset(AdhkarActivity.this, section);
                show(section);
                Toast.makeText(AdhkarActivity.this, "العدّاد رجع من الأول", Toast.LENGTH_SHORT).show();
            }
        });

        show(section);
    }

    private void show(String which) {
        section = which;
        items = Adhkar.set(this, section);
        counts = Adhkar.counts(this, section);
        container.removeAllViews();

        boolean morning = Adhkar.MORNING.equals(section);
        tvTabMorning.setTextColor(morning ? Ui.col(this, R.attr.appGold) : Ui.col(this, R.attr.appDim));
        tvTabEvening.setTextColor(morning ? Ui.col(this, R.attr.appDim) : Ui.col(this, R.attr.appGold));
        tvTabMorning.setTypeface(morning ? Type.uiMedium(this) : Type.ui(this));
        tvTabEvening.setTypeface(morning ? Type.ui(this) : Type.uiMedium(this));
        indMorning.setBackgroundColor(Ui.col(this, morning ? R.attr.appGold : R.attr.appLine));
        indEvening.setBackgroundColor(Ui.col(this, morning ? R.attr.appLine : R.attr.appGold));
        tvWindow.setText("وقتها: " + Adhkar.window(section));

        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("مفيش أذكار متاحة");
            empty.setTextColor(Ui.col(this, R.attr.appDim));
            empty.setTextSize(15);
            container.addView(empty);
        }

        for (int i = 0; i < items.size(); i++) {
            container.addView(buildCard(i));
        }
        renderProgress();

        final int jump = Adhkar.firstUnfinished(this, section);
        scroll.post(new Runnable() {
            @Override
            public void run() {
                View v = container.getChildAt(jump);
                if (v != null && !Adhkar.finished(AdhkarActivity.this, section)) {
                    scroll.smoothScrollTo(0, Math.max(0, v.getTop() - dp(8)));
                } else {
                    scroll.smoothScrollTo(0, 0);
                }
            }
        });
    }

    private View buildCard(final int index) {
        final Adhkar.Item item = items.get(index);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(0, dp(26), 0, dp(22));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView text = new TextView(this);
        text.setText(item.text);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        text.setTypeface(Type.display(this));
        text.setTextColor(Ui.col(this, R.attr.appFg));
        text.setLineSpacing(dp(9), 1f);
        text.setGravity(Gravity.RIGHT);
        card.addView(text);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(16);
        card.addView(row, rp);

        TextView source = new TextView(this);
        source.setText(item.source);
        source.setTextSize(12);
        source.setTypeface(Type.ui(this));
        source.setTextColor(Ui.col(this, R.attr.appGoldDim));
        row.addView(source, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView counter = new TextView(this);
        counter.setTextSize(15);
        counter.setTypeface(Type.uiMedium(this));
        counter.setGravity(Gravity.CENTER);
        counter.setMinWidth(dp(64));
        counter.setPadding(dp(18), dp(8), dp(18), dp(8));
        row.addView(counter);
        if (index < countViews.length) countViews[index] = counter;

        paintCounter(index, counter);

        counter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (counts[index] >= item.count) return;
                counts[index]++;
                Adhkar.save(AdhkarActivity.this, section, counts);
                paintCounter(index, counter);
                renderProgress();
                if (counts[index] >= item.count) {
                    try {
                        android.os.Vibrator vb = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                        if (vb != null) vb.vibrate(14);
                    } catch (Throwable ignored) {
                    }
                }
                if (Adhkar.finished(AdhkarActivity.this, section)) {
                    Toast.makeText(AdhkarActivity.this, "خلصت " + Adhkar.name(section) + " ✓ ربنا يتقبل",
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        View line = new View(this);
        line.setBackgroundColor(Ui.col(this, R.attr.appLine));
        card.addView(line, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));

        return card;
    }

    /** العدّاد بيرجع لورا: بيوري الباقي، ولما يخلص بيتقفل بعلامة ذهبية. */
    private void paintCounter(int index, TextView counter) {
        Adhkar.Item item = items.get(index);
        int left = Math.max(0, item.count - counts[index]);
        if (left == 0) {
            counter.setText("تم ✓");
            counter.setTextColor(Ui.col(this, R.attr.appOnFg));
            counter.setBackgroundResource(R.drawable.bg_ring_done);
            counter.setBackgroundResource(R.drawable.bg_button);
        } else {
            counter.setText(Quran.arabicNum(left));
            counter.setTextColor(Ui.col(this, R.attr.appGold));
            counter.setBackgroundResource(R.drawable.bg_chip);
        }
    }

    private void renderProgress() {
        int total = items.size();
        int done = Adhkar.doneCount(this, section);
        tvProgress.setText(done >= total && total > 0
                ? "خلصت " + Adhkar.name(section) + " ✓"
                : Quran.arabicNum(done) + " من " + Quran.arabicNum(total));
        scroll.post(new Runnable() {
            @Override
            public void run() {
                int w = ((View) barFill.getParent()).getWidth();
                int total2 = items.size();
                int done2 = Adhkar.doneCount(AdhkarActivity.this, section);
                float f = total2 == 0 ? 0f : (float) done2 / total2;
                ViewGroup.LayoutParams lp = barFill.getLayoutParams();
                lp.width = Math.round(w * f);
                barFill.setLayoutParams(lp);
            }
        });
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
