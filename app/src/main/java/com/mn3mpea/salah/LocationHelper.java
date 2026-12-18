package com.mn3mpea.salah;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/** قراءة الموقع من النظام بدون أي مكتبات خارجية. */
public final class LocationHelper {

    public interface Callback {
        void onLocation(double lat, double lng);
    }

    public static boolean hasPermission(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** يعطي آخر موقع معروف فورا (لو حديث)، ويستمع لتحديث واحد باقي 12 ثانية. */
    public static void request(final Activity a, final Callback cb) {
        if (!hasPermission(a)) return;
        final LocationManager lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;

        Location best = null;
        try {
            String[] providers = {LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER};
            for (String p : providers) {
                Location l = lm.getLastKnownLocation(p);
                if (l == null) continue;
                if (best == null || l.getTime() > best.getTime()) best = l;
            }
        } catch (SecurityException ignored) {
        }

        final boolean[] done = {false};
        if (best != null && System.currentTimeMillis() - best.getTime() < 60 * 60 * 1000) {
            done[0] = true;
            cb.onLocation(best.getLatitude(), best.getLongitude());
        }

        final LocationListener[] holder = new LocationListener[1];
        holder[0] = new LocationListener() {
            @Override
            public void onLocationChanged(Location l) {
                if (done[0]) return;
                done[0] = true;
                try {
                    lm.removeUpdates(holder[0]);
                } catch (Exception ignored) {
                }
                cb.onLocation(l.getLatitude(), l.getLongitude());
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }
        };

        try {
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, holder[0], Looper.getMainLooper());
            }
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, holder[0], Looper.getMainLooper());
            }
        } catch (SecurityException ignored) {
        }

        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (done[0]) return;
                done[0] = true;
                try {
                    lm.removeUpdates(holder[0]);
                } catch (Exception ignored) {
                }
            }
        }, 12000);
    }
}
