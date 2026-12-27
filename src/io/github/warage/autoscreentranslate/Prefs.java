// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String KEY_ENABLED = "enabled";
    static final String KEY_ALL_APPS = "all_apps";
    static final String KEY_THEME = "theme"; // system | light | dark
    static final String KEY_ICON = "icon";

    private Prefs() {}

    static SharedPreferences of(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
    static boolean enabled(Context c) { return of(c).getBoolean(KEY_ENABLED, true); }
    static boolean allApps(Context c) { return of(c).getBoolean(KEY_ALL_APPS, false); }
    static String theme(Context c) { return of(c).getString(KEY_THEME, "system"); }
}
