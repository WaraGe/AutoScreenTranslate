// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** One frame's translation callbacks. All methods run on the main thread. */
final class TranslationDispatch implements Runnable {
    private final Map<Integer, Consumer<String>> pending = new LinkedHashMap<>();
    private int nextId;
    private Runnable completion;

    // A native task retains only the ticket and this dispatcher. Clearing the
    // map releases the frame's text, views and service even for a lost callback.
    Consumer<String> ticket(Consumer<String> deliver) {
        int id = nextId++;
        pending.put(id, deliver);
        return value -> {
            Consumer<String> slot = pending.remove(id);
            if (slot == null) return;
            slot.accept(value);
            finishIfReady();
        };
    }

    // Register after the loop so synchronous failures cannot finish early.
    void seal(Runnable done) {
        completion = done;
        finishIfReady();
    }

    private void finishIfReady() {
        if (completion == null || !pending.isEmpty()) return;
        Runnable done = completion;
        completion = null;
        done.run();
    }

    // Deadline: use local price/unit fallbacks for unfinished translations.
    @Override public void run() {
        for (Consumer<String> slot : pending.values()) slot.accept(null);
        pending.clear();
        finishIfReady();
    }

    // The caller invalidates the request first. Release the capture queue
    // without emitting fallback text for an abandoned screen.
    void cancel() {
        pending.clear();
        finishIfReady();
    }


    static void start(Runnable submit, Runnable failed) {
        try {
            submit.run();
        } catch (RuntimeException error) {
            failed.run();
        }
    }
}
