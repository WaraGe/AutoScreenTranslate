package test.ast.fixture;
import android.app.*;
import android.os.*;
import android.view.accessibility.*;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.graphics.Rect;
import android.text.InputType;
import android.speech.tts.Voice;
import android.speech.tts.TextToSpeech;
import java.util.*;
public class Probe extends Instrumentation {
    UiAutomation ui;
    private boolean tablet;
    private String upgradeMode;
    public void onCreate(Bundle b) { tablet = b != null && "1".equals(b.getString("tablet")); upgradeMode = b == null ? null : b.getString("upgradeMode"); super.onCreate(b); start(); }
    private StringBuilder visible;
    private AccessibilityNodeInfo lookup(AccessibilityNodeInfo n, String label) {
        if (n == null) return null;
        if (label.startsWith("icon:") && label.substring(5).contentEquals(String.valueOf(n.getContentDescription()))
                && n.isVisibleToUser()) return n;
        if ("<password-field>".equals(label) && n.isPassword() && n.isVisibleToUser()) return n;
        if ("<scale>".equals(label) && n.isVisibleToUser() && n.getRangeInfo() != null
                && n.getRangeInfo().getMax() - n.getRangeInfo().getMin() == 90) return n;
        if ("<editable>".equals(label) && n.isEditable() && n.isVisibleToUser()) return n;
        if (n.getText()!=null) {
            String s=n.getText().toString();
            visible.append(s).append(" | ");
            if ((label.startsWith("=")?s.equals(label.substring(1)):s.startsWith(label)) && n.isVisibleToUser()) return n;
        }
        for (int i=0;i<n.getChildCount();i++){
            AccessibilityNodeInfo v=lookup(n.getChild(i),label);
            if(v!=null)return v;
        }
        return null;
    }
    AccessibilityNodeInfo find(String label) {
        for(int i=0;i<36;i++){
            visible=new StringBuilder();
            for(AccessibilityWindowInfo w:ui.getWindows()){
                AccessibilityNodeInfo n=lookup(w.getRoot(),label);
                if(n!=null)return n;
            }
            SystemClock.sleep(500);
        }
        throw new AssertionError("Missing "+label+" in "+visible);
    }
    void scrollToLabel(String label) throws Exception {
        for (int i=0;i<24;i++) {
            visible = new StringBuilder();
            if (lookup(ui.getRootInActiveWindow(),label)!=null) return;
            shell("input swipe 520 1690 520 890 480");
            SystemClock.sleep(650);
        }
        throw new AssertionError("Missing setting "+label+" in "+visible);
    }

    void tap(String label, boolean hold) throws Exception {
        android.util.Log.i("ShopProbe", "Tap "+label);
        AccessibilityNodeInfo node=find(label);
        if (!hold && node.isClickable()) {
            if (!node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                throw new AssertionError("Click failed: "+label);
            SystemClock.sleep(900);
            return;
        }
        Rect r=new Rect(); node.getBoundsInScreen(r);
        String point=r.centerX()+" "+r.centerY();
        android.util.Log.i("ShopProbe", label+" at "+r+" point "+point);
        shell(hold?"input swipe "+point+" "+point+" 850":"input tap "+point);
        SystemClock.sleep(750);
    }
    // Send a definite first move beyond touch slop, even on a slow emulator.
    // Verify delivery rather than relying on shell swipe timing and exit status.
    void dragDock(Rect start, int endX, int endY) {
        dragDock(start, endX, endY, false);
    }
    void dragDock(Rect start, int endX, int endY, boolean releaseOnly) {
        android.util.Log.i("ShopProbe", "Drag dock from "+start+" to "+endX+","+endY);
        long down = SystemClock.uptimeMillis();
        for (int i = 0; i <= 13; i += releaseOnly ? 13 : 1) {
            int action = i == 0 ? android.view.MotionEvent.ACTION_DOWN :
                    i == 13 ? android.view.MotionEvent.ACTION_UP : android.view.MotionEvent.ACTION_MOVE;
            float fraction = Math.min(i, 12) / 12f;
            android.view.MotionEvent event = android.view.MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                    start.centerX() + (endX - start.centerX()) * fraction,
                    start.centerY() + (endY - start.centerY()) * fraction, 0);
            try {
                event.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                if (!ui.injectInputEvent(event, true)) throw new AssertionError("Dock drag injection failed at "+i);
            } finally { event.recycle(); }
            if (i > 0 && i < 13) SystemClock.sleep(20);
        }
    }
    // Count protected app windows without recording any private screen content.
    private void checkPrivateWindows(int expected) throws Exception {
        int count = 0;
        for (int attempt = 0; attempt < 8; attempt++) {
            SystemClock.sleep(300);
            count = 0;
            boolean ours = false, found = false;
            try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(
                    new ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand("dumpsys window windows"))))) {
                String line;
                while ((line = in.readLine()) != null) {
                    if (line.trim().startsWith("Window #")) {
                        ours = line.contains("io.github.warage.autoscreentranslate");
                        found |= ours;
                    } else if (ours && line.matches(".*\\bSECURE\\b.*")) {
                        count++;
                        ours = false;
                    }
                }
            }
            if (found && count == expected) return;
        }
        throw new AssertionError("Expected " + expected + " secure app windows, found " + count);
    }

    private void checkTabSelection(String selected) {
        for (String label : new String[]{"번역", "쇼핑", "기록", "설정"}) {
            AccessibilityNodeInfo tab = find("=" + label);
            if (!tab.refresh() || !tab.isFocusable() || !tab.isClickable()
                    || !"android.widget.Button".contentEquals(tab.getClassName())
                    || tab.isSelected() != label.equals(selected))
                throw new AssertionError("Wrong tab semantics for " + label + " on " + selected);
        }
    }

    private void rotateMenu(boolean landscape) {
        ui.setRotation(landscape ? UiAutomation.ROTATION_FREEZE_90 : UiAutomation.ROTATION_FREEZE_0);
        android.graphics.Point screen = new android.graphics.Point();
        for (int attempt = 0; attempt < 20; attempt++) {
            SystemClock.sleep(300);
            ((android.view.WindowManager)getContext().getSystemService(android.content.Context.WINDOW_SERVICE))
                    .getDefaultDisplay().getRealSize(screen);
            if ((screen.x > screen.y) == landscape) {
                SystemClock.sleep(1200);
                return;
            }
        }
        throw new AssertionError("Menu did not rotate: " + screen);
    }

    private void checkGlossaryRotation() throws Exception {
        tap("개인 용어집 편집", false);
        find("한 줄에 중국어");
        String draft = "颜色=색상\n平板=태블릿";
        Bundle input = new Bundle();
        input.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, draft);
        if (!find("<editable>").performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, input))
            throw new AssertionError("Could not enter glossary draft");
        for (boolean landscape : new boolean[]{!tablet, tablet}) {
            rotateMenu(landscape);
            checkPrivateWindows(1);
            if (!find("=" + draft).isEditable()) throw new AssertionError("Lost editable draft");
        }
        tap("취소",false);
        checkPrivateWindows(0);
        tap("개인 용어집 편집", false);
        find("한 줄에 중국어");
        checkPrivateWindows(1);
        visible = new StringBuilder();
        if (lookup(ui.getRootInActiveWindow(), "=" + draft) != null)
            throw new AssertionError("Cancelled glossary draft was retained");
        tap("취소",false);
        checkPrivateWindows(0);
    }

    void shell(String cmd) throws Exception {
        try(java.io.InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(cmd))){
            while(in.read()!=-1) {}
        }
    }
    int actionId(AccessibilityNodeInfo node, String name) {
        for (AccessibilityNodeInfo.AccessibilityAction action : node.getActionList())
            if (name.equals(String.valueOf(action.getLabel()))) return action.getId();
        throw new AssertionError("Missing accessibility action " + name + ": " + node.getActionList());
    }
    AccessibilityNodeInfo dockControl(boolean on) {
        AccessibilityNodeInfo button = find(on ? "译→한 ON" : "译→한 OFF");
        if (!button.refresh() || !"android.widget.Button".contentEquals(button.getClassName())
                || !"화면 번역".contentEquals(button.getContentDescription())
                || !(on ? "자동 번역 켜짐" : "자동 번역 꺼짐").equals(String.valueOf(button.getStateDescription()))
                || actionId(button,on ? "자동 번역 끄기" : "자동 번역 켜기") != AccessibilityNodeInfo.ACTION_CLICK
                || actionId(button,"현재 화면 한 번 번역") != AccessibilityNodeInfo.ACTION_LONG_CLICK)
            throw new AssertionError("Incorrect dock semantics " + button);
        return button;
    }
    void moveWithoutDrag(String action, boolean horizontal) {
        AccessibilityNodeInfo button = dockControl(false);
        Rect start = new Rect(), end = new Rect();
        button.getBoundsInScreen(start);
        if (!button.performAction(actionId(button, action))) throw new AssertionError(action);
        for (int attempt = 0; attempt < 16; attempt++) {
            SystemClock.sleep(250);
            if (!button.refresh()) continue;
            button.getBoundsInScreen(end);
            if (end.isEmpty()) continue;
            int distance = horizontal ? Math.abs(start.centerX()-end.centerX()) : Math.abs(start.centerY()-end.centerY());
            if (distance > (horizontal ? start.width() : start.height())) return;
        }
        throw new AssertionError(action + " did not move " + start + " to " + end);
    }
    // Use real Android voice metadata with the installed app's selector.
    // Emulator images need neither a network nor preinstalled Korean speech data.
    // Use the fixture's private preferences, never the app's real history.
    void verifyHistoryRefresh(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass("io.github.warage.autoscreentranslate.HistoryStore");
        java.lang.reflect.Method add = type.getDeclaredMethod("addBatch",
                android.content.Context.class, Map.class, Set.class);
        add.setAccessible(true);
        android.content.Context ctx = getContext();
        android.content.SharedPreferences settings = ctx.getSharedPreferences("settings", 0);
        android.content.SharedPreferences data = ctx.getSharedPreferences("history", 0);
        org.json.JSONArray seed = new org.json.JSONArray();
        for (int i = 0; i < 100; i++) {
            seed.put(new org.json.JSONObject().put("s", i == 99 ? "购物车" : "entry" + i)
                    .put("from", "zh").put("k", "old").put("f", i == 99).put("t", i));
        }
        Map<String,String> batch = new LinkedHashMap<>();
        batch.put("购物车", "카트");
        batch.put("new", "새 항목");
        try {
            settings.edit().putBoolean("feat_history", false).putString("source_language", "zh").remove("target_language").apply();
            data.edit().putString("history_json", seed.toString()).apply();
            add.invoke(null, ctx, batch, Collections.emptySet());
            if (!seed.toString().equals(data.getString("history_json", "")))
                throw new AssertionError("Disabled recording changed history");
            settings.edit().putBoolean("feat_history", true).apply();
            add.invoke(null, ctx, batch, Collections.emptySet());
            String updated = data.getString("history_json", "");
            org.json.JSONArray rows = new org.json.JSONArray(updated);
            int matches = 0;
            for (int i = 0; i < rows.length(); i++) {
                org.json.JSONObject row = rows.getJSONObject(i);
                if (!"购物车".equals(row.getString("s"))) continue;
                matches++;
                if (!row.getBoolean("f") || !"카트".equals(row.getString("k")))
                    throw new AssertionError("Favorite or updated translation lost");
            }
            if (rows.length() != 100 || matches != 1 || !"new".equals(rows.getJSONObject(0).getString("s")))
                throw new AssertionError("History limit or duplicate handling failed");
            add.invoke(null, ctx, batch, Collections.emptySet());
            if (!updated.equals(data.getString("history_json", "")))
                throw new AssertionError("Identical results churned history");
            batch.put("购物车", "≈100원");
            add.invoke(null, ctx, batch, Collections.singleton("购物车"));
            if (!updated.equals(data.getString("history_json", "")))
                throw new AssertionError("Partial fallback replaced a complete translation");

            settings.edit().putString("target_language", "en").apply();
            batch.clear();
            batch.put("购物车", "Cart");
            add.invoke(null, ctx, batch, Collections.emptySet());
            rows = new org.json.JSONArray(data.getString("history_json", ""));
            if (!"en".equals(rows.getJSONObject(0).getString("to")) || rows.getJSONObject(0).getBoolean("f"))
                throw new AssertionError("Wrong target or shared favorite");
            boolean preserved = false;
            for (int i = 1; i < rows.length(); i++) {
                org.json.JSONObject row = rows.getJSONObject(i);
                if ("카트".equals(row.getString("k")) && row.getBoolean("f") && "ko".equals(row.getString("to")))
                    preserved = true;
            }
            if (!preserved) throw new AssertionError("Lost Korean favorite after changing target");
            settings.edit().remove("target_language").apply();
            // The same written form can have different meanings in Japanese and Chinese.
            org.json.JSONObject legacy = new org.json.JSONObject()
                    .put("s", "手紙").put("k", "기존 번역").put("f", true).put("t", 9).put("extra", "keep");
            data.edit().putString("history_json", new org.json.JSONArray().put(legacy).toString()).apply();
            batch.clear();
            batch.put("手紙", "화장지");
            add.invoke(null, ctx, batch, Collections.emptySet());
            settings.edit().putString("source_language", "ja").apply();
            batch.put("手紙", "편지");
            add.invoke(null, ctx, batch, Collections.emptySet());
            rows = new org.json.JSONArray(data.getString("history_json", ""));
            if (rows.length() != 3 || !"ja".equals(rows.getJSONObject(0).getString("from"))
                    || !"zh".equals(rows.getJSONObject(1).getString("from"))
                    || rows.getJSONObject(0).getBoolean("f") || rows.getJSONObject(1).getBoolean("f")
                    || rows.getJSONObject(2).has("from") || !rows.getJSONObject(2).getBoolean("f"))
                throw new AssertionError("Ambiguous history merged or inherited another favorite");

            Class<?> entry = loader.loadClass(type.getName() + "$Entry");
            java.lang.reflect.Method loadRows = type.getDeclaredMethod("load", android.content.Context.class);
            java.lang.reflect.Method star = type.getDeclaredMethod("toggleFav", android.content.Context.class, entry);
            java.lang.reflect.Method remove = type.getDeclaredMethod("remove", android.content.Context.class, entry);
            java.lang.reflect.Method display = entry.getDeclaredMethod("displayText");
            for (java.lang.reflect.Method method : Arrays.asList(loadRows, star, remove, display))
                method.setAccessible(true);
            List<?> saved = (List<?>) loadRows.invoke(null, ctx);
            if (!display.invoke(saved.get(0)).toString().endsWith("일본어 → 한국어")
                    || !display.invoke(saved.get(2)).toString().endsWith("이전 기록 · 한국어"))
                throw new AssertionError("Missing history direction");
            star.invoke(null, ctx, saved.get(0));
            rows = new org.json.JSONArray(data.getString("history_json", ""));
            if (!rows.getJSONObject(0).getBoolean("f") || rows.getJSONObject(1).getBoolean("f")
                    || !rows.getJSONObject(2).getBoolean("f"))
                throw new AssertionError("Favorite crossed language pairs");
            remove.invoke(null, ctx, saved.get(1));
            rows = new org.json.JSONArray(data.getString("history_json", ""));
            if (rows.length() != 2 || !"편지".equals(rows.getJSONObject(0).getString("k"))
                    || !"기존 번역".equals(rows.getJSONObject(1).getString("k"))
                    || !"keep".equals(rows.getJSONObject(1).getString("extra")))
                throw new AssertionError("Removing a Chinese row damaged another direction");
            String damaged = rows.put(org.json.JSONObject.NULL).toString();
            data.edit().putString("history_json", damaged).apply();
            add.invoke(null, ctx, Collections.singletonMap("本", "책"), Collections.emptySet());
            star.invoke(null, ctx, saved.get(0));
            remove.invoke(null, ctx, saved.get(0));
            if (!damaged.equals(data.getString("history_json", "")))
                throw new AssertionError("Partial history read overwrote saved data");

            java.lang.reflect.Method keep = type.getDeclaredMethod("clearNonFavorites", android.content.Context.class);
            keep.setAccessible(true);
            settings.edit().putBoolean("feat_history", false).apply();
            seed.getJSONObject(1).put("f", true).put("extra", "preserve");
            data.edit().putString("history_json", seed.toString()).apply();
            if (!(Boolean) keep.invoke(null, ctx)) throw new AssertionError("Selective clear failed");
            org.json.JSONArray favorites = new org.json.JSONArray(data.getString("history_json", ""));
            if (favorites.length() != 2 || !favorites.getJSONObject(0).toString().equals(seed.getJSONObject(1).toString())
                    || !favorites.getJSONObject(1).toString().equals(seed.getJSONObject(99).toString()))
                throw new AssertionError("Favorites changed during cleanup");
            for (String invalid : new String[]{"[{\"f\":false},null,{\"f\":true}]", "[{}]", "broken"}) {
                data.edit().putString("history_json", invalid).apply();
                if ((Boolean) keep.invoke(null, ctx) || !invalid.equals(data.getString("history_json", "")))
                    throw new AssertionError("Damaged history was rewritten");
            }
            java.lang.reflect.Method hasData = type.getDeclaredMethod("hasSavedData", android.content.Context.class);
            hasData.setAccessible(true);
            data.edit().putInt("history_json", 7).apply();
            if (!(Boolean) hasData.invoke(null, ctx) || (Boolean) keep.invoke(null, ctx)
                    || data.getInt("history_json", 0) != 7)
                throw new AssertionError("Unexpected history type lost");
            data.edit().putString("history_json", "[{\"f\":false}]").apply();
            if (!(Boolean) keep.invoke(null, ctx) || data.contains("history_json")
                    || settings.getBoolean("feat_history", true))
                throw new AssertionError("Cleanup with no favorites failed");
        } finally {
            data.edit().remove("history_json").apply();
            settings.edit().remove("feat_history").remove("source_language").remove("target_language").apply();
        }
    }

    void verifyHistoryVoice(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass("io.github.warage.autoscreentranslate.HistorySpeech");
        java.lang.reflect.Method select = type.getDeclaredMethod("select", Voice.class, Set.class, String.class);
        select.setAccessible(true);
        Voice net = new Voice("net", Locale.KOREA, 500, 100, true, Collections.emptySet());
        Voice missing = new Voice("pending", Locale.KOREAN, 500, 100, false,
                Collections.singleton(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED));
        Voice other = new Voice("other", Locale.ENGLISH, 500, 100, false, Collections.emptySet());
        Voice local = new Voice("local", Locale.KOREA, 300, 100, false, Collections.emptySet());
        Set<Voice> choices = new HashSet<>(Arrays.asList(net, missing, other));
        if (select.invoke(null, net, choices, "ko") != null || select.invoke(null, null, choices, "ko") != null)
            throw new AssertionError("Unavailable or online voice accepted");
        choices.add(local);
        if (select.invoke(null, local, choices, "en") != other || select.invoke(null, local, choices, "ja") != null)
            throw new AssertionError("Wrong offline voice for target");
        if (select.invoke(null, net, choices, "ko") != local || select.invoke(null, local, null, "ko") != local)
            throw new AssertionError("Installed offline voice missed");
    }

    // Simulate an unresponsive SDK without waiting for a network download.
    void verifyModelRecovery(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass("io.github.warage.autoscreentranslate.ModelRefresh");
        java.lang.reflect.Constructor<?> ctor = type.getDeclaredConstructor(java.util.function.Consumer.class);
        java.lang.reflect.Method finish = type.getDeclaredMethod("finish", Object.class);
        java.lang.reflect.Method cancel = type.getDeclaredMethod("cancel");
        ctor.setAccessible(true);
        finish.setAccessible(true);
        cancel.setAccessible(true);
        StringBuilder events = new StringBuilder();
        java.util.function.Consumer<Boolean> receive = value -> events.append(value == null ? "timeout" : value ? "ready" : "failed");
        Runnable old = (Runnable) ctor.newInstance(receive);
        old.run();
        Runnable retry = (Runnable) ctor.newInstance(receive);
        finish.invoke(old, true);
        finish.invoke(retry, true);
        retry.run();
        Runnable detached = (Runnable) ctor.newInstance(receive);
        cancel.invoke(detached);
        finish.invoke(detached, false);
        detached.run();
        if (!"timeoutready".contentEquals(events)) throw new AssertionError("Unexpected model events " + events);
    }

    // Supply a missing callback deterministically without remote model downloads.
    // Run the dispatcher in the installed APK, not a copy of the app class.
    @SuppressWarnings("unchecked")
    void verifyTranslationDeadline(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass("io.github.warage.autoscreentranslate.TranslationDispatch");
        java.lang.reflect.Constructor<?> ctor = type.getDeclaredConstructor();
        ctor.setAccessible(true);
        java.lang.reflect.Method ticket = type.getDeclaredMethod("ticket", java.util.function.Consumer.class);
        java.lang.reflect.Method seal = type.getDeclaredMethod("seal", Runnable.class);
        ticket.setAccessible(true);
        seal.setAccessible(true);
        Runnable deadline = (Runnable) ctor.newInstance();
        StringBuilder events = new StringBuilder();
        java.util.function.Consumer<String> receive = value -> events.append(value == null ? "fallback" : value);
        java.util.function.Consumer<String> fast = (java.util.function.Consumer<String>) ticket.invoke(deadline, receive);
        java.util.function.Consumer<String> late = (java.util.function.Consumer<String>) ticket.invoke(deadline, receive);
        seal.invoke(deadline, (Runnable) () -> events.append("done"));
        runOnMainSync(() -> {
            fast.accept("ready");
            deadline.run();
            late.accept("stale");
            deadline.run();
        });
        if (!"readyfallbackdone".contentEquals(events)) throw new AssertionError("Lost frame " + events);
    }

    static final class CountingPaint extends android.text.TextPaint {
        int attempts;
        CountingPaint() { super(3); }
        @Override public void setTextSize(float size) {
            attempts++;
            super.setTextSize(size);
        }
    }

    // Reference the previous exhaustive size selection on the same device
    // so that font differences across Android versions do not affect the test.
    String verifyLabelFit(java.lang.reflect.Method build, String text, int width, int height, float start)
            throws Exception {
        CountingPaint paint = new CountingPaint();
        android.text.StaticLayout actual = (android.text.StaticLayout) build.invoke(
                null, text, paint, width, height, start);
        int steps = 0;
        for (float size = start; ; size = Math.max(10f, size - 2f)) {
            steps++;
            android.text.TextPaint ref = new android.text.TextPaint(3);
            ref.setTextSize(size);
            android.graphics.Paint.FontMetrics fm = ref.getFontMetrics();
            int lines = Math.max(1, (int) Math.floor(height / (fm.descent - fm.ascent)));
            android.text.StaticLayout expected = android.text.StaticLayout.Builder.obtain(
                    text, 0, text.length(), ref, width)
                    .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false).setMaxLines(lines)
                    .setEllipsize(android.text.TextUtils.TruncateAt.END).setEllipsizedWidth(width).build();
            if (size > 10f && (expected.getHeight() > height
                    || expected.getEllipsisCount(expected.getLineCount() - 1) != 0)) continue;
            if (actual.getPaint().getTextSize() != size || actual.getLineCount() != expected.getLineCount()
                    || actual.getHeight() != expected.getHeight()
                    || actual.getEllipsisCount(actual.getLineCount() - 1)
                    != expected.getEllipsisCount(expected.getLineCount() - 1))
                throw new AssertionError("Wrong size for " + width + "x" + height + " expected " + size
                        + " got " + actual.getPaint().getTextSize());
            break;
        }
        if (paint.attempts < 1 || paint.attempts > 8 || (steps <= 2 && paint.attempts != steps))
            throw new AssertionError("Unexpected layout passes " + paint.attempts);
        return steps + " -> " + paint.attempts;
    }

    void verifyUpdateAsset(ClassLoader loader) throws Exception {
        java.lang.reflect.Method select = loader.loadClass(
                "io.github.warage.autoscreentranslate.UpdateChecker")
                .getDeclaredMethod("availableRelease", org.json.JSONObject.class);
        select.setAccessible(true);
        String root = "https://github.com/WaraGe/AutoScreenTranslate/releases/";
        String name = "AutoScreenTranslate-1.2.3.apk";
        String url = root + "download/v1.2.3/" + name;
        org.json.JSONArray assets = new org.json.JSONArray();
        org.json.JSONObject release = new org.json.JSONObject()
                .put("body", "AST-SIGNER: 76822943f6c61c19bb0e6e0e657f924f86fb20b51681de451a116115f5fa58f6")
                .put("tag_name", "v1.2.3").put("html_url", root + "tag/v1.2.3")
                .put("assets", assets);
        assets.put(new org.json.JSONObject().put("state", "uploaded").put("size", 1024)
                .put("name", "test.apk").put("browser_download_url", root + "download/v1.2.3/test.apk"));
        org.json.JSONObject apk = new org.json.JSONObject().put("name", name)
                .put("state", "uploaded").put("size", 1024).put("browser_download_url", url.replace("v1.2.3/", "v1.2.2/"));
        assets.put(apk);
        if (select.invoke(null, release) != null) throw new AssertionError("Wrong APK accepted");
        apk.put("browser_download_url", url).put("state", "starter");
        if (select.invoke(null, release) != null) throw new AssertionError("Partial upload accepted");
        apk.put("state", "uploaded").put("size", 0);
        if (select.invoke(null, release) != null) throw new AssertionError("Empty APK accepted");
        apk.put("size", 1024);
        if (select.invoke(null, release) == null) throw new AssertionError("Official APK skipped");
        release.put("prerelease", true);
        if (select.invoke(null, release) != null) throw new AssertionError("Prerelease accepted");
        release.put("prerelease", false).put("body", "");
        if (select.invoke(null, release) != null) throw new AssertionError("Missing marker accepted");
    }

    // Exercise the installed queue with an intentionally missing OCR callback.
    // No live screenshot or artificial delay is needed to deliver the timeout.
    void verifyCaptureDeadline(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass("io.github.warage.autoscreentranslate.CaptureQueue");
        java.lang.reflect.Constructor<?> ctor = type.getDeclaredConstructor();
        ctor.setAccessible(true);
        Object queue = ctor.newInstance();
        Class<?> window = loader.loadClass("io.github.warage.autoscreentranslate.CaptureQueue$Window");
        java.lang.reflect.Constructor<?> bounds = window.getDeclaredConstructor(
                int.class, int.class, int.class, int.class, int.class);
        bounds.setAccessible(true);
        Object target = bounds.newInstance(12, 10, 20, 300, 400);
        java.lang.reflect.Method schedule = type.getDeclaredMethod("schedule", String.class, window);
        Class<?> request = schedule.getReturnType();
        java.lang.reflect.Method start = type.getDeclaredMethod("start", request);
        java.lang.reflect.Method expire = type.getDeclaredMethod("expire", request);
        java.lang.reflect.Method finish = type.getDeclaredMethod("finish", request);
        java.lang.reflect.Method latest = type.getDeclaredMethod("isLatest", request);
        for (java.lang.reflect.Method m : new java.lang.reflect.Method[]{schedule,start,expire,finish,latest})
            m.setAccessible(true);
        Object lost = schedule.invoke(queue, "fixture", null);
        if (start.invoke(queue, lost) != lost) throw new AssertionError("Capture did not start");
        Object next = schedule.invoke(queue, "fixture", target);
        if (start.invoke(queue, next) != null || (Boolean) latest.invoke(queue, lost)
                || expire.invoke(queue, lost) != next || start.invoke(queue, next) != next
                || finish.invoke(queue, lost) != null || !(Boolean) latest.invoke(queue, next))
            throw new AssertionError("Stalled OCR blocked its replacement");
        java.lang.reflect.Method accept = request.getDeclaredMethod("acceptWindow",
                int.class, int.class, int.class, int.class, int.class);
        accept.setAccessible(true);
        if ((Boolean) accept.invoke(next, 13, 10, 20, 300, 400)
                || (Boolean) accept.invoke(next, 12, 10, 20, 250, 400)
                || !(Boolean) accept.invoke(next, 12, 10, 20, 300, 400))
            throw new AssertionError("Manual OCR followed a different pane while waiting");
        expire.invoke(queue, next);
        if ((Boolean) latest.invoke(queue, next)) throw new AssertionError("Late frame accepted");
    }
    // Hold back the optional tile result, then deliver it after the real main
    // looper deadline in the installed APK. Neither callback may run twice.
    @SuppressWarnings("unchecked")
    void verifyColorDeadline(ClassLoader loader) throws Exception {
        Class<?> type = loader.loadClass("io.github.warage.autoscreentranslate.ColorRecheck");
        java.lang.reflect.Constructor<?> ctor = type.getDeclaredConstructor(
                Handler.class, java.util.function.Consumer.class);
        ctor.setAccessible(true);
        Handler handler = new Handler(Looper.getMainLooper());
        StringBuilder events = new StringBuilder();
        java.util.concurrent.CountDownLatch fallback = new java.util.concurrent.CountDownLatch(1);
        java.util.function.Consumer<String> receive = value -> {
            events.append(value == null ? "first" : value);
            if (value == null) fallback.countDown();
        };
        java.lang.reflect.Method timeout = type.getDeclaredMethod("timeout", String.class, long.class);
        timeout.setAccessible(true);
        if ((long) timeout.invoke(null, null, 6000L) != 3500L
                || (long) timeout.invoke(null, "100至120厅", 500L) != 3500L
                || (long) timeout.invoke(null, "100至120厅", 4300L) != 4800L
                || (long) timeout.invoke(null, "100至120厅", 9300L) != 5500L)
            throw new AssertionError("Manual weight deadline outside budget");
        // A useful correction arriving after the old 1.2s cutoff must win.
        Object delayed = ctor.newInstance(handler, receive);
        handler.postDelayed(() -> ((java.util.function.Consumer<String>) delayed).accept("蓝色"), 2000L);
        Object slow = ctor.newInstance(handler, receive);
        if (!fallback.await(6, java.util.concurrent.TimeUnit.SECONDS))
            throw new AssertionError("Optional color OCR held the first pass");
        Object fast = ctor.newInstance(handler, receive);
        Object unknown = ctor.newInstance(handler, receive);
        runOnMainSync(() -> {
            ((java.util.function.Consumer<String>) slow).accept("红色");
            ((java.util.function.Consumer<String>) fast).accept("黑 色");
            ((Runnable) fast).run();
            ((java.util.function.Consumer<String>) unknown).accept("颜色");
            ((Runnable) unknown).run();
        });
        if (!"蓝色first黑色first".contentEquals(events))
            throw new AssertionError("Stale or duplicate color result " + events);
    }

    // Simulate a custom-drawn product image. Its backing TextView stays
    // unchanged. The accessibility description contains no OCR answer.
    private static final class PictureOption extends android.widget.TextView {
        String glyph;
        String description, state;
        PictureOption(android.content.Context context) { super(context); }

        @Override protected void onDraw(android.graphics.Canvas canvas) {
            if (glyph == null) {
                super.onDraw(canvas);
                return;
            }
            android.graphics.Paint paint = new android.graphics.Paint(getPaint());
            paint.setColor(getCurrentTextColor());
            paint.setTextAlign(android.graphics.Paint.Align.CENTER);
            canvas.drawText(glyph, getWidth() / 2f, getBaseline(), paint);
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            if (glyph == null) return;
            info.setContentDescription(description);
            info.setStateDescription(state);
        }
    }

    private void changePicture(String glyph) throws Exception {
        changePicture(glyph, AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                AccessibilityEvent.CONTENT_CHANGE_TYPE_CONTENT_DESCRIPTION);
    }

    private void changePicture(String glyph, int type, int flags) throws Exception {
        AccessibilityEvent event = ui.executeAndWaitForEvent(() -> runOnMainSync(() -> {
            PictureOption view = (PictureOption) Changing.option.get();
            view.glyph = glyph;
            String label = "红".equals(glyph) ? "Option A" : "Option B";
            if (flags == AccessibilityEvent.CONTENT_CHANGE_TYPE_STATE_DESCRIPTION) view.state = label;
            if (flags == AccessibilityEvent.CONTENT_CHANGE_TYPE_CONTENT_DESCRIPTION) view.description = label;
            view.invalidate();
            AccessibilityEvent update = AccessibilityEvent.obtain(type);
            if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) update.setContentChangeTypes(flags);
            view.sendAccessibilityEventUnchecked(update);
        }), e -> e.getEventType() == type
                && "test.ast.fixture".contentEquals(String.valueOf(e.getPackageName()))
                && e.getContentChangeTypes() == flags, 5000);
        event.recycle();
    }

    // The backing text never changes. Only the canvas shows the selected color.
    private void checkOptionEvent(boolean auto, String glyph, int type, int flags) throws Exception {
        find("원문");
        if (!auto) {
            tap("비교", false);
            find("비교 항목 선택");
        }
        changePicture(glyph, type, flags);
        SystemClock.sleep(1800);
        if (!auto) {
            assertManualResultCleared();
            visible = new StringBuilder();
            for (AccessibilityWindowInfo w : ui.getWindows())
                if (countOptions(w.getRoot()) != 0 || lookup(w.getRoot(), "비교 항목 선택") != null)
                    throw new AssertionError("Comparison survived selection change");
            tap("译→한 OFF", true);
        }
        tap("비교", false);
        find("红".equals(glyph) ? "红   ·   빨강" : "黑   ·   검정");
        tap("닫기", false);
    }

    void assertManualResultCleared() {
        find("译→한 OFF");
        visible = new StringBuilder();
        for (AccessibilityWindowInfo window : ui.getWindows()) {
            AccessibilityNodeInfo root = window.getRoot();
            if (lookup(root,"원문") != null || lookup(root,"비교") != null || lookup(root,"=번역") != null)
                throw new AssertionError("Stale manual result after option change");
        }
    }
    void selectSpec(String value) {
        visible = new StringBuilder();
        for (AccessibilityWindowInfo window : ui.getWindows()) {
            AccessibilityNodeInfo n = lookup(window.getRoot(), value);
            if (n == null || !"android.widget.CheckBox".contentEquals(n.getClassName())
                    || !"io.github.warage.autoscreentranslate".contentEquals(n.getPackageName())) continue;
            if (n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return;
        }
        throw new AssertionError("Missing spec option " + value + " in " + visible);
    }
    int countOptions(AccessibilityNodeInfo node) {
        if (node == null) return 0;
        int count = "android.widget.CheckBox".contentEquals(String.valueOf(node.getClassName()))
                && "io.github.warage.autoscreentranslate".contentEquals(String.valueOf(node.getPackageName())) ? 1 : 0;
        for (int i = 0; i < node.getChildCount(); i++) count += countOptions(node.getChild(i));
        return count;
    }
    void checkScale(int expected) {
        AccessibilityNodeInfo bar = find("<scale>");
        AccessibilityNodeInfo.RangeInfo range = bar.getRangeInfo();
        if (range.getMin() != 70 || range.getMax() != 160 || range.getCurrent() != expected
                || !"라벨 글자 크기".equals(String.valueOf(bar.getContentDescription()))
                || !(expected + "%").equals(String.valueOf(bar.getStateDescription())))
            throw new AssertionError("Unexpected accessible scale: " + bar);
    }
    void setScale(int value) {
        AccessibilityNodeInfo bar = find("<scale>");
        // Older releases expose 0..90 while storing absolute percentages.
        float progress = bar.getRangeInfo().getMin() + value - 70;
        Bundle args = new Bundle();
        args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, progress);
        if (!bar.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(), args))
            throw new AssertionError("Could not set label scale");
        SystemClock.sleep(500);
    }
    private void verifyLauncher(String alias) {
        String pkg = "io.github.warage.autoscreentranslate";
        android.content.Intent launch = new android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(pkg);
        List<android.content.pm.ResolveInfo> icons = getContext().getPackageManager()
                .queryIntentActivities(launch, 0);
        if (icons.size() != 1 || !(pkg + alias).equals(icons.get(0).activityInfo.name))
            throw new AssertionError("Expected one launcher " + alias + ", found " + icons);
    }

    private AccessibilityNodeInfo icon(String name) throws Exception {
        android.graphics.Point size = new android.graphics.Point();
        ((android.view.WindowManager)getContext().getSystemService(android.content.Context.WINDOW_SERVICE))
                .getDefaultDisplay().getRealSize(size);
        for (int i = 0; i < 22; i++) {
            visible = new StringBuilder();
            AccessibilityNodeInfo item = lookup(ui.getRootInActiveWindow(), "icon:" + name);
            if (item != null) return item;
            int x = size.x / 2;
            shell("input swipe " + x + " " + size.y * 2 / 3 + " " + x + " " + size.y / 3 + " 600");
            SystemClock.sleep(650);
        }
        throw new AssertionError("Launcher icon not visible: " + name);
    }

    private void selectLauncher(boolean alternate, boolean previousRelease) throws Exception {
        String name = alternate ? "대안 1 (주황)" : "메인 (청록 말풍선)";
        if (!icon(name).performAction(AccessibilityNodeInfo.ACTION_CLICK))
            throw new AssertionError("Could not select " + name);
        SystemClock.sleep(1400);
        verifyLauncher(alternate ? ".LauncherAlt1" : ".LauncherMain");
        // The alias that started the task may close when it is disabled.
        // Verify the restored main icon in the next cold process instead.
        if (!previousRelease && alternate && !icon(name).isSelected())
            throw new AssertionError("Missing selected state for " + name);
    }

    public void onStart() {
        Bundle report=new Bundle();
        try {
            android.content.Context targetContext = getContext().createPackageContext(
                    "io.github.warage.autoscreentranslate",
                    android.content.Context.CONTEXT_INCLUDE_CODE | android.content.Context.CONTEXT_IGNORE_SECURITY);
            Class<?> layoutClass = targetContext.getClassLoader().loadClass(
                    "io.github.warage.autoscreentranslate.LabelTextLayout");
            java.lang.reflect.Method buildLayout = layoutClass.getMethod("build",
                    String.class, android.text.TextPaint.class, int.class, int.class, float.class);
            android.text.TextPaint testPaint = new android.text.TextPaint(3);
            String longText = "장바구니에 담고 무료배송을 확인하세요";
            android.text.StaticLayout wrapped = (android.text.StaticLayout) buildLayout.invoke(
                    null,longText,testPaint,120,100,18f);
            if (wrapped.getLineCount() < 2 || wrapped.getHeight() > 100
                    || wrapped.getEllipsisCount(wrapped.getLineCount()-1) != 0)
                throw new AssertionError("Long translation should wrap without clipping");
            android.text.StaticLayout limited = (android.text.StaticLayout) buildLayout.invoke(
                    null,longText,testPaint,35,18,18f);
            if (limited.getLineCount() != 1 || limited.getEllipsisCount(0) == 0)
                throw new AssertionError("Short translation box should show an ellipsis");
            android.util.Log.i("ShopProbe","Translation layout wraps and truncates visibly");
            ui=getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);
            AccessibilityServiceInfo info=ui.getServiceInfo();
            info.flags|=AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            ui.setServiceInfo(info);
            if (upgradeMode != null) {
                shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
                boolean dismissedLauncherAnr = false;
                for (int attempt = 0; attempt < 36; attempt++) {
                    visible = new StringBuilder();
                    AccessibilityNodeInfo root = ui.getRootInActiveWindow();
                    // On cold API 35 boots the launcher ANR can cover the previous
                    // release before settings are seeded. Never dismiss an app ANR.
                    if (!dismissedLauncherAnr && root != null
                            && "android".equals(String.valueOf(root.getPackageName()))
                            && (lookup(root, "=Pixel Launcher isn't responding") != null
                                || lookup(root, "=Quickstep isn't responding") != null)) {
                        AccessibilityNodeInfo close = lookup(root, "=Close app");
                        if (close != null && close.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                            dismissedLauncherAnr = true;
                            System.out.println("Dismissed emulator launcher ANR during upgrade setup");
                            SystemClock.sleep(1000);
                            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
                            continue;
                        }
                    }
                    AccessibilityNodeInfo later = lookup(root, "나중에");
                    if (later != null) {
                        if (!later.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                            throw new AssertionError("Could not dismiss update prompt");
                        SystemClock.sleep(1000);
                        break;
                    }
                    if (lookup(root, "화면 번역") != null) break;
                    SystemClock.sleep(500);
                }
                find("화면 번역");
                if ("seed".equals(upgradeMode)) {
                    tap("원문 언어", false);
                    tap("=일본어", false);
                    tap("번역 언어", false);
                    tap("=영어", false);
                } else if ("verify".equals(upgradeMode)) {
                    find("원문 언어\n일본어");
                    find("번역 언어\n영어");
                    report.putString("upgradePair", "PAIR_UPGRADE_OK");
                    tap("번역 언어", false);
                    tap("=한국어", false);
                    tap("원문 언어", false);
                    tap("=중국어", false);
                }
                AccessibilityNodeInfo allApps = find("모든 앱에서 동작");
                if ("seed".equals(upgradeMode)) {
                    if (allApps.isChecked()) tap("모든 앱에서 동작", false);
                    tap("모든 앱에서 동작", false);
                } else if (!"verify".equals(upgradeMode) && !"restored".equals(upgradeMode)) {
                    throw new AssertionError("Unknown upgrade test mode");
                }
                if (!find("모든 앱에서 동작").isChecked())
                    throw new AssertionError("All-apps preference not preserved");
                tap("=설정", false);
                if ("seed".equals(upgradeMode)) {
                    tap("=다크", false);
                    setScale(115);
                    AccessibilityNodeInfo.RangeInfo saved = find("<scale>").getRangeInfo();
                    if (saved.getCurrent() - saved.getMin() != 45)
                        throw new AssertionError("Failed to seed scale");
                } else {
                    checkScale(115);
                }
                if (!find("=다크").isChecked()) throw new AssertionError("Dark theme not retained");
                if ("seed".equals(upgradeMode)) {
                    selectLauncher(true, true);
                } else if ("restored".equals(upgradeMode)) {
                    verifyLauncher(".LauncherMain");
                    if (!icon("메인 (청록 말풍선)").isSelected())
                        throw new AssertionError("Launcher reset did not persist");
                    report.putString("restored", "LAUNCHER_RESTORED_OK");
                } else {
                    verifyLauncher(".LauncherAlt1");
                    if (!icon("대안 1 (주황)").isSelected())
                        throw new AssertionError("Upgrade lost selected icon");
                    selectLauncher(false, false);
                    report.putString("alias", "LAUNCHER_UPGRADE_OK");
                }
                if (!"verify".equals(upgradeMode)) tap("=번역", false);
                report.putString("result", "UPGRADE_SETTINGS_OK");
                finish(Activity.RESULT_OK, report);
                return;
            }
            verifyLabelFit(buildLayout, "검정", 180, 80, 32f);
            verifyLabelFit(buildLayout, longText, 120, 100, 64f);
            verifyLabelFit(buildLayout, "실구매가 ≈56,810원", 176, 48, 58.5f);
            report.putString("layoutPasses", verifyLabelFit(buildLayout, longText, 35, 18, 102.4f));
            verifyLabelFit(buildLayout, longText, 35, 18, 10f);
            report.putString("layout", "LABEL_FIT_OK");
            verifyUpdateAsset(targetContext.getClassLoader());
            report.putString("updateAsset", "UPDATE_ASSET_OK");
            verifyColorDeadline(targetContext.getClassLoader());
            report.putString("colorDeadline", "COLOR_DEADLINE_OK");
            verifyCaptureDeadline(targetContext.getClassLoader());
            report.putString("captureDeadline", "CAPTURE_DEADLINE_OK");
            report.putString("manualWindow", "MANUAL_WINDOW_OK");
            verifyHistoryRefresh(targetContext.getClassLoader());
            report.putString("historyPair", "HISTORY_PAIR_OK");
            report.putString("refreshHistory", "HISTORY_REFRESH_OK");
            report.putString("keepFavorites", "KEEP_FAVORITES_OK");
            verifyHistoryVoice(targetContext.getClassLoader());
            report.putString("voice", "HISTORY_VOICE_OK");
            verifyModelRecovery(targetContext.getClassLoader());
            report.putString("modelRecovery", "MODEL_RECOVERY_OK");
            verifyTranslationDeadline(targetContext.getClassLoader());
            report.putString("deadline", "TRANSLATION_DEADLINE_OK");
            Class<?> bitmapClass = targetContext.getClassLoader().loadClass(
                    "io.github.warage.autoscreentranslate.CaptureBitmap");
            java.lang.reflect.Method prepare = bitmapClass.getDeclaredMethod("prepare",
                    android.graphics.Bitmap.class, int[].class, int.class, Rect.class);
            prepare.setAccessible(true);
            android.graphics.Bitmap invalid = android.graphics.Bitmap.createBitmap(20, 20, android.graphics.Bitmap.Config.ARGB_8888);
            try {
                prepare.invoke(null, invalid, new int[0], 1200, new Rect(0, 0, 20, 20));
                throw new AssertionError("Invalid crop should fail");
            } catch (java.lang.reflect.InvocationTargetException expected) {
                if (!(expected.getCause() instanceof RuntimeException)) throw expected;
            }
            if (!invalid.isRecycled()) throw new AssertionError("Failed capture leaked bitmap");
            android.graphics.Bitmap wide = android.graphics.Bitmap.createBitmap(100, 40, android.graphics.Bitmap.Config.ARGB_8888);
            Object frame = prepare.invoke(null, wide, new int[]{0, 0, 0, 0}, 50, new Rect(0, 0, 100, 40));
            java.lang.reflect.Field inputField = frame.getClass().getDeclaredField("input");
            inputField.setAccessible(true);
            android.graphics.Bitmap prepared = (android.graphics.Bitmap) inputField.get(frame);
            if (prepared.getWidth() != 50 || !wide.isRecycled())
                throw new AssertionError("Scaled capture ownership incorrect");
            prepared.recycle();
            android.util.Log.i("ShopProbe", "Capture bitmap failure and cleanup checked");
            // Left pane is private. The right pane also has a top inset
            // and user-selected bottom/right margins relative to the display.
            android.graphics.Bitmap panes = android.graphics.Bitmap.createBitmap(100, 80, android.graphics.Bitmap.Config.ARGB_8888);
            panes.eraseColor(android.graphics.Color.RED);
            Rect pane = new Rect(50, 20, 100, 80);
            android.graphics.Paint paint = new android.graphics.Paint();
            paint.setColor(android.graphics.Color.GREEN);
            new android.graphics.Canvas(panes).drawRect(pane, paint);
            Object clipped = prepare.invoke(null, panes, new int[]{0, 25, 0, 10}, 20, pane);
            android.graphics.Bitmap tileInput = (android.graphics.Bitmap) inputField.get(clipped);
            java.lang.reflect.Field xOffset = clipped.getClass().getDeclaredField("left");
            java.lang.reflect.Field yOffset = clipped.getClass().getDeclaredField("top");
            xOffset.setAccessible(true);
            yOffset.setAccessible(true);
            if (!panes.isRecycled() || tileInput.getWidth() != 20 || tileInput.getHeight() != 20
                    || xOffset.getInt(clipped) != 50 || yOffset.getInt(clipped) != 20)
                throw new AssertionError("Incorrect window and crop intersection");
            for (int y=0; y<20; y++) for (int x=0; x<20; x++)
                if (tileInput.getPixel(x,y) != android.graphics.Color.GREEN)
                    throw new AssertionError("Adjacent pane reached OCR");
            tileInput.recycle();
            android.graphics.Bitmap outside = android.graphics.Bitmap.createBitmap(100, 80, android.graphics.Bitmap.Config.ARGB_8888);
            if (prepare.invoke(null, outside, new int[]{0, 0, 40, 0}, 100, new Rect(0, 0, 30, 80)) != null
                    || !outside.isRecycled()) throw new AssertionError("Disjoint crop must discard frame");
            report.putString("window", "WINDOW_CROP_OK");
            java.lang.reflect.Method mask = bitmapClass.getDeclaredMethod("maskDock",
                    android.graphics.Bitmap.class, Rect.class);
            mask.setAccessible(true);
            android.graphics.Bitmap sample = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888);
            sample.eraseColor(android.graphics.Color.BLACK);
            mask.invoke(null, sample, new Rect(8, 10, 20, 20));
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                int expected = x >= 8 && y >= 10 ? android.graphics.Color.WHITE : android.graphics.Color.BLACK;
                if (sample.getPixel(x,y) != expected) throw new AssertionError("Dock mask exceeded its bounds");
            }
            sample.recycle();
            report.putString("mask", "DOCK_MASK_OK");
            // Inspect only synthetic clip data, never the device clipboard.
            java.lang.reflect.Method makeClip = targetContext.getClassLoader().loadClass(
                    "io.github.warage.autoscreentranslate.MainActivity")
                    .getDeclaredMethod("translationClip", String.class);
            makeClip.setAccessible(true);
            android.content.ClipData clip = (android.content.ClipData) makeClip.invoke(null, "테스트 번역");
            if (clip.getItemCount() != 1 || !"테스트 번역".contentEquals(clip.getItemAt(0).getText())
                    || clip.getDescription().getExtras() == null
                    || !clip.getDescription().getExtras().getBoolean("android.content.extra.IS_SENSITIVE"))
                throw new AssertionError("Translation clip lost text or sensitivity flag");
            report.putString("clip", "SENSITIVE_CLIP_OK");
            Class<?> serviceClass = targetContext.getClassLoader().loadClass(
                    "io.github.warage.autoscreentranslate.TranslateAccessibilityService");
            java.lang.reflect.Method sensitive = serviceClass.getDeclaredMethod("hasPassword",
                    AccessibilityNodeInfo.class, int.class);
            sensitive.setAccessible(true);
            AccessibilityNodeInfo ordinary = AccessibilityNodeInfo.obtain();
            if ((Boolean) sensitive.invoke(null, ordinary, 0))
                throw new AssertionError("Ordinary node marked sensitive");
            if (!(Boolean) sensitive.invoke(null, ordinary, 65))
                throw new AssertionError("Unexamined deep subtree must be treated as sensitive");
            for (int variation : new int[]{InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD}) {
                ordinary.setInputType(InputType.TYPE_CLASS_TEXT | variation | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                if (!(Boolean) sensitive.invoke(null, ordinary, 0))
                    throw new AssertionError("Missed password type " + variation);
            }
            ordinary.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            if (!(Boolean) sensitive.invoke(null, ordinary, 0))
                throw new AssertionError("Missed numeric password");
            // URI and numeric password share the same variation bits.
            for (int type : new int[]{InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI,
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                    InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, InputType.TYPE_CLASS_PHONE}) {
                ordinary.setInputType(type);
                if ((Boolean) sensitive.invoke(null, ordinary, 0))
                    throw new AssertionError("Blocked ordinary input type " + type);
            }
            ordinary.setPassword(true);
            if (!(Boolean) sensitive.invoke(null, ordinary, 25))
                throw new AssertionError("Deep password node not detected");
            ordinary.recycle();
            android.util.Log.i("ShopProbe", "Deep sensitive-node checks passed");
            if (tablet) {
                ui.setRotation(UiAutomation.ROTATION_FREEZE_90);
                SystemClock.sleep(2000);
            }

            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
            find("화면 번역");
            SystemClock.sleep(450);
            shell("screencap -p /sdcard/home.png");
            visible = new StringBuilder();
            for (AccessibilityWindowInfo window : ui.getWindows())
                if (lookup(window.getRoot(),"译→한 ON") != null)
                    throw new AssertionError("Dock covers menus");
            Rect a=new Rect(), b=new Rect();
            find("=번역").getBoundsInScreen(a);
            find("=설정").getBoundsInScreen(b);
            long now = android.os.SystemClock.uptimeMillis();
            android.view.MotionEvent down = android.view.MotionEvent.obtain(now, now, 0, a.centerX(), a.centerY(), 0);
            android.view.MotionEvent move = android.view.MotionEvent.obtain(now, now + 40, 2, b.centerX(), b.centerY(), 0);
            android.view.MotionEvent cancel = android.view.MotionEvent.obtain(now, now + 80, 3, b.centerX(), b.centerY(), 0);
            ui.injectInputEvent(down, true); ui.injectInputEvent(move, true); ui.injectInputEvent(cancel, true);
            down.recycle(); move.recycle(); cancel.recycle();
            SystemClock.sleep(400);
            find("화면 번역");
            android.util.Log.i("ShopProbe", "Cancelled tab gesture preserved current screen");
            // A real UP over the page used to open History by horizontal position alone.
            Rect historyTab = new Rect();
            find("=기록").getBoundsInScreen(historyTab);
            shell("input swipe "+a.centerX()+" "+a.centerY()+" "+historyTab.centerX()+" "
                    +(historyTab.top - historyTab.height())+" 480");
            SystemClock.sleep(500);
            checkTabSelection("번역");
            find("화면 번역");
            report.putString("tabRelease", "TAB_RELEASE_OK");
            AccessibilityNodeInfo firstTab = find("=번역");
            if (!firstTab.isFocused() && !firstTab.performAction(AccessibilityNodeInfo.ACTION_FOCUS))
                throw new AssertionError("Cannot focus home tab");
            shell("input keyevent KEYCODE_DPAD_RIGHT");
            SystemClock.sleep(500);
            if (!find("=쇼핑").isFocused()) throw new AssertionError("Tab focus did not move");
            checkTabSelection("번역");
            shell("input keyevent KEYCODE_ENTER");
            find("쇼핑 도구");
            checkTabSelection("쇼핑");
            tap("=번역",false);
            find("화면 번역");
            report.putString("tabKeyboard", "TAB_KEYBOARD_OK");
            shell("input swipe "+a.centerX()+" "+a.centerY()+" "+b.centerX()+" "+b.centerY()+" 680");
            find("앱 설정");
            SystemClock.sleep(450);
            shell("screencap -p /sdcard/settings.png");
            setScale(125);
            checkScale(125);
            tap("=라이트", false);
            if (!find("=라이트").isChecked()) throw new AssertionError("Light theme not applied");
            checkScale(125);
            setScale(100);
            tap("=시스템 자동", false);
            checkScale(100);
            if (!find("=시스템 자동").isChecked()) throw new AssertionError("System theme not applied");
            checkTabSelection("설정");
            report.putString("slider", "SLIDER_THEME_OK");
            tap("=쇼핑",false);
            find("쇼핑 도구");
            SystemClock.sleep(450);
            shell("screencap -p /sdcard/shopping.png");
            // Rotate twice with both a pending decimal rate and a private glossary open.
            AccessibilityNodeInfo rate = find("icon:위안 환율");
            String savedRate = rate.getText().toString();
            Bundle edit = new Bundle();
            edit.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "214.50");
            if (!rate.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, edit))
                throw new AssertionError("Could not enter rate preview");
            find("예시  ¥100  ≈21,450원");
            checkGlossaryRotation();
            report.putString("glossaryRotation", "GLOSSARY_ROTATION_OK");
            if (!find("=214.50").isEditable()) throw new AssertionError("Rate draft lost");
            find("예시  ¥100  ≈21,450원");
            tap("=기록",false);
            tap("=쇼핑",false);
            if (!savedRate.contentEquals(find("icon:위안 환율").getText()))
                throw new AssertionError("Rate preview overwrote saved rate");
            report.putString("rateRotation", "RATE_ROTATION_OK");
            tap("=기록",false);
            find("저장 및 읽기");
            checkTabSelection("기록");
            SystemClock.sleep(450);
            shell("screencap -p /sdcard/history.png");
            tap("=번역",false);
            find("화면 번역");
            android.util.Log.i("ShopProbe","Glass navigation passed");
            for (String source : new String[]{"일본어", "영어", "중국어"}) {
                tap("원문 언어", false);
                tap("=" + source, false);
                find("원문 언어\n" + source);
            }
            report.putString("sourceSwitch", "SOURCE_SWITCH_OK");
            tap("=오프라인 언어팩 관리", false);
            find("영어  ·  기본 제공");
            find("한국어  ·  ");
            find("중국어  ·  ");
            find("일본어  ·  ");
            tap("닫기", false);
            report.putString("packs", "PACK_LIST_OK");
            tap("번역 언어", false);
            tap("=영어", false);
            find("번역 언어\n영어");
            tap("icon:언어 맞바꾸기", false);
            find("원문 언어\n영어");
            find("번역 언어\n중국어");
            tap("원문 언어", false);
            tap("=중국어", false);
            find("번역 언어\n영어");
            tap("원문 언어", false);
            tap("=한국어", false);
            find("원문 언어\n한국어");
            report.putString("pair", "PAIR_SWITCH_OK");
            if(!find("모든 앱에서 동작").isChecked())tap("모든 앱에서 동작",false);
            if(!find("모든 앱에서 동작").isChecked())throw new AssertionError("all apps switch");
            shell("am start -W -n test.ast.fixture/.Korean");
            find("=장바구니");
            find("한→EN ON");
            find("원문");
            tap("비교", false);
            find("장바구니   ·   Cart");
            tap("닫기", false);
            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
            find("번역 언어\n영어");
            tap("원문 언어", false);
            tap("=중국어", false);
            tap("번역 언어", false);
            tap("=한국어", false);
            find("번역 언어\n한국어");
            report.putString("korean", "KOREAN_OCR_CART_OK");
            shell("am start -W -n test.ast.fixture/.Shop");
            dockControl(true);
            find("购物车");
            SystemClock.sleep(3800);
            find("원문");
            Rect bounds = new Rect();
            find("购物车").getBoundsInScreen(bounds);
            android.util.Log.i("ShopProbe","Shopping bounds "+bounds);
            if (tablet && bounds.width() < 2100) throw new AssertionError("Expected tablet landscape");
            shell("input tap "+bounds.centerX()+" "+bounds.centerY());
            SystemClock.sleep(650);
            if (!find("购物车").isSelected()) throw new AssertionError("Overlay blocked screen tap");
            tap("원문",false);
            find("번역");
            tap("번역",false);
            find("원문");
            tap("비교",false);
            int minHeight = Math.round(48 * getContext().getResources().getDisplayMetrics().density);
            for (String name : new String[]{"A 저장", "B 저장", "초기화", "닫기", "购物车   ·   장바구니"}) {
                AccessibilityNodeInfo item = find(name);
                Rect hit = new Rect();
                item.getBoundsInScreen(hit);
                if (hit.height() < minHeight || hit.width() < minHeight || !item.isClickable())
                    throw new AssertionError("Small comparison target " + name + hit);
            }
            tap("购物车   ·   장바구니",false);
            find("비교 항목 선택 · 1/4");
            tap("A 저장",false);
            find("비교 항목 선택 · 0/4");
            find("A   购物车");
            tap("购物车   ·   장바구니",false);
            tap("B 저장",false);
            if (!find("A   购物车").getText().toString().contains("B   购物车"))
                throw new AssertionError("B not saved");
            tap("초기화",false);
            find("A   선택 전");
            tap("닫기",false);
            tap("译→한 ON",false);
            SystemClock.sleep(1300);
            moveWithoutDrag("버튼 좌우 이동", true);
            moveWithoutDrag("버튼 좌우 이동", true);
            moveWithoutDrag("버튼 상하 이동", false);
            moveWithoutDrag("버튼 상하 이동", false);
            assertManualResultCleared();
            if (!dockControl(false).performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK))
                throw new AssertionError("Accessible manual translation failed");
            find("원문"); find("译→한 OFF");
            report.putString("dockActions", "DOCK_ACTIONS_OK");
            // Manual results expand the overlay. Read its position after layout.
            SystemClock.sleep(800);
            find("购物车");
            Rect dockBefore = new Rect();
            int minTarget = Math.round(48 * getContext().getResources().getDisplayMetrics().density);
            for (String label : new String[]{"원문", "비교", "译→한 OFF"}) {
                Rect target = new Rect();
                AccessibilityNodeInfo control = find(label);
                if (!control.refresh()) throw new AssertionError("Detached dock control: "+label);
                control.getBoundsInScreen(target);
                if ("译→한 OFF".equals(label)) dockBefore.set(target);
                if (target.width() < minTarget || target.height() < minTarget)
                    throw new AssertionError("Small dock target: " + label + " " + target);
            }
            // Deliver only DOWN and UP. A missing MOVE must not toggle translation.
            int releaseX = bounds.width() * 7 / 10, releaseY = bounds.height() * 7 / 10;
            dragDock(dockBefore, releaseX, releaseY, true);
            boolean landed = false;
            for (int attempt = 0; attempt < 16; attempt++) {
                SystemClock.sleep(250);
                AccessibilityNodeInfo button = find("译→한 OFF");
                if (!button.refresh()) continue;
                button.getBoundsInScreen(dockBefore);
                if (dockBefore.contains(releaseX, releaseY)) {
                    landed = true;
                    break;
                }
            }
            if (!landed) throw new AssertionError("Lost release point " + dockBefore);
            report.putString("releasePoint", "DOCK_RELEASE_OK");
            // Drag far enough that the long axis must be clamped after rotation,
            // keeping the gesture away from the system corners.
            dragDock(dockBefore, bounds.width()/10, bounds.height()/10);
            // Android 11 can cache the pre-drag node even after WindowManager
            // has moved the overlay. Require fresh coordinates before rotating.
            Rect dragged = new Rect(dockBefore);
            for (int attempt = 0; attempt < 16; attempt++) {
                SystemClock.sleep(250);
                AccessibilityNodeInfo moved = find("译→한 OFF");
                if (!moved.refresh()) continue;
                moved.getBoundsInScreen(dragged);
                if (!dragged.isEmpty() && dragged.centerX() < bounds.width()/2
                        && dragged.centerY() < bounds.height()/2) break;
            }
            if (dragged.isEmpty() || dragged.centerX() >= bounds.width()/2 || dragged.centerY() >= bounds.height()/2)
                throw new AssertionError("Dock did not move: " + dragged);
            ui.setRotation(tablet ? UiAutomation.ROTATION_FREEZE_0 : UiAutomation.ROTATION_FREEZE_90);
            SystemClock.sleep(2000);
            Rect dockAfter = new Rect();
            AccessibilityNodeInfo rotatedButton = find("译→한 OFF");
            if (!rotatedButton.refresh()) throw new AssertionError("Dock not attached after rotation");
            rotatedButton.getBoundsInScreen(dockAfter);
            android.graphics.Point size = new android.graphics.Point();
            ((android.view.WindowManager)getContext().getSystemService(android.content.Context.WINDOW_SERVICE))
                    .getDefaultDisplay().getRealSize(size);
            if ((size.x < size.y) != tablet) throw new AssertionError("Rotation did not occur: " + size);
            find("购物车");
            visible = new StringBuilder();
            for (AccessibilityWindowInfo window : ui.getWindows()) {
                if (lookup(window.getRoot(), "원문") != null || lookup(window.getRoot(), "비교") != null)
                    throw new AssertionError("Stale manual translation after rotation");
            }
            if (dockAfter.isEmpty() || dockAfter.left < 0 || dockAfter.top < 0 || dockAfter.right > size.x || dockAfter.bottom > size.y)
                throw new AssertionError("Floating button off screen after rotation: "+dockAfter+" size "+size);
            ui.setRotation(tablet ? UiAutomation.ROTATION_FREEZE_90 : UiAutomation.ROTATION_FREEZE_0);
            SystemClock.sleep(2000);
            Rect restore = new Rect();
            AccessibilityNodeInfo restoredButton = find("译→한 OFF");
            if (!restoredButton.refresh()) throw new AssertionError("Dock not attached after restore");
            restoredButton.getBoundsInScreen(restore);
            android.graphics.Point restoredSize = new android.graphics.Point();
            ((android.view.WindowManager)getContext().getSystemService(android.content.Context.WINDOW_SERVICE))
                    .getDefaultDisplay().getRealSize(restoredSize);
            dragDock(restore, restoredSize.x - 80, restoredSize.y - 200);
            SystemClock.sleep(700);
            report.putString("rotation", "DOCK_ROTATION_OK");
            android.util.Log.i("ShopProbe", "Floating button visible after drag and rotation");
            // A gesture near the system edge can open the emulator's notification shade.
            visible = new StringBuilder();
            if (lookup(ui.getRootInActiveWindow(), "Display brightness") != null) {
                ui.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK);
                SystemClock.sleep(700);
            }
            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
            find("AutoScreenTranslate");
            if (tablet) {
                ui.setRotation(UiAutomation.ROTATION_FREEZE_0);
                SystemClock.sleep(2400);

                shell("am start -W -n test.ast.fixture/.Shop");
                find("购物车");
                Rect portrait = new Rect();
                find("购物车").getBoundsInScreen(portrait);
                if (portrait.width() >= portrait.height()) throw new AssertionError("Not portrait: "+portrait);
                SystemClock.sleep(2800);
                tap("译→한 OFF",true);
                find("원문");
                android.util.Log.i("ShopProbe","After rotation manual OCR OK");
                shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
                find("AutoScreenTranslate");
            }
            shell("am start -W -n test.ast.fixture/.Changing");
            find("CHANGE OPTION");
            tap("译→한 OFF",false);
            find("원문");
            // Returning from original view must resume automatic updates.
            tap("원문",false);
            tap("=번역",false);
            find("원문");
            tap("CHANGE OPTION",false);
            find("=黑");
            SystemClock.sleep(2000);
            find("비교");
            tap("비교",false);
            find("黑   ·   검정");
            tap("닫기",false);
            // Closing comparison must also release its pause, without scrolling.
            tap("CHANGE OPTION",false);
            find("=红");
            SystemClock.sleep(2000);
            tap("비교",false);
            find("红   ·   빨강");
            // The product changes while the comparison window is still open.
            // No button click or scroll should be needed after dismissal.
            runOnMainSync(() -> Changing.option.get().setText("黑"));
            SystemClock.sleep(1500);
            find("红   ·   빨강");
            tap("닫기",false);
            find("원문");
            tap("비교",false);
            find("黑   ·   검정");
            tap("닫기",false);
            // Changing a selection while reading the original must not unhide labels.
            tap("원문",false);
            tap("CHANGE OPTION",false);
            find("=红");
            SystemClock.sleep(1200);
            tap("=번역",false);
            find("원문");
            tap("비교",false);
            find("红   ·   빨강");
            tap("닫기",false);
            android.util.Log.i("ShopProbe", "Deferred option changes translated after both pauses");
            tap("译→한 ON",false);
            tap("译→한 OFF",true);
            find("원문");
            tap("CHANGE OPTION",false);
            find("=黑");
            SystemClock.sleep(1300);
            assertManualResultCleared();
            tap("译→한 OFF",true);
            find("원문");
            tap("비교",false);
            find("黑   ·   검정");
            tap("닫기",false);
            find("원문");
            runOnMainSync(() -> Changing.option.get().setText("红"));
            find("=红");
            SystemClock.sleep(1600);
            assertManualResultCleared();
            report.putString("manual", "MANUAL_OPTION_RESET_OK");
            // Replace the whole product view, with no click, scroll or setText
            // on the attached node. Only the next manual tap may translate it.
            tap("译→한 OFF",true);
            tap("비교",false);
            find("红   ·   빨강");
            runOnMainSync(() -> {
                android.widget.TextView old = Changing.option.get();
                android.view.ViewGroup parent = (android.view.ViewGroup) old.getParent();
                android.widget.TextView next = new PictureOption(old.getContext());
                next.setGravity(android.view.Gravity.CENTER);
                next.setTextSize(60);
                next.setTextColor(0xff111111);
                next.setBackgroundColor(0xffffffff);
                next.setText("黑");
                android.view.ViewGroup.LayoutParams params = old.getLayoutParams();
                parent.removeView(old);
                parent.addView(next, params);
                Changing.option = new java.lang.ref.WeakReference<>(next);
            });
            find("=黑");
            SystemClock.sleep(1800);
            assertManualResultCleared();
            visible = new StringBuilder();
            for (AccessibilityWindowInfo w : ui.getWindows()) {
                if (countOptions(w.getRoot()) != 0 || lookup(w.getRoot(), "비교 항목 선택") != null)
                    throw new AssertionError("Old comparison survived product replacement");
            }
            tap("译→한 OFF",true);
            tap("비교",false);
            find("黑   ·   검정");
            tap("닫기",false);
            report.putString("manualSubtree", "MANUAL_SUBTREE_RESET_OK");
            // No click, scroll, text or subtree event from this shop.
            tap("비교",false);
            find("黑   ·   검정");
            changePicture("红");
            SystemClock.sleep(1600);
            assertManualResultCleared();
            visible = new StringBuilder();
            for (AccessibilityWindowInfo w : ui.getWindows()) {
                if (countOptions(w.getRoot()) != 0 || lookup(w.getRoot(), "비교 항목 선택") != null)
                    throw new AssertionError("Comparison survived image change");
            }
            tap("译→한 OFF",true);
            tap("비교",false);
            find("红   ·   빨강");
            tap("닫기",false);
            report.putString("manualPicture", "MANUAL_PICTURE_RESET_OK");
            checkOptionEvent(false, "黑", AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                    AccessibilityEvent.CONTENT_CHANGE_TYPE_STATE_DESCRIPTION);
            checkOptionEvent(false, "红", AccessibilityEvent.TYPE_VIEW_SELECTED, 0);
            report.putString("manualSelection", "MANUAL_SELECTION_RESET_OK");

            tap("译→한 OFF",false);
            find("원문");
            changePicture("黑");
            SystemClock.sleep(1800);
            tap("비교",false);
            find("黑   ·   검정");
            tap("닫기",false);
            checkOptionEvent(true, "红", AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
                    AccessibilityEvent.CONTENT_CHANGE_TYPE_STATE_DESCRIPTION);
            checkOptionEvent(true, "黑", AccessibilityEvent.TYPE_VIEW_SELECTED, 0);
            report.putString("autoSelection", "AUTO_SELECTION_REFRESH_OK");
            tap("译→한 ON",false);
            find("译→한 OFF");
            runOnMainSync(() -> ((PictureOption) Changing.option.get()).glyph = null);
            report.putString("autoPicture", "AUTO_PICTURE_REFRESH_OK");
            // Closely spaced options must be selectable independently even
            // when the recognizer returns a single multi-line text block.
            for (int colorSize : new int[]{60, 42}) {
                runOnMainSync(() -> {
                    android.widget.TextView options = Changing.option.get();
                    options.setTextSize(colorSize);
                    options.getLayoutParams().height = colorSize == 60 ? 800 : 500;
                    options.requestLayout();
                    options.setText("红色\n黑色");
                });
                SystemClock.sleep(1300);
                tap("译→한 OFF",true);
                find("원문");
                tap("비교",false);
                tap("红色   ·   빨강",false);
                tap("黑色   ·   검정",false);
                find("비교 항목 선택 · 2/4");
                int optionCount = 0;
                for (AccessibilityWindowInfo w : ui.getWindows()) optionCount += countOptions(w.getRoot());
                if (optionCount != 2) throw new AssertionError("Unexpected OCR option count " + optionCount);
                tap("닫기",false);
            }
            report.putString("smallColors", "SMALL_COLORS_OK");
            report.putString("colors", "COLOR_ROWS_OK");
            // Verify actual OCR, offline captions and two independent comparison rows.
            runOnMainSync(() -> {
                android.widget.TextView options = Changing.option.get();
                options.setTextSize(38);
                options.setText("原价399元\n到手价299元");
            });
            SystemClock.sleep(1500);
            tap("译→한 OFF",true);
            find("원문");
            tap("비교",false);
            find("비교 항목 선택");
            int offerRows = 0;
            visible = new StringBuilder();
            for (AccessibilityWindowInfo w : ui.getWindows()) {
                offerRows += countOptions(w.getRoot());
                lookup(w.getRoot(), "=<scan>");
            }
            if (offerRows != 2 || visible.indexOf("정가 ≈75,810원") < 0
                    || visible.indexOf("실구매가 ≈56,810원") < 0)
                throw new AssertionError("Price captions missing from comparison rows: " + visible);
            tap("닫기",false);
            report.putString("offers", "OFFER_ROWS_OK");
            // Keep a lower bound distinct from the fixed price beside it.
            runOnMainSync(() -> {
                android.widget.TextView options = Changing.option.get();
                options.setTextSize(34);
                options.setText("原价399元\n到手价299元起");
            });
            SystemClock.sleep(1500);
            tap("译→한 OFF",true);
            find("원문");
            tap("비교",false);
            find("비교 항목 선택");
            int startingRows = 0;
            visible = new StringBuilder();
            for (AccessibilityWindowInfo w : ui.getWindows()) {
                startingRows += countOptions(w.getRoot());
                lookup(w.getRoot(), "=<scan>");
            }
            if (startingRows != 2 || visible.indexOf("정가 ≈75,810원") < 0
                    || visible.indexOf("75,810원부터") >= 0
                    || visible.indexOf("실구매가 ≈56,810원부터") < 0)
                throw new AssertionError("Starting price qualifier lost or misplaced: " + visible);
            tap("닫기",false);
            report.putString("startingPrices", "STARTING_PRICE_ROWS_OK");
            // Both endpoints must stay with the correct caption, even when OCR
            // merges these two adjacent offers into a single text block.
            runOnMainSync(() -> {
                android.widget.TextView options = Changing.option.get();
                options.setTextSize(34);
                options.setText("原价399至499元\n到手价299至399元");
            });
            SystemClock.sleep(1500);
            tap("译→한 OFF",true);
            find("원문");
            tap("비교",false);
            find("비교 항목 선택");
            int rangeRows = 0;
            visible = new StringBuilder();
            for (AccessibilityWindowInfo w : ui.getWindows()) {
                rangeRows += countOptions(w.getRoot());
                lookup(w.getRoot(), "=<scan>");
            }
            if (rangeRows != 2 || visible.indexOf("정가 ≈75,810~94,810원") < 0
                    || visible.indexOf("실구매가 ≈56,810~75,810원") < 0)
                throw new AssertionError("Missing range or wrong caption in comparison: " + visible);
            tap("닫기",false);
            report.putString("priceRanges", "PRICE_RANGE_ROWS_OK");
            // Exercise both compact and repeated units with real OCR.
            for (String weightOptions : new String[]{"100至120斤\n120至140斤", "100斤至120斤\n120斤至140斤"}) {
                runOnMainSync(() -> {
                    android.widget.TextView options = Changing.option.get();
                    options.setTextSize(weightOptions.startsWith("100斤") ? 34 : 38);
                    options.setText(weightOptions);
                });
                SystemClock.sleep(1500);
                tap("译→한 OFF",true);
                find("원문");
                tap("비교",false);
                find("비교 항목 선택");
                int weightRows = 0;
                visible = new StringBuilder();
                for (AccessibilityWindowInfo w : ui.getWindows()) {
                    weightRows += countOptions(w.getRoot());
                    lookup(w.getRoot(), "=<scan>");
                }
                if (weightRows != 2 || visible.indexOf("50-60kg") < 0 || visible.indexOf("60-70kg") < 0)
                    throw new AssertionError("Missing weight range in comparison: " + visible);
                tap("닫기",false);
            }
            report.putString("repeatedUnits", "REPEATED_UNITS_OK");
            report.putString("weightRanges", "WEIGHT_RANGE_ROWS_OK");
            // A capacity-only screen has comparison choices without translation labels.
            runOnMainSync(() -> {
                android.widget.TextView options = Changing.option.get();
                options.setTextSize(40);
                options.setText("128GB\n256GB");
            });
            SystemClock.sleep(1500);
            tap("译→한 OFF",true);
            tap("비교",false);
            find("비교 항목 선택");
            int capacityRows = 0;
            for (AccessibilityWindowInfo w : ui.getWindows()) capacityRows += countOptions(w.getRoot());
            if (capacityRows != 2) throw new AssertionError("Expected two capacities, got " + capacityRows);
            selectSpec("128");
            selectSpec("256");
            find("비교 항목 선택 · 2/4");
            tap("닫기",false);
            report.putString("capacities", "CAPACITY_ROWS_OK");
            runOnMainSync(() -> Changing.option.get().setText("65W\n100W"));
            SystemClock.sleep(1500);
            tap("译→한 OFF",true);
            tap("비교",false);
            find("비교 항목 선택");
            int specRows = 0;
            for (AccessibilityWindowInfo w : ui.getWindows()) specRows += countOptions(w.getRoot());
            if (specRows != 2) throw new AssertionError("Expected two power options, got " + specRows);
            selectSpec("65");
            selectSpec("100");
            find("비교 항목 선택 · 2/4");
            tap("닫기",false);
            report.putString("specRows", "SPEC_ROWS_OK");
            runOnMainSync(() -> Changing.option.get().setText("2XL\n3XL"));
            SystemClock.sleep(1500);
            tap("译→한 OFF",true);
            tap("비교",false);
            find("비교 항목 선택");
            int sizeRows = 0;
            for (AccessibilityWindowInfo w : ui.getWindows()) sizeRows += countOptions(w.getRoot());
            if (sizeRows != 2) throw new AssertionError("Expected two clothing sizes, got " + sizeRows);
            selectSpec("2");
            selectSpec("3");
            find("비교 항목 선택 · 2/4");
            tap("닫기",false);
            report.putString("sizeRows", "SIZE_ROWS_OK");
            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
            find("AutoScreenTranslate");
            shell("am start -W -n test.ast.fixture/.Single");
            find("=红");
            SystemClock.sleep(2000);
            tap("译→한 OFF",true);
            find("비교");
            tap("비교",false);
            tap("红   ·   빨강",false);
            tap("A 저장",false);
            find("A   红");
            // Sleep with the picker open, then wake the test emulator. A
            // manual result must not reappear until the next explicit request.
            PowerManager power = getContext().getSystemService(PowerManager.class);
            try {
                shell("input keyevent KEYCODE_SLEEP");
                for (int i=0; i<20 && power.isInteractive(); i++) SystemClock.sleep(200);
                if (power.isInteractive()) throw new AssertionError("Emulator did not sleep");
                SystemClock.sleep(1200);
            } finally {
                shell("input keyevent KEYCODE_WAKEUP");
                SystemClock.sleep(1100);
                shell("wm dismiss-keyguard");
            }
            find("=红");
            assertManualResultCleared();
            for (AccessibilityWindowInfo w : ui.getWindows())
                if (countOptions(w.getRoot()) != 0) throw new AssertionError("Comparison survived sleep");
            tap("译→한 OFF",true);
            find("비교");
            tap("비교",false);
            find("A   선택 전");
            find("红   ·   빨강");
            tap("닫기",false);
            report.putString("sleep", "SLEEP_RESET_OK");

            // A/B must survive ordinary picker dismissal, but never a password
            // page in the SAME package, even with automatic capture disabled.
            tap("비교",false);
            tap("红   ·   빨강",false);
            tap("A 저장",false);
            tap("닫기",false);
            tap("비교",false);
            find("A   红");
            tap("닫기",false);
            shell("am start -W -n test.ast.fixture/.Sensitive --ez revealed true");
            find("Revealed field test");
            SystemClock.sleep(2400);
            assertManualResultCleared();
            shell("am start -W --activity-clear-top -n test.ast.fixture/.Single");
            find("=红");
            SystemClock.sleep(1500);
            tap("译→한 OFF",true);
            tap("비교",false);
            find("A   선택 전");
            tap("红   ·   빨강",false);
            tap("B 저장",false);
            if (!find("A   선택 전").getText().toString().contains("B   红"))
                throw new AssertionError("B not saved before revocation");
            report.putString("passwordReset", "PASSWORD_RESET_OK");

            // Revoke while the picker is still visible. Restoring permission
            // must not resurrect either the old picker or its saved values.
            String overlayOp = "appops set io.github.warage.autoscreentranslate SYSTEM_ALERT_WINDOW ";
            try {
                shell(overlayOp + "ignore");
                SystemClock.sleep(1800);
                visible = new StringBuilder();
                for (AccessibilityWindowInfo w : ui.getWindows()) {
                    AccessibilityNodeInfo root = w.getRoot();
                    if (countOptions(root) != 0 || lookup(root, "译→한 OFF") != null)
                        throw new AssertionError("Overlay survived permission removal");
                }
            } finally {
                shell(overlayOp + "allow");
            }
            assertManualResultCleared();
            tap("译→한 OFF",true);
            tap("비교",false);
            if (!find("A   선택 전").getText().toString().contains("B   선택 전"))
                throw new AssertionError("B survived permission removal");
            tap("닫기",false);
            report.putString("permissionReset", "OVERLAY_RESET_OK");
            android.util.Log.i("ShopProbe", "Single Chinese color translated offline");
            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
            find("AutoScreenTranslate");
            shell("am start -W -n test.ast.fixture/.Dynamic");
            find("REVEAL PASSWORD FIELD");
            SystemClock.sleep(2500);
            tap("译→한 OFF",true);
            find("원문");
            tap("译→한 OFF",false);
            find("译→한 ON");
            find("원문");
            tap("REVEAL PASSWORD FIELD",false);
            find("<password-field>");
            SystemClock.sleep(1200);
            visible = new StringBuilder();
            for (AccessibilityWindowInfo w:ui.getWindows())
                if (lookup(w.getRoot(),"원문")!=null || lookup(w.getRoot(),"비교")!=null)
                    throw new AssertionError("Dynamic password left translation visible");
            android.util.Log.i("ShopProbe","Dynamic password hides translations");
            tap("译→한 ON",false);
            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
            find("AutoScreenTranslate");
            shell("am start -W -n test.ast.fixture/.Sensitive");
            find("购物车");
            find("Sensitive field test");
            find("<password-field>");
            SystemClock.sleep(2400);
            tap("译→한 OFF",true);
            for (int i=0;i<12;i++) {
                visible = new StringBuilder();
                for (AccessibilityWindowInfo w : ui.getWindows()) {
                    if (lookup(w.getRoot(),"원문") != null || lookup(w.getRoot(),"비교") != null)
                        throw new AssertionError("Password screen exposed overlay");
                }
                SystemClock.sleep(300);
            }
            android.util.Log.i("ShopProbe", "Password screen stayed clear");
            shell("am start -W -n test.ast.fixture/.Sensitive --ez revealed true");
            find("Revealed field test");
            find("购物车");
            AccessibilityNodeInfo field = find("<editable>");
            if (field.isPassword() || (field.getInputType() & InputType.TYPE_MASK_VARIATION)
                    != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD)
                throw new AssertionError("Expected visible password type without password flag");
            SystemClock.sleep(2400);
            tap("译→한 OFF",true);
            for (int i = 0; i < 12; i++) {
                assertManualResultCleared();
                SystemClock.sleep(300);
            }
            report.putString("revealed", "REVEALED_PASSWORD_OK");
            if (!tablet) {
                shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
                SystemClock.sleep(1300);
                tap("=쇼핑",false);
                scrollToLabel("개인 용어집 편집");
                tap("개인 용어집 편집",false);
                find("한 줄에 중국어");
                checkPrivateWindows(1);
                tap("취소",false);
                checkPrivateWindows(0);
                android.util.Log.i("ShopProbe","Personal glossary opened");
                Bundle input = new Bundle();
                input.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,"192.50");
                if (!find("<editable>").performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,input))
                    throw new AssertionError("Could not set decimal rate");
                find("예시  ¥100  ≈19,250원");
                tap("환율 저장",false);
                tap("=기록",false);
                tap("=쇼핑",false);
                find("=192.5");
                android.util.Log.i("ShopProbe","Decimal preview and saved value passed");
                tap("=기록",false);
                scrollToLabel("번역 기록 저장");
                tap("번역 기록 저장",false);
                if (!find("번역 기록 저장").isChecked()) throw new AssertionError("History did not stay enabled");
                scrollToLabel("즐겨찾기만 보기");
                tap("즐겨찾기만 보기",false);
                scrollToLabel("즐겨찾기가 없어요");
                scrollToLabel("기록 전체 삭제");
                tap("기록 전체 삭제",false);
                find("번역 기록을 모두 삭제할까요?");
                tap("취소",false);
                find("기록 전체 삭제");
                android.util.Log.i("ShopProbe","History and cancel checks passed");
                tap("전체 기록 보기",false);
                shell("am start -W --activity-clear-top -n test.ast.fixture/.Shop");
                find("购物车");
                SystemClock.sleep(2800);
                tap("译→한 OFF",true);
                find("원문");
                shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
                SystemClock.sleep(1400);
                tap("=기록",false);
                scrollToLabel("장바구니");
                if (!find("장바구니").getText().toString().endsWith("중국어 → 한국어"))
                    throw new AssertionError("Missing direction on real OCR history row");
                checkPrivateWindows(1);
                // Repeat the same real OCR capture after changing the saved rate.
                find("≈57,560원");
                tap("=쇼핑",false);
                scrollToLabel("환율 저장");
                input.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,"200");
                if (!find("<editable>").performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,input))
                    throw new AssertionError("Could not update rate");
                find("예시  ¥100  ≈20,000원");
                tap("환율 저장",false);
                shell("am start -W --activity-clear-top -n test.ast.fixture/.Shop");
                find("购物车");
                SystemClock.sleep(2800);
                tap("译→한 OFF",true);
                find("원문");
                shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
                SystemClock.sleep(1400);
                tap("=기록",false);
                scrollToLabel("≈59,800원");
                visible = new StringBuilder();
                if (lookup(ui.getRootInActiveWindow(),"≈57,560원") != null)
                    throw new AssertionError("Old rate remained in the history list");
                find("장바구니");
                report.putString("historyRate", "HISTORY_RATE_OK");
                tap("즐겨찾기만 보기",false);
                find("즐겨찾기가 없어요");
                rotateMenu(true);
                checkPrivateWindows(0);
                rotateMenu(false);
                find("전체 기록 보기");
                find("즐겨찾기가 없어요");
                visible = new StringBuilder();
                if (lookup(ui.getRootInActiveWindow(), "장바구니") != null)
                    throw new AssertionError("Unfiltered history appeared after rotation");
                tap("전체 기록 보기",false);
                find("장바구니");
                checkPrivateWindows(1);
                report.putString("filterRotation", "HISTORY_FILTER_ROTATION_OK");
                AccessibilityNodeInfo listen = find("=듣기");
                if (!String.valueOf(listen.getContentDescription()).endsWith("번째 번역 듣기"))
                    throw new AssertionError("Missing row-specific listen action");
                tap("=듣기", false);
                tap("기록에서 음성 읽어주기", false);
                if (lookup(ui.getRootInActiveWindow(), "=듣기") != null)
                    throw new AssertionError("Listen action remained after disabling speech");
                tap("기록에서 음성 읽어주기", false);
                find("=듣기");
                report.putString("voiceToggle", "HISTORY_SPEECH_TOGGLE_OK");
                if (!find("장바구니").performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK))
                    throw new AssertionError("Missing entry action");
                find("이 기록을 삭제할까요?");
                checkPrivateWindows(2);
                tap("=삭제",false);
                SystemClock.sleep(700);
                visible = new StringBuilder();
                if (lookup(ui.getRootInActiveWindow(),"장바구니")!=null)
                    throw new AssertionError("Record remained");
                find("≈");
                android.util.Log.i("ShopProbe","Individual deletion preserved price");
                // Favorite the remaining price, then capture the cart again.
                tap("=☆", false);
                find("=★");
                shell("am start -W --activity-clear-top -n test.ast.fixture/.Shop");
                find("购物车");
                SystemClock.sleep(2800);
                tap("译→한 OFF", true);
                find("원문");
                shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
                SystemClock.sleep(1400);
                tap("=기록", false);
                find("장바구니");
                find("=★");
                tap("번역 기록 저장", false);
                tap("즐겨찾기만 남기기", false);
                find("즐겨찾기 외의 기록을 삭제할까요?");
                tap("취소", false);
                tap("번역 기록 저장", false);
                find("장바구니");
                tap("번역 기록 저장", false);
                tap("즐겨찾기만 남기기", false);
                find("즐겨찾기 외의 기록을 삭제할까요?");
                tap("=삭제", false);
                if (find("번역 기록 저장").isChecked())
                    throw new AssertionError("Selective cleanup enabled recording");
                visible = new StringBuilder();
                if (lookup(ui.getRootInActiveWindow(), "≈") != null)
                    throw new AssertionError("Favorite exposed while recording off");
                tap("번역 기록 저장", false);
                find("≈59,800원");
                find("=★");
                checkPrivateWindows(1);
                visible = new StringBuilder();
                if (lookup(ui.getRootInActiveWindow(), "장바구니") != null)
                    throw new AssertionError("Non-favorite survived cleanup");
                report.putString("keepWhileOff", "KEEP_WHILE_OFF_OK");
                tap("번역 기록 저장", false);
                find("기록 저장이 꺼져 있어요. 이전 기록");
                checkPrivateWindows(0);
                report.putString("privateWindows", "PRIVATE_WINDOWS_OK");
                visible = new StringBuilder();
                if (lookup(ui.getRootInActiveWindow(), "≈") != null)
                    throw new AssertionError("History shown while disabled");
                tap("기록 전체 삭제", false);
                find("번역 기록을 모두 삭제할까요?");
                tap("취소", false);
                tap("번역 기록 저장", false);
                find("≈");
                tap("번역 기록 저장", false);
                tap("기록 전체 삭제", false);
                find("번역 기록을 모두 삭제할까요?");
                tap("=삭제", false);
                find("기록 저장이 꺼져 있어요. 위에서");
                if (find("번역 기록 저장").isChecked())
                    throw new AssertionError("Clearing history enabled recording");
                tap("번역 기록 저장", false);
                find("아직 기록이 없어요");
                tap("번역 기록 저장", false);
                report.putString("history", "CLEAR_WHILE_OFF_OK");
            }
            shell("am start -W -n io.github.warage.autoscreentranslate/.MainActivity");
            find("=설정");
            tap("=설정",false);
            verifyLauncher(".LauncherMain");
            selectLauncher(true, false);
            report.putString("alias", "LAUNCHER_SWITCH_OK");
            report.putString("result","SHOP_CHECKS_OK");
            finish(Activity.RESULT_OK,report);
        } catch(Throwable t) {
            report.putString("failure",android.util.Log.getStackTraceString(t));
            finish(Activity.RESULT_CANCELED,report);
        }
    }
}
