package com.mn3mpea.salah;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

/** شاشة الإهداء: بتظهر أول ما التطبيق يفتح، وبتمشي لما يدوس في أي مكان. */
public class DedicationActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dedication);
        View root = findViewById(R.id.dedicationRoot);
        root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}
