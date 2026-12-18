package com.mn3mpea.salah;

/**
 * حساب أوقات الصلاة محليا على الجهاز (بدون إنترنت).
 * نفس طريقة PrayTimes.org المعتمدة على موضع الشمس.
 */
public final class PrayerTimes {

    public static final int FAJR = 0, SUNRISE = 1, DHUHR = 2, ASR = 3, MAGHRIB = 4, ISHA = 5;

    public static final String[] METHOD_NAMES = {
            "الهيئة المصرية العامة للمساحة",
            "رابطة العالم الإسلامي",
            "أم القرى (مكة المكرمة)",
            "جامعة العلوم الإسلامية بكراتشي"
    };

    /** {زاوية الفجر, زاوية العشاء, دقائق بعد المغرب} */
    private static final double[][] METHODS = {
            {19.5, 17.5, 0},
            {18.0, 17.0, 0},
            {18.5, 0.0, 90},
            {18.0, 18.0, 0}
    };

    private PrayerTimes() {
    }

    /**
     * @return ست قيم بالساعات المحلية: الفجر، الشروق، الظهر، العصر، المغرب، العشاء
     *         (NaN لو تعذر الحساب).
     */
    public static double[] times(int year, int month, int day,
                                 double lat, double lng, double tzHours, int method) {
        double[] m = METHODS[method];
        double jd = julian(year, month, day) - lng / (15.0 * 24.0);
        double[] t = new double[6];
        t[FAJR] = sunAngleTime(jd, lat, m[0], 5.0 / 24.0, true);
        t[SUNRISE] = sunAngleTime(jd, lat, 0.833, 6.0 / 24.0, true);
        t[DHUHR] = midDay(jd, 12.0 / 24.0);
        t[ASR] = asrTime(jd, lat, 1.0, 13.0 / 24.0);
        t[MAGHRIB] = sunAngleTime(jd, lat, 0.833, 18.0 / 24.0, false);
        if (m[2] > 0) {
            t[ISHA] = Double.isNaN(t[MAGHRIB]) ? Double.NaN : t[MAGHRIB] + m[2] / 60.0;
        } else {
            t[ISHA] = sunAngleTime(jd, lat, m[1], 18.0 / 24.0, false);
        }
        for (int i = 0; i < 6; i++) {
            if (!Double.isNaN(t[i])) {
                t[i] = fixHour(t[i] + tzHours - lng / 15.0);
            }
        }
        return t;
    }

    private static double julian(int year, int month, int day) {
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        double a = Math.floor(year / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1)) + day + b - 1524.5;
    }

    /** @return {ميل الشمس, معادلة الزمن} */
    private static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0;
        ra = fixHour(ra);
        double decl = darcsin(dsin(e) * dsin(l));
        double eqt = q / 15.0 - ra;
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd, double t) {
        double[] p = sunPosition(jd + t);
        return fixHour(12 - p[1]);
    }

    private static double sunAngleTime(double jd, double lat, double angle, double t, boolean beforeNoon) {
        double[] p = sunPosition(jd + t);
        double decl = p[0];
        double noon = fixHour(12 - p[1]);
        double c = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
        if (c > 1 || c < -1) {
            return Double.NaN;
        }
        double t2 = darccos(c) / 15.0;
        return beforeNoon ? noon - t2 : noon + t2;
    }

    private static double asrTime(double jd, double lat, double factor, double t) {
        double[] p = sunPosition(jd + t);
        double decl = p[0];
        double angle = -darccot(factor + dtan(Math.abs(lat - decl)));
        return sunAngleTime(jd, lat, angle, t, false);
    }

    private static double fixAngle(double a) {
        a = a - 360.0 * Math.floor(a / 360.0);
        return a < 0 ? a + 360.0 : a;
    }

    private static double fixHour(double a) {
        a = a - 24.0 * Math.floor(a / 24.0);
        return a < 0 ? a + 24.0 : a;
    }

    private static double dsin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double dcos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double dtan(double d) { return Math.tan(Math.toRadians(d)); }
    private static double darcsin(double x) { return Math.toDegrees(Math.asin(x)); }
    private static double darccos(double x) { return Math.toDegrees(Math.acos(x)); }
    private static double darctan2(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
    private static double darccot(double x) { return Math.toDegrees(Math.atan(1.0 / x)); }
}
