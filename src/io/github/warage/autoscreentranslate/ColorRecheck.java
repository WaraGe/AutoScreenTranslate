// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.os.Handler;
import java.util.function.Consumer;

/** Main-thread deadline for one optional OCR tile. Null keeps the first pass. */
final class ColorRecheck implements Runnable, Consumer<String> {
    // A valid second pass can take over two seconds on slower devices.
    // Successful results still dispatch immediately.
    private static final long TIMEOUT_MS = 3500L;
    private final Handler handler;
    private Consumer<String> deliver;

    ColorRecheck(Handler handler, Consumer<String> deliver) {
        this.handler = handler;
        this.deliver = deliver;
        handler.postDelayed(this, TIMEOUT_MS);
    }

    @Override public void run() { accept(null); }

    @Override public void accept(String text) {
        Consumer<String> callback = deliver;
        if (callback == null) return;
        // Release the service and first-pass text even if ML Kit never replies.
        deliver = null;
        handler.removeCallbacks(this);
        String color = text == null ? null : ShoppingTools.normalizeKey(text);
        callback.accept(color != null && ShoppingTools.knownColor(color) ? color : null);
    }
}
