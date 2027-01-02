#!/usr/bin/env bash
set -euo pipefail
# A separate, local-only target. No store login or real shopping data.
tools="$ANDROID_HOME/build-tools/35.0.0"
jar="$ANDROID_HOME/platforms/android-35/android.jar"
dir=$(mktemp -d)
cp tests/Probe.java "$dir/"
cd "$dir"
cat > AndroidManifest.xml <<'EOF'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="test.ast.fixture">
  <uses-sdk android:minSdkVersion="30" android:targetSdkVersion="35" />
  <queries><package android:name="io.github.warage.autoscreentranslate"/></queries>
  <instrumentation android:name=".Probe" android:targetPackage="test.ast.fixture" />
  <application android:theme="@android:style/Theme.Material.Light.NoActionBar">
    <activity android:name=".Korean" android:taskAffinity="test.ast.korean" android:windowSoftInputMode="stateAlwaysHidden" android:exported="true"/>
    <activity android:name=".Single" android:windowSoftInputMode="stateAlwaysHidden" android:exported="true"/>
    <activity android:name=".Changing" android:windowSoftInputMode="stateAlwaysHidden" android:exported="true"/>
    <activity android:name=".Dynamic" android:windowSoftInputMode="stateAlwaysHidden" android:exported="true"/>
    <activity android:name=".Sensitive" android:windowSoftInputMode="stateAlwaysHidden" android:exported="true"/>
    <activity android:name=".Shop" android:configChanges="orientation|screenSize" android:windowSoftInputMode="stateAlwaysHidden" android:exported="true"/>
  </application>
</manifest>
EOF
cat > Shop.java <<'EOF'
package test.ast.fixture;
public class Shop extends android.app.Activity {
    protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        android.widget.TextView t = new android.widget.TextView(this);
        t.setGravity(17);
        t.setOnClickListener(view -> view.setSelected(!view.isSelected()));
        t.setTextSize(34);
        t.setTextColor(0xff111111);
        t.setBackgroundColor(0xffffffff);
        t.setText("购物车\\n\\n¥ 299.00\\n\\n12GB + 256GB".replace("\\n", "\n"));
        android.widget.ScrollView list = new android.widget.ScrollView(this);
        t.setHeight(getResources().getDisplayMetrics().heightPixels + 180);
        list.addView(t);
        if (this instanceof Dynamic) {
            android.widget.LinearLayout container = new android.widget.LinearLayout(this);
            container.setOrientation(1);
            container.setPadding(24,200,24,0);
            android.widget.Button reveal = new android.widget.Button(this);
            reveal.setText("Reveal password field");
            container.addView(reveal);
            container.addView(list);
            reveal.setOnClickListener(v -> {
                android.widget.EditText secret = new android.widget.EditText(this);
                secret.setInputType(129);
                secret.setHint("Dynamic password");
                container.addView(secret,1);
                android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
                Runnable churn = new Runnable() {
                    int count = 0;
                    public void run() {
                        reveal.setText("Reveal password field " + count++);
                        if (count < 120) handler.postDelayed(this, 35);
                    }
                };
                handler.post(churn);
            });
            setContentView(container);
        } else if (this instanceof Sensitive) {
            android.widget.LinearLayout box = new android.widget.LinearLayout(this);
            box.setOrientation(1);
            box.setPadding(24,200,24,0);
            android.widget.EditText secret = new android.widget.EditText(this);
            secret.setHint("Password fixture");
            android.widget.TextView marker = new android.widget.TextView(this);
            boolean revealed = getIntent().getBooleanExtra("revealed", false);
            marker.setText(revealed ? "Revealed field test" : "Sensitive field test");
            box.addView(marker);
            if (revealed) {
                secret.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                // Simulate a custom control that reports the type but omits the flag.
                secret.setAccessibilityDelegate(new android.view.View.AccessibilityDelegate() {
                    @Override public void onInitializeAccessibilityNodeInfo(android.view.View host,
                            android.view.accessibility.AccessibilityNodeInfo info) {
                        super.onInitializeAccessibilityNodeInfo(host, info);
                        info.setPassword(false);
                    }
                });
            } else secret.setInputType(129);
            box.addView(secret);
            box.addView(list);
            setContentView(box);
        } else setContentView(list);
        list.postDelayed(() -> list.scrollTo(0, 130), 1800);
    }
}
EOF
cat > Changing.java <<'EOF'
package test.ast.fixture;
public final class Changing extends android.app.Activity {
    static java.lang.ref.WeakReference<android.widget.TextView> option;
    protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(24, 200, 24, 0);
        android.widget.Button button = new android.widget.Button(this);
        button.setText("Change option");
        box.addView(button);
        android.widget.TextView t = new android.widget.TextView(this);
        t.setGravity(17); t.setTextSize(60); t.setTextColor(0xff111111);
        t.setBackgroundColor(0xffffffff);
        t.setText("红");
        option = new java.lang.ref.WeakReference<>(t);
        box.addView(t, new android.widget.LinearLayout.LayoutParams(-1, 500));
        button.setOnClickListener(v -> t.setText("红".contentEquals(t.getText()) ? "黑" : "红"));
        setContentView(box);
    }
}
EOF
cat > Single.java <<'EOF'
package test.ast.fixture;
public class Single extends android.app.Activity {
    protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        android.widget.TextView t = new android.widget.TextView(this);
        t.setGravity(17);
        t.setTextSize(60);
        t.setTextColor(0xff111111);
        t.setBackgroundColor(0xffffffff);
        t.setText(this instanceof Korean ? "장바구니" : "红");
        setContentView(t);
    }
}
EOF
cat > Korean.java <<'EOF'
package test.ast.fixture;
public final class Korean extends Single {}
EOF
cat > Dynamic.java <<'EOF'
package test.ast.fixture;
public final class Dynamic extends Shop {}
EOF
cat > Sensitive.java <<'EOF'
package test.ast.fixture;
public final class Sensitive extends Shop {}
EOF
javac --release 8 -cp "$jar" Shop.java Sensitive.java Dynamic.java Single.java Korean.java Changing.java Probe.java
"$tools/d8" --min-api 30 --lib "$jar" Shop*.class Sensitive.class Dynamic.class Single.class Korean.class Changing.class Probe*.class
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml -o shop.apk
zip -q shop.apk classes.dex
keytool -genkeypair -keystore fixture.p12 -storepass android -keypass android -alias fixture -keyalg RSA -validity 1 -dname CN=Test
"$tools/apksigner" sign --ks fixture.p12 --ks-pass pass:android shop.apk
adb install --no-incremental -r shop.apk
