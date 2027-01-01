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
        int p = dp(24);
        box.setPadding(p, p, p, dp(40));
        sc.setBackgroundColor(Ui.col(this, R.attr.appBg));
        sc.addView(box);

        add(box, "المصادر والتراخيص", 24, true);
        add(box, "سبحة — أوقات الصلاة والأذكار والقرآن. النسخة " + Ping.versionName(this), 14, false);
        add(box, "نص القرآن الكريم: مشروع تنزيل (Tanzil Project)، برخصة Creative Commons Attribution 3.0. "
                + "النص منسوخ كما هو بدون تغيير. المصدر: tanzil.net", 15, false);
        add(box, "ضبط التجويد: بيانات quran-ws/quran-tajweed، برخصة Creative Commons Attribution 4.0 "
                + "(وسوم التجويد والنسخ)، والمحرك برخصة MIT. المصدر: github.com/quran-ws/quran-tajweed", 15, false);
        add(box, "الأذكار: open-azkar من Hisn al-Muslim، برخصة CC0 1.0 (ملك عام). المصدر: github.com/ModatherAli/open-azkar", 15, false);
        add(box, "جزء عم (سور ٧٨ إلى ١١٤) بصوت مشاري العفاسي محفوظ جوّه التطبيق بصيغة AAC أحادي ٣٢ كيلو، "
                + "بيشتغل من غير نت. المصدر: mp3quran.net، والصوت مضغوط من الملف الأصلي عندنا.", 15, false);
        add(box, "التلاوة الصوتية: mp3quran.net — بث وتنزيل من الشبكة، مش جوّه التطبيق.", 15, false);
        add(box, "النداء وقت الصلاة: تسجيل «Maghrib Adhan at the Masjid al Haram, Mecca - 25 Feb, 2012» "
                + "لـ 3omar Faruq، برخصة Creative Commons Attribution 3.0، من ويكيميديا كومنز "
                + "(commons.wikimedia.org/wiki/File:Maghrib_Adhan_at_the_Masjid_al_Haram,_Mecca_-_25_Feb,_2012.webm). "
                + "الملف محفوظ جوّه التطبيق بصيغة Ogg، ومقطوع من الدقيقة ١:٥٣ لمدة دقيقتين و٥٦ ثانية تقريبًا، "
                + "ومعاد ضغطه، وبيشتغل من غير نت.", 15, false);
        add(box, "تلاوة الآية آية: ملفات everyayah.com. الموقع مابينشرش ترخيص للملفات الصوتية، وصفحة الترخيص اللي كان "
                + "بيشاور عليها مابقاش موجود (404). حقوق التلاوات لأصحابها والمنتجين. التطبيق بيبث الملفات من الموقع "
                + "وقت السماع ومابيحطهاش جو التطبيق، والمصدر مذكور هنا: everyayah.com", 15, false);
        add(box, "صفحات المصحف: النص نفسه من مشروع تنزيل، ومقسوم على صفحات المصحف المدني (١ إلى ٦٠٤) حسب "
                + "فهرس الصفحات الرسمي بتاع تنزيل، فالختمة والورد بيتحسبوا بنفس تقسيم المصحف.", 15, false);
        add(box, "خط المصحف: Amiri Quran برخصة SIL Open Font License 1.1، محفوظ جوّه التطبيق ومش معتمد على خط الجهاز. "
                + "github.com/aliftype/amiri", 15, false);
        add(box, "خط الواجهة: IBM Plex Sans Arabic برخصة SIL Open Font License 1.1، محفوظ جوّه التطبيق. "
                + "github.com/IBM/plex", 15, false);
        add(box, "خط النصوص الكبيرة (أسماء الصلوات، الوقت الباقي، الأذكار والدعاء): Amiri برخصة SIL Open Font License 1.1، "
                + "محفوظ جوّه التطبيق. github.com/aliftype/amiri", 15, false);
        add(box, "التفسير الميسر: بيتحمّل وقت الحاجة من Quran.com API ومش محفوظ جوه التطبيق. "
                + "Quran data provided by Quran Foundation.", 15, false);
        add(box, "الترجمة الإنجليزية غير مضمّنة في التطبيق.", 15, false);
        add(box, "التطبيق بيعمل حساب أوقات الصلاة على الجهاز. مفيش أي بيانات بتطلع بره الجهاز "
                + "غير عدّاد استخدام مجهول وتحميل التفسير والتلاوة.", 15, false);
        add(box, "السؤال في الدين: سؤالك بيتبعت لخدمة التطبيق على salah-ai.mn3m.workers.dev ومعاه معرّف عشوائي "
                + "يتولد جوّه التطبيق، ومفيش معاه رقم تليفون ولا حساب ولا موقع. الإجابة بترجع ومعاها مصادرها، "
                + "ومفيش إجابة بتتكتب من عند التطبيق.", 15, false);
        add(box, "تحديث التطبيق: التطبيق بيسأل ملف صغير على موقع صاحبه apps.mn3m.workers.dev مرة كل يوم "
                + "عشان يعرف لو فيه نسخة أحدث، ولو فيه بينزّل ملف التحديث من نفس الموقع. لو الموقع مش رادّ "
                + "بيرجع لصفحة الإصدارات على جيت هَب. مفيش أي حاجة عنك بتتبعت، السؤال بيروح من غير أي بيانات.", 15, false);

        setContentView(sc);
    }

    private void add(LinearLayout box, String text, int size, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(size);
        tv.setTextColor(bold ? Ui.col(this, R.attr.appGold) : Ui.col(this, R.attr.appFg));
        tv.setLineSpacing(dp(7), 1f);
        if (bold) {
            Type.display(tv, false);
            tv.setTextSize(24);
        } else {
            Type.ui(tv);
        }
        tv.setPadding(0, 0, 0, dp(14));
        tv.setAutoLinkMask(Linkify.WEB_URLS);
        box.addView(tv);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
