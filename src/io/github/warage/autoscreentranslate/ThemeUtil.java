// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;

final class ThemeUtil {
    private ThemeUtil() {}

    static boolean isDark(Context c) {
        String t = Prefs.theme(c);
        if ("dark".equals(t)) return true;
        if ("light".equals(t)) return false;
        int mode = c.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }
    static int bg(Context c)    { return isDark(c) ? Color.rgb(18, 24, 28) : Color.rgb(250, 251, 252); }
    static int card(Context c)  { return isDark(c) ? Color.rgb(30, 40, 46) : Color.WHITE; }
    static int text(Context c)  { return isDark(c) ? Color.rgb(236, 242, 244) : Color.rgb(20, 30, 34); }
    static int sub(Context c)   { return isDark(c) ? Color.rgb(160, 178, 186) : Color.rgb(90, 105, 112); }
    static int accent()         { return Color.rgb(0, 137, 123); }
    // Overlay label colors follow the same theme choice.
    static int labelBg(Context c)   { return isDark(c) ? Color.argb(235, 16, 26, 32) : Color.argb(240, 255, 255, 255); }
    static int labelText(Context c) { return isDark(c) ? Color.WHITE : Color.rgb(16, 28, 32); }
    static int labelBorder()        { return Color.argb(200, 0, 150, 136); }
}
