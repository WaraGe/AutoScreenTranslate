package io.github.warage.autoscreentranslate;
final class DockPosition {
    // Offsets are measured from END and BOTTOM, including in RTL.
    static int oppositeEdge(int offset, int screen, int view, int margin) {
        int end = clamp(screen, screen, view);
        int inset = Math.min(end / 4, Math.max(0, margin));
        return offset <= end / 2 ? end - inset : inset;
    }

    static boolean pastSlop(int dx, int dy, int slop) {
        return (long) dx * dx + (long) dy * dy > (long) slop * slop;
    }

    static int clamp(int offset, int screen, int view) {
        return Math.max(0, Math.min(offset, Math.max(0, screen - Math.max(0,view))));
    }
}
