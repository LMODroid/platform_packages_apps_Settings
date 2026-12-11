package com.android.settings.wifi.p2p;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.wifi.p2p.WifiP2pManager;

import java.security.SecureRandom;

public final class WifiP2pDeviceNameReset {

    private static final String PREFS_NAME = "wifi_p2p_device_name";
    private static final String KEY_RESET_PENDING = "reset_pending";
    // Mirror the Wi-Fi module's default: config_wifiP2pDeviceNamePrefix followed by
    // StringUtil.generateRandomString(4), used when config_wifiP2pDeviceNamePostfixNumDigits is -1.
    private static final String DEFAULT_NAME_PREFIX = "Android_";
    private static final String SUFFIX_POOL =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int SUFFIX_LENGTH = 4;

    private WifiP2pDeviceNameReset() {}

    public static void reset(Context context, WifiP2pManager manager,
            WifiP2pManager.Channel channel) {
        // Saved before the call so the reset is retried if the callback never arrives.
        getPrefs(context).edit().putBoolean(KEY_RESET_PENDING, true).commit();
        applyDefaultName(context, manager, channel);
    }

    public static void applyIfPending(Context context, WifiP2pManager manager,
            WifiP2pManager.Channel channel) {
        if (getPrefs(context).getBoolean(KEY_RESET_PENDING, false)) {
            applyDefaultName(context, manager, channel);
        }
    }

    private static void applyDefaultName(Context context, WifiP2pManager manager,
            WifiP2pManager.Channel channel) {
        final Context appContext = context.getApplicationContext();
        manager.setDeviceName(channel, generateDefaultName(),
                new WifiP2pManager.ActionListener() {
                    @Override
                    public void onSuccess() {
                        getPrefs(appContext).edit().remove(KEY_RESET_PENDING).apply();
                    }

                    // P2P is unavailable while Wi-Fi is off; keep the flag for a later retry.
                    @Override
                    public void onFailure(int reason) {}
                });
    }

    private static String generateDefaultName() {
        final SecureRandom random = new SecureRandom();
        final StringBuilder sb = new StringBuilder(DEFAULT_NAME_PREFIX);
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            sb.append(SUFFIX_POOL.charAt(random.nextInt(SUFFIX_POOL.length())));
        }
        return sb.toString();
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
