// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

/** Main thread except isLatest(). Keep at most one capture in flight and one ready replacement. */
final class CaptureQueue {
    // Store only identity and display bounds, never the accessibility node.
    static final class Window {
        final int id, left, top, right, bottom;

        Window(int id, int left, int top, int right, int bottom) {
            this.id = id;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    }

    static final class Request {
        final String pkg;
        final boolean manual;
        final Window manualTarget;
        private boolean retried;
        private Window window;

        // A manual request belongs to the pane at the time of the gesture.
        // Automatic requests bind after scrolling settles, before capture.
        boolean acceptWindow(int id, int l, int t, int r, int b) {
            if (id < 0 || l >= r || t >= b) return false;
            if (window == null) window = new Window(id, l, t, r, b);
            return window.id == id && window.left == l && window.top == t
                    && window.right == r && window.bottom == b;
        }

        Request(String pkg, Window manualTarget) {
            this.pkg = pkg;
            this.manualTarget = manualTarget;
            this.manual = manualTarget != null;
            this.window = manualTarget;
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

    Request schedule(String pkg, Window manualTarget) {
        ready = null;
        return latest = new Request(pkg, manualTarget);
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
