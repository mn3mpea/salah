package com.mn3mpea.salah;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** أذكار الصباح والمساء، ومع كل ذكر عدّاد بسيط للتكرار. */
public class AdhkarActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_adhkar);

        LinearLayout container = findViewById(R.id.adhkarContainer);
        List<Adhkar.Item> all = Adhkar.all(this);
        String section = "";
        for (Adhkar.Item item : all) {
            if (!item.section.equals(section)) {
                section = item.section;
                TextView header = new TextView(this);
                header.setText("morning".equals(section) ? "أذكار الصباح" : "أذكار المساء");
                header.setTextSize(19);
                header.setTypeface(null, Typeface.BOLD);
                header.setTextColor(Ui.col(this, R.attr.appFg));
                LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                hp.topMargin = dp(22);
                hp.bottomMargin = dp(6);
                container.addView(header, hp);
            }
            container.addView(buildCard(item));
        }
    }

    private View buildCard(final Adhkar.Item item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(16), dp(16), dp(16), dp(14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        card.setLayoutParams(params);

        TextView text = new TextView(this);
        text.setText(item.text);
        text.setTextSize(18);
        text.setTextColor(Ui.col(this, R.attr.appFg));
        text.setLineSpacing(dp(7), 1f);
        card.addView(text);

        TextView source = new TextView(this);
        source.setText("المصدر: " + item.source);
        source.setTextSize(12);
        source.setTextColor(Ui.col(this, R.attr.appDim));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(10);
        card.addView(source, sp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(10);
        card.addView(row, rp);

        final TextView count = new TextView(this);
        count.setText("التكرار: " + Quran.arabicNum(item.count) + " مرة");
        count.setTextSize(13);
        count.setTextColor(Ui.col(this, R.attr.appDim));
        row.addView(count, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView done = new TextView(this);
        done.setText("تم ٠/" + Quran.arabicNum(item.count));
        done.setTextSize(14);
        done.setTextColor(Ui.col(this, R.attr.appOnFg));
        done.setBackgroundResource(R.drawable.bg_button);
        done.setPadding(dp(14), dp(8), dp(14), dp(8));
        row.addView(done);

        final int[] n = {0};
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (n[0] < item.count) n[0]++;
                if (n[0] >= item.count) {
                    done.setText("تم ✓ " + Quran.arabicNum(item.count) + "/" + Quran.arabicNum(item.count));
                } else {
                    done.setText("تم " + Quran.arabicNum(n[0]) + "/" + Quran.arabicNum(item.count));
                }
            }
        });
        return card;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
