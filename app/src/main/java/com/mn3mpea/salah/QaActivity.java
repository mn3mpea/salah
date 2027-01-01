package com.mn3mpea.salah;

import android.app.Activity;
import android.os.Bundle;

/**
 * مكان السؤال في الدين. الخدمة اللي هتجيب الإجابات لسه بتتبني،
 * فالشاشة دي بتقول الحقيقة بهدوء بدل ما تعرض صندوق سؤال مش شغال.
 */
public class QaActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qa);
    }
}
