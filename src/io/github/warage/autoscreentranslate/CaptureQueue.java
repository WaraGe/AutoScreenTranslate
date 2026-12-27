// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

/** Main thread only. Keep at most one capture in flight and one ready replacement. */
final class CaptureQueue {
    static final class Request {
        final String pkg;
        final boolean manual;
        Request(String pkg, boolean manual) {
            this.pkg = pkg;
            this.manual = manual;
        }
    }

    private Request latest, running, ready;

    void invalidate() { latest = ready = null; }

    Request schedule(String pkg, boolean manual) {
        ready = null;
        return latest = new Request(pkg, manual);
    }

    boolean current(Request r, String pkg, boolean enabled) {
        return r != null && r == latest && r.pkg.equals(pkg) && (r.manual || enabled);
    }

    Request start(Request r) {
        if (r == null || r != latest) return null;
        if (running != null) {
            if (r != running) ready = r;
            return null;
        }
        return running = r;
    }

    Request finish(Request r) {
        if (r != running) return null;
        running = null;
        Request next = ready;
        ready = null;
        return next;
    }
}
