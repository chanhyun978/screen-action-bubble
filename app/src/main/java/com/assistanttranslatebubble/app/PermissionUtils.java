package com.assistanttranslatebubble.app;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;

final class PermissionUtils {
    static final String BUBBLE_ACTION_TRANSLATE = "translate";
    static final String BUBBLE_ACTION_SCREENSHOT = "screenshot";

    private static final String PREFS_NAME = "translate_bubble";
    private static final String PREF_USE_HOME_LONG_PRESS = "use_home_long_press";
    private static final String PREF_AUTOMATION_ACTIVE = "automation_active";
    private static final String PREF_BUBBLE_ACTION = "bubble_action";
    private static final String PREF_BUBBLE_SIZE_DP = "bubble_size_dp";
    private static final String PREF_BUBBLE_IDLE_OPACITY = "bubble_idle_opacity";
    private static final String PREF_SNAP_TO_EDGE = "snap_to_edge";

    static final int BUBBLE_SIZE_SMALL_DP = 44;
    static final int BUBBLE_SIZE_MEDIUM_DP = 56;
    static final int BUBBLE_SIZE_LARGE_DP = 68;
    static final int MIN_IDLE_OPACITY_PERCENT = 20;
    static final int MAX_IDLE_OPACITY_PERCENT = 100;

    private PermissionUtils() {
    }

    static boolean canDrawOverlays(Context context) {
        return Settings.canDrawOverlays(context);
    }

    static boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean isAccessibilityEnabled(Context context) {
        String enabledServices = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (enabledServices == null || enabledServices.isEmpty()) {
            return false;
        }

        ComponentName expected = new ComponentName(
                context,
                AssistantTranslateAccessibilityService.class
        );
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabledServices);
        while (splitter.hasNext()) {
            ComponentName enabled = ComponentName.unflattenFromString(splitter.next());
            if (expected.equals(enabled)) {
                return true;
            }
        }
        return false;
    }

    static boolean useHomeLongPress(Context context) {
        return prefs(context).getBoolean(PREF_USE_HOME_LONG_PRESS, true);
    }

    static void setUseHomeLongPress(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(PREF_USE_HOME_LONG_PRESS, enabled).apply();
    }

    static boolean isAutomationActive(Context context) {
        return prefs(context).getBoolean(PREF_AUTOMATION_ACTIVE, false);
    }

    static void setAutomationActive(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(PREF_AUTOMATION_ACTIVE, enabled).apply();
    }

    static String bubbleAction(Context context) {
        String action = prefs(context).getString(PREF_BUBBLE_ACTION, BUBBLE_ACTION_TRANSLATE);
        if (BUBBLE_ACTION_SCREENSHOT.equals(action)) {
            return BUBBLE_ACTION_SCREENSHOT;
        }
        return BUBBLE_ACTION_TRANSLATE;
    }

    static boolean useScreenshotAction(Context context) {
        return BUBBLE_ACTION_SCREENSHOT.equals(bubbleAction(context));
    }

    static void setBubbleAction(Context context, String action) {
        String value = BUBBLE_ACTION_SCREENSHOT.equals(action)
                ? BUBBLE_ACTION_SCREENSHOT
                : BUBBLE_ACTION_TRANSLATE;
        prefs(context).edit().putString(PREF_BUBBLE_ACTION, value).apply();
    }

    static String toggleBubbleAction(Context context) {
        String next = useScreenshotAction(context)
                ? BUBBLE_ACTION_TRANSLATE
                : BUBBLE_ACTION_SCREENSHOT;
        setBubbleAction(context, next);
        return next;
    }

    static String bubbleActionLabel(String action) {
        return BUBBLE_ACTION_SCREENSHOT.equals(action) ? "스크린샷" : "번역";
    }

    static int bubbleSizeDp(Context context) {
        int size = prefs(context).getInt(PREF_BUBBLE_SIZE_DP, BUBBLE_SIZE_MEDIUM_DP);
        if (size == BUBBLE_SIZE_SMALL_DP || size == BUBBLE_SIZE_LARGE_DP) {
            return size;
        }
        return BUBBLE_SIZE_MEDIUM_DP;
    }

    static void setBubbleSizeDp(Context context, int sizeDp) {
        prefs(context).edit().putInt(PREF_BUBBLE_SIZE_DP, sizeDp).apply();
    }

    /** Opacity (percent) the bubble fades to while it is not being touched. */
    static int bubbleIdleOpacityPercent(Context context) {
        int value = prefs(context).getInt(PREF_BUBBLE_IDLE_OPACITY, MAX_IDLE_OPACITY_PERCENT);
        return Math.max(MIN_IDLE_OPACITY_PERCENT, Math.min(value, MAX_IDLE_OPACITY_PERCENT));
    }

    static void setBubbleIdleOpacityPercent(Context context, int percent) {
        prefs(context).edit().putInt(PREF_BUBBLE_IDLE_OPACITY, percent).apply();
    }

    static boolean snapToEdge(Context context) {
        return prefs(context).getBoolean(PREF_SNAP_TO_EDGE, true);
    }

    static void setSnapToEdge(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(PREF_SNAP_TO_EDGE, enabled).apply();
    }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
