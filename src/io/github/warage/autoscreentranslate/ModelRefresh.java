package io.github.warage.autoscreentranslate;

import java.util.function.Consumer;

/** One main-thread model operation. An expired SDK listener no longer retains its owner. */
final class ModelRefresh<T> implements Runnable {
    static final long DOWNLOAD_TIMEOUT_MS = 120_000L;
    private Consumer<T> result;

    ModelRefresh(Consumer<T> result) {
        this.result = result;
    }

    void finish(T value) {
        Consumer<T> deliver = result;
        result = null;
        if (deliver != null) deliver.accept(value);
    }

    @Override public void run() { finish(null); }
    void cancel() { result = null; }

    static boolean shouldRefresh(boolean ready, boolean showingOriginal, boolean pickerOpen, boolean current) {
        return ready && !showingOriginal && !pickerOpen && current;
    }
}
