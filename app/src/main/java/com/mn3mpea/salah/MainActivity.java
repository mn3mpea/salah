package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * الشاشة الرئيسية: الصلاة الجاية والوقت الباقي هو أكبر حاجة في الشاشة،
 * وباقي التطبيق ساكت حواليه: مواقيت النهاردة، الورد، والأذكار.
 */
public class MainActivity extends Activity {

    private static final String PREFS = "salah";
    private static boolean dedicationShown = false;
    private static final String[] PRAYER_NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int[] PRAYERS = {PrayerTimes.FAJR, PrayerTimes.DHUHR, PrayerTimes.ASR,
            PrayerTimes.MAGHRIB, PrayerTimes.ISHA};
    private static final int[] SHOWN = {PrayerTimes.FAJR, PrayerTimes.SUNRISE, PrayerTimes.DHUHR,
            PrayerTimes.ASR, PrayerTimes.MAGHRIB, PrayerTimes.ISHA};

    private final Handler handler = new Handler();
    private int cityIndex = 0;
    private int methodIndex = 0;
    private double lat = Cities.LAT[0];
    private double lng = Cities.LNG[0];
    private String placeLabel = Cities.NAMES[0];

    private TextView tvHijri, tvDate, tvNextName, tvNextTime, rowStatus, rowNotif, rowPlace, rowMethod, rowTheme, rowUpdate, rowAbout;
    private TextView tvHero, tvHeroUnit, tvPlaceLine;
    private TextView tvWirdTitle, tvWirdBody, tvWirdProgress, btnWirdDone;
    private TextView tvSebha, tvAdhkarCount, tvAdhkarHint, tvAdhkarTitle;
    private LinearLayout updateCard, timesContainer;
    private TextView tvUpdateTitle, tvUpdateNotes;
    private View heroBar;
    private final TextView[] timeViews = new TextView[6];
    private final TextView[] nameViews = new TextView[6];

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            render();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Defaults.apply(this);
        AdhanVolume.recoverStale(this);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        cityIndex = prefs.getInt("city", 0);
        methodIndex = prefs.getInt("method", 0);
        if (cityIndex >= Cities.NAMES.length) cityIndex = 0;
        if (methodIndex < 0 || methodIndex >= PrayerTimes.METHOD_NAMES.length) methodIndex = 0;

        tvDate = findViewById(R.id.tvDate);
        tvHijri = findViewById(R.id.tvHijri);
        tvNextName = findViewById(R.id.tvNextName);
        tvNextTime = findViewById(R.id.tvNextTime);
        tvHero = findViewById(R.id.tvHero);
        tvHeroUnit = findViewById(R.id.tvHeroUnit);
        tvHero.setTypeface(Type.uiLight(this));
        tvPlaceLine = findViewById(R.id.tvPlaceLine);
        tvSebha = findViewById(R.id.tvSebha);
        tvAdhkarCount = findViewById(R.id.tvAdhkarCount);
        tvAdhkarHint = findViewById(R.id.tvAdhkarHint);
        tvAdhkarTitle = findViewById(R.id.tvAdhkarTitle);
        rowStatus = findViewById(R.id.rowStatus);
        rowNotif = findViewById(R.id.rowNotif);
        rowPlace = findViewById(R.id.rowCity);
        rowMethod = findViewById(R.id.rowMethod);
        rowTheme = findViewById(R.id.rowTheme);
        rowUpdate = findViewById(R.id.rowUpdate);
        rowAbout = findViewById(R.id.rowAbout);
        tvWirdTitle = findViewById(R.id.tvWirdTitle);
        tvWirdBody = findViewById(R.id.tvWirdBody);
        tvWirdProgress = findViewById(R.id.tvWirdProgress);
        btnWirdDone = findViewById(R.id.btnWirdDone);
        heroBar = findViewById(R.id.heroBar);
        updateCard = findViewById(R.id.updateCard);
        tvUpdateTitle = findViewById(R.id.tvUpdateTitle);
        tvUpdateNotes = findViewById(R.id.tvUpdateNotes);
        timesContainer = findViewById(R.id.timesContainer);

        buildTimeRow();

        findViewById(R.id.rowSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        findViewById(R.id.btnDuas).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DuasActivity.class));
            }
        });
        findViewById(R.id.btnAdhkar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAdhkar(null);
            }
        });
        TextView rowSebha = findViewById(R.id.rowSebha);
        rowSebha.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int n = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("tasbeeh", 0) + 1;
                getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putInt("tasbeeh", n).apply();
                try {
                    android.os.Vibrator vb = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                    if (vb != null) vb.vibrate(16);
                } catch (Throwable ignored) {
                }
                renderSebha();
            }
        });
        rowSebha.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putInt("tasbeeh", 0).apply();
                renderSebha();
                Toast.makeText(MainActivity.this, "السبحة رجعت من الأول", Toast.LENGTH_SHORT).show();
                return true;
            }
        });
        findViewById(R.id.cardSebha).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int n = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("tasbeeh", 0) + 1;
                getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putInt("tasbeeh", n).apply();
                try {
                    android.os.Vibrator vb = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                    if (vb != null) vb.vibrate(16);
                } catch (Throwable ignored) {
                }
                renderSebha();
            }
        });
        findViewById(R.id.cardSebha).setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                startActivity(new Intent(MainActivity.this, TasbeehActivity.class));
                return true;
            }
        });
        findViewById(R.id.cardAdhkar).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAdhkar(null);
            }
        });
        findViewById(R.id.cardWird).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, KhatmaActivity.class));
            }
        });
        findViewById(R.id.btnKhatma).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, KhatmaActivity.class));
            }
        });
        btnWirdDone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Khatma.active(MainActivity.this)) {
                    startActivity(new Intent(MainActivity.this, KhatmaActivity.class));
                    return;
                }
                if (Khatma.markedToday(MainActivity.this)) return;
                Khatma.markToday(MainActivity.this);
                Toast.makeText(MainActivity.this, "تم ✓ ربنا يتقبل", Toast.LENGTH_SHORT).show();
                renderWird();
            }
        });
        tvWirdBody.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, KhatmaActivity.class));
            }
        });
        findViewById(R.id.btnQuran).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, QuranActivity.class));
            }
        });
        findViewById(R.id.btnQa).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, QaActivity.class));
            }
        });
        findViewById(R.id.btnQibla).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, QiblaActivity.class));
            }
        });
        findViewById(R.id.btnTasbeeh).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TasbeehActivity.class));
            }
        });
        findViewById(R.id.btnPrayerLog).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, PrayerLogActivity.class));
            }
        });
        findViewById(R.id.rowUpdate).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkUpdate(true);
            }
        });
        findViewById(R.id.btnUpdate).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                installUpdate();
            }
        });

        if (getIntent().getBooleanExtra("upd", false)) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    updateCard.setVisibility(View.VISIBLE);
                    tvUpdateTitle.setText("فيه نسخة جديدة: 9.9");
                    tvUpdateNotes.setText("الحجم: ٣٦٫٨ ميجا. هيتثبت فوق النسخة القديمة من غير ما تمسح حاجة.");
                    installUpdate();
                }
            }, 2500);
        }

        Ping.open(this);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                checkUpdate(false);
            }
        }, 1500);

        if (!dedicationShown) {
            dedicationShown = true;
            startActivity(new Intent(this, DedicationActivity.class));
        } else if (!prefs.getBoolean("onboarded", false)) {
            startActivity(new Intent(this, WelcomeActivity.class));
        }
    }

    private void openAdhkar(String which) {
        Intent i = new Intent(MainActivity.this, AdhkarActivity.class);
        if (which != null) i.putExtra(AdhkarActivity.EXTRA_SET, which);
        startActivity(i);
    }

    /** ورد الختمة النهاردة — سطر واحد هادي. */
    private void renderWird() {
        if (!Khatma.active(this)) {
            tvWirdTitle.setText("ورد الختمة");
            tvWirdBody.setText("مفيش ختمة شغالة — ابدأ ختمة ووردك هيظهر هنا كل يوم");
            tvWirdProgress.setText("");
            btnWirdDone.setText("ابدأ ختمة");
            btnWirdDone.setEnabled(true);
            return;
        }
        int days = Khatma.days(this);
        int day = Math.max(1, Math.min(Khatma.dayIndex(this), days));
        int done = Khatma.done(this);
        int portion = Khatma.todayPortion(this);
        boolean marked = Khatma.markedToday(this);
        tvWirdTitle.setText("ورد النهاردة · اليوم " + Quran.arabicNum(day) + " من " + Quran.arabicNum(days));
        if (marked) {
            tvWirdBody.setText("خلصت ورد النهاردة ✓ ربنا يتقبل");
        } else if (portion <= 0) {
            tvWirdBody.setText("إنت متقدّم عن الجدول — كمّل براحتك");
        } else {
            int from = done + 1;
            int to = Math.min(Khatma.TOTAL_PAGES, done + portion);
            tvWirdBody.setText("من صفحة " + Quran.arabicNum(from) + " لصفحة " + Quran.arabicNum(to)
                    + " · " + Quran.arabicNum(portion) + (portion >= 3 && portion <= 10 ? " صفحات" : " صفحة"));
        }
        tvWirdProgress.setText("خلصت " + Quran.arabicNum(done) + " من "
                + Quran.arabicNum(Khatma.TOTAL_PAGES) + " صفحة");
        btnWirdDone.setText(marked ? "متسجل ✓" : "تم، خلّصت الورد");
        btnWirdDone.setEnabled(!marked);
        btnWirdDone.setTextColor(Ui.col(this, marked ? R.attr.appDim : R.attr.appGold));
    }

    private void renderSebha() {
        int n = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("tasbeeh", 0);
        if (tvSebha != null) tvSebha.setText(Quran.arabicNum(n));
        TextView row = findViewById(R.id.rowSebha);
        if (row != null) {
            row.setText("السبحة: " + Quran.arabicNum(n) + "  ·  دوس تسبّح (اضغط مطوّل تصفّر)");
        }
    }

    /** مواقيت النهاردة: سطر لكل صلاة زي ما كانت. */
    private void buildTimeRow() {
        timesContainer.removeAllViews();
        for (int i = 0; i < 6; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(13), 0, dp(13));

            TextView name = new TextView(this);
            name.setText(PRAYER_NAMES[i]);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView time = new TextView(this);
            time.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            row.addView(time, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            timesContainer.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            View line = new View(this);
            line.setBackgroundColor(Ui.col(this, R.attr.appLine));
            timesContainer.addView(line, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));

            nameViews[i] = name;
            timeViews[i] = time;
        }
    }

    private void useSavedPlace() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (cityIndex >= 0) {
            lat = Cities.LAT[cityIndex];
            lng = Cities.LNG[cityIndex];
            placeLabel = Cities.NAMES[cityIndex];
        } else {
            lat = prefs.getFloat("lat", (float) Cities.LAT[0]);
            lng = prefs.getFloat("lng", (float) Cities.LNG[0]);
            placeLabel = prefs.getBoolean("has_fix", false) ? "موقعي الحالي" : "موقعي الحالي (مش متاح — المعادي)";
        }
    }

    private void requestLocationIfNeeded() {
        if (cityIndex != -1) return;
        if (!LocationHelper.hasPermission(this)) {
            if (Build.VERSION.SDK_INT >= 23) {
                requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION",
                        "android.permission.ACCESS_COARSE_LOCATION"}, 22);
            }
            return;
        }
        LocationHelper.request(this, new LocationHelper.Callback() {
            @Override
            public void onLocation(double la, double lo) {
                lat = la;
                lng = lo;
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putFloat("lat", (float) la).putFloat("lng", (float) lo)
                        .putBoolean("has_fix", true).apply();
                placeLabel = "موقعي الحالي";
                render();
                PrayerAlarm.schedule(MainActivity.this, lat, lng, methodIndex);
            }
        });
    }

    private void render() {
        Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH) + 1;
        int day = now.get(Calendar.DAY_OF_MONTH);
        double tz = TimeZone.getDefault().getOffset(now.getTimeInMillis()) / 3600000.0;

        double[] t = PrayerTimes.times(year, month, day, lat, lng, tz, methodIndex);
        double cur = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0
                + now.get(Calendar.SECOND) / 3600.0;

        tvDate.setText(new SimpleDateFormat("EEEE d MMMM yyyy", new Locale("ar")).format(now.getTime()));
        String hijri = Hijri.today();
        tvHijri.setText(hijri.isEmpty() ? "" : hijri);
        tvPlaceLine.setText(placeLabel + " · " + PrayerTimes.METHOD_NAMES[methodIndex]);
        renderSebha();
        rowPlace.setText("المكان: " + placeLabel + "  ▾");
        rowMethod.setText("طريقة الحساب: " + PrayerTimes.METHOD_NAMES[methodIndex] + "  ▾");
        rowTheme.setText("المظهر: " + Ui.modeLabel(this) + "  ▾");
        boolean okNotif = Notify.allowed(this) && PrayerAlarm.canExact(this)
                && PrayerAlarm.batteryUnrestricted(this);
        rowStatus.setText(okNotif ? "الإشعارات: مضبوطة ✓"
                : "الإشعارات: محتاجة إذن — دوس هنا");
        rowStatus.setVisibility(View.VISIBLE);
        rowStatus.setTextColor(okNotif ? Ui.col(this, R.attr.appGold) : 0xFFB4643C);
        if (rowNotif != null) rowNotif.setText("إعدادات الإشعارات والتنبيهات  ▾");
        String set = Adhkar.currentSet(this);
        java.util.List<Adhkar.Item> items = Adhkar.set(this, set);
        int done = Adhkar.doneCount(this, set);
        tvAdhkarTitle.setText(Adhkar.MORNING.equals(set) ? "أذكار الصباح" : "أذكار المساء");
        tvAdhkarCount.setText(done >= items.size() && !items.isEmpty()
                ? "تم ✓" : Quran.arabicNum(done) + " / " + Quran.arabicNum(items.size()));
        tvAdhkarHint.setText(done >= items.size() && !items.isEmpty() ? "خلصتها النهاردة" : "دوس تكمّل");
        renderWird();

        for (int i = 0; i < 6; i++) {
            timeViews[i].setText(formatTime(t[SHOWN[i]]));
        }

        int next = -1;
        for (int idx : PRAYERS) {
            if (!Double.isNaN(t[idx]) && cur < t[idx]) {
                next = idx;
                break;
            }
        }
        double nextTime;
        double prevTime;
        if (next < 0) {
            Calendar tomorrow = (Calendar) now.clone();
            tomorrow.add(Calendar.DAY_OF_MONTH, 1);
            double[] t2 = PrayerTimes.times(tomorrow.get(Calendar.YEAR), tomorrow.get(Calendar.MONTH) + 1,
                    tomorrow.get(Calendar.DAY_OF_MONTH), lat, lng, tz, methodIndex);
            prevTime = t[PrayerTimes.ISHA];
            next = PrayerTimes.FAJR;
            nextTime = Double.isNaN(t2[PrayerTimes.FAJR]) ? Double.NaN : t2[PrayerTimes.FAJR] + 24.0;
            if (Double.isNaN(prevTime)) prevTime = cur - 1;
        } else {
            nextTime = t[next];
            prevTime = Double.NaN;
            for (int i = PRAYERS.length - 1; i >= 0; i--) {
                int idx = PRAYERS[i];
                if (!Double.isNaN(t[idx]) && t[idx] <= cur) {
                    prevTime = t[idx];
                    break;
                }
            }
            if (Double.isNaN(prevTime)) prevTime = cur - 1;
        }

        int nameIdx = 0;
        for (int i = 0; i < SHOWN.length; i++) if (SHOWN[i] == next) nameIdx = i;
        tvNextName.setText(PRAYER_NAMES[nameIdx]);
        tvNextTime.setText(formatTime(nextTime));

        double left = nextTime - cur;
        if (Double.isNaN(nextTime) || left <= 0) {
            tvHero.setText("--:--");
            tvHeroUnit.setText("");
        } else if (left * 60.0 < 1.0) {
            tvHero.setText("دقيقة");
            tvHeroUnit.setText("باقي");
        } else {
            int totalMinutes = (int) Math.floor(left * 60.0);
            int h = totalMinutes / 60;
            int m = totalMinutes % 60;
            if (h > 0) {
                tvHero.setText(Quran.arabicNum(h) + ":" + two(m));
                tvHeroUnit.setText("ساعة : دقيقة");
            } else {
                tvHero.setText(Quran.arabicNum(m) + ":" + two((int) (left * 3600.0) % 60));
                tvHeroUnit.setText("دقيقة : ثانية");
            }
        }

        final float f;
        double span = nextTime - prevTime;
        if (span <= 0 || Double.isNaN(nextTime)) {
            f = 0f;
        } else {
            f = (float) Math.max(0, Math.min(1, (cur - prevTime) / span));
        }
        heroBar.post(new Runnable() {
            @Override
            public void run() {
                View parent = (View) heroBar.getParent();
                ViewGroup.LayoutParams lp = heroBar.getLayoutParams();
                lp.width = Math.max(0, Math.round(parent.getWidth() * f));
                heroBar.setLayoutParams(lp);
            }
        });

        for (int i = 0; i < 6; i++) {
            boolean isNext = (SHOWN[i] == next);
            nameViews[i].setTextColor(Ui.col(this, isNext ? R.attr.appGold : R.attr.appDim));
            timeViews[i].setTextColor(Ui.col(this, isNext ? R.attr.appFg : R.attr.appDim));
            nameViews[i].setTypeface(isNext ? Type.uiMedium(this) : Type.ui(this));
            timeViews[i].setTypeface(isNext ? Type.uiMedium(this) : Type.ui(this));
        }
    }

    private static String two(int v) {
        return Quran.arabicNum(v < 10 ? "0" + v : "" + v);
    }

    static String formatTime(double hours) {
        if (Double.isNaN(hours)) return "--:--";
        int total = (int) Math.round(hours * 60.0);
        int h = (total / 60) % 24;
        int m = total % 60;
        String suffix = h < 12 ? "ص" : "م";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return Quran.arabicNum(h12) + ":" + (m < 10 ? "٠" : "") + Quran.arabicNum(m) + " " + suffix;
    }

    private void checkUpdate(final boolean manual) {
        if (manual) {
            Toast.makeText(this, "بيدور على نسخة جديدة...", Toast.LENGTH_SHORT).show();
        }
        Update.check(this, manual, new Update.Callback() {
            @Override
            public void onDone(Update.Info info) {
                if (info == null) {
                    updateCard.setVisibility(View.GONE);
                    if (manual) {
                        Toast.makeText(MainActivity.this, "إنت على آخر نسخة (" + Ping.versionName(MainActivity.this) + ")",
                                Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                tvUpdateTitle.setText("فيه نسخة جديدة: " + info.version);
                String size = info.size > 0 ? "الحجم: " + Audio.sizeLabel(info.size) + ". " : "";
                tvUpdateNotes.setText(size + "هيتثبت فوق النسخة القديمة من غير ما تمسح حاجة، وتنزيلاتك والختمة والإعدادات هتفضل زي ما هي.");
                updateCard.setVisibility(View.VISIBLE);
            }
        });
    }

    /** تنزيل التحديث وتسليمه لنظام التركيب. */
    private void installUpdate() {
        final TextView btn = findViewById(R.id.btnUpdate);
        btn.setEnabled(false);
        btn.setText("بينزّل...");
        Installer.start(this, new Installer.Cb() {
            @Override
            public void onState(String message) {
                btn.setText(message);
                if (message.startsWith("خلص")) {
                    btn.setEnabled(true);
                } else if (!message.startsWith("بينزّل")) {
                    btn.setText("جرب تاني");
                    btn.setEnabled(true);
                }
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 22) {
            useSavedPlace();
            requestLocationIfNeeded();
            render();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        cityIndex = prefs.getInt("city", 0);
        methodIndex = prefs.getInt("method", 0);
        if (cityIndex >= Cities.NAMES.length) cityIndex = 0;
        if (methodIndex < 0 || methodIndex >= PrayerTimes.METHOD_NAMES.length) methodIndex = 0;
        useSavedPlace();
        requestLocationIfNeeded();
        Notify.ensureChannel(this);
        if (Build.VERSION.SDK_INT >= 33 && !Notify.allowed(this)
                && !getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("asked_notif", false)) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("asked_notif", true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 33);
        }
        render();
        PrayerAlarm.schedule(this, lat, lng, methodIndex);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }
}
