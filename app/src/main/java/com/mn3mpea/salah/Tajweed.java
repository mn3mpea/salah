package com.mn3mpea.salah;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ألوان التجويد. الوسوم جاية من بيانات quran-ws/quran-tajweed (CC BY 4.0)،
 * متطابقة على نص تنزيل اللي التطبيق بيعرضه. الآية اللي ما اتطابقتش ببنعرضها بدون ألوان
 * بدل ما نلوّن غلط. الكود هنا بيترجم الوسم للونه بس.
 */
public final class Tajweed {

    private static final Pattern TAG =
            Pattern.compile("<tajweed class=([a-z_]+)>(.*?)</tajweed>|([^<]+)");

    public static final String[] CLASSES = {
            "ghunnah", "qalaqah", "iqlab", "ikhafa", "ikhafa_shafawi",
            "idgham_ghunnah", "idgham_wo_ghunnah", "idgham_shafawi",
            "idgham_mutajanisayn", "idgham_mutaqaribayn",
            "madda_normal", "madda_permissible", "madda_obligatory", "madda_necessary",
            "ham_wasl", "laam_shamsiyah", "slnt"
    };

    public static int color(String cls) {
        if ("ghunnah".equals(cls)) return 0xFFFF7E1E;
        if ("qalaqah".equals(cls)) return 0xFFDD0008;
        if ("iqlab".equals(cls)) return 0xFF26BFFD;
        if ("ikhafa".equals(cls) || "ikhafa_shafawi".equals(cls)) return 0xFF9400A8;
        if ("idgham_ghunnah".equals(cls) || "idgham_shafawi".equals(cls)) return 0xFF58B800;
        if ("idgham_wo_ghunnah".equals(cls)) return 0xFF169200;
        if ("idgham_mutajanisayn".equals(cls) || "idgham_mutaqaribayn".equals(cls)) return 0xFFA1A1A1;
        if ("madda_normal".equals(cls)) return 0xFF537FFF;
        if ("madda_permissible".equals(cls)) return 0xFF4050FF;
        if ("madda_obligatory".equals(cls)) return 0xFF2144C1;
        if ("madda_necessary".equals(cls)) return 0xFF000EBC;
        if ("ham_wasl".equals(cls) || "laam_shamsiyah".equals(cls) || "slnt".equals(cls)) return 0xFFAAAAAA;
        return 0;
    }

    public static String ruleName(String cls) {
        if ("ghunnah".equals(cls)) return "غنة";
        if ("qalaqah".equals(cls)) return "قلقلة";
        if ("iqlab".equals(cls)) return "إقلاب";
        if ("ikhafa".equals(cls)) return "إخفاء";
        if ("ikhafa_shafawi".equals(cls)) return "إخفاء شفوي";
        if ("idgham_ghunnah".equals(cls)) return "إدغام بغنة";
        if ("idgham_wo_ghunnah".equals(cls)) return "إدغام بغير غنة";
        if ("idgham_shafawi".equals(cls)) return "إدغام شفوي";
        if ("idgham_mutajanisayn".equals(cls)) return "إدغام متجانسين";
        if ("idgham_mutaqaribayn".equals(cls)) return "إدغام متقاربين";
        if ("madda_normal".equals(cls)) return "مد طبيعي";
        if ("madda_permissible".equals(cls)) return "مد جائز";
        if ("madda_obligatory".equals(cls)) return "مد واجب";
        if ("madda_necessary".equals(cls)) return "مد لازم";
        if ("ham_wasl".equals(cls)) return "همزة وصل";
        if ("laam_shamsiyah".equals(cls)) return "لام شمسية";
        if ("slnt".equals(cls)) return "حرف صامت";
        return cls;
    }

    /** يحوّل النص الموسوم إلى نص ملوّن. */
    public static CharSequence build(String tagged) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        if (tagged == null) return sb;
        Matcher m = TAG.matcher(tagged);
        while (m.find()) {
            if (m.group(1) != null) {
                int start = sb.length();
                sb.append(m.group(2));
                int c = color(m.group(1));
                if (c != 0 && sb.length() > start) {
                    sb.setSpan(new ForegroundColorSpan(c), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            } else if (m.group(3) != null) {
                sb.append(m.group(3));
            }
        }
        return sb;
    }
}
