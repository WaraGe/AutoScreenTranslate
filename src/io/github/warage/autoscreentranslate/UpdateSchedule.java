package io.github.warage.autoscreentranslate;
final class UpdateSchedule {
    static boolean shouldCheck(long now, long lastSuccess, long lastAttempt, boolean manual) {
        if (manual) return true;
        return !recent(now,lastSuccess,24L*60*60*1000) && !recent(now,lastAttempt,15L*60*1000);
    }
    private static boolean recent(long now,long then,long window) {
        return then > 0 && now >= then && now - then < window;
    }
}
