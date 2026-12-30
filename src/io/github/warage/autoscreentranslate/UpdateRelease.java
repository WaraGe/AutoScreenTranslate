// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

/** Match the release layout used by tools/publish.sh. */
final class UpdateRelease {
    private static final String ROOT = "https://github.com/WaraGe/AutoScreenTranslate/releases/";
    private static final String MARKER = "AST-SIGNER: 76822943f6c61c19bb0e6e0e657f924f86fb20b51681de451a116115f5fa58f6";
    final String version, page, filename, download;

    private UpdateRelease(String tag, String version) {
        this.version = version;
        page = ROOT + "tag/" + tag;
        filename = "AutoScreenTranslate-" + version + ".apk";
        download = ROOT + "download/" + tag + "/" + filename;
    }

    static UpdateRelease parse(String tag, String page) {
        String version = tag.startsWith("v") ? tag.substring(1) : tag;
        if (!version.matches("[0-9]{1,9}(\\.[0-9]{1,9}){2}")) return null;
        UpdateRelease release = new UpdateRelease(tag, version);
        return release.page.equals(page) ? release : null;
    }

    // This distinguishes the original test series. Android checks the APK signature on install.
    static boolean hasMarker(String notes) {
        for (String line : notes.split("\n")) {
            if (MARKER.equals(line.trim())) return true;
        }
        return false;
    }

    boolean matches(String name, String url) {
        return filename.equals(name) && download.equals(url);
    }

    boolean newerThan(String current) {
        String[] remote = version.split("\\."), local = current.split("\\.");
        for (int i = 0; i < 3; i++) {
            int a = Integer.parseInt(remote[i]), b = Integer.parseInt(local[i]);
            if (a != b) return a > b;
        }
        return false;
    }
}
