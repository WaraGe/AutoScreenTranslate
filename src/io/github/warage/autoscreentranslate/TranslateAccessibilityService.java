// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityService.ScreenshotResult;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.PowerManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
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
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Watches for scroll-stop in target shopping apps, screenshots once,
 * OCRs the selected language and translates it on-device (ML Kit), then draws
 * translated labels over the original text.
 *
 * Privacy: screenshots live only in memory, are recycled right after OCR,
 * and are never written to disk or sent over the network. Translation
 * models run on-device. A screen containing a password field is skipped.
 */
public class TranslateAccessibilityService extends AccessibilityService {
    private static final int MAX_BLOCKS = 40;
    private ReadingMode target = ReadingMode.KOREAN;
    private boolean koreanShopping() {
        return language == ReadingMode.CHINESE && target == ReadingMode.KOREAN;
    }
    private ReadingMode language = ReadingMode.CHINESE;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ExecutorService bg;
    /** In-memory only; dies with the process. Never persisted. */
    private final LruCache<String, String> cache = new LruCache<>(300);

    private TextRecognizer recognizer;
    private ColorRecheck colorRecheck;
    private Translator translator;
    private java.util.Map<String,String> terms = java.util.Collections.emptyMap();
    private void readTerms() {
        try {
            terms = ShoppingTools.parseTerms(Prefs.of(this).getString(ShoppingTools.CUSTOM, ""));
        } catch (IllegalArgumentException e) {
            terms = java.util.Collections.emptyMap();
        }
    }
    private boolean modelReady;
    private ModelRefresh<Boolean> modelAttempt;
    private CaptureQueue.Request waitingForModel;
    private int activeWindow = -1;
    private boolean showingOriginal;
    private boolean pendingAutoRefresh;
    private String currentPackage = "";

    private WindowManager wm;
    private OverlayLabelsView labelsView;
    private TextView floatingButton;


    private android.app.AppOpsManager overlayOps;
    private final android.app.AppOpsManager.OnOpChangedListener overlayChanged =
            (op, pkg) -> handler.post(this::syncOverlayPermission);

    private boolean screenPaused;
    private boolean watchingScreen;
    private final BroadcastReceiver screenChanges = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (!connected) return;
            // Even a fast sleep/wake cycle must invalidate the old frame.
            if (Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) pauseScreen();
            else syncScreenState();
        }
    };

    private boolean displayAvailable() {
        PowerManager power = getSystemService(PowerManager.class);
        KeyguardManager keyguard = getSystemService(KeyguardManager.class);
        return power != null && power.isInteractive() && keyguard != null && !keyguard.isKeyguardLocked();
    }

    private void pauseScreen() {
        if (screenPaused) return;
        screenPaused = true;
        focusRevision++;
        activeWindow = -1;
        currentPackage = "";
        clearSession();
        removeDock();
    }

    private void syncScreenState() {
        if (!displayAvailable()) {
            pauseScreen();
        } else if (screenPaused) {
            screenPaused = false;
            syncOverlayPermission();
        }
    }

    private void syncOverlayPermission() {
        if (!connected || screenPaused) return;
        if (Settings.canDrawOverlays(this)) {
            showFloatingButton();
        } else {
            clearSession();
            removeDock();
        }
    }

    private void removeDock() {
        if (dock != null) {
            try { wm.removeView(dock); } catch (RuntimeException ignored) {}
        }
        floatingButton = original = compare = null;
        dock = null;
    }

    @Override protected void onServiceConnected() {
        connected = true;
        screenConfig = new android.content.res.Configuration(getResources().getConfiguration());
        active = new java.lang.ref.WeakReference<>(this);
        readTerms();
        bg = Executors.newSingleThreadExecutor();
        Prefs.of(this).registerOnSharedPreferenceChangeListener(settings);
        language = Prefs.source(this);
        target = Prefs.target(this);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        ensureRecognizer();
        cancelModelAttempt();
        modelReady = false;
        retryAfter = 0;
        ensureModel();
        overlayOps = getSystemService(android.app.AppOpsManager.class);
        if (overlayOps != null) {
            overlayOps.startWatchingMode(android.app.AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                    getPackageName(), overlayChanged);
        }
        if (!watchingScreen) {
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            if (android.os.Build.VERSION.SDK_INT >= 33)
                registerReceiver(screenChanges, filter, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(screenChanges, filter);
            watchingScreen = true;
        }
        screenPaused = false;
        if (displayAvailable()) syncOverlayPermission();
        else pauseScreen();
    }

    // An unavailable OCR runtime must not take the accessibility service down.
    // Retry initialization on the next eligible request before copying any pixels.
    private boolean ensureRecognizer() {
        if (recognizer == null) {
            try {
                switch (language) {
                    case KOREAN:
                        recognizer = TextRecognition.getClient(new com.google.mlkit.vision.text.korean
                                .KoreanTextRecognizerOptions.Builder().build());
                        break;
                    case JAPANESE:
                        recognizer = TextRecognition.getClient(new com.google.mlkit.vision.text.japanese
                                .JapaneseTextRecognizerOptions.Builder().build());
                        break;
                    case ENGLISH:
                        recognizer = TextRecognition.getClient(
                                com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS);
                        break;
                    default:
                        recognizer = TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());
                }
            } catch (RuntimeException | OutOfMemoryError unavailable) {
                return false;
            }
        }
        return recognizer != null;
    }

    private void closeRecognizer() {
        TextRecognizer old = recognizer;
        recognizer = null;
        if (old != null) {
            try { old.close(); } catch (RuntimeException ignored) {}
        }
    }

    private long retryAfter;

    private void cancelModelAttempt() {
        if (modelAttempt == null) return;
        handler.removeCallbacks(modelAttempt);
        modelAttempt.cancel();
        modelAttempt = null;
    }

    private void ensureModel() {
        if (!connected || modelAttempt != null || modelReady
                || android.os.SystemClock.elapsedRealtime() < retryAfter) return;
        ModelRefresh<Boolean> attempt = new ModelRefresh<>(success -> {
            handler.removeCallbacks(modelAttempt);
            modelAttempt = null;
            modelReady = Boolean.TRUE.equals(success);
            retryAfter = modelReady ? 0 : android.os.SystemClock.elapsedRealtime() + 30000L;
            CaptureQueue.Request pending = waitingForModel;
            waitingForModel = null;
            boolean current = queue.current(pending, currentPackage, Prefs.enabled(this));
            if (ModelRefresh.shouldRefresh(modelReady, showingOriginal, picker != null, current)) {
                request(pending.manualTarget, 400);
            } else if (modelReady && current && !pending.manual) {
                pendingAutoRefresh = true;
            }
        });
        modelAttempt = attempt;
        handler.postDelayed(attempt, ModelRefresh.DOWNLOAD_TIMEOUT_MS);
        TranslationDispatch.start(() -> {
            if (translator == null) translator = OfflinePacks.client(language, target);
            if (Prefs.of(this).getBoolean(Prefs.AUTO_PACKS, true)) {
                translator.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build())
                        .addOnCompleteListener(task -> attempt.finish(task.isSuccessful()));
            } else {
                OfflinePacks.installed().addOnCompleteListener(task -> attempt.finish(task.isSuccessful()
                        && task.getResult().contains(language) && task.getResult().contains(target)));
            }
        }, () -> attempt.finish(false));
    }

    private final CaptureQueue queue = new CaptureQueue();
    private static final long CAPTURE_OCR_TIMEOUT_MS = 10000L;
    private static final long TRANSLATION_TIMEOUT_MS = 8000L;
    private TranslationDispatch translating;
    private Runnable scheduled;
    private boolean connected;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener settings =
            (prefs, key) -> {
                if (Prefs.SOURCE.equals(key) || Prefs.TARGET.equals(key) || Prefs.AUTO_PACKS.equals(key)) {
                    ReadingMode next = Prefs.source(this), dest = Prefs.target(this);
                    // A swap writes both keys atomically, then notifies twice.
                    if (language == next && target == dest && !Prefs.AUTO_PACKS.equals(key)) return;
                    clearSession();
                    cancelModelAttempt();
                    if (language != next) closeRecognizer();
                    closeTranslator();
                    language = next;
                    target = dest;
                    updateFloatingButton();
                    modelReady = false;
                    retryAfter = 0;
                    ensureModel();
                }
                if (Prefs.APPS.equals(key) || Prefs.DETAIL.equals(key) || Prefs.LINES.equals(key)) {
                    clearSession();
                    updateFloatingButton();
                }
                if (ShoppingTools.CUSTOM.equals(key)) {
                    readTerms();
                    clearSession();
                }
                if ("model_ready_time".equals(key)) {
                    // A successful manual download supersedes an unanswered service check.
                    cancelModelAttempt();
                    retryAfter = 0;
                    ensureModel();
                }
                if (Prefs.KEY_ENABLED.equals(key) || Prefs.KEY_ALL_APPS.equals(key)) {
                    cancelScreen();
                    updateFloatingButton();
                }
            };

    // Ordinary navigation inside one shop retains A/B. A privacy boundary
    // also discards saved comparisons and the in-memory translation cache.
    private void clearSession() {
        handler.removeCallbacks(passwordCheck);
        passwordCheckPending = false;
        optionA = optionB = "";
        cache.evictAll();
        cancelScreen();
    }

    private void cancelScreen() {
        pendingAutoRefresh = false;
        showingOriginal = false;
        queue.invalidate();
        // An optional tile owns its own pixels. Release its queue slot now.
        if (colorRecheck != null) colorRecheck.run();
        // A pending screenshot or OCR still owns its own buffer. Its deadline
        // must stay armed even when a newer request is queued.
        if (translating != null) translating.cancel();
        waitingForModel = null;
        if (scheduled != null) handler.removeCallbacks(scheduled);
        scheduled = null;
        hideLabels();
    }

    private void requestAuto(int delay) {
        request(null, delay);
    }

    private void request(CaptureQueue.Window manualTarget, int delay) {
        boolean manual = manualTarget != null;
        cancelScreen();
        if (!connected || screenPaused || (!manual && !Prefs.enabled(this)) || !isTargetApp(currentPackage)) return;
        if (manual) retryAfter = 0;
        CaptureQueue.Request r = queue.schedule(currentPackage, manualTarget);
        scheduled = () -> begin(r);
        handler.postDelayed(scheduled, delay);
    }

    // Coalesce changes while the user inspects a result. Keep no screen text
    // here and go through the normal target and password checks on resume.
    private void autoRefresh(int delay) {
        if (showingOriginal || picker != null) pendingAutoRefresh = true;
        else requestAuto(delay);
    }

    private boolean resumeAutoRefresh() {
        if (!pendingAutoRefresh || showingOriginal || picker != null) return false;
        requestAuto(Prefs.scrollDelay(this));
        return true;
    }

    private int focusRevision;

    // Reconcile the active root when the floating control is used: a window
    // event may have arrived before Android updated the foreground root.
    private CaptureQueue.Window syncForegroundRoot() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return null;
        try {
            CharSequence name = root.getPackageName();
            if (name == null) return null;
            String target = name.toString();
            if (!isTargetApp(target)) return null;
            Rect bounds = new Rect();
            root.getBoundsInScreen(bounds);
            int id = root.getWindowId();
            if (id < 0 || bounds.isEmpty()) return null;
            if (!target.equals(currentPackage)) {
                optionA = optionB = "";
                cache.evictAll();
            }
            currentPackage = target;
            activeWindow = id;
            focusRevision++;
            return new CaptureQueue.Window(id, bounds.left, bounds.top, bounds.right, bounds.bottom);
        } finally { root.recycle(); }
    }

    // A foreground event can arrive before Android updates the active root.
    // Only accept the delayed event if the actual root matches it.
    private void confirmFocus(String target, int revision) {
        if (!connected || screenPaused || revision != focusRevision || target.equals(currentPackage)) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        try {
            if (!target.equals(String.valueOf(root.getPackageName()))) return;
            if (hasPassword(root, 0)) { clearSession(); return; }
            activeWindow = root.getWindowId();
            optionA = optionB = "";
            cache.evictAll();
            currentPackage = target;
            requestAuto(Prefs.scrollDelay(this));
        } finally { root.recycle(); }
    }

    private boolean passwordCheckPending;
    private final Runnable passwordCheck = () -> {
        passwordCheckPending = false;
        if (!connected || currentPackage.isEmpty()) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        try {
            if (currentPackage.equals(String.valueOf(root.getPackageName())) && hasPassword(root, 0))
                clearSession();
        } finally { root.recycle(); }
    };

    private void checkPasswordSoon() {
        // Do not let rapid subtree updates or cancelling the previous frame
        // postpone this check indefinitely, even with auto translation off.
        if (passwordCheckPending || (rows.isEmpty() && picker == null && waitingForModel == null
                && optionA.isEmpty() && optionB.isEmpty())) return;
        passwordCheckPending = true;
        handler.postDelayed(passwordCheck, 150);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        int type = event.getEventType();
        if (!connected) return;
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) syncScreenState();
        if (screenPaused) return;
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && floatingButton == null)
            syncOverlayPermission();
        boolean selected = type == AccessibilityEvent.TYPE_VIEW_SELECTED;
        boolean contentEvent = type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
        if (currentPackage.contentEquals(pkg)) {
            if (event.isPassword()) { clearSession(); return; }
            if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || contentEvent || selected)
                checkPasswordSoon();
        }
        if (contentEvent || selected) {
            if (!currentPackage.contentEquals(pkg) || event.getWindowId() != activeWindow) return;
            int changes = event.getContentChangeTypes();
            // A keyboard or custom picker can change the rendered option
            // without a click or text edit. Never read the event's text,
            // description or selected value. OCR the same active pane.
            boolean contentChanged = selected || (changes & (AccessibilityEvent.CONTENT_CHANGE_TYPE_TEXT
                    | AccessibilityEvent.CONTENT_CHANGE_TYPE_STATE_DESCRIPTION
                    | AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE
                    | AccessibilityEvent.CONTENT_CHANGE_TYPE_CONTENT_DESCRIPTION)) != 0;
            if (!Prefs.enabled(this)) {
                if (contentChanged) cancelScreen();
            } else if ((changes == 0 || contentChanged) && isTargetApp(currentPackage)) {
                autoRefresh(Prefs.scrollDelay(this));
            }
            return;
        }
        if (type == AccessibilityEvent.TYPE_VIEW_CLICKED) {
            if (!currentPackage.contentEquals(pkg)) return;
            if (isTargetApp(currentPackage)) {
                if (Prefs.enabled(this)) autoRefresh(Prefs.scrollDelay(this) + 350);
                else if (event.getWindowId() == activeWindow) cancelScreen();
            }
            return;
        }
        // Non-focusable controls, toast messages and scroll events from the
        // comparison list are not navigation in the target app.
        if (getPackageName().contentEquals(pkg)
                && !MainActivity.class.getName().equals(String.valueOf(event.getClassName()))) return;
        final int revision = ++focusRevision;
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (currentPackage.contentEquals(pkg) && activeWindow == event.getWindowId()) return;
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                try {
                    if (currentPackage.equals(String.valueOf(root.getPackageName()))
                            && root.getWindowId() == activeWindow && !currentPackage.contentEquals(pkg)) {
                        if (hasPassword(root, 0)) clearSession();
                        final String target = pkg.toString();
                        handler.postDelayed(() -> confirmFocus(target, revision), 350);
                        return;
                    }
                } finally { root.recycle(); }
            }
        }
        if (type == AccessibilityEvent.TYPE_VIEW_SCROLLED && picker != null
                && event.getWindowId() != activeWindow && currentPackage.contentEquals(pkg)) return;
        activeWindow = event.getWindowId();
        if (!currentPackage.contentEquals(pkg)) {
            optionA = optionB = "";
            cache.evictAll();
        }
        currentPackage = pkg.toString();
        if (type == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            requestAuto(Prefs.scrollDelay(this));
        } else if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            requestAuto(Prefs.scrollDelay(this) + 300);
        }
    }

    private boolean isTargetApp(String pkg) {
        return !pkg.isEmpty() && !getPackageName().equals(pkg)
                && (Prefs.allApps(this) || Prefs.apps(this).contains(pkg) || ShopSettings.supports(pkg,
                        Prefs.of(this).getBoolean("pdd", false),
                        Prefs.of(this).getBoolean("ali1688", false)));
    }

    private boolean safeScreen(CaptureQueue.Request r) {
        return safeScreen(r, new Rect());
    }

    private boolean safeScreen(CaptureQueue.Request r, Rect window) {
        if (!connected || screenPaused || !displayAvailable()
                || !queue.current(r, currentPackage, Prefs.enabled(this))
                || !isTargetApp(r.pkg) || !Settings.canDrawOverlays(this)) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        try {
            root.getBoundsInScreen(window);
            if (!r.pkg.equals(String.valueOf(root.getPackageName()))) return false;
            if (hasPassword(root, 0)) { clearSession(); return false; }
            return r.acceptWindow(root.getWindowId(), window.left, window.top, window.right, window.bottom);
        } finally { root.recycle(); }
    }

    // Revealing a password can clear the accessibility password flag while
    // the field still declares a password input type. Never read its text.
    private static boolean passwordInput(int type) {
        int kind = type & InputType.TYPE_MASK_CLASS;
        int variation = type & InputType.TYPE_MASK_VARIATION;
        if (kind == InputType.TYPE_CLASS_NUMBER)
            return variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        return kind == InputType.TYPE_CLASS_TEXT
                && (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD);
    }

    private static boolean hasPassword(AccessibilityNodeInfo node, int depth) {
        if (node == null) return false;
        // An unexamined subtree cannot be assumed free of sensitive fields.
        if (depth > 64) return true;
        if (node.isPassword() || passwordInput(node.getInputType())) return true;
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
        handler.removeCallbacksAndMessages(r);
        resumeCapture(queue.finish(r));
    }

    private void resumeCapture(CaptureQueue.Request next) {
        if (next != null) handler.post(() -> begin(next));
    }

    private void retryCapture(CaptureQueue.Request r) {
        if (!connected || !queue.current(r, currentPackage, Prefs.enabled(this)) || !queue.retry(r)) {
            finish(r);
            return;
        }
        handler.removeCallbacksAndMessages(r);
        scheduled = () -> begin(r);
        handler.postDelayed(scheduled, 550);
    }

    private void begin(CaptureQueue.Request r) {
        if (queue.start(r) == null) return;
        Rect window = new Rect();
        if (!safeScreen(r, window)) { finish(r); return; }
        if (!ensureRecognizer()) {
            finish(r);
            if (r.manual) Toast.makeText(this, "문자 인식을 시작할 수 없어요. 다시 시도해 주세요.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        android.content.SharedPreferences prefs = Prefs.of(this);
        int maxWidth = prefs.getBoolean(Prefs.DETAIL, false) ? 2048 : 1200;
        boolean crop = prefs.getBoolean("crop", false);
        int[] edges = new int[4];
        if (crop) for (int i = 0; i < 4; i++) edges[i] = prefs.getInt("edge" + i, 0);
        try {
            Rect dockBounds = new Rect();
            if (dock != null && dock.isShown()) {
                int[] pos = new int[2];
                dock.getLocationOnScreen(pos);
                dockBounds.set(pos[0], pos[1], pos[0] + dock.getWidth(), pos[1] + dock.getHeight());
            }
            // Bind the timer to this request, never to a mutable current field.
            // Late callbacks still close their buffers but cannot publish text.
            handler.postDelayed(() -> {
                boolean notify = r.manual && queue.isLatest(r) && connected && !screenPaused;
                resumeCapture(queue.expire(r));
                if (notify) Toast.makeText(this, "화면 인식 시간이 초과됐어요. 다시 시도해 주세요.",
                        Toast.LENGTH_SHORT).show();
            }, r, CAPTURE_OCR_TIMEOUT_MS);
            takeScreenshot(Display.DEFAULT_DISPLAY, bg, new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult result) {
                    Bitmap copy = null;
                    try (HardwareBuffer buffer = result.getHardwareBuffer()) {
                        if (!queue.isLatest(r)) {
                            handler.post(() -> finish(r));
                            return;
                        }
                        Bitmap hw = Bitmap.wrapHardwareBuffer(buffer, result.getColorSpace());
                        if (hw != null) {
                            try { copy = hw.copy(Bitmap.Config.ARGB_8888, !dockBounds.isEmpty()); }
                            finally { hw.recycle(); }
                        }
                        if (copy != null) CaptureBitmap.maskDock(copy, dockBounds);
                    } catch (RuntimeException | OutOfMemoryError ignored) {
                        if (copy != null) copy.recycle();
                        copy = null;
                    }
                    if (copy == null) {
                        handler.post(() -> retryCapture(r));
                        return;
                    }
                    CaptureBitmap.Frame frame = null;
                    try {
                        frame = CaptureBitmap.prepare(copy, edges, maxWidth, window);
                        if (frame == null) {
                            handler.post(() -> finish(r));
                            return;
                        }
                        CaptureBitmap.Frame ready = frame;
                        if (!handler.post(() -> recognize(r, ready.input, ready.inverseScale,
                                ready.height, ready.left, ready.top, crop))) {
                            frame.input.recycle();
                        }
                    } catch (RuntimeException | OutOfMemoryError ignored) {
                        if (frame != null && !frame.input.isRecycled()) frame.input.recycle();
                        handler.post(() -> retryCapture(r));
                    }
                }

                @Override public void onFailure(int errorCode) {
                    handler.post(() -> {
                        if (errorCode == ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT
                                || errorCode == ERROR_TAKE_SCREENSHOT_INTERNAL_ERROR) retryCapture(r);
                        else finish(r);
                    });
                }
            });
        } catch (RuntimeException e) { finish(r); }
    }

    private void recognize(CaptureQueue.Request r, Bitmap input, float invScale, int height, int left, int top, boolean crop) {
        // The active pane may have changed while the display was copied.
        if (!safeScreen(r)) {
            input.recycle();
            finish(r);
            return;
        }
        try {
            long started = android.os.SystemClock.uptimeMillis();
            recognizer.process(InputImage.fromBitmap(input, 0)).addOnCompleteListener(task -> {
                List<Region> blocks;
                Bitmap tile = null;
                int index = -1;
                try {
                    if (!safeScreen(r)) { finish(r); return; }
                    if (!task.isSuccessful()) {
                        closeRecognizer();
                        retryCapture(r);
                        return;
                    }
                    if (!r.manual && task.getResult().getTextBlocks().isEmpty()) {
                        retryCapture(r);
                        return;
                    }
                    blocks = collectRegions(task.getResult(), invScale, height, top, crop, r.manual);
                    if (r.manual) {
                        for (int i = 0; i < blocks.size(); i++) {
                            Region block = blocks.get(i);
                            if (block.retry == null) continue;
                            index = i;
                            Rect box = new Rect(block.retry.bounds);
                            // Include the final glyph even when the first pass dropped it.
                            box.right = Math.max(box.right, block.peer.bounds.right);
                            tile = CaptureBitmap.optionTile(input, box, 92, 900);
                            break;
                        }
                    }
                    if (tile == null && r.manual && koreanShopping() && Prefs.glossary(this)) {
                        index = colorToCheck(blocks);
                        if (index >= 0) tile = CaptureBitmap.colorTile(input, blocks.get(index).bounds);
                    }
                } finally { input.recycle(); }
                if (tile != null) recheckOption(r, blocks, index, tile, invScale, left, top,
                        android.os.SystemClock.uptimeMillis() - started);
                else translateBlocks(r, blocks, invScale, left, top);
            });
        } catch (RuntimeException | OutOfMemoryError e) {
            input.recycle();
            closeRecognizer();
            finish(r);
        }
    }

    private static final class Region {
        final String text;
        final Rect bounds;
        Region retry, peer;
        Region(String text, Rect bounds) {
            this.text = text;
            this.bounds = bounds;
        }
    }

    private static boolean inArea(Rect bounds, boolean excludeEdges, float invScale, int screenH, int top) {
        if (bounds == null || bounds.isEmpty()) return false;
        if (!excludeEdges) return true;
        float center = top + bounds.exactCenterY() * invScale;
        return center >= screenH * 0.05f && center <= screenH * 0.92f;
    }

    private List<Region> collectRegions(Text text, float invScale, int screenH, int top, boolean crop, boolean manual) {
        List<Region> blocks = new ArrayList<>();
        boolean convert = koreanShopping() && Prefs.priceConvert(this);
        boolean glossary = koreanShopping() && Prefs.glossary(this);
        boolean excludeEdges = !crop && Prefs.excludeEdges(this);
        boolean separate = Prefs.of(this).getBoolean(Prefs.LINES, false);
        for (Text.TextBlock block : text.getTextBlocks()) {
            if (blocks.size() >= MAX_BLOCKS) break;
            String s = block.getText().trim();
            List<Text.Line> lines = block.getLines();
            if (separate && lines.size() > 1) {
                for (Text.Line line : lines) {
                    if (blocks.size() >= MAX_BLOCKS) break;
                    String part = line.getText().trim();
                    Rect bounds = line.getBoundingBox();
                    if (inArea(bounds, excludeEdges, invScale, screenH, top)
                            && eligible(part, convert, glossary)) blocks.add(new Region(part, bounds));
                }
                continue;
            }
            if (koreanShopping() && lines.size() > 1 && lines.size() <= MAX_BLOCKS - blocks.size()) {
                List<String> parts = new ArrayList<>(lines.size());
                for (Text.Line line : lines) {
                    Rect bounds = line.getBoundingBox();
                    if (bounds == null || bounds.isEmpty()) break;
                    parts.add(line.getText().trim());
                }
                if (parts.size() == lines.size() && ShoppingTools.splitOptions(s, parts, terms, convert, glossary)) {
                    for (int i = 0; i < lines.size(); i++) {
                        Rect bounds = lines.get(i).getBoundingBox();
                        if (inArea(bounds, excludeEdges, invScale, screenH, top))
                            blocks.add(new Region(parts.get(i), bounds));
                    }
                    continue;
                }
                // Keep the original block intact unless a bounded crop confirms
                // the same digits plus a complete range and unit.
                if (manual && convert && parts.size() == 2
                        && (!glossary || ShoppingTools.translateTerm(s, terms) == null)
                        && inArea(block.getBoundingBox(), excludeEdges, invScale, screenH, top)) {
                    int bad = ShoppingTools.retryWeight(parts.get(0), parts.get(1)) ? 0
                            : ShoppingTools.retryWeight(parts.get(1), parts.get(0)) ? 1 : -1;
                    if (bad >= 0 && (!glossary || ShoppingTools.translateTerm(parts.get(bad), terms) == null)) {
                        Rect a = lines.get(bad).getBoundingBox(), b = lines.get(1 - bad).getBoundingBox();
                        if (Math.abs(a.left - b.left) < a.height() && !Rect.intersects(a, b)
                                && inArea(a, excludeEdges, invScale, screenH, top)
                                && inArea(b, excludeEdges, invScale, screenH, top)) {
                            Region original = new Region(s, block.getBoundingBox());
                            original.retry = new Region(parts.get(bad), a);
                            original.peer = new Region(parts.get(1 - bad), b);
                            blocks.add(original);
                            continue;
                        }
                    }
                }
            }
            if (s.isEmpty() || !inArea(block.getBoundingBox(), excludeEdges, invScale, screenH, top)) continue;
            if (eligible(s, convert, glossary))
                blocks.add(new Region(s, block.getBoundingBox()));
        }
        return blocks;
    }

    // Only revisit an unknown two-character color beside another recognized
    // color. Never reinterpret a personal term or delay automatic captures.
    private int colorToCheck(List<Region> blocks) {
        boolean known = false;
        int candidate = -1;
        for (int i = 0; i < blocks.size(); i++) {
            Region block = blocks.get(i);
            if (ShoppingTools.knownColor(block.text)) known = true;
            else if (candidate < 0 && block.bounds.height() <= 160
                    && ShoppingTools.shortColor(block.text)
                    && ShoppingTools.translateTerm(block.text, terms) == null) candidate = i;
        }
        return known ? candidate : -1;
    }

    private void recheckOption(CaptureQueue.Request request, List<Region> blocks, int index,
                              Bitmap tile, float invScale, int left, int top, long firstPassMs) {
        // The main OCR result is ready. A slow refinement must not discard it
        // at the original capture deadline or delay a newer screen.
        handler.removeCallbacksAndMessages(request);
        Region original = blocks.get(index);
        ColorRecheck check = new ColorRecheck(handler, corrected -> {
            colorRecheck = null;
            if (!queue.isLatest(request) || !safeScreen(request)) { finish(request); return; }
            if (corrected != null && original.retry == null) {
                blocks.set(index, new Region(corrected, original.bounds));
            } else if (corrected != null && blocks.size() < MAX_BLOCKS) {
                blocks.set(index, new Region(corrected, original.retry.bounds));
                blocks.add(original.peer.bounds.top < original.retry.bounds.top ? index : index + 1, original.peer);
            }
            translateBlocks(request, blocks, invScale, left, top);
        }, original.retry == null ? null : original.retry.text, firstPassMs);
        colorRecheck = check;
        try {
            recognizer.process(InputImage.fromBitmap(tile, 0)).addOnCompleteListener(task -> {
                // A timeout does not imply the native recognizer stopped reading.
                tile.recycle();
                check.accept(task.isSuccessful() ? task.getResult().getText() : null);
            });
        } catch (RuntimeException | OutOfMemoryError ignored) {
            tile.recycle();
            check.run();
        }
    }

    private void translateBlocks(CaptureQueue.Request request, List<Region> blocks, float invScale, int left, int top) {
        // Translation has a separate deadline and does not own OCR buffers.
        handler.removeCallbacksAndMessages(request);
        if (blocks.isEmpty()) { finish(request); return; }
        boolean convert = koreanShopping() && Prefs.priceConvert(this);
        boolean glossary = koreanShopping() && Prefs.glossary(this);
        java.util.Map<String, String> history = new java.util.LinkedHashMap<>();
        List<OverlayLabelsView.Label> labels = new ArrayList<>();
        // Share one native ML Kit task per unique string in this frame.
        java.util.Map<String, com.google.android.gms.tasks.Task<String>> inFrame =
                new java.util.HashMap<>();
        java.util.Set<String> partial = new java.util.HashSet<>();
        TranslationDispatch batch = new TranslationDispatch();
        for (Region block : blocks) {
            String src = language.paragraph(block.text);
            Rect r = new Rect(block.bounds);
            r.left = Math.round(r.left * invScale);
            r.top = Math.round(r.top * invScale);
            r.right = Math.round(r.right * invScale);
            r.bottom = Math.round(r.bottom * invScale);
            r.offset(left, top);
            String price = convert
                    ? ShoppingTools.priceLabel(src, Prefs.cnyRate(this)) : null;
            String gloss = glossary ? ShoppingTools.translateTerm(src, terms) : null;
            if (!koreanShopping() && Prefs.glossary(this))
                gloss = QuickTerms.lookup(language, target, src);
            if (!language.accepts(src) && price == null && gloss == null) {
                history.put(src, src);
                continue;
            }
            String caption = gloss;
            if (caption == null && convert && price == null)
                caption = ShoppingTools.unitOption(block.text);
            if (caption == null && price != null)
                caption = ShoppingTools.priceCaption(src, terms, glossary);
            if (caption != null || (price != null && !language.accepts(src))) {
                String label = caption == null || caption.isEmpty() ? price
                        : price == null ? caption : caption + " " + price;
                labels.add(new OverlayLabelsView.Label(r, label));
                history.put(src, label);
                continue;
            }
            String unit = convert ? ShoppingTools.unitSuffix(src) : "";
            String cached = cache.get(src);
            if (cached != null) {
                String label = cached + unit
                        + (price != null ? " " + price : "");
                labels.add(new OverlayLabelsView.Label(r, label));
                history.put(src, label);
            } else {
                Consumer<String> result = batch.ticket(ko -> {
                    if (!queue.current(request, currentPackage, Prefs.enabled(this))) return;
                    String label;
                    if (ko == null || ko.trim().isEmpty()) {
                        label = ((price == null ? "" : price) + unit).trim();
                        if (label.isEmpty()) return;
                        partial.add(src);
                    } else {
                        cache.put(src, ko);
                        label = ko + unit + (price != null ? " " + price : "");
                    }
                    labels.add(new OverlayLabelsView.Label(r, label));
                    history.put(src, label);
                });
                if (!modelReady) {
                    waitingForModel = request;
                    ensureModel();
                    result.accept(null);
                    continue;
                }
                TranslationDispatch.start(() ->
                        inFrame.computeIfAbsent(src, translator::translate)
                                .addOnCompleteListener(task -> result.accept(
                                        task.isSuccessful() ? task.getResult() : null)),
                        () -> result.accept(null));
            }
        }
        translating = batch;
        batch.seal(() -> {
            handler.removeCallbacks(batch);
            translating = null;
            if (queue.current(request, currentPackage, Prefs.enabled(this)))
                finishLabels(request, labels, history, partial);
            else finish(request);
        });
        if (translating == batch) handler.postDelayed(batch, TRANSLATION_TIMEOUT_MS);
    }

    private void finishLabels(CaptureQueue.Request request, List<OverlayLabelsView.Label> labels,
                              java.util.Map<String, String> history, java.util.Set<String> partial) {
        // ML Kit completion listeners execute on the main thread.
        if (safeScreen(request)) {
            rows.clear();
            for (java.util.Map.Entry<String, String> e : history.entrySet())
                rows.add(ShopSettings.row(e.getKey(), e.getValue()));
            showLabels(labels);
            if (original != null) {
                original.setText("원문");
                original.setVisibility(labels.isEmpty() ? View.GONE : View.VISIBLE);
                compare.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
            }
            HistoryStore.addBatch(this, history, partial);
            if (!modelReady && rows.isEmpty()) {
                Toast.makeText(this, "화면 번역 탭에서 오프라인 언어팩을 확인하세요", Toast.LENGTH_SHORT).show();
            }
        }
        finish(request);
    }

    private boolean eligible(String s, boolean convert, boolean glossary) {
        if (language.accepts(s)) return true;
        return koreanShopping() && !s.isEmpty()
                && ((convert && ShoppingTools.looksLikePrice(s)) || ShopSettings.spec(s)
                    || ShoppingTools.specOption(s)
                    || (glossary && terms.containsKey(ShoppingTools.normalizeKey(s))));
    }

    // ---- overlay windows -------------------------------------------------
    private void showLabels(List<OverlayLabelsView.Label> labels) {
        if (!Settings.canDrawOverlays(this) || labels.isEmpty()) return;
        if (labelsView == null) {
            labelsView = new OverlayLabelsView(this);
            labelsView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            try { wm.addView(labelsView, lp); }
            catch (Exception e) { labelsView = null; return; }
        }
        labelsView.setAlpha(1f);
        labelsView.setLabels(labels);
        labelsView.setVisibility(View.VISIBLE);
    }

    private void hideLabels() {
        closePicker();
        rows.clear();
        if (original != null) {
            original.setVisibility(View.GONE);
            compare.setVisibility(View.GONE);
        }
        if (labelsView != null) {
            labelsView.setVisibility(View.GONE);
            labelsView.clearLabels();
        }
    }

    // Activity and service lifecycle callbacks both run on the main thread.
    private static java.lang.ref.WeakReference<TranslateAccessibilityService> active =
            new java.lang.ref.WeakReference<>(null);
    private static int foregroundMenus;

    static void menuResumed(boolean visible) {
        foregroundMenus = Math.max(0, foregroundMenus + (visible ? 1 : -1));
        TranslateAccessibilityService service = active.get();
        if (service != null) {
            if (visible) service.cancelScreen();
            if (service.dock != null) service.dock.setVisibility(foregroundMenus > 0 ? View.GONE : View.VISIBLE);
        }
    }

    private android.widget.LinearLayout dock;
    private TextView original, compare;
    private View picker;
    private String optionA = "", optionB = "";
    private final List<String> rows = new ArrayList<>();

    private TextView chip(String text) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(14);
        v.setTextColor(Color.WHITE);
        v.setPadding(24, 20, 24, 20);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(42);
        bg.setColors(new int[]{0xf3346270,0xf5173346});
        bg.setStroke(2,0x67ffffff);
        v.setBackground(bg);
        return v;
    }

    private void closePicker() {
        if (picker == null) return;
        try { wm.removeView(picker); } catch (RuntimeException ignored) {}
        picker = null;
        resumeAutoRefresh();
    }

    private void dismissPicker() {
        if (picker == null) return;
        // Changes underneath the comparison window may be coalesced or
        // absent. Refresh once on user dismissal in auto mode. Programmatic
        // cancellation and manual-only mode must never start a new capture.
        if (Prefs.enabled(this)) pendingAutoRefresh = true;
        closePicker();
    }

    private void openPicker() {
        if (picker != null) { dismissPicker(); return; }
        if (rows.isEmpty()) return;
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setAccessibilityPaneTitle("쇼핑 옵션 비교");
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(26, 24, 26, 24);
        GradientDrawable bg = new GradientDrawable();
        bg.setColors(new int[]{0xf4295056,0xfa172137});
        bg.setStroke(2,0x55ffffff);
        bg.setCornerRadius(32);
        box.setBackground(bg);
        TextView summary = chip("");
        android.widget.ScrollView summaryScroll = new android.widget.ScrollView(this);
        summaryScroll.addView(summary);
        summaryScroll.setScrollbarFadingEnabled(false);
        Runnable refresh = () -> summary.setText("A   " + (optionA.isEmpty() ? "선택 전" : optionA)
                + "\nB   " + (optionB.isEmpty() ? "선택 전" : optionB));
        refresh.run();
        android.widget.LinearLayout actions = new android.widget.LinearLayout(this);
        java.util.Set<String> checked = new java.util.LinkedHashSet<>();
        List<android.widget.CheckBox> choices = new ArrayList<>();
        int targetSize = Math.round(48 * getResources().getDisplayMetrics().density);
        for (String name : new String[]{"A 저장", "B 저장", "초기화", "닫기"}) {
            TextView button = chip(name);
            button.setAccessibilityDelegate(buttonActions);
            button.setMinHeight(targetSize);
            button.setPadding(16, 18, 16, 18);
            button.setGravity(Gravity.CENTER);
            actions.addView(button, new android.widget.LinearLayout.LayoutParams(0, -2, 1));
            button.setOnClickListener(v -> {
                if ("닫기".equals(name)) { dismissPicker(); return; }
                if ("초기화".equals(name)) {
                    optionA = optionB = "";
                } else {
                    if (checked.isEmpty()) {
                        Toast.makeText(this, "옵션과 가격을 먼저 선택하세요", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String value = android.text.TextUtils.join(" / ", checked);
                    if ("A 저장".equals(name)) optionA = value; else optionB = value;
                }
                refresh.run();
                summaryScroll.scrollTo(0, 0);
                for (android.widget.CheckBox choice : choices) choice.setChecked(false);
            });
        }
        box.addView(actions);
        box.addView(summaryScroll, new android.widget.LinearLayout.LayoutParams(-1, 0, 0.60f));
        TextView count = chip("비교 항목 선택 · 0/4");
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        box.addView(count);
        android.widget.ScrollView list = new android.widget.ScrollView(this);
        android.widget.LinearLayout items = new android.widget.LinearLayout(this);
        items.setOrientation(android.widget.LinearLayout.VERTICAL);
        list.addView(items);
        for (String row : rows) {
            android.widget.CheckBox check = new android.widget.CheckBox(this);
            check.setMinHeight(targetSize);
            check.setText(row);
            check.setTextColor(Color.WHITE);
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.rgb(88, 223, 196)));
            check.setOnCheckedChangeListener((v, on) -> {
                if (!on) checked.remove(row);
                else if (checked.size() < 4) checked.add(row);
                else {
                    v.setChecked(false);
                    Toast.makeText(this, "항목을 최대 4개까지 선택할 수 있어요", Toast.LENGTH_SHORT).show();
                }
                count.setText("비교 항목 선택 · " + checked.size() + "/4");
            });
            items.addView(check);
            choices.add(check);
        }
        box.addView(list, new android.widget.LinearLayout.LayoutParams(-1, 0, 1));
        android.util.DisplayMetrics d = getResources().getDisplayMetrics();
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                Math.min((int)(480 * d.density), (int)(d.widthPixels * .94)),
                (int)(d.heightPixels * .76), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_SECURE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        try { wm.addView(box, lp); picker = box; }
        catch (RuntimeException e) { closePicker(); }
    }

    private void keepDockVisible() {
        if (dock == null || floatingButton == null || wm == null || !dock.isAttachedToWindow()) return;
        android.view.ViewGroup.LayoutParams params = dock.getLayoutParams();
        if (!(params instanceof WindowManager.LayoutParams)) return;
        WindowManager.LayoutParams lp = (WindowManager.LayoutParams) params;
        Rect bounds = wm.getCurrentWindowMetrics().getBounds();
        int x = DockPosition.clamp(lp.x, bounds.width(), dock.getWidth());
        int y = DockPosition.clamp(lp.y, bounds.height(), dock.getHeight());
        if (x != lp.x || y != lp.y) {
            lp.x = x;
            lp.y = y;
            try {
                wm.updateViewLayout(dock, lp);
                Prefs.of(this).edit().putInt(Prefs.KEY_BTN_X, x).putInt(Prefs.KEY_BTN_Y, y).apply();
            } catch (RuntimeException ignored) {}
        }
    }

    private android.content.res.Configuration screenConfig;

    @Override public void onConfigurationChanged(android.content.res.Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (!connected || screenConfig == null) return;
        boolean resized = screenConfig.orientation != configuration.orientation
                || screenConfig.screenWidthDp != configuration.screenWidthDp
                || screenConfig.screenHeightDp != configuration.screenHeightDp
                || screenConfig.densityDpi != configuration.densityDpi;
        screenConfig.setTo(configuration);
        if (resized) {
            // Even if the target keeps its window, the previous OCR coordinates
            // are invalid. request cancels old work and respects manual-only mode.
            requestAuto(Prefs.scrollDelay(this));
        }
        if (dock != null) {
            sizeDockControls();
            dock.post(this::keepDockVisible);
        }
    }

    private boolean moveDock(boolean horizontal) {
        if (dock == null || !dock.isShown() || !dock.isAttachedToWindow() || Prefs.buttonLock(this))
            return false;
        WindowManager.LayoutParams lp = (WindowManager.LayoutParams) dock.getLayoutParams();
        Rect screen = wm.getCurrentWindowMetrics().getBounds();
        int margin = Math.round(16 * getResources().getDisplayMetrics().density);
        int x = lp.x, y = lp.y;
        if (horizontal) lp.x = DockPosition.oppositeEdge(x, screen.width(), dock.getWidth(), margin);
        else lp.y = DockPosition.oppositeEdge(y, screen.height(), dock.getHeight(), margin);
        if (lp.x == x && lp.y == y) return false;
        try {
            wm.updateViewLayout(dock, lp);
        } catch (RuntimeException ignored) {
            lp.x = x;
            lp.y = y;
            return false;
        }
        Prefs.of(this).edit().putInt(Prefs.KEY_BTN_X, lp.x).putInt(Prefs.KEY_BTN_Y, lp.y).apply();
        return true;
    }

    private final View.AccessibilityDelegate buttonActions = new View.AccessibilityDelegate() {
        @Override public void onInitializeAccessibilityNodeInfo(View view, AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(view, info);
            info.setClassName(android.widget.Button.class.getName());
            if (view != floatingButton) return;
            boolean enabled = Prefs.enabled(TranslateAccessibilityService.this);
            info.setContentDescription("화면 번역");
            info.setStateDescription(enabled ? "자동 번역 켜짐" : "자동 번역 꺼짐");
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,
                    enabled ? "자동 번역 끄기" : "자동 번역 켜기"));
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_LONG_CLICK,
                    "현재 화면 한 번 번역"));
            if (!Prefs.buttonLock(TranslateAccessibilityService.this)) {
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(R.id.move_dock_horizontal, "버튼 좌우 이동"));
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(R.id.move_dock_vertical, "버튼 상하 이동"));
            }
        }

        @Override public boolean performAccessibilityAction(View host, int action, android.os.Bundle args) {
            if (host == floatingButton) {
                if (action == R.id.move_dock_horizontal) return moveDock(true);
                if (action == R.id.move_dock_vertical) return moveDock(false);
            }
            return super.performAccessibilityAction(host, action, args);
        }
    };

    private void sizeDockControls() {
        int target = Math.round(48 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < dock.getChildCount(); i++) {
            TextView control = (TextView) dock.getChildAt(i);
            control.setAccessibilityDelegate(buttonActions);
            control.setMinWidth(target);
            control.setMinHeight(target);
            control.setGravity(Gravity.CENTER);
        }
    }

    private void showFloatingButton() {
        if (floatingButton != null || !Settings.canDrawOverlays(this)) return;
        dock = new android.widget.LinearLayout(this);
        // Different text baselines can offset a child outside the overlay.
        dock.setBaselineAligned(false);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        original = chip("원문");
        compare = chip("비교");
        original.setVisibility(View.GONE);
        compare.setVisibility(View.GONE);
        original.setOnClickListener(v -> {
            if (labelsView == null) return;
            boolean visible = labelsView.getVisibility() == View.VISIBLE;
            showingOriginal = visible;
            if (resumeAutoRefresh()) return;
            labelsView.setVisibility(visible ? View.GONE : View.VISIBLE);
            original.setText(visible ? "번역" : "원문");
        });
        compare.setOnClickListener(v -> openPicker());
        floatingButton = new TextView(this);
        dock.addView(original);
        dock.addView(compare);
        dock.addView(floatingButton);
        sizeDockControls();
        updateFloatingButton();
        floatingButton.setTextSize(15);
        floatingButton.setPadding(28, 16, 28, 16);
        floatingButton.setOnClickListener(v -> {
            boolean now = !Prefs.enabled(this);
            Prefs.of(this).edit().putBoolean(Prefs.KEY_ENABLED, now).apply();
            if (now) {
                syncForegroundRoot();
                requestAuto(400);
            }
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
            CaptureQueue.Window target = syncForegroundRoot();
            if (target == null) {
                clearSession();
                Toast.makeText(this, "번역 대상 앱에서 사용하세요", Toast.LENGTH_SHORT).show();
                return true;
            }
            request(target, 400);
            return true;
        });
        final TextView button = floatingButton;
        final int touchSlop = android.view.ViewConfiguration.get(this).getScaledTouchSlop();
        button.setOnTouchListener(new View.OnTouchListener() {
            private int downX, downY, startX, startY;
            private boolean gestureActive, moved;
            private final Runnable hold = () -> {
                if (!gestureActive || moved || button != floatingButton || !button.isShown()) return;
                gestureActive = false;
                button.performLongClick();
            };

            @Override public boolean onTouch(View v, MotionEvent e) {
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    v.removeCallbacks(hold);
                    gestureActive = true;
                    moved = false;
                    downX = (int) e.getRawX();
                    downY = (int) e.getRawY();
                    startX = lp.x;
                    startY = lp.y;
                    v.postDelayed(hold, android.view.ViewConfiguration.getLongPressTimeout());
                    return true;
                }
                if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN
                        || v != floatingButton || !v.isShown()) {
                    v.removeCallbacks(hold);
                    gestureActive = false;
                    return true;
                }
                if (!gestureActive || (action != MotionEvent.ACTION_MOVE && action != MotionEvent.ACTION_UP))
                    return true;

                // The last MOVE can lag behind the finger, or be absent on a quick swipe.
                // Resolve both the gesture and the saved position at the actual release point.
                boolean released = action == MotionEvent.ACTION_UP;
                int dx = downX - (int) e.getRawX();
                int dy = downY - (int) e.getRawY();
                moved |= DockPosition.pastSlop(dx, dy, touchSlop);
                if (released || moved) v.removeCallbacks(hold);
                if (released) gestureActive = false;
                if (!moved) {
                    if (released) v.performClick();
                    return true;
                }
                if (Prefs.buttonLock(TranslateAccessibilityService.this)) return true;
                Rect screen = wm.getCurrentWindowMetrics().getBounds();
                int x = DockPosition.clamp(startX + dx, screen.width(), dock.getWidth());
                int y = DockPosition.clamp(startY + dy, screen.height(), dock.getHeight());
                if (lp.x != x || lp.y != y) {
                    int oldX = lp.x, oldY = lp.y;
                    lp.x = x;
                    lp.y = y;
                    try { wm.updateViewLayout(dock, lp); }
                    catch (RuntimeException ignored) {
                        lp.x = oldX;
                        lp.y = oldY;
                        return true;
                    }
                }
                if (released) Prefs.of(TranslateAccessibilityService.this).edit()
                        .putInt(Prefs.KEY_BTN_X, x).putInt(Prefs.KEY_BTN_Y, y).apply();
                return true;
            }
        });
        dock.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob) -> {
            if (r-l != oright-ol || b-t != ob-ot) v.post(this::keepDockVisible);
        });
        dock.setVisibility(foregroundMenus > 0 ? View.GONE : View.VISIBLE);
        try { wm.addView(dock, lp); }
        catch (Exception e) { floatingButton = null; }
    }

    private void updateFloatingButton() {
        if (floatingButton == null) return;
        boolean on = Prefs.enabled(this);
        floatingButton.setText(language.badge() + "→" + target.badge() + (on ? " ON" : " OFF"));
        floatingButton.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(48f);
        bg.setColor(on ? ThemeUtil.accent() : Color.argb(200, 90, 90, 90));
        floatingButton.setBackground(bg);
    }

    private void closeTranslator() {
        Translator old = translator;
        translator = null;
        if (old != null) {
            try { old.close(); } catch (RuntimeException ignored) {}
        }
    }

    @Override public void onInterrupt() { clearSession(); }

    @Override public boolean onUnbind(Intent intent) {
        connected = false;
        cancelModelAttempt();
        if (watchingScreen) {
            unregisterReceiver(screenChanges);
            watchingScreen = false;
        }
        handler.removeCallbacks(passwordCheck);
        if (active.get() == this) active.clear();
        if (overlayOps != null) overlayOps.stopWatchingMode(overlayChanged);
        clearSession();
        Prefs.of(this).unregisterOnSharedPreferenceChangeListener(settings);
        if (bg != null) bg.shutdown();
        if (labelsView != null) { try { wm.removeView(labelsView); } catch (Exception ignored) {} }
        removeDock();
        labelsView = null;
        closeRecognizer();
        closeTranslator();
        return super.onUnbind(intent);
    }
}
