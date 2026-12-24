package com.mn3mpea.salah;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** بوصلة القبلة: سهم بيلف مع التليفون لحد ما يشاور على الكعبة. */
public class QiblaActivity extends Activity implements SensorEventListener {

    private static final double KAABA_LAT = 21.4225, KAABA_LNG = 39.8262;

    private TextView arrow, degrees;
    private SensorManager sm;
    private float azimuth = Float.NaN;
    private double bearing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);

        SharedPreferences p = getSharedPreferences("salah", MODE_PRIVATE);
        int city = p.getInt("city", 0);
        double lat = p.getFloat("lat", (float) Cities.LAT[0]);
        double lng = p.getFloat("lng", (float) Cities.LNG[0]);
        if (city >= 0 && city < Cities.LAT.length) {
            lat = Cities.LAT[city];
            lng = Cities.LNG[city];
        }
        bearing = bearing(lat, lng);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(20);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("اتجاه القبلة");
        title.setTextSize(22);
        title.setTextColor(Ui.col(this, R.attr.appFg));
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("من " + (city >= 0 ? Cities.NAMES[city] : "موقعك") + " — "
                + Quran.arabicNum((int) Math.round(bearing)) + "°");
        sub.setTextSize(14);
        sub.setTextColor(Ui.col(this, R.attr.appDim));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(6), 0, dp(24));
        box.addView(sub);

        arrow = new TextView(this);
        arrow.setText("↑");
        arrow.setTextSize(120);
        arrow.setGravity(Gravity.CENTER);
        arrow.setTextColor(Ui.col(this, R.attr.appFg));
        arrow.setIncludeFontPadding(false);
        box.addView(arrow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

        degrees = new TextView(this);
        degrees.setTextSize(16);
        degrees.setTextColor(Ui.col(this, R.attr.appFg));
        degrees.setGravity(Gravity.CENTER);
        degrees.setPadding(0, dp(12), 0, dp(8));
        box.addView(degrees);

        TextView hint = new TextView(this);
        hint.setTextSize(13);
        hint.setTextColor(Ui.col(this, R.attr.appDim));
        hint.setGravity(Gravity.CENTER);
        hint.setText("حرّك التليفون في الهوا على شكل رقم ٨ لو السهم مش ثابت، وابعد عن أي حديد جنبك.");
        box.addView(hint);

        setContentView(box);
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        arrow.setRotation((float) bearing);
        degrees.setText("لف التليفون لحد ما السهم يبقى لفوق");
    }

    private double bearing(double lat, double lng) {
        double p1 = Math.toRadians(lat), p2 = Math.toRadians(KAABA_LAT);
        double dl = Math.toRadians(KAABA_LNG - lng);
        double y = Math.sin(dl) * Math.cos(p2);
        double x = Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl);
        double b = Math.toDegrees(Math.atan2(y, x));
        return (b + 360) % 360;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sm != null) {
            Sensor r = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            if (r != null) sm.registerListener(this, r, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sm != null) sm.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        float[] r = new float[9];
        float[] o = new float[3];
        SensorManager.getRotationMatrixFromVector(r, e.values);
        SensorManager.getOrientation(r, o);
        azimuth = (float) Math.toDegrees(o[0]);
        if (azimuth < 0) azimuth += 360;
        float rot = (float) (bearing - azimuth);
        arrow.setRotation(rot);
        float diff = Math.abs(((rot % 360) + 540) % 360 - 180);
        if (diff < 5) {
            degrees.setText("إنت في اتجاه القبلة ✓");
            arrow.setTextColor(0xFF3DDC84);
        } else {
            degrees.setText("لف " + Quran.arabicNum((int) Math.round(diff)) + "° "
                    + (rot > 0 ? "يمين" : "شمال"));
            arrow.setTextColor(Ui.col(this, R.attr.appFg));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
