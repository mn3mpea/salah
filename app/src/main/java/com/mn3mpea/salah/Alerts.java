package com.mn3mpea.salah;

import android.content.Context;

/**
 * مسار واحد لكل تنبيه صلاة: الإشعار والنداء بيطلعوا في نفس اللحظة، ومرة واحدة بس لكل صلاة.
 */
public final class Alerts {

    private Alerts() {
    }

    /** تنبيه صلاة. بيرجع false لو الصلاة دي اتنبهت قبل كده النهاردة (يعني ما اتبعتش حاجة). */
    public static boolean prayer(Context c, int k, String name, String time) {
        if (k >= 0 && !Fired.mark(c, k)) return false;
        String body = "قوم صلّي" + (time == null || time.length() == 0 ? "" : " - " + time);
        if (k >= 0) {
            try {
                if (Khatma.active(c)) {
                    int day = Math.min(Khatma.dayIndex(c), Khatma.days(c));
                    int[] sl = Khatma.slice(c, day, k);
                    if (sl != null) {
                        body += "\nورد الختمة النهاردة: صفحة " + Quran.arabicNum(sl[0])
                                + " إلى " + Quran.arabicNum(sl[1]);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        AdhanService.play(c, "حان وقت صلاة " + name, body, "قوم صلّي. حان وقت صلاة " + name);
        return true;
    }

    /** تجربة: نفس مسار الصلاة بالظبط (منبه حقيقي ← إشعار + نداء) من غير ما تتسجل كصلاة. */
    public static void test(Context c) {
        AdhanService.play(c, "إشعار تجريبي",
                "لو ظهرت الرسالة دي وسمعت النداء، يبقى التنبيه شغال.",
                "قوم صلّي");
    }
}
