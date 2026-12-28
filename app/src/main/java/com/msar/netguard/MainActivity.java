package com.msar.netguard;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import androidx.appcompat.app.AppCompatActivity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {
    private static final int VPN_REQUEST_CODE = 100;
    private SharedPreferences prefs;
    private Set<String> blockedApps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("NetGuardPrefs", MODE_PRIVATE);
        blockedApps = new HashSet<>(prefs.getStringSet("blocked_apps", new HashSet<>()));

        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 32, 32, 32);

        Button btnToggle = new Button(this);
        btnToggle.setText(FirewallVpnService.isRunning ? "DÉSACTIVER LE PARE-FEU" : "ACTIVER LE PARE-FEU");
        btnToggle.setOnClickListener(v -> {
            if (FirewallVpnService.isRunning) {
                Intent intent = new Intent(this, FirewallVpnService.class);
                intent.setAction("STOP");
                startService(intent);
                btnToggle.setText("ACTIVER LE PARE-FEU");
            } else {
                Intent intent = VpnService.prepare(this);
                if (intent != null) {
                    startActivityForResult(intent, VPN_REQUEST_CODE);
                } else {
                    onActivityResult(VPN_REQUEST_CODE, RESULT_OK, null);
                }
                btnToggle.setText("DÉSACTIVER LE PARE-FEU");
            }
        });
        layout.addView(btnToggle);

        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);

        for (ApplicationInfo app : apps) {
            if (app.packageName.equals(getPackageName())) continue;
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) != 0 && pm.getLaunchIntentForPackage(app.packageName) == null) continue;

            Switch sw = new Switch(this);
            String label = pm.getApplicationLabel(app).toString();
            sw.setText(label + (blockedApps.contains(app.packageName) ? "  [BLOQUÉE]" : "  [AUTORISÉE]"));
            sw.setChecked(blockedApps.contains(app.packageName));
            sw.setPadding(0, 24, 0, 24);

            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    blockedApps.add(app.packageName);
                    sw.setText(label + "  [BLOQUÉE]");
                } else {
                    blockedApps.remove(app.packageName);
                    sw.setText(label + "  [AUTORISÉE]");
                }
                prefs.edit().putStringSet("blocked_apps", new HashSet<>(blockedApps)).apply();
            });
            layout.addView(sw);
        }

        scroll.addView(layout);
        setContentView(scroll);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST_CODE && resultCode == RESULT_OK) {
            startService(new Intent(this, FirewallVpnService.class));
        }
    }
}
