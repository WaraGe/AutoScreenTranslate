package io.github.warage.autoscreentranslate;
public final class ModelRefreshTest {
    public static void main(String[] args) {
        assert ModelRefresh.shouldRefresh(true,false,false,true);
        assert !ModelRefresh.shouldRefresh(false,false,false,true);
        assert !ModelRefresh.shouldRefresh(true,true,false,true);
        assert !ModelRefresh.shouldRefresh(true,false,true,true);
        assert !ModelRefresh.shouldRefresh(true,false,false,false);
        StringBuilder events = new StringBuilder();
        java.util.function.Consumer<Boolean> result = ok -> events.append(ok == null ? "timeout" : ok ? "ready" : "failed");
        ModelRefresh<Boolean> expired = new ModelRefresh<>(result);
        expired.run();
        ModelRefresh<Boolean> retry = new ModelRefresh<>(result);
        expired.finish(true);
        expired.run();
        retry.finish(true);
        retry.run();
        retry.finish(false);
        assert events.toString().equals("timeoutready");
        ModelRefresh<Boolean> cancelled = new ModelRefresh<>(result);
        cancelled.cancel();
        cancelled.finish(true);
        cancelled.run();
        ModelRefresh<Boolean> rejected = new ModelRefresh<>(result);
        TranslationDispatch.start(() -> { throw new IllegalStateException(); }, () -> rejected.finish(false));
        rejected.run();
        assert events.toString().equals("timeoutreadyfailed");
        System.out.println("ModelRefreshTest passed");
    }
}
