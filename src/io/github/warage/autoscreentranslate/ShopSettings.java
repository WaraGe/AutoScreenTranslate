// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

final class ShopSettings {
    static boolean supports(String pkg, boolean pdd, boolean ali) {
        return "com.taobao.taobao".equals(pkg) || "com.tmall.wireless".equals(pkg)
                || (pdd && "com.xunmeng.pinduoduo".equals(pkg))
                || (ali && "com.alibaba.wireless".equals(pkg));
    }

    static int inset(int pixels, int percent) {
        return (int) ((long) pixels * Math.max(0, Math.min(45, percent)) / 100);
    }

    static boolean spec(String s) {
        return s.matches("(?i).*\\d+\\s*(GB|TB|MB|G|T|kg|cm|mm|ml|mAh|Hz|W|L)\\b.*");
    }

    static String row(String original, String translated) {
        return original.equals(translated) ? original : original + "   ·   " + translated;
    }
}
