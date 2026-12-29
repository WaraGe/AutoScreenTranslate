// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

/**
 * Checks GitHub Releases for a newer version. HTTPS only, at most once a
 * day automatically (manual checks bypass the cache). The response is
 * validated before anything is shown; the download opens in the browser.
 */
final class UpdateChecker {
    private static final String API =
            "https://api.github.com/repos/WaraGe/AutoScreenTranslate/releases/latest";
    private static final String KEY_LAST_CHECK = "update_last_check";
    private static final String KEY_LAST_ATTEMPT = "update_last_attempt";
    static final String CURRENT_VERSION = "0.2.21";

    private UpdateChecker() {}

    static void check(Context ctx, boolean manual) {
        SharedPreferences prefs = Prefs.of(ctx);
        long now = System.currentTimeMillis();
        long last = prefs.getLong(KEY_LAST_CHECK, 0);
        long attempt = prefs.getLong(KEY_LAST_ATTEMPT, 0);
        if (!UpdateSchedule.shouldCheck(now, last, attempt, manual)) return;
        prefs.edit().putLong(KEY_LAST_ATTEMPT, now).apply();
        new Thread(() -> {
            try {
                HttpsURLConnection conn =
                        (HttpsURLConnection) new URL(API).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "AutoScreenTranslate/" + CURRENT_VERSION);
                if (conn.getResponseCode() != 200) throw new Exception("HTTP");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(
                        conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject json = new JSONObject(sb.toString());
                String tag = json.optString("tag_name", "").replaceFirst("^v", "");
                String pageUrl = json.optString("html_url", "");
                String apkUrl = "";
                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a != null && a.optString("name", "").endsWith(".apk")) {
                            apkUrl = a.optString("browser_download_url", "");
                            break;
                        }
                    }
                }
                if (!tag.matches("\\d+\\.\\d+\\.\\d+")
                        || !pageUrl.startsWith("https://github.com/WaraGe/AutoScreenTranslate/")) {
                    throw new Exception("invalid response");
                }
                if (!apkUrl.isEmpty()
                        && !apkUrl.startsWith("https://github.com/WaraGe/AutoScreenTranslate/")) {
                    apkUrl = "";
                }
                final String download = apkUrl.isEmpty() ? pageUrl : apkUrl;
                android.os.Handler main =
                        new android.os.Handler(android.os.Looper.getMainLooper());
                // The original debug releases reused these version numbers.
                boolean stable = json.optString("body", "").contains("AST-SIGNER: 76822943f6c61c19bb0e6e0e657f924f86fb20b51681de451a116115f5fa58f6");
                if (!stable) {
                    if (manual) main.post(() -> Toast.makeText(ctx,
                            "서명 정보가 없는 릴리즈입니다. GitHub에서 직접 확인하세요",
                            Toast.LENGTH_LONG).show());
                    return;
                }
                prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();
                if (isNewer(tag, CURRENT_VERSION)) {
                    main.post(() -> showDialog(ctx, tag, download, pageUrl));
                } else if (manual) {
                    main.post(() -> Toast.makeText(ctx,
                            "최신 버전입니다 (v" + CURRENT_VERSION + ")",
                            Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                if (manual) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                            Toast.makeText(ctx, "업데이트 확인 실패. 네트워크를 확인하세요",
                                    Toast.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    private static void showDialog(Context ctx, String version, String download, String page) {
        if (ctx instanceof android.app.Activity) {
            android.app.Activity activity = (android.app.Activity) ctx;
            if (activity.isFinishing() || activity.isDestroyed()) return;
        }
        new AlertDialog.Builder(ctx)
                .setTitle("새 버전 v" + version)
                .setMessage("AutoScreenTranslate v" + version
                        + "이(가) 나왔어요. 지금 다운로드할까요?")
                .setPositiveButton("다운로드", (d, w) -> open(ctx, download))
                .setNeutralButton("릴리즈 노트", (d, w) -> open(ctx, page))
                .setNegativeButton("나중에", null)
                .show();
    }

    private static void open(Context ctx, String url) {
        try {
            ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ignored) { }
    }

    static boolean isNewer(String remote, String current) {
        String[] r = remote.split("\\."), c = current.split("\\.");
        for (int i = 0; i < 3; i++) {
            int rv = Integer.parseInt(r[i]), cv = Integer.parseInt(c[i]);
            if (rv != cv) return rv > cv;
        }
        return false;
    }
}
