package com.mn3mpea.salah;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** الإعدادات: كل حاجة في مكان واحد، سطور هادية بدل كروت فوق كروت. */
public class SettingsActivity extends Activity {

    private static final String PREFS = "salah";
    private LinearLayout container;
    private int cityIndex, methodIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        Defaults.apply(this);
        container = findViewById(R.id.settingsContainer);
        // العنوان بيتبني في الكود عشان يفضل سطر واحد مهما كان حجم الشاشة
        LinearLayout root = findViewById(R.id.settingsRoot);
        TextView title = new TextView(this);
        title.setText("الإعدادات");
        title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 25);
        title.setTypeface(Type.display(this));
        title.setTextColor(Ui.col(this, R.attr.appFg));
        title.setSingleLine(true);
        title.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        root.addView(title, 0, tp);
        TextView sub = findViewById(R.id.tvSettingsSub);
        sub.setText("المكان والحساب والمظهر والتنبيهات");
        TextView ver = findViewById(R.id.tvVersion);
        ver.setText("النسخة " + Ping.versionName(this)
                + " · الحساب بيتم على التليفون، والأوقات شغالة بدون إنترنت");
        build();
    }

    private void build() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        cityIndex = prefs.getInt("city", 0);
        methodIndex = prefs.getInt("method", 0);
        if (cityIndex >= Cities.NAMES.length) cityIndex = 0;
        if (methodIndex < 0 || methodIndex >= PrayerTimes.METHOD_NAMES.length) methodIndex = 0;

        container.removeAllViews();
        String place = cityIndex >= 0 ? Cities.NAMES[cityIndex] : "موقعي الحالي";
        row("المكان", place, new Runnable() {
            @Override
            public void run() {
                choosePlace();
            }
        });
        row("طريقة الحساب", PrayerTimes.METHOD_NAMES[methodIndex], new Runnable() {
            @Override
            public void run() {
                chooseMethod();
            }
        });
        row("المظهر", Ui.modeLabel(this), new Runnable() {
            @Override
            public void run() {
                chooseTheme();
            }
        });
        row("الإشعارات والتنبيهات", Notify.allowed(this) ? "مضبوطة" : "محتاجة تظبيط", new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(SettingsActivity.this, NotifySetupActivity.class));
            }
        });
        row("أذكار الصباح والمساء", Adhkar.name(Adhkar.currentSet(this)), new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(SettingsActivity.this, AdhkarActivity.class));
            }
        });
        row("تحقق من التحديث", "النسخة " + Ping.versionName(this), new Runnable() {
            @Override
            public void run() {
                Toast.makeText(SettingsActivity.this, "بيدور على نسخة جديدة...", Toast.LENGTH_SHORT).show();
                Update.check(SettingsActivity.this, true, new Update.Callback() {
                    @Override
                    public void onDone(Update.Info info) {
                        if (info == null) {
                            Toast.makeText(SettingsActivity.this, "إنت على آخر نسخة", Toast.LENGTH_LONG).show();
                            return;
                        }
                        offerUpdate(info);
                    }
                });
            }
        });
        row("المصادر والتراخيص", "", new Runnable() {
            @Override
            public void run() {
                startActivity(new Intent(SettingsActivity.this, AboutActivity.class));
            }
        });
    }

    /** نفس زرار التحديث اللي في الرئيسية، بس من الإعدادات. */
    private void offerUpdate(final Update.Info info) {
        String size = info.size > 0 ? "الحجم: " + Audio.sizeLabel(info.size) + ".\n" : "";
        final AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("فيه نسخة جديدة: " + info.version)
                .setMessage(size + "هيتثبت فوق النسخة القديمة من غير ما تمسح حاجة، وإعداداتك ووردك وسجل الأسئلة هيفضلوا زي ما هما.")
                .setPositiveButton("حدّث", null)
                .setNegativeButton("بعدين", null)
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final android.widget.Button b = d.getButton(AlertDialog.BUTTON_POSITIVE);
                b.setEnabled(false);
                b.setText("بينزّل...");
                Installer.start(SettingsActivity.this, new Installer.Cb() {
                    @Override
                    public void onState(String message) {
                        b.setText(message);
                        if (message.startsWith("خلص")) {
                            b.setEnabled(true);
                        } else if (!message.startsWith("بينزّل")) {
                            b.setText("جرب تاني");
                            b.setEnabled(true);
                        }
                    }
                });
            }
        });
    }

    private void row(String label, String value, final Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(20), 0, dp(20));
        row.setClickable(true);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });

        TextView name = new TextView(this);
        name.setText(label);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        name.setTypeface(Type.uiMedium(this));
        name.setTextColor(Ui.col(this, R.attr.appFg));
        row.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView val = new TextView(this);
        val.setText(value == null || value.isEmpty() ? "‹" : value + "  ‹");
        val.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        val.setTypeface(Type.ui(this));
        val.setTextColor(Ui.col(this, R.attr.appGoldDim));
        row.addView(val);

        container.addView(row);
        View line = new View(this);
        line.setBackgroundColor(Ui.col(this, R.attr.appLine));
        container.addView(line, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1)));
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
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                                .putInt("city", which - 1).apply();
                        dialog.dismiss();
                        build();
                        Toast.makeText(SettingsActivity.this, "اتغير المكان", Toast.LENGTH_SHORT).show();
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
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                                .putInt("method", which).apply();
                        dialog.dismiss();
                        build();
                    }
                })
                .show();
    }

    private void chooseTheme() {
        final String[] items = {"زي النظام", "غامق", "فاتح", "أسود"};
        new AlertDialog.Builder(this)
                .setTitle("المظهر")
                .setSingleChoiceItems(items, Ui.mode(this), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Ui.setMode(SettingsActivity.this, which);
                        dialog.dismiss();
                        recreate();
                    }
                })
                .show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
