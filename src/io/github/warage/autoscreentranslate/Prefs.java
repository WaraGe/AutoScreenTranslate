// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.content.Context;
import android.content.SharedPreferences;

/** All v0.1.1 features are modular: each has its own toggle/value here so
 *  the user can turn off anything they do not want. */
final class Prefs {
    static final String KEY_ENABLED = "enabled";
    static final String KEY_ALL_APPS = "all_apps";
    static final String KEY_THEME = "theme"; // system | light | dark
    static final String KEY_ICON = "icon";
    // v0.1.1 feature toggles
    static final String KEY_PRICE = "feat_price_convert";
    static final String KEY_GLOSSARY = "feat_glossary";
    static final String KEY_HISTORY = "feat_history"; // opt-in, default off
    static final String KEY_TTS = "feat_tts";
    static final String KEY_EXCLUDE_EDGES = "feat_exclude_edges";
    static final String KEY_BUTTON_LOCK = "feat_button_lock";
    static final String KEY_LABEL_SCALE = "label_scale_pct";   // 70..160
    static final String KEY_LABEL_ALPHA = "label_alpha_pct";   // 40..100
    static final String KEY_SCROLL_DELAY = "scroll_delay_ms";  // 300..1500
    static final String KEY_CNY_RATE = "cny_krw_rate";         // user-set estimate
    static final String KEY_BTN_X = "btn_x";
    static final String KEY_BTN_Y = "btn_y";

    static final String SOURCE = "source_language";
    static final String TARGET = "target_language";
    static final String AUTO_PACKS = "wifi_packs";
    static ReadingMode target(Context c) {
        return ReadingMode.target(of(c).getString(TARGET, "ko"), source(c));
    }
    static void direction(Context c, ReadingMode source, ReadingMode target) {
        if (source == target) return;
        of(c).edit().putString(SOURCE, source.code).putString(TARGET, target.code).apply();
    }
    static final String DETAIL = "ocr_detail";
    static final String LINES = "ocr_lines";
    static final String APPS = "extra_apps";
    static ReadingMode source(Context c) { return ReadingMode.from(of(c).getString(SOURCE, "zh")); }
    static java.util.Set<String> apps(Context c) {
        return of(c).getStringSet(APPS, java.util.Collections.emptySet());
    }

    private Prefs() {}

    static SharedPreferences of(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
    static boolean enabled(Context c) { return of(c).getBoolean(KEY_ENABLED, true); }
    static boolean allApps(Context c) { return of(c).getBoolean(KEY_ALL_APPS, false); }
    static String theme(Context c) { return of(c).getString(KEY_THEME, "system"); }
    static boolean priceConvert(Context c) { return of(c).getBoolean(KEY_PRICE, true); }
    static boolean glossary(Context c) { return of(c).getBoolean(KEY_GLOSSARY, true); }
    static boolean history(Context c) { return of(c).getBoolean(KEY_HISTORY, false); }
    static boolean tts(Context c) { return of(c).getBoolean(KEY_TTS, true); }
    static boolean excludeEdges(Context c) { return of(c).getBoolean(KEY_EXCLUDE_EDGES, true); }
    static boolean buttonLock(Context c) { return of(c).getBoolean(KEY_BUTTON_LOCK, false); }
    static int labelScale(Context c) { return of(c).getInt(KEY_LABEL_SCALE, 100); }
    static int labelAlpha(Context c) { return of(c).getInt(KEY_LABEL_ALPHA, 92); }
    static int scrollDelay(Context c) { return of(c).getInt(KEY_SCROLL_DELAY, 600); }
    static float cnyRate(Context c) { return of(c).getFloat(KEY_CNY_RATE, 190f); }
}
