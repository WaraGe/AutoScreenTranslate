// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

/** Recover accounting when an asynchronous translation cannot be started. */
final class TranslationDispatch {
    static void start(Runnable submit, Runnable failed) {
        try {
            submit.run();
        } catch (RuntimeException error) {
            failed.run();
        }
    }
}
