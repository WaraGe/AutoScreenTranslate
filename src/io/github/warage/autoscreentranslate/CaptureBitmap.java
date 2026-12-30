// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.graphics.Bitmap;
import android.graphics.Rect;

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

    // One bounded OCR tile, independent of the screen bitmap. Include a
    // little surrounding space to avoid cutting off strokes at the box edge.
    static Bitmap colorTile(Bitmap input, android.graphics.Rect box) {
        return optionTile(input, box, 160, 480);
    }

    static Bitmap optionTile(Bitmap input, Rect box, int targetHeight, int maxWidth) {
        android.graphics.Rect src = new android.graphics.Rect(box);
        int margin = Math.max(2, src.height() / 12);
        src.inset(-margin, -margin);
        if (!src.intersect(0, 0, input.getWidth(), input.getHeight())) return null;
        int width = Math.round((float) targetHeight * src.width() / src.height());
        if (width < 96 || width > maxWidth) return null;
        Bitmap tile = null;
        try {
            tile = Bitmap.createBitmap(width + 64, targetHeight + 64, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(tile);
            canvas.drawColor(android.graphics.Color.WHITE);
            canvas.drawBitmap(input, src, new android.graphics.Rect(32, 32, 32 + width, 32 + targetHeight),
                    new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG));
            return tile;
        } catch (RuntimeException | OutOfMemoryError ignored) {
            if (tile != null) tile.recycle();
            return null;
        }
    }

    static Frame prepare(Bitmap shot, int[] edges, int maxWidth, Rect window) {
        Bitmap region = null, input = null;
        try {
            int height = shot.getHeight(), width = shot.getWidth();
            // User settings are display-relative. Clip in original pixels so
            // even scaling cannot sample text from an adjacent app.
            Rect area = new Rect(ShopSettings.inset(width, edges[2]), ShopSettings.inset(height, edges[0]),
                    width - ShopSettings.inset(width, edges[3]), height - ShopSettings.inset(height, edges[1]));
            if (window.isEmpty() || !area.intersect(window)) {
                shot.recycle();
                return null;
            }
            int w = area.width(), h = area.height();
            region = Bitmap.createBitmap(shot, area.left, area.top, w, h);
            if (region != shot) shot.recycle();
            float scale = Math.min(1f, (float) maxWidth / w);
            input = scale < 1f ? Bitmap.createScaledBitmap(region,
                    Math.round(w * scale), Math.max(1, Math.round(h * scale)), true) : region;
            if (input != region) region.recycle();
            return new Frame(input, 1f / scale, height, area.left, area.top);
        } catch (RuntimeException | OutOfMemoryError error) {
            if (input != null && !input.isRecycled()) input.recycle();
            if (region != null && !region.isRecycled()) region.recycle();
            if (!shot.isRecycled()) shot.recycle();
            throw error;
        }
    }
}
