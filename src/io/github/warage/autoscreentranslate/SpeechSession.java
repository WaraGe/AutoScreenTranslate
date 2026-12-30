// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import java.util.function.Consumer;

/** Main-thread requests for a single engine instance. Discard callbacks after leaving history. */
final class SpeechSession {
    private Consumer<String> play;
    private String pending;
    private boolean ready;

    SpeechSession(Consumer<String> play) { this.play = play; }

    void request(String text) {
        if (play == null) return;
        if (ready) play.accept(text);
        else pending = text;
    }

    void initialized() {
        if (play == null || ready) return;
        ready = true;
        String text = pending;
        pending = null;
        if (text != null) play.accept(text);
    }

    void cancel() {
        pending = null;
        play = null;
    }
}
