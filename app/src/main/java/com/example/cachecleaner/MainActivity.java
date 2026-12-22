package com.example.cachecleaner;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQ_CODE = 1001;

    private final Shizuku.OnRequestPermissionResultListener permListener =
            (requestCode, grantResult) -> {
                if (requestCode == REQ_CODE) {
                    if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        cleanAndOpen();
                    } else {
                        toast("Shizuku permission denied");
                        fallback();
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Shizuku.addRequestPermissionResultListener(permListener);

        if (!Shizuku.pingBinder()) {
            toast("Shizuku is not running. Start it first.");
            fallback();
            return;
        }

        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            cleanAndOpen();
        } else {
            Shizuku.requestPermission(REQ_CODE);
        }
    }

    private void cleanAndOpen() {
        toast("Clearing caches...");
        new Thread(() -> {
            boolean ok = runShizukuCommand("pm trim-caches 999999999999");
            runOnUiThread(() -> {
                toast(ok ? "Cache cleared" : "Cache clear failed");
                openInstagram();
                finish();
            });
        }).start();
    }

    // Shizuku.newProcess is private in API 13+, so call it via reflection
    private boolean runShizukuCommand(String cmd) {
        try {
            Method m = Shizuku.class.getDeclaredMethod(
                    "newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process p = (Process) m.invoke(null,
                    new String[]{"sh", "-c", cmd}, null, null);
            return p.waitFor() == 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private void fallback() {
        try {
            startActivity(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        } catch (Exception ignored) {}
        openInstagram();
        finish();
    }

    private void openInstagram() {
        Intent i = getPackageManager().getLaunchIntentForPackage("com.instagram.android");
        if (i != null) {
            startActivity(i);
        } else {
            toast("Instagram not installed");
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permListener);
        super.onDestroy();
    }
}
