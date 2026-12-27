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
import java.util.concurrent.ExecutorService;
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
    private ExecutorService bg;
    /** In-memory only; dies with the process. Never persisted. */
    private final LruCache<String, String> cache = new LruCache<>(300);

    private TextRecognizer recognizer;
    private Translator translator;
    private boolean modelReady;
    private boolean downloading;
    private CaptureQueue.Request waitingForModel;
    private String currentPackage = "";

    private WindowManager wm;
    private OverlayLabelsView labelsView;
    private TextView floatingButton;


    @Override protected void onServiceConnected() {
        connected = true;
        bg = Executors.newSingleThreadExecutor();
        Prefs.of(this).registerOnSharedPreferenceChangeListener(settings);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        recognizer = TextRecognition.getClient(
                new ChineseTextRecognizerOptions.Builder().build());
        TranslatorOptions opts = new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.CHINESE)
                .setTargetLanguage(TranslateLanguage.KOREAN)
                .build();
        translator = Translation.getClient(opts);
        modelReady = downloading = false;
        ensureModel();
        showFloatingButton();
    }

    private void ensureModel() {
        if (downloading || modelReady) return;
        downloading = true;
        Translator client = translator;
        client.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                .addOnCompleteListener(task -> {
                    if (!connected || client != translator) return;
                    downloading = false;
                    modelReady = task.isSuccessful();
                    CaptureQueue.Request pending = waitingForModel;
                    waitingForModel = null;
                    if (modelReady && queue.current(pending, currentPackage, Prefs.enabled(this))) {
                        request(pending.manual, 400);
                    }
                });
    }

    private final CaptureQueue queue = new CaptureQueue();
    private Runnable scheduled;
    private boolean connected;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener settings =
            (prefs, key) -> {
                if (Prefs.KEY_ENABLED.equals(key) || Prefs.KEY_ALL_APPS.equals(key)) {
                    cancelScreen();
                    updateFloatingButton();
                }
            };

    private void cancelScreen() {
        queue.invalidate();
        waitingForModel = null;
        if (scheduled != null) handler.removeCallbacks(scheduled);
        scheduled = null;
        hideLabels();
    }

    private void request(boolean manual, int delay) {
        cancelScreen();
        if (!connected || (!manual && !Prefs.enabled(this)) || !isTargetApp(currentPackage)) return;
        CaptureQueue.Request r = queue.schedule(currentPackage, manual);
        scheduled = () -> begin(r);
        handler.postDelayed(scheduled, delay);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        int type = event.getEventType();
        if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            if (event.isPassword() && currentPackage.contentEquals(pkg)) cancelScreen();
            return;
        }
        currentPackage = pkg.toString();
        if (type == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            request(false, Prefs.scrollDelay(this));
        } else if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            request(false, Prefs.scrollDelay(this) + 300);
        }
    }

    private boolean isTargetApp(String pkg) {
        return !pkg.isEmpty() && !getPackageName().equals(pkg)
                && (Prefs.allApps(this) || TARGET_PACKAGES.contains(pkg));
    }

    private boolean safeScreen(CaptureQueue.Request r) {
        if (!connected || !queue.current(r, currentPackage, Prefs.enabled(this))
                || !isTargetApp(r.pkg) || !Settings.canDrawOverlays(this)) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        try {
            return r.pkg.equals(String.valueOf(root.getPackageName())) && !hasPassword(root, 0);
        } finally { root.recycle(); }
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

    private void finish(CaptureQueue.Request r) {
        CaptureQueue.Request next = queue.finish(r);
        if (next != null) handler.post(() -> begin(next));
    }

    private void begin(CaptureQueue.Request r) {
        if (queue.start(r) == null) return;
        if (!safeScreen(r)) { finish(r); return; }
        try {
            takeScreenshot(Display.DEFAULT_DISPLAY, bg, new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult result) {
                    Bitmap copy = null;
                    try (HardwareBuffer buffer = result.getHardwareBuffer()) {
                        Bitmap hw = Bitmap.wrapHardwareBuffer(buffer, result.getColorSpace());
                        if (hw != null) {
                            try { copy = hw.copy(Bitmap.Config.ARGB_8888, false); }
                            finally { hw.recycle(); }
                        }
                    } catch (RuntimeException ignored) { }
                    if (copy == null) {
                        handler.post(() -> finish(r));
                        return;
                    }
                    Bitmap shot = copy;
                    int height = shot.getHeight();
                    float scale = Math.min(1f, (float) OCR_MAX_WIDTH / shot.getWidth());
                    Bitmap input = scale < 1f ? Bitmap.createScaledBitmap(shot,
                            Math.round(shot.getWidth() * scale),
                            Math.max(1, Math.round(height * scale)), true) : shot;
                    if (input != shot) shot.recycle();
                    handler.post(() -> recognize(r, input, 1f / scale, height));
                }

                @Override public void onFailure(int errorCode) {
                    handler.post(() -> finish(r));
                }
            });
        } catch (RuntimeException e) { finish(r); }
    }

    private void recognize(CaptureQueue.Request r, Bitmap input, float invScale, int height) {
        if (!queue.current(r, currentPackage, Prefs.enabled(this))) {
            input.recycle();
            finish(r);
            return;
        }
        try {
            recognizer.process(InputImage.fromBitmap(input, 0)).addOnCompleteListener(task -> {
                input.recycle();
                if (!task.isSuccessful() || !safeScreen(r)) { finish(r); return; }
                translateBlocks(r, task.getResult(), invScale, height);
            });
        } catch (RuntimeException e) {
            input.recycle();
            finish(r);
        }
    }

    private void translateBlocks(CaptureQueue.Request request, Text text, float invScale, int screenH) {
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
        if (blocks.isEmpty()) { finish(request); return; }
        java.util.Map<String, String> history = new java.util.LinkedHashMap<>();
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
                history.put(src, label);
                if (remaining.decrementAndGet() == 0) finishLabels(request, labels, history);
                continue;
            }
            String cached = cache.get(src);
            if (cached != null) {
                String label = cached + unit
                        + (price != null ? " " + price : "");
                labels.add(new OverlayLabelsView.Label(r, label));
                history.put(src, cached);
                if (remaining.decrementAndGet() == 0) finishLabels(request, labels, history);
            } else if (!modelReady) {
                waitingForModel = request;
                ensureModel();
                if (price != null) labels.add(new OverlayLabelsView.Label(r, price));
                if (remaining.decrementAndGet() == 0) finishLabels(request, labels, history);
            } else {
                translator.translate(src)
                        .addOnSuccessListener(ko -> {
                            cache.put(src, ko);
                            history.put(src, ko);
                            String label = ko + unit
                                    + (price != null ? " " + price : "");
                            synchronized (labels) {
                                labels.add(new OverlayLabelsView.Label(r, label));
                            }
                        })
                        .addOnCompleteListener(t -> {
                            if (remaining.decrementAndGet() == 0) finishLabels(request, labels, history);
                        });
            }
        }
    }

    private void finishLabels(CaptureQueue.Request request, List<OverlayLabelsView.Label> labels,
                              java.util.Map<String, String> history) {
        // ML Kit completion listeners execute on the main thread.
        if (safeScreen(request)) {
            showLabels(labels);
            HistoryStore.addBatch(this, history);
            if (!modelReady && labels.isEmpty()) {
                Toast.makeText(this, "번역 모델을 확인한 뒤 다시 시도하세요", Toast.LENGTH_SHORT).show();
            }
        }
        finish(request);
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
        if (labelsView != null) labelsView.clearLabels();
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
            if (now) request(false, 150);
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
        floatingButton.setOnLongClickListener(v -> {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return true;
            try {
                CharSequence name = root.getPackageName();
                currentPackage = name == null ? "" : name.toString();
            } finally { root.recycle(); }
            if (!isTargetApp(currentPackage)) {
                Toast.makeText(this, "번역 대상 앱에서 사용하세요", Toast.LENGTH_SHORT).show();
                return true;
            }
            request(true, 150);
            return true;
        });
        final int[] drag = new int[4]; // downX, downY, startX, startY
        final boolean[] moved = {false};
        final boolean[] held = {false};
        Runnable hold = () -> {
            held[0] = true;
            if (floatingButton != null) floatingButton.performLongClick();
        };
        floatingButton.setOnTouchListener((v, e) -> {

            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    held[0] = false;
                    v.postDelayed(hold, android.view.ViewConfiguration.getLongPressTimeout());
                    drag[0] = (int) e.getRawX(); drag[1] = (int) e.getRawY();
                    drag[2] = lp.x; drag[3] = lp.y; moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = drag[0] - (int) e.getRawX();
                    int dy = drag[1] - (int) e.getRawY();
                    if (Math.abs(dx) + Math.abs(dy) > 24) moved[0] = true;
                    if (moved[0]) v.removeCallbacks(hold);
                    if (moved[0] && !held[0] && !Prefs.buttonLock(this)) {
                        lp.x = Math.max(0, drag[2] + dx);
                        lp.y = Math.max(0, drag[3] + dy);
                        try { wm.updateViewLayout(floatingButton, lp); }
                        catch (Exception ignored) { }
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    v.removeCallbacks(hold);
                    return true;
                case MotionEvent.ACTION_UP:
                    v.removeCallbacks(hold);
                    if (held[0] || (moved[0] && Prefs.buttonLock(this))) return true;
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

    @Override public void onInterrupt() { cancelScreen(); }

    @Override public boolean onUnbind(Intent intent) {
        connected = false;
        cancelScreen();
        Prefs.of(this).unregisterOnSharedPreferenceChangeListener(settings);
        if (bg != null) bg.shutdown();
        if (labelsView != null) { try { wm.removeView(labelsView); } catch (Exception ignored) {} }
        if (floatingButton != null) { try { wm.removeView(floatingButton); } catch (Exception ignored) {} }
        labelsView = null; floatingButton = null;
        if (recognizer != null) recognizer.close();
        if (translator != null) translator.close();
        cache.evictAll();
        return super.onUnbind(intent);
    }
}
