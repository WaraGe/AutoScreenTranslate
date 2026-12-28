package io.github.warage.autoscreentranslate;
final class ModelRefresh {
    static boolean shouldRefresh(boolean ready, boolean touched, boolean pickerOpen, boolean current) {
        return ready && !touched && !pickerOpen && current;
    }
}
