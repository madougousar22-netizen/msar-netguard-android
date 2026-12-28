package com.msar.netguard;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import java.util.HashSet;
import java.util.Set;

public class FirewallVpnService extends VpnService {
    private ParcelFileDescriptor vpnInterface = null;
    public static boolean isRunning = false;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "STOP".equals(intent.getAction())) {
            stopVpn();
            return START_NOT_STICKY;
        }
        startVpn();
        return START_STICKY;
    }

    private void startVpn() {
        stopVpn();
        SharedPreferences prefs = getSharedPreferences("NetGuardPrefs", MODE_PRIVATE);
        Set<String> blockedApps = prefs.getStringSet("blocked_apps", new HashSet<>());

        Builder builder = new Builder();
        builder.setSession("MSAR NetGuard");
        builder.addAddress("10.0.0.2", 32);
        builder.addRoute("0.0.0.0", 0);

        boolean hasBlocked = false;
        for (String pkg : blockedApps) {
            try {
                builder.addAllowedApplication(pkg);
                hasBlocked = true;
            } catch (Exception ignored) {}
        }

        if (hasBlocked) {
            vpnInterface = builder.establish();
            isRunning = true;
        } else {
            isRunning = false;
        }
    }

    private void stopVpn() {
        try {
            if (vpnInterface != null) {
                vpnInterface.close();
                vpnInterface = null;
            }
        } catch (Exception ignored) {}
        isRunning = false;
    }

    @Override
    public void onDestroy() {
        stopVpn();
        super.onDestroy();
    }
}
