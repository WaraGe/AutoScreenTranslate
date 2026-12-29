// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

public final class CaptureQueueTest {
    public static void main(String[] args) {
        CaptureQueue q = new CaptureQueue();
        CaptureQueue.Request a = q.schedule("shop", false);
        assert q.start(a) == a;
        assert q.current(a, "shop", true);
        assert !a.acceptWindow(2, 10, 20, 10, 60);
        assert !a.acceptWindow(2, 10, 20, 50, 15);
        assert !a.acceptWindow(-1, 10, 20, 300, 400);
        assert a.acceptWindow(0, 10, 20, 300, 400);
        assert !a.acceptWindow(1, 10, 20, 300, 400);
        assert a.acceptWindow(0, 10, 20, 300, 400);
        assert !q.current(a, "other", true);
        assert !q.current(a, "shop", false);
        CaptureQueue.Request b = q.schedule("shop", false);
        assert !q.current(a, "shop", true);
        assert q.start(b) == null;
        CaptureQueue.Request c = q.schedule("shop", false);
        assert q.start(c) == null;
        assert q.finish(a) == c;
        assert q.start(c) == c;
        assert q.finish(a) == null;
        CaptureQueue.Request d = q.schedule("shop", false);
        assert q.start(d) == null;
        q.invalidate();
        assert q.finish(c) == null;
        assert q.start(d) == null;
        CaptureQueue.Request once = q.schedule("shop", true);
        assert q.current(once, "shop", false);
        assert q.start(once) == once;
        CaptureQueue.Request delayed = q.schedule("shop", false);
        assert q.finish(once) == null; // replacement still debouncing
        assert q.start(delayed) == delayed;
        assert q.finish(delayed) == null;
        q.invalidate();
        assert !q.current(delayed, "shop", true);
        CaptureQueue.Request retry = q.schedule("shop", true);
        assert !q.retry(retry);
        assert q.start(retry) == retry;
        assert retry.acceptWindow(12, 10, 20, 300, 400);
        assert q.retry(retry);
        assert !retry.acceptWindow(12, 30, 20, 300, 400);
        assert !retry.acceptWindow(12, 10, 60, 300, 400);
        assert !retry.acceptWindow(12, 10, 20, 250, 400);
        assert !retry.acceptWindow(12, 10, 20, 300, 350);
        assert !retry.acceptWindow(13, 10, 20, 300, 400);
        assert retry.acceptWindow(12, 10, 20, 300, 400);
        assert q.start(retry) == retry;
        assert !q.retry(retry);
        CaptureQueue.Request newer = q.schedule("other", false);
        assert q.start(newer) == null;
        assert !q.retry(retry);
        assert q.finish(retry) == newer;
        assert q.start(newer) == newer;
        assert newer.acceptWindow(13, 10, 20, 300, 400);
        assert q.retry(newer);
        q.invalidate();
        assert q.start(newer) == null;
        CaptureQueue failing = new CaptureQueue();
        CaptureQueue.Request broken = failing.schedule("shop", true);
        assert failing.start(broken) == broken;
        assert failing.retry(broken);
        assert failing.start(broken) == broken;
        assert !failing.retry(broken);
        assert failing.finish(broken) == null;
        CaptureQueue.Request afterFailure = failing.schedule("shop", true);
        assert failing.start(afterFailure) == afterFailure;
        CaptureQueue errors = new CaptureQueue();
        CaptureQueue.Request bad = errors.schedule("shop", true);
        assert errors.start(bad) == bad;
        int[] failures = {0};
        TranslationDispatch.start(() -> { throw new IllegalStateException("simulated"); }, () -> {
            failures[0]++;
            errors.finish(bad);
        });
        assert failures[0] == 1;
        CaptureQueue.Request after = errors.schedule("shop", true);
        assert errors.start(after) == after;
        TranslationDispatch.start(() -> {}, () -> { throw new AssertionError("unexpected failure"); });
        assert errors.finish(after) == null;
        System.out.println("CaptureQueueTest passed");
    }
}
