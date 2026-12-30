// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import java.util.BitSet;

public final class LauncherIconsTest {
    public static void main(String[] args) {
        for (int old = 0; old < 6; old++) {
            for (int target = 0; target < 6; target++) {
                for (int fail = 0; fail <= 6; fail++) exercise(old, target, fail);
            }
        }
        for (int invalid : new int[]{-1, 6}) {
            try {
                LauncherIcons.switchLegacy(6, invalid, (i, on) -> { throw new AssertionError(); });
                throw new AssertionError("Invalid index accepted");
            } catch (IllegalArgumentException expected) {}
        }
        System.out.println("Launcher alias interruption checks passed");
    }

    private static void exercise(int old, int target, int fail) {
        BitSet active = new BitSet();
        active.set(old);
        int[] calls = {0};
        try {
            LauncherIcons.switchLegacy(6, target, (i, enabled) -> {
                if (calls[0]++ == fail) throw new SecurityException();
                active.set(i, enabled);
                assert !active.isEmpty();
            });
            assert fail == 6;
        } catch (SecurityException expected) {
            assert active.get(fail == 0 ? old : target);
            LauncherIcons.switchLegacy(6, target, active::set);
        }
        assert active.cardinality() == 1 && active.get(target);
    }
}
