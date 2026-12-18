package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends Activity {

    private static final String PREFS = "salah";
    private static final String[] PRAYER_NAMES = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    /** الفجر والظهر والعصر والمغرب والعشاء (الشروق ليس صلاة) */
    private static final int[] PRAYERS = {PrayerTimes.FAJR, PrayerTimes.DHUHR, PrayerTimes.ASR,
            PrayerTimes.MAGHRIB, PrayerTimes.ISHA};

    private final Handler handler = new Handler();
    private int cityIndex = 0;
    private int methodIndex = 0;

    private TextView tvDate, tvNextName, tvNextTime, tvCountdown, rowCity, rowMethod;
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
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        cityIndex = prefs.getInt("city", 0);
        methodIndex = prefs.getInt("method", 0);
        if (cityIndex < 0 || cityIndex >= Cities.NAMES.length) cityIndex = 0;
        if (methodIndex < 0 || methodIndex >= PrayerTimes.METHOD_NAMES.length) methodIndex = 0;

        tvDate = findViewById(R.id.tvDate);
        tvNextName = findViewById(R.id.tvNextName);
        tvNextTime = findViewById(R.id.tvNextTime);
        tvCountdown = findViewById(R.id.tvCountdown);
        rowCity = findViewById(R.id.rowCity);
        rowMethod = findViewById(R.id.rowMethod);
        timesContainer = findViewById(R.id.timesContainer);

        buildTimeRows();

        rowCity.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseCity();
            }
        });
        rowMethod.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseMethod();
            }
        });
        findViewById(R.id.btnDuas).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DuasActivity.class));
            }
        });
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
            name.setTextColor(getColor(R.color.fg));
            LinearLayout.LayoutParams nameParams =
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(name, nameParams);

            TextView time = new TextView(this);
            time.setTextSize(18);
            time.setTextColor(getColor(R.color.fg));
            row.addView(time, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            timesContainer.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            View line = new View(this);
            line.setBackgroundColor(getColor(R.color.line));
            timesContainer.addView(line, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));

            nameViews[i] = name;
            timeViews[i] = time;
        }
    }

    private void render() {
        Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH) + 1;
        int day = now.get(Calendar.DAY_OF_MONTH);
        double tz = TimeZone.getDefault().getOffset(now.getTimeInMillis()) / 3600000.0;
        double lat = Cities.LAT[cityIndex];
        double lng = Cities.LNG[cityIndex];

        double[] t = PrayerTimes.times(year, month, day, lat, lng, tz, methodIndex);
        double cur = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0
                + now.get(Calendar.SECOND) / 3600.0;

        String date = new SimpleDateFormat("EEEE d MMMM yyyy", new Locale("ar")).format(now.getTime());
        tvDate.setText(date);
        rowCity.setText("المدينة: " + Cities.NAMES[cityIndex] + "  ▾");
        rowMethod.setText("طريقة الحساب: " + PrayerTimes.METHOD_NAMES[methodIndex] + "  ▾");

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
        if (Double.isNaN(nextTime)) {
            tvCountdown.setText("");
        } else {
            tvCountdown.setText("باقي " + remaining(nextTime - cur));
        }

        for (int i = 0; i < 6; i++) {
            boolean isNext = (i == next);
            nameViews[i].setTypeface(null, isNext ? Typeface.BOLD : Typeface.NORMAL);
            timeViews[i].setTypeface(null, isNext ? Typeface.BOLD : Typeface.NORMAL);
            nameViews[i].setTextColor(getColor(isNext ? R.color.fg : R.color.dim));
            timeViews[i].setTextColor(getColor(isNext ? R.color.fg : R.color.dim));
        }
    }

    private static String formatTime(double hours) {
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

    private void chooseCity() {
        new AlertDialog.Builder(this)
                .setTitle("المدينة")
                .setSingleChoiceItems(Cities.NAMES, cityIndex, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cityIndex = which;
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("city", which).apply();
                        dialog.dismiss();
                        render();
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
                    }
                })
                .show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }
}
