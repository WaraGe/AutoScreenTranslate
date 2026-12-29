package io.github.warage.autoscreentranslate;
final class ModelRefresh {
    static boolean shouldRefresh(boolean ready, boolean showingOriginal, boolean pickerOpen, boolean current) {
        return ready && !showingOriginal && !pickerOpen && current;
    }
}
