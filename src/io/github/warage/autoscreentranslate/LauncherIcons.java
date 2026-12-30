// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

final class LauncherIcons {
    private LauncherIcons() {}

    interface Change {
        void apply(int index, boolean enabled);
    }

    // Before Android 13 the PackageManager cannot switch aliases atomically.
    // At every interruption point either the old or the new icon must launch.
    static void switchLegacy(int count, int target, Change change) {
        if (target < 0 || target >= count) throw new IllegalArgumentException();
        change.apply(target, true);
        for (int i = 0; i < count; i++) {
            if (i != target) change.apply(i, false);
        }
    }
}
