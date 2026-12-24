package com.mn3mpea.salah;

import android.app.Activity;
import android.os.Bundle;
import android.text.util.Linkify;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** المصادر والتراخيص: كل نص أو بيانات في التطبيق وجهة إصداره. */
public class AboutActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Ui.apply(this);
        super.onCreate(savedInstanceState);

        ScrollView sc = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(20);
        box.setPadding(p, p, p, p);
        sc.addView(box);

        add(box, "المصادر والتراخيص", 20, true);
        add(box, "نص القرآن الكريم: مشروع تنزيل (Tanzil Project)، برخصة Creative Commons Attribution 3.0. "
                + "النص منسوخ كما هو بدون تغيير. المصدر: tanzil.net", 15, false);
        add(box, "ضبط التجويد: بيانات quran-ws/quran-tajweed، برخصة Creative Commons Attribution 4.0 "
                + "(وسوم التجويد والنسخ)، والمحرك برخصة MIT. المصدر: github.com/quran-ws/quran-tajweed", 15, false);
        add(box, "الأذكار: open-azkar من Hisn al-Muslim، برخصة CC0 1.0 (ملك عام). المصدر: github.com/ModatherAli/open-azkar", 15, false);
        add(box, "التلاوة الصوتية: mp3quran.net — بث وتنزيل من الشبكة، مش جوّه التطبيق.", 15, false);
        add(box, "تلاوة الآية آية: ملفات everyayah.com. الموقع مابينشرش ترخيص للملفات الصوتية، وصفحة الترخيص اللي كان "
                + "بيشاور عليها مابقاش موجود (404). حقوق التلاوات لأصحابها والمنتجين. التطبيق بيبث الملفات من الموقع "
                + "وقت السماع ومابيحطهاش جو التطبيق، والمصدر مذكور هنا: everyayah.com", 15, false);
        add(box, "صور صفحات المصحف: مصحف المدينة النبوية برواية حفص، نسخة مجمع الملك فهد لطباعة المصحف الشريف (KFGQPC). "
                + "الصور مأخوذة من مستودع QuranHub/quran-pages-images، مجلد kfgqpc/hafs-wasat، عند الإصدار "
                + "0a2412e7 (٩ مايو ٢٠٢٣)، والمستودع منشور برخصة The Unlicense. المجمع نفسه بينص إن النسخة الرقمية "
                + "بتاعته معتمدة للنشر لكل المسلمين، للاستفادة منها في البرامج الحاسوبية والمواقع: "
                + "qurancomplex.gov.sa/mushaf-printing والصور جو التطبيق مضغوطة من نفس الصفحات (رمادي، ٤٢٠ بكسل).", 15, false);
        add(box, "التفسير الميسر: بيتحمّل وقت الحاجة من Quran.com API ومش محفوظ جوه التطبيق. "
                + "Quran data provided by Quran Foundation.", 15, false);
        add(box, "الترجمة الإنجليزية غير مضمّنة في التطبيق.", 15, false);
        add(box, "التطبيق بيعمل حساب أوقات الصلاة على الجهاز. مفيش أي بيانات بتطلع بره الجهاز "
                + "غير عدّاد استخدام مجهول وتحميل التفسير والتلاوة.", 15, false);

        setContentView(sc);
    }

    private void add(LinearLayout box, String text, int size, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(size);
        tv.setTextColor(Ui.col(this, R.attr.appFg));
        tv.setLineSpacing(dp(6), 1f);
        if (bold) tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(0, 0, 0, dp(14));
        tv.setAutoLinkMask(Linkify.WEB_URLS);
        box.addView(tv);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
