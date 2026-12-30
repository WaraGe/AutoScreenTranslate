// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.widget.Toast;
import java.util.Locale;
import java.util.Set;

/** Only hand history text to a Korean voice advertised as installed and offline. */
final class HistorySpeech {
    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::unavailable;
    private TextToSpeech engine;
    private SpeechSession session;

    HistorySpeech(Context context) { app = context.getApplicationContext(); }

    void request(String text) {
        if (!Prefs.history(app) || !Prefs.tts(app)) {
            stop();
            return;
        }
        if (session != null) {
            session.request(text);
            return;
        }
        SpeechSession attempt = new SpeechSession(this::play);
        session = attempt;
        attempt.request(text);
        main.postDelayed(timeout, 10_000L);
        try {
            // Initialization can fail synchronously, before assignment to engine.
            engine = new TextToSpeech(app, status -> main.post(() -> {
                if (session != attempt) return;
                main.removeCallbacks(timeout);
                if (status == TextToSpeech.SUCCESS) attempt.initialized();
                else unavailable();
            }));
        } catch (RuntimeException e) {
            unavailable();
        }
    }

    private static boolean localKorean(Voice voice) {
        return voice != null && voice.getLocale() != null
                && Locale.KOREAN.getLanguage().equals(voice.getLocale().getLanguage())
                && !voice.isNetworkConnectionRequired() && voice.getFeatures() != null
                && !voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED);
    }

    static Voice select(Voice current, Set<Voice> voices) {
        if (localKorean(current)) return current;
        Voice best = null;
        if (voices != null) {
            for (Voice voice : voices) {
                if (localKorean(voice) && (best == null || voice.getQuality() > best.getQuality()))
                    best = voice;
            }
        }
        return best;
    }

    private void play(String text) {
        if (!Prefs.history(app) || !Prefs.tts(app)) {
            stop();
            return;
        }
        try {
            Voice current = engine.getVoice();
            Voice selected = localKorean(current) ? current : select(current, engine.getVoices());
            if (selected != null && (selected == current || engine.setVoice(selected) == TextToSpeech.SUCCESS)
                    && localKorean(engine.getVoice())
                    && engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ast") == TextToSpeech.SUCCESS)
                return;
        } catch (RuntimeException ignored) {
            // An unavailable or disconnected TTS service can be retried on the next tap.
        }
        unavailable();
    }

    private void unavailable() {
        stop();
        Toast.makeText(app, "읽을 수 없습니다. 기기의 한국어 오프라인 음성 설정을 확인해 주세요.",
                Toast.LENGTH_LONG).show();
    }

    void stop() {
        main.removeCallbacks(timeout);
        if (session != null) session.cancel();
        session = null;
        TextToSpeech old = engine;
        engine = null;
        if (old != null) {
            try { old.stop(); } catch (RuntimeException ignored) {}
            try { old.shutdown(); } catch (RuntimeException ignored) {}
        }
    }
}
