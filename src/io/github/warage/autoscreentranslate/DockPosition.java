package io.github.warage.autoscreentranslate;
final class DockPosition {
    static int clamp(int offset, int screen, int view) {
        return Math.max(0, Math.min(offset, Math.max(0, screen - Math.max(0,view))));
    }
}
