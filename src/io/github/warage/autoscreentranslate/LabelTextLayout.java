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
        float size = Math.max(10f, initialSize);
        width = Math.max(1, width);
        height = Math.max(1, height);
        StaticLayout candidate;
        while (true) {
                paint.setTextSize(size);
                Paint.FontMetrics fm = paint.getFontMetrics();
                int lines = Math.max(1, (int) Math.floor(height / (fm.descent - fm.ascent)));
                candidate = StaticLayout.Builder.obtain(text, 0, text.length(), new TextPaint(paint), width)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setIncludePad(false).setMaxLines(lines)
                        .setEllipsize(TextUtils.TruncateAt.END).setEllipsizedWidth(width).build();
                if (size <= 10f || (candidate.getHeight() <= height
                        && candidate.getEllipsisCount(candidate.getLineCount()-1) == 0)) break;
                size = Math.max(10f, size - 2f);
        }

        return candidate;
    }
}
