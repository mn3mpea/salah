package com.mn3mpea.salah;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** شاشة الإهداء: بتظهر أول ما التطبيق يفتح، وبتطلع بهدوء. النص زي ما هو بالحرف. */
public class DedicationActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dedication);
        View root = findViewById(R.id.dedicationRoot);
        View text = findViewById(R.id.tvDedication);
        text.setAlpha(0f);
        text.animate().alpha(1f).setStartDelay(220).setDuration(1100)
                .setInterpolator(new DecelerateInterpolator()).start();
        root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}
