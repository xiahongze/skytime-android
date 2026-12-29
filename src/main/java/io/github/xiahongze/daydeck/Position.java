package io.github.xiahongze.daydeck;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import java.util.concurrent.*;

final class Position {
    static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            && (Build.VERSION.SDK_INT < 29 || c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                == PackageManager.PERMISSION_GRANTED);
    }

    static String rounded(double latitude, double longitude) {
        return "latitude=" + Math.round(latitude * 100) / 100.0
            + "&longitude=" + Math.round(longitude * 100) / 100.0;
    }

    // Only called on the weather worker. Never substitute an old city for a failed fix.
    static String coordinates(Context c) throws Exception {
        if (!allowed(c)) throw new SecurityException();
        LocationManager manager = c.getSystemService(LocationManager.class);
        CompletableFuture<Location> result = new CompletableFuture<>();
        LocationListener listener = new LocationListener() {
            public void onLocationChanged(Location location) { result.complete(location); }
            public void onProviderEnabled(String name) {}
            public void onProviderDisabled(String name) { result.complete(null); }
            public void onStatusChanged(String name, int status, Bundle extras) {}
        };
        CancellationSignal signal = new CancellationSignal();
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER, signal, Runnable::run, result::complete);
            } else {
                manager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, listener, Looper.getMainLooper());
            }
            Location fix = result.get(20, TimeUnit.SECONDS);
            if (fix == null || SystemClock.elapsedRealtimeNanos() - fix.getElapsedRealtimeNanos()
                    > TimeUnit.MINUTES.toNanos(10)) throw new TimeoutException();
            return rounded(fix.getLatitude(), fix.getLongitude());
        } catch (SecurityException revoked) {
            throw new java.io.IOException("Location permission revoked", revoked);
        } finally {
            signal.cancel();
            if (Build.VERSION.SDK_INT < 30) manager.removeUpdates(listener);
        }
    }
}
