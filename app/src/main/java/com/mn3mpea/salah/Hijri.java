package com.mn3mpea.salah;

import java.util.Calendar;

/** التاريخ الهجري بتقويم أم القرى، بتوقيت القاهرة. */
public final class Hijri {

    private static final String[] MONTHS = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    /** يرجّع "١٠ رجب ١٤٤٨ هـ" أو نص فاضي لو الحساب مش متاح. */
    public static String today() {
        try {
            android.icu.util.IslamicCalendar cal = new android.icu.util.IslamicCalendar(
                    android.icu.util.TimeZone.getTimeZone("Africa/Cairo"),
                    android.icu.util.ULocale.forLanguageTag("ar-EG"));
            cal.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            cal.setTimeInMillis(System.currentTimeMillis());
            int d = cal.get(Calendar.DAY_OF_MONTH);
            int m = cal.get(Calendar.MONTH);
            int y = cal.get(Calendar.YEAR);
            if (m < 0 || m > 11) return "";
            return Quran.arabicNum(d) + " " + MONTHS[m] + " " + Quran.arabicNum(y) + " هـ";
        } catch (Throwable t) {
            return "";
        }
    }
}
