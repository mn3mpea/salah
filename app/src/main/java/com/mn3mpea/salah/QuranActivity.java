package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.List;

/** فهرس السور: ١١٤ سورة بأسمائها وأرقامها، وكارت «كمّل من حيث وقفت». */
public class QuranActivity extends Activity {

    private List<Quran.Surah> surahs;
    private LinearLayout storageCard;
    private TextView tvStorage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quran);
        Ui.tintLogo(this);

        surahs = Quran.surahs(this);

        ListView list = findViewById(R.id.surahList);
        list.setAdapter(new SurahAdapter());
        list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
                openSurah(surahs.get(position).number, -1);
            }
        });

        final LinearLayout resume = findViewById(R.id.resumeCard);
        TextView tvResume = findViewById(R.id.tvResume);
        SharedPreferences p = getSharedPreferences(Ui.PREFS, MODE_PRIVATE);
        final int bs = p.getInt("qbm_surah", 0);
        final int ba = p.getInt("qbm_ayah", 0);
        if (bs > 0 && bs <= Quran.SURAH_COUNT) {
            Quran.Surah s = Quran.surah(this, bs);
            resume.setVisibility(View.VISIBLE);
            tvResume.setText("سورة " + s.name + " — آية " + Quran.arabicNum(ba));
            resume.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSurah(bs, ba);
                }
            });
        } else {
            resume.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderStorage();
    }

    /** كارت المساحة: كام سورة متنزلة وكام ميجا، وفيه مسح. */
    private void renderStorage() {
        if (storageCard == null) {
            storageCard = findViewById(R.id.storageCard);
            tvStorage = findViewById(R.id.tvStorage);
            if (storageCard != null) {
                storageCard.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        clearDialog();
                    }
                });
            }
        }
        if (storageCard == null) return;
        int n = Audio.storedCount(this);
        if (n == 0) {
            storageCard.setVisibility(View.GONE);
            return;
        }
        storageCard.setVisibility(View.VISIBLE);
        tvStorage.setText("نزّلت " + Quran.arabicNum(n) + " سورة للسماع بدون نت — "
                + Audio.sizeLabel(Audio.storedBytes(this)) + "  ▾");
    }

    private void clearDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("التلاوة المتنزلة")
                .setMessage("نزّلت " + Quran.arabicNum(Audio.storedCount(this)) + " سورة، حجمها "
                        + Audio.sizeLabel(Audio.storedBytes(this))
                        + ". تحب تمسحها؟ السور هتفضل متاحة بالبث من النت زي الأول.")
                .setPositiveButton("امسح اللي نزّلته", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        Audio.clearAll(QuranActivity.this);
                        renderStorage();
                        android.widget.Toast.makeText(QuranActivity.this, "اتمسحت", android.widget.Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("سيبها", null)
                .show();
    }

    private void openSurah(int number, int ayah) {
        Intent i = new Intent(this, SurahActivity.class);
        i.putExtra(SurahActivity.EXTRA_SURAH, number);
        if (ayah > 0) i.putExtra(SurahActivity.EXTRA_AYAH, ayah);
        startActivity(i);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private class SurahAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return surahs.size();
        }

        @Override
        public Object getItem(int position) {
            return surahs.get(position);
        }

        @Override
        public long getItemId(int position) {
            return surahs.get(position).number;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Quran.Surah s = surahs.get(position);

            LinearLayout row = new LinearLayout(QuranActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(14), dp(12), dp(14));

            TextView num = new TextView(QuranActivity.this);
            num.setText(Quran.arabicNum(s.number));
            num.setTextSize(13);
            num.setTextColor(Ui.col(QuranActivity.this, R.attr.appGoldDim));
            num.setTypeface(Type.ui(QuranActivity.this));
            num.setGravity(Gravity.CENTER);
            row.addView(num, new LinearLayout.LayoutParams(dp(40), LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout text = new LinearLayout(QuranActivity.this);
            text.setOrientation(LinearLayout.VERTICAL);
            text.setPadding(dp(10), 0, 0, 0);

            TextView name = new TextView(QuranActivity.this);
            name.setText("سورة " + s.name);
            name.setTextSize(21);
            name.setTextColor(Ui.col(QuranActivity.this, R.attr.appFg));
            name.setTypeface(Type.display(QuranActivity.this));
            text.addView(name);

            TextView meta = new TextView(QuranActivity.this);
            meta.setText(Quran.arabicNum(s.ayat) + " آية · " + s.place);
            meta.setTextSize(12);
            meta.setTextColor(Ui.col(QuranActivity.this, R.attr.appDim));
            meta.setTypeface(Type.ui(QuranActivity.this));
            meta.setPadding(0, dp(3), 0, 0);
            text.addView(meta);

            row.addView(text, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            LinearLayout wrap = new LinearLayout(QuranActivity.this);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            View line = new View(QuranActivity.this);
            line.setBackgroundColor(Ui.col(QuranActivity.this, R.attr.appLine));
            wrap.addView(line, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1));
            return wrap;
        }
    }
}
