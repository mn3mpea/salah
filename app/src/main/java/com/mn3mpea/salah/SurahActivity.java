package com.mn3mpea.salah;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** صفحة قراءة السورة: نص عربي RTL، أرقام الآيات، حجم خط يتغيّر، وعلامة مكان الوقوف. */
public class SurahActivity extends Activity {

    public static final String EXTRA_SURAH = "surah";
    public static final String EXTRA_AYAH = "ayah";
    /** لقطة شاشة فقط: بيفتح نافذة تنزيل السورة على طول. */
    public static final String EXTRA_DL = "dl";

    private static final int MIN_SIZE = 15;
    private static final int MAX_SIZE = 40;

    private Quran.Surah surah;
    private int textSize;
    private LinearLayout container;
    private ScrollView scroll;
    private TextView bismillahView;
    private final TextView[] ayahViews = new TextView[300];
    private int markedAyah = 0;
    private boolean tajweed;
    private TextView btnTajweed, btnListen, btnReciter;
    private Audio.Reciter reciter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_surah);
        Ui.tintLogo(this);

        int number = getIntent().getIntExtra(EXTRA_SURAH, 1);
        surah = Quran.surah(this, number);

        SharedPreferences p = getSharedPreferences(Ui.PREFS, MODE_PRIVATE);
        textSize = p.getInt("quran_size", 21);

        reciter = Audio.current(this);
        if (getIntent().getBooleanExtra(EXTRA_DL, false)) {
            Audio.Reciter af = null;
            for (Audio.Reciter rr : Audio.reciters(this)) {
                if ("alafasy".equals(rr.id)) af = rr;
            }
            if (af != null) reciter = af;
        }
        btnListen = findViewById(R.id.btnListen);
        btnReciter = findViewById(R.id.btnReciter);
        btnReciter.setText(reciter == null ? "القارئ" : reciter.name);
        btnListen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (reciter == null) return;
                AyahPlayer.stop();
                if (!Audio.has(reciter, surah.number)) {
                    Toast.makeText(SurahActivity.this, "القارئ ده مش مسجّل السورة دي — اختار قارئ تاني", Toast.LENGTH_LONG).show();
                    chooseReciter();
                    return;
                }
                Player.toggle(SurahActivity.this, reciter, surah.number, new Player.State() {
                    @Override
                    public void onState(boolean playing, String label) {
                        btnListen.setText(label);
                    }
                });
            }
        });
        if (getIntent().getBooleanExtra(EXTRA_DL, false)) {
            btnReciter.setText(reciter == null ? "" : reciter.name);
            btnReciter.postDelayed(new Runnable() {
                @Override
                public void run() {
                    downloadSurah();
                }
            }, 1200);
        }
        btnReciter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseReciter();
            }
        });

        tajweed = p.getBoolean("quran_tajweed", true);
        if (getIntent().hasExtra("tajweed")) tajweed = getIntent().getBooleanExtra("tajweed", true);
        btnTajweed = findViewById(R.id.btnTajweed);
        updateTajweedChip();
        btnTajweed.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tajweed = !tajweed;
                getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putBoolean("quran_tajweed", tajweed).apply();
                updateTajweedChip();
                int marked = markedAyah;
                buildAyat();
                highlight(marked);
            }
        });
        findViewById(R.id.btnLegend).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLegend();
            }
        });

        TextView name = findViewById(R.id.tvSurahName);
        TextView meta = findViewById(R.id.tvSurahMeta);
        name.setText("سورة " + surah.name);
        meta.setText(Quran.arabicNum(surah.number) + " · " + Quran.arabicNum(surah.ayat)
                + " آية · " + surah.place);

        container = findViewById(R.id.ayatContainer);
        scroll = findViewById(R.id.surahScroll);

        findViewById(R.id.btnPlus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                changeSize(2);
            }
        });
        findViewById(R.id.btnMinus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                changeSize(-2);
            }
        });
        findViewById(R.id.btnMark).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int s = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("qbm_surah", 0);
                int a = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("qbm_ayah", 0);
                if (s == surah.number && a > 0 && ayahViews[a] != null) {
                    scrollTo(ayahViews[a]);
                    Toast.makeText(SurahActivity.this, "علامتك: آية " + Quran.arabicNum(a), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(SurahActivity.this, "مفيش علامة في السورة دي — دوس على أي آية عشان تحطها", Toast.LENGTH_LONG).show();
                }
            }
        });

        buildAyat();

        int jump = getIntent().getIntExtra(EXTRA_AYAH, -1);
        if (jump <= 0) {
            int s = p.getInt("qbm_surah", 0);
            jump = (s == surah.number) ? p.getInt("qbm_ayah", 0) : 0;
        }
        markedAyah = p.getInt("qbm_surah", 0) == surah.number ? p.getInt("qbm_ayah", 0) : 0;
        if (getIntent().hasExtra("tafsir")) {
            final int ta = getIntent().getIntExtra("tafsir", 1);
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    showTafsir(ta, ayahViews[ta]);
                }
            });
        }
        if (getIntent().hasExtra("picker")) {
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    chooseReciter();
                }
            });
        }
        final int target = jump;
        if (target > 0 && target < ayahViews.length && ayahViews[target] != null) {
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    highlight(target);
                    scrollTo(ayahViews[target]);
                }
            });
        }
    }

    private void buildAyat() {
        container.removeAllViews();
        if (Quran.hasBismillah(surah.number)) {
            bismillahView = new TextView(this);
            bismillahView.setText(Quran.bismillah(this));
            bismillahView.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize + 2);
            bismillahView.setTextColor(Ui.col(this, R.attr.appFg));
            bismillahView.setGravity(Gravity.CENTER);
            bismillahView.setPadding(0, 0, 0, dp(14));
            container.addView(bismillahView);
        }

        String[] ayat = tajweed ? Quran.tajweedAyat(this, surah.number) : Quran.ayat(this, surah.number);
        if (ayat.length == 0) ayat = Quran.ayat(this, surah.number);
        for (int i = 0; i < ayat.length; i++) {
            final int ayahNo = i + 1;
            TextView tv = new TextView(this);
            tv.setText(tajweed ? numberedTajweed(ayat[i], ayahNo) : numbered(ayat[i], ayahNo));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
            tv.setTextColor(Ui.col(this, R.attr.appFg));
            tv.setLineSpacing(dp(10), 1f);
            tv.setGravity(Gravity.RIGHT);
            tv.setPadding(dp(4), dp(6), dp(4), dp(6));
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showAyahMenu(ayahNo, (TextView) v);
                }
            });
            container.addView(tv);
            if (ayahNo < ayahViews.length) ayahViews[ayahNo] = tv;
        }
    }

    private void updateTajweedChip() {
        btnTajweed.setText(tajweed ? "التجويد: مفعّل" : "التجويد: مقفول");
    }

    private CharSequence numberedTajweed(String tagged, int ayahNo) {
        SpannableStringBuilder sb = new SpannableStringBuilder(Tajweed.build(tagged));
        int start = sb.length();
        sb.append(" ﴿").append(Quran.arabicNum(ayahNo)).append("﴾");
        sb.setSpan(new ForegroundColorSpan(Ui.col(this, R.attr.appDim)), start, sb.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new RelativeSizeSpan(0.78f), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    private void showLegend() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(10), dp(18), dp(6));
        for (String cls : Tajweed.CLASSES) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(6), 0, dp(6));
            TextView dot = new TextView(this);
            dot.setText("●●●");
            dot.setTextSize(13);
            dot.setTextColor(Tajweed.color(cls));
            row.addView(dot, new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
            TextView name = new TextView(this);
            name.setText(Tajweed.ruleName(cls));
            name.setTextSize(15);
            name.setTextColor(Ui.col(this, R.attr.appFg));
            row.addView(name);
            box.addView(row);
        }
        TextView note = new TextView(this);
        note.setText("الألوان دي جاية من نسخة التجويد المنشورة على Quran.com، مش تقدير مني.");
        note.setTextSize(12);
        note.setTextColor(Ui.col(this, R.attr.appDim));
        note.setPadding(0, dp(10), 0, dp(4));
        box.addView(note);

        android.widget.ScrollView sc = new android.widget.ScrollView(this);
        sc.addView(box);
        new AlertDialog.Builder(this).setTitle("دليل ألوان التجويد").setView(sc).setPositiveButton("تمام", null).show();
    }

    private CharSequence numbered(String text, int ayahNo) {
        String num = " ﴿" + Quran.arabicNum(ayahNo) + "﴾";
        SpannableString s = new SpannableString(text + num);
        int start = text.length() + 1;
        s.setSpan(new ForegroundColorSpan(Ui.col(this, R.attr.appDim)), start, s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new RelativeSizeSpan(0.78f), start, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    private void chooseReciter() {
        ReciterPicker.show(this, new ReciterPicker.OnPick() {
            @Override
            public void onPick(Audio.Reciter r) {
                reciter = r;
                Player.stop();
                btnListen.setText("استمع");
                btnReciter.setText(r.name);
                if (!Audio.has(r, surah.number)) {
                    Toast.makeText(SurahActivity.this, "القارئ ده مش مسجّل السورة دي — جرّب قارئ تاني", Toast.LENGTH_LONG).show();
                }
            }
        }, new Runnable() {
            @Override
            public void run() {
                downloadSurah();
            }
        });
    }

    /** تنزيل السورة للسماع بدون نت: بيوريك الحجم الأول، وقارئ واحد بس. */
    private void downloadSurah() {
        if (reciter == null) return;
        if (!Audio.offlineReciter(reciter)) {
            Toast.makeText(this, "التنزيل بدون نت متاح للعفاسي بس — باقي القراء بيبثوا من النت",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!Audio.has(reciter, surah.number)) {
            Toast.makeText(this, "القارئ ده مش مسجّل السورة دي", Toast.LENGTH_LONG).show();
            return;
        }
        if (Audio.localFile(this, reciter, surah.number).exists()) {
            Toast.makeText(this, "سورة " + surah.name + " متنزلة عندك بالفعل", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "بنجيب الحجم…", Toast.LENGTH_SHORT).show();
        final Audio.Reciter r = reciter;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final long size = Audio.remoteSize(r, surah.number);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        askDownload(r, size);
                    }
                });
            }
        }).start();
    }

    private void askDownload(final Audio.Reciter r, final long size) {
        String msg = size > 0
                ? "الحجم: " + Audio.sizeLabel(size) + "\nهتتحفظ جوّه التطبيق وتشتغل من غير نت خالص."
                : "هتتحفظ جوّه التطبيق وتشتغل من غير نت خالص. الحجم مش معروف دلوقتي.";
        new AlertDialog.Builder(this)
                .setTitle("سورة " + surah.name + " بدون نت")
                .setMessage(msg)
                .setPositiveButton("نزّل", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        Toast.makeText(SurahActivity.this, "بيتنزّل…", Toast.LENGTH_SHORT).show();
                        Audio.download(SurahActivity.this, r, surah.number, new Audio.Cb() {
                            @Override
                            public void onDone(final boolean ok) {
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        Toast.makeText(SurahActivity.this,
                                                ok ? "خلصت: سورة " + surah.name + " بقت بدون نت"
                                                        : "التنزيل مكملش، جرب تاني",
                                                Toast.LENGTH_LONG).show();
                                    }
                                });
                            }
                        });
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    /** لما تدوس على آية: تسمعها، تقرا تفسيرها، أو تحط علامة. */
    private void showAyahMenu(final int ayahNo, final TextView view) {
        final String[] items = {"استمع من هنا (آية آية)", "التفسير", "حط علامة هنا"};
        new AlertDialog.Builder(this)
                .setTitle("الآية " + Quran.arabicNum(ayahNo))
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        if (which == 0) playFrom(ayahNo);
                        else if (which == 1) showTafsir(ayahNo, view);
                        else mark(ayahNo, view);
                    }
                })
                .show();
    }

    /** تلاوة آية آية مع تعليم الآية اللي بتتقرا. */
    private void playFrom(final int startAyah) {
        if (reciter == null) return;
        if (!Audio.hasAyahAudio(reciter)) {
            Toast.makeText(this, "القارئ ده مش متاح آية آية - اختار العفاسي أو المنشاوي أو عبد الباسط أو الحصري",
                    Toast.LENGTH_LONG).show();
            chooseReciter();
            return;
        }
        Player.stop();
        AyahPlayer.start(reciter, surah.number, startAyah, surah.ayat, new AyahPlayer.Cb() {
            @Override
            public void onAyah(int ayah, boolean playing) {
                highlight(playing ? ayah : 0);
                if (playing && ayah < ayahViews.length && ayahViews[ayah] != null) {
                    scrollTo(ayahViews[ayah]);
                }
                btnListen.setText(playing ? "وقف التلاوة" : "استمع");
            }
        });
    }

    private void showTafsir(final int ayahNo, final TextView view) {
        android.widget.ScrollView sc = new android.widget.ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(12), dp(18), dp(6));
        TextView ed = new TextView(this);
        ed.setText("الآية " + Quran.arabicNum(ayahNo) + " · " + Tafsir.EDITION);
        ed.setTextSize(12);
        ed.setTextColor(Ui.col(this, R.attr.appDim));
        box.addView(ed);
        final TextView body = new TextView(this);
        body.setText("بيتحمّل…");
        body.setTextSize(16);
        body.setLineSpacing(dp(6), 1f);
        body.setTextColor(Ui.col(this, R.attr.appFg));
        body.setPadding(0, dp(10), 0, dp(6));
        box.addView(body);
        sc.addView(box);
        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("تفسير الآية")
                .setView(sc)
                .setPositiveButton("حط علامة هنا", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        mark(ayahNo, view);
                    }
                })
                .setNegativeButton("تمام", null)
                .create();
        dlg.show();
        Tafsir.fetch(this, surah.number, ayahNo, new Tafsir.Cb() {
            @Override
            public void onText(String text, boolean offline) {
                if (offline || text == null || text.trim().isEmpty()) {
                    body.setText("التفسير بيتحمّل من النت ومش متاح دلوقتي. القرآن والأذكار شغالين عادي بدون نت.");
                    return;
                }
                body.setText(text);
            }
        });
    }

    private void mark(int ayahNo, TextView view) {
        getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit()
                .putInt("qbm_surah", surah.number)
                .putInt("qbm_ayah", ayahNo)
                .apply();
        markedAyah = ayahNo;
        highlight(ayahNo);
        Toast.makeText(this, "تم الحفظ: سورة " + surah.name + " — آية " + Quran.arabicNum(ayahNo),
                Toast.LENGTH_SHORT).show();
    }

    private void highlight(int ayahNo) {
        int fg = Ui.col(this, R.attr.appFg);
        int tint = (fg & 0x00FFFFFF) | 0x1F000000;
        for (int i = 1; i < ayahViews.length; i++) {
            TextView v = ayahViews[i];
            if (v == null) continue;
            v.setBackgroundColor(i == ayahNo ? tint : 0);
        }
    }

    private void changeSize(int delta) {
        textSize = Math.max(MIN_SIZE, Math.min(MAX_SIZE, textSize + delta));
        getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putInt("quran_size", textSize).apply();
        int marked = markedAyah;
        buildAyat();
        highlight(marked);
        Toast.makeText(this, "حجم الخط: " + Quran.arabicNum(textSize), Toast.LENGTH_SHORT).show();
    }

    private void scrollTo(View v) {
        scroll.smoothScrollTo(0, Math.max(0, v.getTop() - dp(8)));
    }

    @Override
    protected void onPause() {
        AyahPlayer.stop();
        super.onPause();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
