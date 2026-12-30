// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import java.util.regex.Pattern;

final class ShopSettings {
    static boolean supports(String pkg, boolean pdd, boolean ali) {
        return "com.taobao.taobao".equals(pkg) || "com.tmall.wireless".equals(pkg)
                || (pdd && "com.xunmeng.pinduoduo".equals(pkg))
                || (ali && "com.alibaba.wireless".equals(pkg));
    }

    static int inset(int pixels, int percent) {
        return (int) ((long) pixels * Math.max(0, Math.min(45, percent)) / 100);
    }

    private static final String UNIT = "(?:MB|kg|cm|mm|ml|mAh|Hz|Wh|W|L)";
    // Try only the start of each digit run, including when no unit follows.
    private static final Pattern SPEC = Pattern.compile("(?i)(?<!\\d)\\d++\\s*+(?:GB?|TB?|" + UNIT + ")\\b");
    private static final Pattern MEASURE = Pattern.compile(
            "(?i)(?!0(?:\\.0+)?\\s*[a-z])(?:0|[1-9][0-9]{0,5}|[1-9][0-9]{0,2},[0-9]{3})"
            + "(?:\\.[0-9]{1,3})?\\s*" + UNIT);

    static boolean spec(String s) {
        return s.indexOf('\n') < 0 && s.indexOf('\r') < 0 && SPEC.matcher(s).find();
    }

    static boolean measureOption(String normalized) {
        return MEASURE.matcher(normalized).matches();
    }

    static String row(String original, String translated) {
        return original.equals(translated) ? original : original + "   ·   " + translated;
    }
}
