// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.graphics.Paint;

public final class LabelTextLayout {
    private LabelTextLayout() {}
    public static StaticLayout build(String text, TextPaint paint, int width, int height, float initialSize) {
        float start = Math.max(10f, initialSize);
        width = Math.max(1, width);
        height = Math.max(1, height);

        // Preserve the original 2 px steps and the final 10 px fallback.
        // Most labels need zero or one reduction. For the rest, search for
        // the first step that fits instead of laying out every size on the UI thread.
        int low = 0;
        int high = (int) Math.ceil((start - 10f) / 2f);
        StaticLayout best = null;
        while (low <= high) {
            int step = low < 2 ? low : low + (high - low) / 2;
            float size = Math.max(10f, start - 2f * step);
            paint.setTextSize(size);
            Paint.FontMetrics fm = paint.getFontMetrics();
            int lines = Math.max(1, (int) Math.floor(height / (fm.descent - fm.ascent)));
            StaticLayout candidate = StaticLayout.Builder.obtain(text, 0, text.length(), new TextPaint(paint), width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false).setMaxLines(lines)
                    .setEllipsize(TextUtils.TruncateAt.END).setEllipsizedWidth(width).build();
            if (size <= 10f || (candidate.getHeight() <= height
                    && candidate.getEllipsisCount(candidate.getLineCount() - 1) == 0)) {
                best = candidate;
                high = step - 1;
            } else {
                low = step + 1;
            }
        }
        return best;
    }
}
