// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.graphics.Bitmap;

/** Owns the supplied bitmap; releases intermediates on both success and failure. */
final class CaptureBitmap {
    static final class Frame {
        final Bitmap input;
        final float inverseScale;
        final int height, left, top;
        Frame(Bitmap input, float inverseScale, int height, int left, int top) {
            this.input = input;
            this.inverseScale = inverseScale;
            this.height = height;
            this.left = left;
            this.top = top;
        }
    }

    // Mask the app's own overlay before cropping or scaling. Both rectangles
    // are in display pixels and Canvas clips a partially off-screen dock.
    static void maskDock(Bitmap shot, android.graphics.Rect bounds) {
        if (bounds.isEmpty()) return;
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setColor(android.graphics.Color.WHITE);
        new android.graphics.Canvas(shot).drawRect(bounds, paint);
    }

    static Frame prepare(Bitmap shot, int[] edges, int maxWidth) {
        Bitmap region = null, input = null;
        try {
            int height = shot.getHeight(), width = shot.getWidth();
            int top = ShopSettings.inset(height, edges[0]);
            int left = ShopSettings.inset(width, edges[2]);
            int w = width - left - ShopSettings.inset(width, edges[3]);
            int h = height - top - ShopSettings.inset(height, edges[1]);
            region = Bitmap.createBitmap(shot, left, top, w, h);
            if (region != shot) shot.recycle();
            float scale = Math.min(1f, (float) maxWidth / w);
            input = scale < 1f ? Bitmap.createScaledBitmap(region,
                    Math.round(w * scale), Math.max(1, Math.round(h * scale)), true) : region;
            if (input != region) region.recycle();
            return new Frame(input, 1f / scale, height, left, top);
        } catch (RuntimeException | OutOfMemoryError error) {
            if (input != null && !input.isRecycled()) input.recycle();
            if (region != null && !region.isRecycled()) region.recycle();
            if (!shot.isRecycled()) shot.recycle();
            throw error;
        }
    }
}
