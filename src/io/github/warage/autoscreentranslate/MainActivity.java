// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import static android.view.WindowManager.LayoutParams.FLAG_SECURE;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translator;

public class MainActivity extends Activity {
    private static final String[] ICON_ALIASES = {
            ".LauncherMain", ".LauncherAlt1", ".LauncherAlt2",
            ".LauncherAlt3", ".LauncherAlt4", ".LauncherAlt5"};
    private static final int[] ICON_RES = {
            R.drawable.ic_launcher_main, R.drawable.ic_launcher_alt1,
            R.drawable.ic_launcher_alt2, R.drawable.ic_launcher_alt3,
            R.drawable.ic_launcher_alt4, R.drawable.ic_launcher_alt5};
    private static final String[] ICON_NAMES = {
            "메인 (청록 말풍선)", "대안 1 (주황)", "대안 2 (남색)",
            "대안 3 (블랙·골드)", "대안 4 (보라)", "대안 5 (타오바오 그린)"};

    private TextView modelStatus;
    private HistorySpeech speech;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        speech = new HistorySpeech(this);
        if (savedInstanceState != null) {
            index = savedInstanceState.getInt("tab");
            favoritesOnly = savedInstanceState.getBoolean("favoritesOnly", false);
            int[] old = savedInstanceState.getIntArray("scroll");
            if(old != null) offsets = old;
        }
        Object retained = getLastNonConfigurationInstance();
        if (index == 1 && retained instanceof ShoppingDraft) {
            ShoppingDraft draft = (ShoppingDraft) retained;
            pendingDraft = draft.terms;
            pendingRate = draft.rate;
        }
        UpdateChecker.check(this, false);
    }

    @Override protected void onResume() {
        super.onResume();
        TranslateAccessibilityService.menuResumed(true);
        buildUi();
        if (pendingDraft != null) {
            editTerms(pendingDraft);
            pendingDraft = null;
        }
    }

    @Override protected void onPause() {
        TranslateAccessibilityService.menuResumed(false);
        speech.stop();
        super.onPause();
    }

    private android.content.res.ColorStateList controls() {
        return new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},
                new int[]{ThemeUtil.isDark(this)?0xffadcaff:0xff435c92,ThemeUtil.isDark(this)?0xff96aebd:0xff677e89});
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView title(String s) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(17); t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setTextColor(ThemeUtil.text(this));
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    private TextView body(String s) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(14);
        t.setTextColor(ThemeUtil.sub(this));
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    private Button button(String s, Runnable action) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false); b.setMinHeight(dp(48)); b.setStateListAnimator(null); b.setElevation(0);
        b.setTextSize(15);
        b.setTextColor(ThemeUtil.isDark(this)?0xffd0deff:0xff304775);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x3500af99),GlassTabs.glass(this,12,true),null));
        b.setPadding(dp(16),dp(8),dp(16),dp(8));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    private ScrollView currentScroll;
    private boolean favoritesOnly;

    private int index;
    private int[] offsets = new int[4];
    private android.widget.FrameLayout content;
    private GlassTabs tabs;

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (currentScroll != null) offsets[index] = currentScroll.getScrollY();
        out.putInt("tab",index);
        out.putBoolean("favoritesOnly", favoritesOnly);
        out.putIntArray("scroll",offsets);
    }

    private void openTab(int next) {
        if (currentScroll != null) offsets[index] = currentScroll.getScrollY();
        if (index == next) { currentScroll.smoothScrollTo(0,0); return; }
        // Leaving Shopping cancels an unapplied preview.
        rateEditor = null;
        pendingRate = null;
        index = next;
        currentScroll = null;
        showPage();
    }

    private void buildUi() {
        boolean dark = ThemeUtil.isDark(this);
        android.widget.FrameLayout shell = new android.widget.FrameLayout(this);
        shell.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                dark ? new int[]{0xff19243d,0xff111725,0xff1b2438} :
                        new int[]{0xffe5ecfa,0xfff4f6fa,0xffe5eaf6}));
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(0);
        getWindow().setNavigationBarColor(0);
        shell.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets safe = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
            v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
            return insets;
        });
        content = new android.widget.FrameLayout(this);
        shell.addView(content,new android.widget.FrameLayout.LayoutParams(-1,-1));
        tabs = new GlassTabs(this,index,this::openTab);
        int available = getResources().getDisplayMetrics().widthPixels;
        android.widget.FrameLayout.LayoutParams nav = new android.widget.FrameLayout.LayoutParams(
                Math.min(dp(480),available-dp(32)),dp(72),Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
        nav.bottomMargin = dp(16);
        shell.addView(tabs,nav);
        setContentView(shell);
        android.view.WindowInsetsController ctl = getWindow().getInsetsController();
        int flags = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        if (ctl != null) ctl.setSystemBarsAppearance(dark?0:flags,flags);
        showPage();
    }

    private LinearLayout section(LinearLayout page) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(GlassTabs.glass(this,28,false));
        box.setPadding(dp(16),dp(16),dp(16),dp(16));
        box.setElevation(dp(2)); box.setOutlineSpotShadowColor(0x55354a71);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin = dp(24);
        page.addView(box,lp);
        return box;
    }

    private boolean canCapture() {
        android.view.accessibility.AccessibilityManager manager =
                getSystemService(android.view.accessibility.AccessibilityManager.class);
        if (manager == null) return false;
        for (android.accessibilityservice.AccessibilityServiceInfo info :
                manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info.getId()!=null && new ComponentName(this, TranslateAccessibilityService.class)
                    .equals(ComponentName.unflattenFromString(info.getId()))) return true;
        }
        return false;
    }

    private void primary(Button button) {
        GradientDrawable face = new GradientDrawable();
        face.setCornerRadius(dp(12));
        face.setColor(ThemeUtil.isDark(this)?0xffc4d6ff:0xff3455aa);
        button.setTextColor(ThemeUtil.isDark(this)?0xff122349:0xffffffff);
        button.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x35ffffff), face, null));
    }

    private void showPage() {
        cancelStatusCheck();
        boolean privatePage = false;
        speech.stop();
        int y = currentScroll == null ? offsets[index] : currentScroll.getScrollY();
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16),dp(24),dp(16),dp(112));
        scroll.addView(page);
        TextView brand = body("AutoScreenTranslate   ·   v" + UpdateChecker.CURRENT_VERSION);
        brand.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        brand.setTextSize(13);
        page.addView(brand); page.setFocusableInTouchMode(true);
        TextView heading = title(new String[]{"화면 번역","쇼핑 도구","번역 기록","앱 설정"}[index]);
        heading.setTextSize(28); heading.setPadding(0,0,0,dp(16));
        page.addView(heading);
        if(index == 0) {
        {
            LinearLayout root = section(page);

            GradientDrawable panel = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{0xff344e80,0xff1d305d});
            panel.setCornerRadius(dp(28));
            root.setBackground(panel);
            LinearLayout languages = new LinearLayout(this);
            languages.setOrientation(LinearLayout.HORIZONTAL);
            languages.setGravity(Gravity.CENTER_VERTICAL);
            Button from = button("원문 언어\n" + Prefs.source(this).title + " ▾", () -> chooseLanguage(true));
            Button to = button("번역 언어\n" + Prefs.target(this).title + " ▾", () -> chooseLanguage(false));
            Button swap = button("⇄", () -> changePair(Prefs.target(this), Prefs.source(this)));
            swap.setContentDescription("언어 맞바꾸기");
            swap.setTextSize(24);
            swap.setPadding(0,0,0,0);
            for (Button item : new Button[]{from, swap, to}) {
                item.setMinWidth(0);
                if (item != swap) item.setPadding(dp(4), dp(8), dp(4), dp(8));
                LinearLayout.LayoutParams slot = new LinearLayout.LayoutParams(
                        item == swap ? dp(48) : 0, -2, item == swap ? 0f : 1f);
                if (item == swap) slot.setMargins(dp(6),0,dp(6),0);
                languages.addView(item, slot);
            }
            root.addView(languages);
            Button packs = button("오프라인 언어팩 관리", this::showPacks);
            packs.setBackground(new android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(0x35ffffff),
                    new android.graphics.drawable.ColorDrawable(0x14000000), null));
            packs.setTextColor(0xffdbe6ff);
            root.addView(packs);
            boolean access = canCapture(), overlay = Settings.canDrawOverlays(this);
            TextView readiness = title(!access ? "접근성 권한이 필요해요" :
                    !overlay ? "화면 표시 권한이 필요해요" : "화면 번역 권한 준비 완료");
            readiness.setTextColor(0xffffffff);
            readiness.setTextSize(20);
            root.addView(readiness);
            if (!access || !overlay) {
                Button next = button(!access ? "접근성 설정 열기" : "화면 표시 허용하기",
                        () -> startActivity(!access ? new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS) :
                                new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
                root.addView(next);
            }
            Switch enabled = new Switch(this);
            enabled.setText("자동 번역 켜기");
            enabled.setTextColor(0xffffffff);
            enabled.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
            enabled.setTrackTintList(new android.content.res.ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{0xff6796ff,0xff65738b})); enabled.setMinHeight(dp(48));
            enabled.setChecked(Prefs.enabled(this));
            enabled.setOnCheckedChangeListener((v, on) ->
                    Prefs.of(this).edit().putBoolean(Prefs.KEY_ENABLED, on).apply());
            root.addView(enabled);
    
        }
        {
            LinearLayout root = section(page);
            root.addView(title("번역 대상"));
            Switch allApps = new Switch(this);
            allApps.setText("모든 앱에서 동작 (기본 꺼짐)");
            allApps.setTextColor(ThemeUtil.text(this));
            allApps.setThumbTintList(controls()); allApps.setMinHeight(dp(48));
            allApps.setChecked(Prefs.allApps(this));
            allApps.setOnCheckedChangeListener((v, on) ->
                    Prefs.of(this).edit().putBoolean(Prefs.KEY_ALL_APPS, on).apply());
            root.addView(allApps);
            root.addView(button("추가 앱 선택  ·  " + Prefs.apps(this).size() + "개", this::chooseApps));
            root.addView(body("모든 앱을 끄면 타오바오·티몰과 직접 선택한 앱에서만 번역해요."));
            root.addView(featureSwitch("핀둬둬 · 拼多多", "pdd", false));
            root.addView(featureSwitch("1688 · 阿里巴巴", "ali1688", false));
        }
        {
            LinearLayout root = section(page);

            root.addView(title("원문 인식"));
            root.addView(featureSwitch("작은 글씨 정밀 인식", Prefs.DETAIL, false));
            root.addView(body("인식 너비를 최대 2,048px로 늘립니다. 처리 시간이 길어질 수 있어요."));
            root.addView(featureSwitch("한 줄씩 따로 번역", Prefs.LINES, false));
            root.addView(body("메뉴나 짧은 선택지는 켜고, 여러 줄로 이어지는 대사는 꺼 두세요. 원화 환산과 개인 용어집은 중국어 → 한국어에서만 적용됩니다."));
        }
        {
            LinearLayout root = section(page);
            root.addView(title("오프라인 번역"));
            modelStatus = body("모델 상태 확인 중…");
            root.addView(modelStatus);
            Button model = button("번역 모델 다운로드", this::downloadModel);
            if (canCapture() && Settings.canDrawOverlays(this)) primary(model);
            root.addView(model);
            root.addView(featureSwitch("Wi-Fi에서 선택한 언어팩 자동 받기", Prefs.AUTO_PACKS, true));
            root.addView(body("접근성 서비스가 켜져 있을 때 동작합니다. 직접 다운로드하면 모바일 데이터가 사용될 수 있습니다."));
            refreshModelStatus();
    
        }
        {
            LinearLayout root = section(page);

            root.addView(title("시작하기"));
            root.addView(body("① 접근성과 다른 앱 위 표시를 허용하세요.\n"
                    + "② 번역 모델을 한 번 다운로드하세요.\n"
                    + "③ 대상 앱을 열고 스크롤하다 멈추면 자동으로 번역됩니다.\n"
                    + "언어 방향이 표시된 플로팅 버튼을 짧게 누르면 자동 번역을 켜고 끕니다.\n길게 누르면 OFF 상태에서도 현재 화면만 번역합니다."));
        }
        } else if(index == 1) {
        {
            LinearLayout root = section(page);
            root.addView(title("쇼핑 용어집"));
            root.addView(featureSwitch("쇼핑 용어집 (쿠폰·미개봉·펜 포함 여부 등 즉시 번역)",
                    Prefs.KEY_GLOSSARY, true));
            Button editor = button("개인 용어집 편집", () -> editTerms(null));
            primary(editor);
            root.addView(editor);
        }
        {
            LinearLayout root = section(page);
            root.addView(title("가격과 단위"));
            root.addView(featureSwitch("가격·단위 환산 (위안→원, 斤/克→g, 英寸→cm 등)", Prefs.KEY_PRICE, true));
            root.addView(body("1위안당 원화 환율 · 저장해야 적용됩니다. 다른 탭으로 이동하면 입력이 취소됩니다."));
            EditText rateInput = new EditText(this);
            rateInput.setContentDescription("위안 환율");
            rateInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER |
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            rateInput.setSingleLine(true);
            rateInput.setMinHeight(dp(48));
            rateInput.setTextColor(ThemeUtil.text(this));
            rateInput.setSaveEnabled(false);
            TextDraft draft = currentRateDraft();
            if (draft == null) rateInput.setText(savedRateText());
            else draft.restore(rateInput);
            rateEditor = rateInput;
            pendingRate = null;
            root.addView(rateInput);
            TextView sample = body("");
            sample.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            root.addView(sample);
            Runnable preview = () -> {
                float r = parseRate(rateInput.getText().toString());
                sample.setText(r > 0 ? "예시  ¥100  " + ShoppingTools.priceLabel("¥100", r)
                        : "1 이상 10,000 미만의 숫자를 소수점 둘째 자리까지 입력하세요.");
            };
            rateInput.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
                public void onTextChanged(CharSequence s,int start,int before,int count) {}
                public void afterTextChanged(android.text.Editable text) { preview.run(); }
            });
            preview.run();
            root.addView(button("환율 저장", () -> {
                float r = parseRate(rateInput.getText().toString());
                if (r < 1) {
                    rateInput.setError("환율을 확인하세요");
                    rateInput.requestFocus();
                    return;
                }
                Prefs.of(this).edit().putFloat(Prefs.KEY_CNY_RATE, r).apply();
                rateInput.setText(savedRateText());
                Toast.makeText(this, "환율을 저장했어요", Toast.LENGTH_SHORT).show();
                rateInput.clearFocus();
                getSystemService(android.view.inputmethod.InputMethodManager.class)
                    .hideSoftInputFromWindow(rateInput.getWindowToken(), 0);
            }));
        }
        {
            LinearLayout root = section(page);

            root.addView(title("쇼핑 옵션 비교"));
            root.addView(body("번역 후 원문 버튼으로 라벨을 숨기거나 되돌리세요. 비교를 눌러 옵션과 가격을 직접 선택한 뒤 A 또는 B로 저장하세요. 비교 내용은 앱을 전환하면 지워집니다."));
    
        }
        } else if(index == 2) {
        {
            LinearLayout root = section(page);
            root.addView(title("저장 및 읽기"));
            root.addView(featureSwitch("번역 기록 저장 (이 기기에만, 기본 꺼짐)",
                    Prefs.KEY_HISTORY, false));
            root.addView(featureSwitch("기록에서 음성 읽어주기 (TTS)", Prefs.KEY_TTS, true));
        }
        {
            LinearLayout root = section(page);

            root.addView(title("번역 기록·즐겨찾기"));
            boolean recording = Prefs.history(this);
            boolean retained = HistoryStore.hasSavedData(this);
            if (retained) {
                root.addView(button("즐겨찾기만 남기기", () -> {
                    new android.app.AlertDialog.Builder(this)
                        .setTitle("즐겨찾기 외의 기록을 삭제할까요?")
                        .setMessage("별표를 표시한 기록만 남습니다. 즐겨찾기가 없으면 모든 기록이 삭제됩니다. 삭제한 기록은 복구할 수 없습니다.")
                        .setNegativeButton("취소", null)
                        .setPositiveButton("삭제", (dialog, which) -> {
                            boolean ok = HistoryStore.clearNonFavorites(this);
                            if (ok) buildUi();
                            Toast.makeText(this, ok ? "즐겨찾기 외의 기록을 정리했어요."
                                    : "즐겨찾기를 확인할 수 없어 기록을 변경하지 않았어요.",
                                    Toast.LENGTH_SHORT).show();
                        }).show();
                }));
            }
            if (!recording) {
                root.addView(body(retained
                        ? "기록 저장이 꺼져 있어요. 이전 기록은 이 기기에 남아 있습니다. 저장을 다시 켜지 않고도 삭제할 수 있어요."
                        : "기록 저장이 꺼져 있어요. 위에서 켜면 번역한 문장이 이 기기에만 저장됩니다 (최대 100개)."));
            } else {
                java.util.List<HistoryStore.Entry> entries = HistoryStore.load(this);
                boolean readable = entries != null;
                if (!readable) {
                    root.addView(body("저장 형식을 확인할 수 없어 기록을 불러오지 못했습니다. 기존 데이터를 보호하기 위해 새 기록 저장을 보류합니다."));
                    entries = new java.util.ArrayList<>();
                }
                root.addView(button(favoritesOnly ? "전체 기록 보기" : "즐겨찾기만 보기", () -> {
                    favoritesOnly = !favoritesOnly;
                    buildUi();
                }));
                if (favoritesOnly) entries.removeIf(e -> !e.fav);
                privatePage = !entries.isEmpty();
                if (privatePage) root.addView(body("기록이 표시되는 동안 화면 캡처와 공유가 제한됩니다."));
                if (readable && entries.isEmpty()) root.addView(body(favoritesOnly ? "즐겨찾기가 없어요." : "아직 기록이 없어요."));
                int rowNumber = 0;
                for (HistoryStore.Entry e : entries) {
                    rowNumber++;
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    Button star = new Button(this);
                    star.setText(e.fav ? "★" : "☆");
                    star.setContentDescription(rowNumber + "번째 번역 즐겨찾기 " + (e.fav ? "해제" : "추가"));
                    star.setOnClickListener(v -> {
                        HistoryStore.toggleFav(this, e); buildUi();
                    });
                    row.addView(star);
                    TextView tv = body(e.displayText());
                    tv.setLayoutParams(new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    tv.setOnClickListener(v -> copyText(e.translated));
                    tv.setMinHeight(dp(48));
                    tv.setOnLongClickListener(v -> {
                        showPrivateDialog(new android.app.AlertDialog.Builder(this)
                            .setTitle("이 기록을 삭제할까요?")
                            .setMessage(e.displayText())
                            .setNegativeButton("취소", null)
                            .setPositiveButton("삭제", (d, which) -> {
                                HistoryStore.remove(this, e);
                                buildUi();
                            }).create());
                        return true;
                    });
                    row.addView(tv);
                    if (Prefs.tts(this)) {
                        Button speak = new Button(this);
                        speak.setText("듣기");
                        speak.setContentDescription(rowNumber + "번째 번역 듣기");
                        speak.setOnClickListener(v -> {
                            if (index == 2 && v.isAttachedToWindow() && hasWindowFocus())
                                speech.request(e.translated, e.target);
                        });
                        row.addView(speak);
                    }
                    root.addView(row);
                }
                root.addView(body("같은 원문도 번역 방향별로 따로 저장됩니다. 원문 언어가 없는 이전 기록은 별도로 유지됩니다. 문장을 누르면 복사하고 길게 누르면 삭제할 수 있어요."));
            }
            if (recording || retained) {
                root.addView(button("기록 전체 삭제", () -> {
                    new android.app.AlertDialog.Builder(this)
                        .setTitle("번역 기록을 모두 삭제할까요?")
                        .setMessage("즐겨찾기도 삭제되며 되돌릴 수 없습니다.")
                        .setNegativeButton("취소", null)
                        .setPositiveButton("삭제", (dialog, which) -> {
                            HistoryStore.clear(this);
                            favoritesOnly = false;
                            buildUi();
                        }).show();
                }));
            }
    
        }
        } else {
        {
            LinearLayout root = section(page);

            root.addView(title("테마"));
            RadioGroup themeGroup = new RadioGroup(this);
            String[][] themes = {{"system", "시스템 자동"}, {"light", "라이트"}, {"dark", "다크"}};
            for (String[] th : themes) {
                RadioButton rb = new RadioButton(this);
                rb.setText(th[1]);
                rb.setTextColor(ThemeUtil.text(this));
                rb.setButtonTintList(controls()); rb.setMinHeight(dp(48));
                rb.setChecked(th[0].equals(Prefs.theme(this)));
                rb.setOnClickListener(v -> {
                    Prefs.of(this).edit().putString(Prefs.KEY_THEME, th[0]).apply();
                    buildUi();
                });
                themeGroup.addView(rb);
            }
            root.addView(themeGroup);
            root.addView(body("테마는 설정 화면과 번역 라벨 색상에 모두 적용됩니다."));
    
        }
        {
            LinearLayout root = section(page);
            root.addView(title("번역 표시"));
            root.addView(featureSwitch("상·하단 영역 번역 제외 (탭바 등)",
                    Prefs.KEY_EXCLUDE_EDGES, true));
            root.addView(featureSwitch("플로팅 버튼 위치 잠금 (끄면 드래그 이동)",
                    Prefs.KEY_BUTTON_LOCK, false));
            root.addView(sliderRow("라벨 글자 크기", Prefs.KEY_LABEL_SCALE, 70, 160, "%"));
            root.addView(sliderRow("라벨 투명도", Prefs.KEY_LABEL_ALPHA, 40, 100, "%"));
            root.addView(sliderRow("스크롤 멈춤 감지 시간", Prefs.KEY_SCROLL_DELAY,
                    300, 1500, "ms"));
    
        }
        {
            LinearLayout root = section(page);

            root.addView(title("번역 영역"));
            root.addView(featureSwitch("지정한 영역만 인식", "crop", false));
            root.addView(body("화면 가장자리에서 제외할 비율을 정하세요. 위·아래를 20%로 정하면 가운데 60%를 인식합니다. 이 설정이 상·하단 자동 제외보다 우선합니다."));
            String[] sides = {"위", "아래", "왼쪽", "오른쪽"};
            for (int i = 0; i < sides.length; i++) {
                root.addView(sliderRow(sides[i] + " 제외", "edge" + i, 0, 45, "%"));
            }
        }
        {
            LinearLayout root = section(page);

            root.addView(title("권한 설정"));
            root.addView(body("1) 접근성 서비스에서 AutoScreenTranslate를 켜세요. "
                    + "스크롤 멈춤 감지와 화면 캡처에 필요합니다.\n"
                    + "2) 다른 앱 위에 표시를 허용하세요. 번역 라벨과 플로팅 버튼에 필요합니다."));
            root.addView(button("접근성 설정 열기", () ->
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
            root.addView(button("다른 앱 위에 표시 허용하기", () ->
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())))));
    
        }
        {
            LinearLayout root = section(page);
            root.addView(title("런처 아이콘"));
            LinearLayout iconRow = new LinearLayout(this);
            iconRow.setOrientation(LinearLayout.HORIZONTAL);
            int currentIcon = 0;
            try {
                int saved = Prefs.of(this).getInt(Prefs.KEY_ICON, 0);
                if (saved >= 0 && saved < ICON_NAMES.length) currentIcon = saved;
            } catch (ClassCastException ignored) {
                // An incompatible saved value must not prevent opening Settings.
            }
            TextView iconDescription = body("");
            for (int i = 0; i < ICON_RES.length; i++) {
                final int idx = i;
                ImageView iv = new ImageView(this);
                iv.setContentDescription(ICON_NAMES[i]);
                iv.setFocusable(true);
                iv.setImageResource(ICON_RES[i]);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(56), dp(56));
                lp.rightMargin = dp(8);
                iv.setLayoutParams(lp);
                iv.setOnClickListener(v -> {
                    if (setLauncherIcon(idx)) updateIconChoice(iconRow, iconDescription, idx);
                });
                iconRow.addView(iv);
            }
            android.widget.HorizontalScrollView icons = new android.widget.HorizontalScrollView(this);
            icons.addView(iconRow);
            root.addView(icons);
            root.addView(iconDescription);
            updateIconChoice(iconRow, iconDescription, currentIcon);
    
    
        }
        {
            LinearLayout root = section(page);

            root.addView(title("업데이트"));
            root.addView(button("새 버전 확인", () -> UpdateChecker.check(this, true)));
            root.addView(body("앱을 열 때 하루 한 번 GitHub 릴리즈를 확인하고, "
                    + "새 버전이 있으면 알려드립니다."));
    
        }
        {
            LinearLayout root = section(page);

            root.addView(title("개발 예정 기능"));
            root.addView(body("핵심 자동 번역은 무료입니다. 아래 Pro 기능은 준비 중이에요.\n"
                    + "자동 재번역·자막 모드 (영상 자막 따라가기)\n"
                    + "AI 번역 엔진 (문맥 번역, 본인 API 키)\n"
                    + "기록 내보내기·동기화\n"
                    + "만화 모드 (세로쓰기)"));
            root.addView(button("Pro 출시 알림 받기 (GitHub 릴리즈 구독)", () -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                            "https://github.com/WaraGe/AutoScreenTranslate/releases")));
                } catch (Exception ignored) { }
            }));
    
        }
        }
        if (privatePage) getWindow().addFlags(FLAG_SECURE);
        currentScroll = scroll;
        content.removeAllViews();
        content.addView(scroll,new android.widget.FrameLayout.LayoutParams(
                Math.min(dp(740),getResources().getDisplayMetrics().widthPixels),-1,Gravity.CENTER_HORIZONTAL));
        if (!privatePage && (getWindow().getAttributes().flags & FLAG_SECURE) != 0) {
            // Keep the last history frame protected until the replacement is drawn.
            Runnable release = () -> {
                if (currentScroll == scroll && scroll.isAttachedToWindow() && !isDestroyed())
                    getWindow().clearFlags(FLAG_SECURE);
            };
            if (scroll.isHardwareAccelerated()) {
                scroll.getViewTreeObserver().registerFrameCommitCallback(() -> scroll.post(release));
            } else {
                scroll.postOnAnimation(() -> scroll.postOnAnimation(release));
            }
        }
        if (y > 0) scroll.post(() -> scroll.scrollTo(0,y));
    }


    static float parseRate(String raw) {
        String s = raw.trim().replace(',', '.');
        if (!s.matches("[0-9]{1,4}([.][0-9]{1,2})?")) return 0;
        float value = Float.parseFloat(s);
        return value >= 1 && value < 10000 ? value : 0;
    }

    private void showPrivateDialog(android.app.AlertDialog dialog) {
        dialog.getWindow().addFlags(FLAG_SECURE);
        dialog.show();
    }

    private String savedRateText() {
        return new java.math.BigDecimal(Float.toString(Prefs.cnyRate(this)))
                .stripTrailingZeros().toPlainString();
    }

    // Only hand plain text and selection to the next Activity in this process.
    // Never put an unsaved private glossary into the saved-state Bundle or preferences.
    private static final class TextDraft {
        final String text;
        final int start, end;
        TextDraft(EditText input) {
            text = input.getText().toString();
            start = input.getSelectionStart();
            end = input.getSelectionEnd();
        }
        void restore(EditText input) {
            input.setText(text);
            if (start >= 0 && end >= 0)
                input.setSelection(Math.min(start, input.length()), Math.min(end, input.length()));
        }
    }

    private static final class ShoppingDraft {
        final TextDraft terms, rate;
        ShoppingDraft(TextDraft terms, TextDraft rate) {
            this.terms = terms;
            this.rate = rate;
        }
    }

    private EditText rateEditor;
    private TextDraft pendingRate;
    private TextDraft currentRateDraft() {
        return rateEditor == null ? pendingRate : new TextDraft(rateEditor);
    }

    private TextDraft pendingDraft;
    private android.app.AlertDialog termsDialog;
    private EditText termsInput;

    @Override public Object onRetainNonConfigurationInstance() {
        if (index != 1) return null;
        TextDraft terms = termsDialog != null && termsDialog.isShowing()
                ? new TextDraft(termsInput) : pendingDraft;
        return new ShoppingDraft(terms, currentRateDraft());
    }

    private void editTerms(TextDraft draft) {
        if (termsDialog != null && termsDialog.isShowing()) return;
        EditText input = new EditText(this);
        input.setHint("购物车=장바구니\n官方标配=기본 구성");
        input.setMinLines(4);
        input.setMaxLines(10);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(input.getImeOptions() |
                android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        input.setSaveEnabled(false);
        if (draft == null) input.setText(Prefs.of(this).getString(ShoppingTools.CUSTOM, ""));
        else draft.restore(input);
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("개인 용어집")
                .setMessage("한 줄에 중국어=한국어 한 쌍씩 최대 100개를 입력하세요. 쇼핑 용어집을 켜면 일치하는 문구에 먼저 적용됩니다. 이 기기에만 저장됩니다.")
                .setView(input).setNegativeButton("취소", null).setPositiveButton("저장", null).create();
        termsDialog = dialog;
        termsInput = input;
        dialog.setOnDismissListener(closed -> {
            if (termsDialog == closed) {
                termsDialog = null;
                termsInput = null;
            }
        });
        showPrivateDialog(dialog);
        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String raw = input.getText().toString().trim();
            try {
                int count = ShoppingTools.parseTerms(raw).size();
                Prefs.of(this).edit().putString(ShoppingTools.CUSTOM, raw).apply();
                dialog.dismiss();
                Toast.makeText(this, "개인 용어 " + count + "개 저장", Toast.LENGTH_SHORT).show();
            } catch (IllegalArgumentException ex) {
                input.setError(ex.getMessage());
                input.requestFocus();
            }
        });
    }

    private Switch featureSwitch(String label, String key, boolean def) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setTextColor(ThemeUtil.text(this));
        sw.setThumbTintList(controls()); sw.setMinHeight(dp(48));
        sw.setChecked(Prefs.of(this).getBoolean(key, def));
        sw.setOnCheckedChangeListener((v, on) -> {
            Prefs.of(this).edit().putBoolean(key, on).apply();
            if (Prefs.KEY_HISTORY.equals(key) || Prefs.KEY_TTS.equals(key)) buildUi();
        });
        return sw;
    }

    private LinearLayout sliderRow(String label, String key, int min, int max,
                                   String unit) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int cur = Prefs.of(this).getInt(key, key.equals(Prefs.KEY_SCROLL_DELAY)
                ? 600 : key.equals(Prefs.KEY_LABEL_ALPHA) ? 92 : key.startsWith("edge") ? 0 : 100);
        cur = Math.max(min, Math.min(max, cur));
        TextView tv = body(label + ": " + cur + unit);
        // The slider exposes the name and value together in one focus stop.
        tv.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        box.addView(tv);
        SeekBar bar = new SeekBar(this);
        bar.setMinimumHeight(dp(48));
        android.content.res.ColorStateList tint = android.content.res.ColorStateList.valueOf(
                ThemeUtil.isDark(this) ? 0xffadcaff : 0xff435c92);
        bar.setProgressTintList(tint);
        bar.setThumbTintList(tint);
        String spokenUnit = "ms".equals(unit) ? "밀리초" : unit;
        bar.setContentDescription(label);
        bar.setMax(max);
        bar.setMin(min);
        bar.setProgress(cur);
        bar.setStateDescription(cur + spokenUnit);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int val, boolean user) {
                b.setStateDescription(val + spokenUnit);
                tv.setText(label + ": " + val + unit);
                Prefs.of(MainActivity.this).edit().putInt(key, val).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        box.addView(bar);
        return box;
    }

    private static ClipData translationClip(String text) {
        ClipData clip = ClipData.newPlainText("translation", text);
        android.os.PersistableBundle extras = new android.os.PersistableBundle();
        extras.putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true);
        clip.getDescription().setExtras(extras);
        return clip;
    }

    private void copyText(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(translationClip(text));
            if (android.os.Build.VERSION.SDK_INT < 33)
                Toast.makeText(this, "복사했어요", Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onDestroy() {
        if (termsDialog != null) termsDialog.dismiss();
        if (packsDialog != null) packsDialog.dismiss();
        if (packAction != null) {
            modelHandler.removeCallbacks(packAction);
            packAction.cancel();
        }
        cancelStatusCheck();
        if (download != null) {
            download.cancel();
            closeDownload();
        }
        speech.stop();
        super.onDestroy();
    }

    private ComponentName launcher(int index) {
        return new ComponentName(this, getPackageName() + ICON_ALIASES[index]);
    }

    private void updateIconChoice(LinearLayout row, TextView description, int selected) {
        // Keep the horizontal scroll position and accessibility focus on the same views.
        for (int i = 0; i < row.getChildCount(); i++) {
            View icon = row.getChildAt(i);
            icon.setSelected(i == selected);
            if (i == selected) {
                GradientDrawable border = new GradientDrawable();
                border.setCornerRadius(dp(14));
                border.setStroke(dp(3), ThemeUtil.accent());
                icon.setBackground(border);
            } else {
                icon.setBackground(null);
            }
            int inset = i == selected ? dp(3) : 0;
            icon.setPadding(inset, inset, inset, inset);
        }
        description.setText("현재 아이콘: " + ICON_NAMES[selected]
                + "\n아이콘을 누르면 런처 아이콘이 바뀝니다. 잠시 후 반영될 수 있어요.");
    }

    private boolean setLauncherIcon(int idx) {
        PackageManager pm = getPackageManager();
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                java.util.List<PackageManager.ComponentEnabledSetting> changes = new java.util.ArrayList<>();
                for (int i = 0; i < ICON_ALIASES.length; i++) {
                    changes.add(new PackageManager.ComponentEnabledSetting(launcher(i),
                            i == idx ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP));
                }
                pm.setComponentEnabledSettings(changes);
            } else {
                LauncherIcons.switchLegacy(ICON_ALIASES.length, idx, (i, enabled) ->
                        pm.setComponentEnabledSetting(launcher(i),
                                enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                                PackageManager.DONT_KILL_APP));
            }
        } catch (RuntimeException unavailable) {
            Toast.makeText(this, "아이콘 변경을 완료하지 못했어요. 다시 선택해 주세요.",
                    Toast.LENGTH_LONG).show();
            return false;
        }
        Prefs.of(this).edit().putInt(Prefs.KEY_ICON, idx).apply();
        Toast.makeText(this, "아이콘 변경: " + ICON_NAMES[idx], Toast.LENGTH_SHORT).show();
        return true;
    }

    private final android.os.Handler modelHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private ModelRefresh<String> statusCheck;
    private ModelRefresh<Boolean> download;
    private Translator downloadClient;

    private void cancelStatusCheck() {
        if (statusCheck == null) return;
        modelHandler.removeCallbacks(statusCheck);
        statusCheck.cancel();
        statusCheck = null;
    }

    private void chooseLanguage(boolean source) {
        ReadingMode from = Prefs.source(this), to = Prefs.target(this);
        ReadingMode[] modes = ReadingMode.values();
        String[] names = new String[modes.length];
        for (int i = 0; i < modes.length; i++) names[i] = modes[i].title;
        new android.app.AlertDialog.Builder(this).setTitle(source ? "원문 언어" : "번역 언어")
                .setSingleChoiceItems(names, (source ? from : to).ordinal(), (dialog, which) -> {
                    dialog.dismiss();
                    ReadingMode next = modes[which];
                    if (next == (source ? from : to)) return;
                    if (next == (source ? to : from)) changePair(to, from);
                    else changePair(source ? next : from, source ? to : next);
                }).setNegativeButton("취소", null).show();
    }

    private void changePair(ReadingMode from, ReadingMode to) {
        cancelStatusCheck();
        if (download != null) { download.cancel(); closeDownload(); }
        Prefs.direction(this, from, to);
        showPage();
    }

    private android.app.AlertDialog packsDialog;
    private ModelRefresh<Boolean> packAction;
    private java.util.EnumSet<ReadingMode> installed;

    private void showPacks() {
        if (packAction != null || download != null) {
            Toast.makeText(this, "언어팩 작업이 진행 중입니다", Toast.LENGTH_SHORT).show();
            return;
        }
        refreshModelStatus(true);
    }

    private void displayPacks() {
        ReadingMode[] modes = ReadingMode.values();
        String[] labels = new String[modes.length];
        for (int i = 0; i < modes.length; i++) {
            ReadingMode mode = modes[i];
            String status = mode == ReadingMode.ENGLISH ? "기본 제공"
                    : !installed.contains(mode) ? "다운로드"
                    : inUse(mode) ? "설치됨 · 사용 중" : "설치됨 · 삭제";
            labels[i] = mode.title + "  ·  " + status;
        }
        packsDialog = new android.app.AlertDialog.Builder(this).setTitle("오프라인 언어팩")
                .setItems(labels, (d, i) -> {
                    ReadingMode mode = modes[i];
                    if (mode == ReadingMode.ENGLISH) return;
                    boolean remove = installed.contains(mode);
                    if (remove && inUse(mode)) {
                        Toast.makeText(this, "사용 중인 언어는 변경 후 삭제할 수 있습니다", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    packsDialog = new android.app.AlertDialog.Builder(this)
                            .setTitle(mode.title + (remove ? " 언어팩 삭제" : " 언어팩 다운로드"))
                            .setMessage(remove ? "번역 기록은 유지됩니다. 나중에 다시 받을 수 있습니다."
                                    : "모바일 데이터가 사용될 수 있습니다. Wi-Fi 연결을 권장합니다.")
                            .setPositiveButton(remove ? "삭제" : "다운로드", (dialog, which) -> managePack(mode, remove))
                            .setNegativeButton("취소", null).show();
                }).setNegativeButton("닫기", null).show();
    }

    private boolean inUse(ReadingMode mode) {
        return mode == Prefs.source(this) || mode == Prefs.target(this);
    }

    private void managePack(ReadingMode mode, boolean remove) {
        if (packAction != null || download != null || (remove && inUse(mode))) return;
        cancelStatusCheck();
        installed = null;
        ModelRefresh<Boolean> operation = new ModelRefresh<>(success -> {
            modelHandler.removeCallbacks(packAction);
            packAction = null;
            if (isDestroyed() || isFinishing()) return;
            if (Boolean.TRUE.equals(success) && !remove)
                Prefs.of(this).edit().putLong("model_ready_time", System.currentTimeMillis()).apply();
            String result = success == null ? "상태 확인 시간 초과" : !success ? "작업 실패"
                    : remove ? "삭제 완료" : "설치 완료";
            Toast.makeText(this, mode.title + " 언어팩 " + result, Toast.LENGTH_LONG).show();
            refreshModelStatus();
        });
        packAction = operation;
        modelHandler.postDelayed(operation, ModelRefresh.DOWNLOAD_TIMEOUT_MS);
        modelStatus.setText(mode.title + (remove ? " 삭제 중…" : " 다운로드 중…"));
        TranslationDispatch.start(() -> {
            RemoteModelManager manager = RemoteModelManager.getInstance();
            TranslateRemoteModel model = OfflinePacks.model(mode);
            com.google.android.gms.tasks.Task<Void> task = remove ? manager.deleteDownloadedModel(model)
                    : manager.download(model, new DownloadConditions.Builder().build());
            task.addOnCompleteListener(done -> operation.finish(done.isSuccessful()));
        }, () -> operation.finish(false));
    }

    private void chooseApps() {
        java.util.Set<String> picked = new java.util.HashSet<>(Prefs.apps(this));
        java.util.Map<String, String> names = new java.util.HashMap<>();
        for (String pkg : picked) names.put(pkg, pkg);
        android.content.pm.PackageManager pm = getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (android.content.pm.ResolveInfo info : pm.queryIntentActivities(intent, 0)) {
            String pkg = info.activityInfo.packageName;
            if (!getPackageName().equals(pkg) && !ShopSettings.supports(pkg, true, true))
                names.put(pkg, info.loadLabel(pm) + "  ·  " + pkg);
        }
        java.util.List<String> ids = new java.util.ArrayList<>(names.keySet());
        java.text.Collator order = java.text.Collator.getInstance();
        ids.sort((a, b) -> order.compare(names.get(a), names.get(b)));
        String[] labels = new String[ids.size()];
        boolean[] checked = new boolean[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            labels[i] = names.get(ids.get(i));
            checked[i] = picked.contains(ids.get(i));
        }
        showPrivateDialog(new android.app.AlertDialog.Builder(this).setTitle("추가 앱 선택")
                .setMultiChoiceItems(labels, checked, (dialog, i, on) -> {
                    if (on) picked.add(ids.get(i)); else picked.remove(ids.get(i));
                }).setNegativeButton("취소", null)
                .setPositiveButton("저장", (dialog, which) -> {
                    Prefs.of(this).edit().putStringSet(Prefs.APPS, picked).apply();
                    showPage();
                }).create());
    }

    private void refreshModelStatus() { refreshModelStatus(false); }

    private void refreshModelStatus(boolean openPacks) {
        cancelStatusCheck();
        if (packAction != null) {
            modelStatus.setText("언어팩 작업 진행 중…");
            return;
        }
        if (download != null) {
            modelStatus.setText(Prefs.source(this).title + " → " + Prefs.target(this).title + " 다운로드 중…");
            return;
        }
        ModelRefresh<String> check = new ModelRefresh<>(message -> {
            modelHandler.removeCallbacks(statusCheck);
            statusCheck = null;
            if (!isDestroyed() && !isFinishing()) {
                modelStatus.setText(message == null ? "모델 상태 확인 실패" : message);
                if (openPacks && index == 0 && hasWindowFocus()) {
                    if (message != null) displayPacks();
                    else Toast.makeText(this, "언어팩을 확인하지 못했습니다", Toast.LENGTH_SHORT).show();
                }
            }
        });
        statusCheck = check;
        modelHandler.postDelayed(check, 10_000L);
        TranslationDispatch.start(() -> queryModels(check), check);
    }

    private void queryModels(ModelRefresh<String> check) {
        ReadingMode from = Prefs.source(this), to = Prefs.target(this);
        OfflinePacks.installed().addOnCompleteListener(task -> {
            if (statusCheck != check) return;
            if (!task.isSuccessful()) { check.run(); return; }
            installed = task.getResult();
            String missing = installed.contains(from) ? to.title : installed.contains(to)
                    ? from.title : from.title + "·" + to.title;
            check.finish(installed.contains(from) && installed.contains(to)
                    ? from.title + " → " + to.title + " 준비 완료 · 오프라인 번역 가능"
                    : missing + " 언어팩이 필요합니다. 아래 버튼으로 다운로드하세요.");
        });
    }

    private void closeDownload() {
        modelHandler.removeCallbacks(download);
        download = null;
        Translator client = downloadClient;
        downloadClient = null;
        if (client != null) {
            try { client.close(); } catch (RuntimeException ignored) {}
        }
    }

    private void downloadModel() {
        if (download != null || packAction != null) return;
        ModelRefresh<Boolean> attempt = new ModelRefresh<>(success -> {
            closeDownload();
            if (isDestroyed() || isFinishing()) return;
            if (Boolean.TRUE.equals(success)) {
                Prefs.of(this).edit().putLong("model_ready_time", System.currentTimeMillis()).apply();
            }
            String message = success == null ? "모델 준비가 지연되고 있습니다. 다시 시도해 주세요"
                    : success ? "번역 모델 준비 완료" : "다운로드 실패. 네트워크를 확인하세요";
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            refreshModelStatus();
        });
        download = attempt;
        refreshModelStatus();
        modelHandler.postDelayed(attempt, ModelRefresh.DOWNLOAD_TIMEOUT_MS);
        TranslationDispatch.start(() -> {
            downloadClient = OfflinePacks.client(Prefs.source(this), Prefs.target(this));
            downloadClient.downloadModelIfNeeded(new DownloadConditions.Builder().build())
                    .addOnCompleteListener(task -> attempt.finish(task.isSuccessful()));
        }, () -> attempt.finish(false));
    }
}
