// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

/** Main thread except isLatest(). Keep at most one capture in flight and one ready replacement. */
final class CaptureQueue {
    static final class Request {
        final String pkg;
        final boolean manual;
        private boolean retried;
        private int windowId = -1;

        private int left, top, right, bottom;

        // A split-screen divider can move without changing the window ID.
        // Pin both before capture and reject stale frames, including retries.
        boolean acceptWindow(int id, int l, int t, int r, int b) {
            if (id < 0 || l >= r || t >= b) return false;
            if (windowId < 0) {
                windowId = id;
                left = l;
                top = t;
                right = r;
                bottom = b;
            }
            return windowId == id && left == l && top == t && right == r && bottom == b;
        }

        Request(String pkg, boolean manual) {
            this.pkg = pkg;
            this.manual = manual;
        }
    }

    private volatile Request latest;
    private Request running, ready;

    // The screenshot worker can drop stale buffers before copying pixels.
    // The main thread still checks the window and privacy rules before OCR.
    boolean isLatest(Request request) {
        return request != null && request == latest;
    }

    void invalidate() { latest = ready = null; }

    Request schedule(String pkg, boolean manual) {
        ready = null;
        return latest = new Request(pkg, manual);
    }

    boolean current(Request r, String pkg, boolean enabled) {
        return isLatest(r) && r.pkg.equals(pkg) && (r.manual || enabled);
    }

    Request start(Request r) {
        if (r == null || r != latest) return null;
        if (running != null) {
            if (r != running) ready = r;
            return null;
        }
        return running = r;
    }

    // Allow exactly one retry for a transient capture error, never for a
    // superseded request. The caller must still revalidate the screen.
    boolean retry(Request r) {
        if (r == null || r != running || r != latest || r.retried) return false;
        r.retried = true;
        running = null;
        return true;
    }

    // A missing callback must not own the queue forever. Expiry ends the
    // request; it never retries a screenshot or invalidates its replacement.
    Request expire(Request r) {
        if (r == null || r != running) return null;
        if (r == latest) latest = null;
        return finish(r);
    }

    Request finish(Request r) {
        if (r != running) return null;
        running = null;
        Request next = ready;
        ready = null;
        return next;
    }
}
