package com.mn3mpea.salah;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class DuasActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_duas);

        LinearLayout container = findViewById(R.id.duasContainer);
        String section = "";
        for (Duas.Dua dua : Duas.ALL) {
            if (!dua.section.equals(section)) {
                section = dua.section;
                TextView header = new TextView(this);
                header.setText("quran".equals(section) ? "من القرآن الكريم" : "من صحيح البخاري ومسلم");
                header.setTextSize(15);
                header.setTextColor(Ui.col(this, R.attr.appDim));
                LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                hp.topMargin = dp(18);
                hp.bottomMargin = dp(8);
                container.addView(header, hp);
            }
            container.addView(buildCard(dua));
        }
    }

    private View buildCard(Duas.Dua dua) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        card.setLayoutParams(params);

        TextView title = new TextView(this);
        title.setText(dua.title);
        title.setTextSize(16);
        title.setTextColor(Ui.col(this, R.attr.appFg));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(title);

        TextView text = new TextView(this);
        text.setText(dua.text);
        text.setTextSize(19);
        text.setTextColor(Ui.col(this, R.attr.appFg));
        text.setLineSpacing(dp(8), 1f);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = dp(10);
        card.addView(text, tp);

        TextView source = new TextView(this);
        source.setText(dua.source);
        source.setTextSize(13);
        source.setTextColor(Ui.col(this, R.attr.appDim));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(10);
        card.addView(source, sp);

        return card;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
