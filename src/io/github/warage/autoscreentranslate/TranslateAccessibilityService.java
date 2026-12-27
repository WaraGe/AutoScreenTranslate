// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityService.ScreenshotResult;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.LruCache;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Watches for scroll-stop in target shopping apps, screenshots once,
 * OCRs Chinese text and translates it on-device (ML Kit), then draws
 * Korean labels over the original text.
 *
 * Privacy: screenshots live only in memory, are recycled right after OCR,
 * and are never written to disk or sent over the network. Translation
 * models run on-device. A screen containing a password field is skipped.
 */
public class TranslateAccessibilityService extends AccessibilityService {
    private static final int MAX_BLOCKS = 40;
    private static final int OCR_MAX_WIDTH = 1200;
    private static final Set<String> TARGET_PACKAGES = new HashSet<>();
    static {
        TARGET_PACKAGES.add("com.taobao.taobao");   // Taobao
        TARGET_PACKAGES.add("com.tmall.wireless");  // Tmall
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Executor bg = Executors.newSingleThreadExecutor();
    /** In-memory only; dies with the process. Never persisted. */
    private final LruCache<String, String> cache = new LruCache<>(300);

    private TextRecognizer recognizer;
    private Translator translator;
    private volatile boolean modelReady = false;
    private volatile boolean busy = false;
    private volatile long lastScreenHash = 0;
    private String currentPackage = "";

    private WindowManager wm;
    private OverlayLabelsView labelsView;
    private TextView floatingButton;
    private final Runnable scrollStopped = this::captureAndTranslate;

    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        recognizer = TextRecognition.getClient(
                new ChineseTextRecognizerOptions.Builder().build());
        TranslatorOptions opts = new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.CHINESE)
                .setTargetLanguage(TranslateLanguage.KOREAN)
                .build();
        translator = Translation.getClient(opts);
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                .addOnSuccessListener(v -> modelReady = true)
                .addOnFailureListener(e -> modelReady = false);
        showFloatingButton();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence pkg = event.getPackageName();
        if (pkg != null) currentPackage = pkg.toString();
        if (getPackageName().equals(currentPackage)) { hideLabels(); return; }
        if (!Prefs.enabled(this) || !isTargetApp(currentPackage)) {
            handler.removeCallbacks(scrollStopped);
            hideLabels();
            return;
        }
        if (event.getEventType() == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            hideLabels(); // scrolling again: clear immediately
            handler.removeCallbacks(scrollStopped);
            handler.postDelayed(scrollStopped, Prefs.scrollDelay(this));
        } else if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            handler.removeCallbacks(scrollStopped);
            handler.postDelayed(scrollStopped, Prefs.scrollDelay(this) + 300);
        }
    }

    private boolean isTargetApp(String pkg) {
        return Prefs.allApps(this) || TARGET_PACKAGES.contains(pkg);
    }

    private boolean passwordFieldVisible() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        try { return hasPassword(root, 0); }
        finally { root.recycle(); }
    }

    private boolean hasPassword(AccessibilityNodeInfo node, int depth) {
        if (node == null || depth > 24) return false;
        if (node.isPassword()) return true;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                boolean found = hasPassword(child, depth + 1);
                child.recycle();
                if (found) return true;
            }
        }
        return false;
    }

    private void captureAndTranslate() {
        if (busy || !Prefs.enabled(this) || !isTargetApp(currentPackage)) return;
        if (passwordFieldVisible()) return; // never capture password screens
        if (!Settings.canDrawOverlays(this)) return;
        busy = true;
        takeScreenshot(Display.DEFAULT_DISPLAY, bg, new TakeScreenshotCallback() {
            @Override public void onSuccess(ScreenshotResult result) {
                Bitmap shot = null;
                try {
                    HardwareBuffer buffer = result.getHardwareBuffer();
                    Bitmap hw = Bitmap.wrapHardwareBuffer(buffer, result.getColorSpace());
                    if (hw != null) {
                        shot = hw.copy(Bitmap.Config.ARGB_8888, false);
                        hw.recycle();
                    }
                    buffer.close();
                } catch (Exception ignored) { }
                if (shot == null) { busy = false; return; }
                processShot(shot); // recycles the bitmap when done
            }
            @Override public void onFailure(int errorCode) { busy = false; }
        });
    }

    private void processShot(Bitmap shot) {
        long hash = screenHash(shot);
        if (hash == lastScreenHash) { shot.recycle(); busy = false; return; }
        lastScreenHash = hash;
        float scale = shot.getWidth() > OCR_MAX_WIDTH
                ? (float) OCR_MAX_WIDTH / shot.getWidth() : 1f;
        Bitmap ocrBitmap = scale < 1f
                ? Bitmap.createScaledBitmap(shot,
                        Math.round(shot.getWidth() * scale),
                        Math.round(shot.getHeight() * scale), true)
                : shot;
        InputImage image = InputImage.fromBitmap(ocrBitmap, 0);
        recognizer.process(image)
                .addOnSuccessListener(text -> translateBlocks(text, 1f / scale, shot.getHeight()))
                .addOnFailureListener(e -> busy = false)
                .addOnCompleteListener(t -> {
                    if (ocrBitmap != shot) ocrBitmap.recycle();
                    shot.recycle(); // screenshot never leaves memory
                });
    }

    private long screenHash(Bitmap b) {
        Bitmap small = Bitmap.createScaledBitmap(b, 32, 32, true);
        long h = 1125899906842597L;
        for (int y = 0; y < 32; y += 2)
            for (int x = 0; x < 32; x += 2)
                h = h * 31 + (small.getPixel(x, y) & 0xF0F0F0);
        small.recycle();
        return h;
    }

    private void translateBlocks(Text text, float invScale, int screenH) {
        List<Text.TextBlock> blocks = new ArrayList<>();
        for (Text.TextBlock block : text.getTextBlocks()) {
            String s = block.getText().trim();
            boolean priceOnly = Prefs.priceConvert(this) && ShoppingTools.looksLikePrice(s);
            if (s.length() >= 2 && (containsCjk(s) || priceOnly)
                    && block.getBoundingBox() != null) {
                if (Prefs.excludeEdges(this)) {
                    Rect bb = block.getBoundingBox();
                    float cy = (bb.top + bb.bottom) / 2f * invScale;
                    if (cy < screenH * 0.05f || cy > screenH * 0.92f) continue;
                }
                blocks.add(block);
                if (blocks.size() >= MAX_BLOCKS) break;
            }
        }
        if (blocks.isEmpty()) { busy = false; return; }
        if (!modelReady) {
            handler.post(() -> Toast.makeText(this,
                    "번역 모델 다운로드 중… 잠시 후 다시 스크롤해 보세요",
                    Toast.LENGTH_SHORT).show());
            busy = false;
            return;
        }
        List<OverlayLabelsView.Label> labels = new ArrayList<>();
        AtomicInteger remaining = new AtomicInteger(blocks.size());
        for (Text.TextBlock block : blocks) {
            String src = block.getText().trim().replace("\n", " ");
            Rect r = new Rect(block.getBoundingBox());
            r.left = Math.round(r.left * invScale);
            r.top = Math.round(r.top * invScale);
            r.right = Math.round(r.right * invScale);
            r.bottom = Math.round(r.bottom * invScale);
            boolean convert = Prefs.priceConvert(this);
            String price = convert
                    ? ShoppingTools.priceLabel(src, Prefs.cnyRate(this)) : null;
            String unit = convert ? ShoppingTools.unitSuffix(src) : "";
            String gloss = Prefs.glossary(this) ? ShoppingTools.glossary(src) : null;
            if (gloss != null || (price != null && !containsCjk(src))) {
                String label = gloss != null ? gloss : price;
                if (gloss != null && price != null) label = gloss + " " + price;
                labels.add(new OverlayLabelsView.Label(r, label));
                HistoryStore.add(this, src, label);
                if (remaining.decrementAndGet() == 0) finishLabels(labels);
                continue;
            }
            String cached = cache.get(src);
            if (cached != null) {
                String label = cached + unit
                        + (price != null ? " " + price : "");
                labels.add(new OverlayLabelsView.Label(r, label));
                HistoryStore.add(this, src, cached);
                if (remaining.decrementAndGet() == 0) finishLabels(labels);
            } else {
                translator.translate(src)
                        .addOnSuccessListener(ko -> {
                            cache.put(src, ko);
                            HistoryStore.add(this, src, ko);
                            String label = ko + unit
                                    + (price != null ? " " + price : "");
                            synchronized (labels) {
                                labels.add(new OverlayLabelsView.Label(r, label));
                            }
                        })
                        .addOnCompleteListener(t -> {
                            if (remaining.decrementAndGet() == 0) finishLabels(labels);
                        });
            }
        }
    }

    private void finishLabels(List<OverlayLabelsView.Label> labels) {
        busy = false;
        handler.post(() -> showLabels(labels));
    }

    private static boolean containsCjk(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x4E00 && c <= 0x9FFF) return true;
        }
        return false;
    }

    // ---- overlay windows -------------------------------------------------
    private void showLabels(List<OverlayLabelsView.Label> labels) {
        if (!Settings.canDrawOverlays(this) || labels.isEmpty()) return;
        if (labelsView == null) {
            labelsView = new OverlayLabelsView(this);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            try { wm.addView(labelsView, lp); }
            catch (Exception e) { labelsView = null; return; }
        }
        labelsView.setLabels(labels);
        labelsView.setVisibility(View.VISIBLE);
    }

    private void hideLabels() {
        handler.post(() -> {
            if (labelsView != null) labelsView.clearLabels();
        });
    }

    private void showFloatingButton() {
        if (floatingButton != null || !Settings.canDrawOverlays(this)) return;
        floatingButton = new TextView(this);
        updateFloatingButton();
        floatingButton.setTextSize(15);
        floatingButton.setPadding(28, 16, 28, 16);
        floatingButton.setOnClickListener(v -> {
            boolean now = !Prefs.enabled(this);
            Prefs.of(this).edit().putBoolean(Prefs.KEY_ENABLED, now).apply();
            if (!now) hideLabels();
            updateFloatingButton();
            Toast.makeText(this, now ? "자동 번역 켜짐" : "자동 번역 꺼짐",
                    Toast.LENGTH_SHORT).show();
        });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM | Gravity.END;
        lp.x = Prefs.of(this).getInt(Prefs.KEY_BTN_X, 24);
        lp.y = Prefs.of(this).getInt(Prefs.KEY_BTN_Y, 160);
        final int[] drag = new int[4]; // downX, downY, startX, startY
        final boolean[] moved = {false};
        floatingButton.setOnTouchListener((v, e) -> {
            if (Prefs.buttonLock(this)) return false;
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    drag[0] = (int) e.getRawX(); drag[1] = (int) e.getRawY();
                    drag[2] = lp.x; drag[3] = lp.y; moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = drag[0] - (int) e.getRawX();
                    int dy = drag[1] - (int) e.getRawY();
                    if (Math.abs(dx) + Math.abs(dy) > 24) moved[0] = true;
                    if (moved[0]) {
                        lp.x = Math.max(0, drag[2] + dx);
                        lp.y = Math.max(0, drag[3] + dy);
                        try { wm.updateViewLayout(floatingButton, lp); }
                        catch (Exception ignored) { }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (moved[0]) {
                        Prefs.of(this).edit()
                                .putInt(Prefs.KEY_BTN_X, lp.x)
                                .putInt(Prefs.KEY_BTN_Y, lp.y).apply();
                    } else {
                        v.performClick();
                    }
                    return true;
                default:
                    return false;
            }
        });
        try { wm.addView(floatingButton, lp); }
        catch (Exception e) { floatingButton = null; }
    }

    private void updateFloatingButton() {
        if (floatingButton == null) return;
        boolean on = Prefs.enabled(this);
        floatingButton.setText(on ? "译→한 ON" : "译→한 OFF");
        floatingButton.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(48f);
        bg.setColor(on ? ThemeUtil.accent() : Color.argb(200, 90, 90, 90));
        floatingButton.setBackground(bg);
    }

    @Override public void onInterrupt() { hideLabels(); }

    @Override public boolean onUnbind(Intent intent) {
        handler.removeCallbacks(scrollStopped);
        if (labelsView != null) { try { wm.removeView(labelsView); } catch (Exception ignored) {} }
        if (floatingButton != null) { try { wm.removeView(floatingButton); } catch (Exception ignored) {} }
        labelsView = null; floatingButton = null;
        if (recognizer != null) recognizer.close();
        if (translator != null) translator.close();
        cache.evictAll();
        return super.onUnbind(intent);
    }
}
