// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

public final class SpeechSessionTest {
    public static void main(String[] args) {
        StringBuilder output = new StringBuilder();
        SpeechSession abandoned = new SpeechSession(output::append);
        abandoned.request("private");
        abandoned.cancel();
        SpeechSession next = new SpeechSession(output::append);
        next.request("first");
        next.request("second");
        abandoned.initialized();
        abandoned.request("stale");
        assert output.length() == 0;
        next.initialized();
        next.initialized();
        assert "second".contentEquals(output);
        next.request("third");
        next.cancel();
        next.request("fourth");
        assert "secondthird".contentEquals(output);
        System.out.println("SpeechSessionTest passed");
    }
}
