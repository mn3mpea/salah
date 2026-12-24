package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends Activity {

    private static final String PREFS = "salah";
    private static boolean dedicationShown = false;
    private static boolean greeted = false;
    private static final String[] PRAYER_NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int[] PRAYERS = {PrayerTimes.FAJR, PrayerTimes.DHUHR, PrayerTimes.ASR,
            PrayerTimes.MAGHRIB, PrayerTimes.ISHA};

    private final Handler handler = new Handler();
    private int cityIndex = 0;
    private int methodIndex = 0;
    private double lat = Cities.LAT[0];
    private double lng = Cities.LNG[0];
    private String placeLabel = Cities.NAMES[0];

    private TextView tvGreeting, rowAccount;
    private TextView tvHijri, tvDate, tvNextName, tvNextTime, tvCountdown, rowPlace, rowMethod, rowStatus, rowTheme, rowUpdate;
    private TextView tvWirdTitle, tvWirdBody, tvWirdProgress, btnWirdDone, tvTasbeehCard, rowNotif;
    private LinearLayout updateCard;
    private TextView tvUpdateTitle, tvUpdateNotes;
    private LinearLayout timesContainer;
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

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        cityIndex = prefs.getInt("city", 0);
        methodIndex = prefs.getInt("method", 0);
        if (cityIndex >= Cities.NAMES.length) cityIndex = 0;
        if (methodIndex < 0 || methodIndex >= PrayerTimes.METHOD_NAMES.length) methodIndex = 0;

        tvDate = findViewById(R.id.tvDate);
        tvHijri = findViewById(R.id.tvHijri);
        tvWirdTitle = findViewById(R.id.tvWirdTitle);
        tvWirdBody = findViewById(R.id.tvWirdBody);
        tvWirdProgress = findViewById(R.id.tvWirdProgress);
        btnWirdDone = findViewById(R.id.btnWirdDone);
        tvTasbeehCard = findViewById(R.id.tvTasbeehCard);
        tvNextName = findViewById(R.id.tvNextName);
        tvNextTime = findViewById(R.id.tvNextTime);
        tvCountdown = findViewById(R.id.tvCountdown);
        rowPlace = findViewById(R.id.rowCity);
        rowMethod = findViewById(R.id.rowMethod);
        rowStatus = findViewById(R.id.rowStatus);
        rowNotif = findViewById(R.id.rowNotif);
        rowTheme = findViewById(R.id.rowTheme);
        tvGreeting = findViewById(R.id.tvGreeting);
        rowAccount = findViewById(R.id.rowAccount);
        rowUpdate = findViewById(R.id.rowUpdate);
        updateCard = findViewById(R.id.updateCard);
        tvUpdateTitle = findViewById(R.id.tvUpdateTitle);
        tvUpdateNotes = findViewById(R.id.tvUpdateNotes);
        Ui.tintLogo(this);
        timesContainer = findViewById(R.id.timesContainer);

        buildTimeRows();

        rowPlace.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choosePlace();
            }
        });
        rowMethod.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseMethod();
            }
        });
        rowNotif.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
                } catch (Exception ignored) {
                }
            }
        });
        if (rowAccount != null) {
            rowAccount.setVisibility(GoogleAuth.configured(this) ? View.VISIBLE : View.GONE);
            rowAccount.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    accountTap();
                }
            });
        }
        rowStatus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, NotifySetupActivity.class));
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
                startActivity(new Intent(MainActivity.this, AdhkarActivity.class));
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
        findViewById(R.id.rowTheme).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseTheme();
            }
        });
        tvTasbeehCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int n = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("tasbeeh", 0) + 1;
                getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putInt("tasbeeh", n).apply();
                try {
                    android.os.Vibrator vb = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                    if (vb != null) vb.vibrate(18);
                } catch (Throwable ignored) {
                }
                renderWird();
            }
        });
        tvTasbeehCard.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                startActivity(new Intent(MainActivity.this, TasbeehActivity.class));
                return true;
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
        findViewById(R.id.rowAbout).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AboutActivity.class));
            }
        });
        rowUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkUpdate(true);
            }
        });
        findViewById(R.id.btnUpdate).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Update.PAGE)));
                } catch (Exception ignored) {
                }
            }
        });

        Ping.open(this);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                checkUpdate(false);
            }
        }, 1500);

        if (!greeted && Account.signedIn(this)) {
            greeted = true;
            Greeting.speak(this, Account.givenName(this));
        }

        if (!dedicationShown) {
            dedicationShown = true;
            startActivity(new Intent(this, DedicationActivity.class));
        } else if (!prefs.getBoolean("onboarded", false)) {
            startActivity(new Intent(this, WelcomeActivity.class));
        }
    }

    /** سطر حساب جوجل في الإعدادات، والتحية بالاسم من الحساب بس. */
    private void renderAccount() {
        boolean in = Account.signedIn(this);
        if (tvGreeting != null) {
            if (in && !Account.givenName(this).isEmpty()) {
                tvGreeting.setText("أهلاً يا " + Account.givenName(this));
                tvGreeting.setVisibility(View.VISIBLE);
            } else {
                tvGreeting.setText("");
                tvGreeting.setVisibility(View.GONE);
            }
        }
        if (rowAccount != null && GoogleAuth.configured(this)) {
            if (in) {
                String last = Account.lastBackup(this);
                rowAccount.setText("حساب جوجل: " + Account.email(this) + " ✓"
                        + (last.isEmpty() ? "" : " · آخر نسخة: " + last) + "  ▾");
            } else {
                rowAccount.setText("حساب جوجل: مش مسجل — اختياري، لحفظ تقدمك  ▾");
            }
        }
    }

    private void accountTap() {
        if (!Account.signedIn(this)) {
            Toast.makeText(this, "بيتم فتح جوجل في المتصفح…", Toast.LENGTH_SHORT).show();
            GoogleAuth.signIn(this, new GoogleAuth.Cb() {
                @Override
                public void onDone(boolean ok, String message) {
                    if (!ok) {
                        Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                        return;
                    }
                    renderAccount();
                    greeted = true;
                    Greeting.speak(MainActivity.this, Account.givenName(MainActivity.this));
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                    Backup.upload(MainActivity.this, quiet());
                }
            });
            return;
        }
        final String[] items = {"نسخ احتياطي دلوقتي", "استرجاع من الحساب", "تسجيل الخروج"};
        new AlertDialog.Builder(this)
                .setTitle("حساب جوجل")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            Toast.makeText(MainActivity.this, "بيتحفظ…", Toast.LENGTH_SHORT).show();
                            Backup.upload(MainActivity.this, report());
                        } else if (which == 1) {
                            Toast.makeText(MainActivity.this, "بيترجع…", Toast.LENGTH_SHORT).show();
                            Backup.download(MainActivity.this, new Backup.Cb() {
                                @Override
                                public void onDone(boolean ok, String message) {
                                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                                    if (ok) {
                                        cityIndex = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("city", 0);
                                        methodIndex = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("method", 0);
                                        if (cityIndex >= Cities.NAMES.length) cityIndex = 0;
                                        if (methodIndex < 0 || methodIndex >= PrayerTimes.METHOD_NAMES.length) methodIndex = 0;
                                        lat = Cities.LAT[cityIndex];
                                        lng = Cities.LNG[cityIndex];
                                        placeLabel = Cities.NAMES[cityIndex];
                                        renderAccount();
                                        render();
                                    }
                                }
                            });
                        } else {
                            Account.signOut(MainActivity.this);
                            renderAccount();
                            Toast.makeText(MainActivity.this, "اتسجل خروج", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private Backup.Cb quiet() {
        return new Backup.Cb() {
            @Override
            public void onDone(boolean ok, String message) {
                renderAccount();
            }
        };
    }

    private Backup.Cb report() {
        return new Backup.Cb() {
            @Override
            public void onDone(boolean ok, String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                renderAccount();
            }
        };
    }

    /** ورد الختمة النهاردة — ظاهر أول ما يفتح التطبيق. */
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
        int day = Math.min(Khatma.dayIndex(this), days);
        int done = Khatma.done(this);
        int portion = Khatma.todayPortion(this);
        boolean marked = Khatma.markedToday(this);
        tvWirdTitle.setText("ورد النهاردة — اليوم " + Quran.arabicNum(day) + " من " + Quran.arabicNum(days));
        if (marked) {
            tvWirdBody.setText("خلصت ورد النهاردة ✓ ربنا يتقبل");
        } else if (portion <= 0) {
            tvWirdBody.setText("إنت متقدّم عن الجدول — كمّل براحتك");
        } else {
            int from = done + 1;
            int to = Math.min(Khatma.TOTAL_PAGES, done + portion);
            tvWirdBody.setText("من صفحة " + Quran.arabicNum(from) + " لصفحة " + Quran.arabicNum(to)
                    + " — " + Quran.arabicNum(portion) + " صفحة");
        }
        if (tvTasbeehCard != null) {
            int tn = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getInt("tasbeeh", 0);
            tvTasbeehCard.setText("السبحة: " + Quran.arabicNum(tn) + "  ·  دوس تسبّح (اضغط مطوّل للشاشة الكبيرة)");
        }
        tvWirdProgress.setText("خلصت " + Quran.arabicNum(done) + " من "
                + Quran.arabicNum(Khatma.TOTAL_PAGES) + " صفحة");
        btnWirdDone.setText(marked ? "متسجل ✓" : "تم، خلّصت الورد");
        btnWirdDone.setEnabled(!marked);
    }

    private void buildTimeRows() {
        timesContainer.removeAllViews();
        for (int i = 0; i < 6; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(12), 0, dp(12));

            TextView name = new TextView(this);
            name.setText(PRAYER_NAMES[i]);
            name.setTextSize(18);
            name.setTextColor(Ui.col(this, R.attr.appFg));
            row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView time = new TextView(this);
            time.setTextSize(18);
            time.setTextColor(Ui.col(this, R.attr.appFg));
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
        renderWird();
        rowPlace.setText("المكان: " + placeLabel + "  ▾");
        rowMethod.setText("طريقة الحساب: " + PrayerTimes.METHOD_NAMES[methodIndex] + "  ▾");
        rowTheme.setText("المظهر: " + Ui.modeLabel(this) + "  ▾");
        renderAccount();
        rowStatus.setText(statusLine());
        if (rowNotif != null) {
            boolean ok = Notify.allowed(this);
            rowNotif.setText(ok ? "الإشعارات: مسموحة ✓" : "الإشعارات: مقفولة — دوس هنا تفتحها");
            rowNotif.setTextColor(ok ? 0xFF3DDC84 : 0xFFFF7043);
        }

        for (int i = 0; i < 6; i++) {
            timeViews[i].setText(formatTime(t[i]));
        }

        int next = -1;
        for (int idx : PRAYERS) {
            if (!Double.isNaN(t[idx]) && cur < t[idx]) {
                next = idx;
                break;
            }
        }
        double nextTime;
        if (next < 0) {
            Calendar tomorrow = (Calendar) now.clone();
            tomorrow.add(Calendar.DAY_OF_MONTH, 1);
            double[] t2 = PrayerTimes.times(tomorrow.get(Calendar.YEAR), tomorrow.get(Calendar.MONTH) + 1,
                    tomorrow.get(Calendar.DAY_OF_MONTH), lat, lng, tz, methodIndex);
            next = PrayerTimes.FAJR;
            nextTime = Double.isNaN(t2[PrayerTimes.FAJR]) ? Double.NaN : t2[PrayerTimes.FAJR] + 24.0;
        } else {
            nextTime = t[next];
        }

        tvNextName.setText(PRAYER_NAMES[next]);
        tvNextTime.setText(formatTime(nextTime));
        tvCountdown.setText(Double.isNaN(nextTime) ? "" : "باقي " + remaining(nextTime - cur));

        for (int i = 0; i < 6; i++) {
            boolean isNext = (i == next);
            nameViews[i].setTypeface(null, isNext ? Typeface.BOLD : Typeface.NORMAL);
            timeViews[i].setTypeface(null, isNext ? Typeface.BOLD : Typeface.NORMAL);
            nameViews[i].setTextColor(Ui.col(this, isNext ? R.attr.appFg : R.attr.appDim));
            timeViews[i].setTextColor(Ui.col(this, isNext ? R.attr.appFg : R.attr.appDim));
        }
    }

    private String statusLine() {
        if (!Notify.allowed(this)) {
            return "الإشعارات: مش مسموح — دوس هنا عشان تفتحها";
        }
        if (!PrayerAlarm.canExact(this)) {
            return "الإشعارات: مسموحة بس من غير دقة — دوس هنا";
        }
        if (!PrayerAlarm.batteryUnrestricted(this)) {
            return "الإشعارات: شغالة، بس البطارية ممكن تأخرها — دوس هنا";
        }
        return "الإشعارات: مضبوطة ✓";
    }

    static String formatTime(double hours) {
        if (Double.isNaN(hours)) return "--:--";
        int total = (int) Math.round(hours * 60.0);
        int h = (total / 60) % 24;
        int m = total % 60;
        String suffix = h < 12 ? "ص" : "م";
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        return h12 + ":" + (m < 10 ? "0" : "") + m + " " + suffix;
    }

    private static String remaining(double hoursLeft) {
        double minutesLeft = hoursLeft * 60.0;
        if (minutesLeft < 1) return "أقل من دقيقة";
        int total = (int) Math.round(minutesLeft);
        int h = total / 60;
        int m = total % 60;
        if (h > 0 && m > 0) return h + " س " + m + " د";
        if (h > 0) return h + " س";
        return m + " د";
    }

    private void choosePlace() {
        final String[] items = new String[Cities.NAMES.length + 1];
        items[0] = "موقعي الحالي (تلقائي)";
        System.arraycopy(Cities.NAMES, 0, items, 1, Cities.NAMES.length);

        new AlertDialog.Builder(this)
                .setTitle("المكان")
                .setSingleChoiceItems(items, cityIndex + 1, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cityIndex = which - 1;
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("city", cityIndex).apply();
                        dialog.dismiss();
                        useSavedPlace();
                        requestLocationIfNeeded();
                        render();
                        PrayerAlarm.schedule(MainActivity.this, lat, lng, methodIndex);
                    }
                })
                .show();
    }

    private void checkUpdate(final boolean manual) {
        if (manual) {
            Toast.makeText(this, "بيدور على نسخة جديدة...", Toast.LENGTH_SHORT).show();
        }
        Update.check(this, new Update.Callback() {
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
                String seen = getSharedPreferences(Ui.PREFS, MODE_PRIVATE).getString("update_seen", "");
                if (!manual && info.version.equals(seen)) return;
                getSharedPreferences(Ui.PREFS, MODE_PRIVATE).edit().putString("update_seen", info.version).apply();
                tvUpdateTitle.setText("فيه نسخة جديدة: " + info.version);
                tvUpdateNotes.setText(info.notes);
                updateCard.setVisibility(View.VISIBLE);
            }
        });
    }

    private void chooseTheme() {
        final String[] items = {"زي النظام", "غامق", "فاتح", "أسود"};
        new AlertDialog.Builder(this)
                .setTitle("المظهر")
                .setSingleChoiceItems(items, Ui.mode(this), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Ui.setMode(MainActivity.this, which);
                        dialog.dismiss();
                        recreate();
                    }
                })
                .show();
    }

    private void chooseMethod() {
        new AlertDialog.Builder(this)
                .setTitle("طريقة الحساب")
                .setSingleChoiceItems(PrayerTimes.METHOD_NAMES, methodIndex, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        methodIndex = which;
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("method", which).apply();
                        dialog.dismiss();
                        render();
                        PrayerAlarm.schedule(MainActivity.this, lat, lng, methodIndex);
                    }
                })
                .show();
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
        GuardService.start(this);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }
}
