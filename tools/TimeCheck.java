import com.mn3mpea.salah.PrayerTimes;

/** يطبع أوقات اليوم للمعادي والإسكندرية عشان تتقارن بالمصادر المنشورة. */
public class TimeCheck {

    private static String f(double v) {
        if (Double.isNaN(v)) return "--:--";
        int t = (int) Math.round(v * 60);
        return String.format("%02d:%02d", (t / 60) % 24, t % 60);
    }

    private static void show(String name, double lat, double lng, int y, int m, int d, double tz) {
        double[] t = PrayerTimes.times(y, m, d, lat, lng, tz, 0);
        System.out.println(name + " " + y + "-" + m + "-" + d + " tz+" + tz
                + " fajr=" + f(t[0]) + " sunrise=" + f(t[1]) + " dhuhr=" + f(t[2])
                + " asr=" + f(t[3]) + " maghrib=" + f(t[4]) + " isha=" + f(t[5]));
    }

    public static void main(String[] args) {
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo"));
        int y = c.get(java.util.Calendar.YEAR), m = c.get(java.util.Calendar.MONTH) + 1, d = c.get(java.util.Calendar.DAY_OF_MONTH);
        double tz = java.util.TimeZone.getTimeZone("Africa/Cairo").getOffset(c.getTimeInMillis()) / 3600000.0;
        show("Maadi", 29.9894, 31.2922, y, m, d, tz);
        show("Alexandria", 31.2001, 29.9187, y, m, d, tz);
    }
}
