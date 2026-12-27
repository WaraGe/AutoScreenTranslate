// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Full-screen, touch-transparent view that draws translated labels over the
 *  original text positions. */
final class OverlayLabelsView extends View {
    static final class Label {
        final Rect box; final String text;
        Label(Rect box, String text) { this.box = box; this.text = text; }
    }

    private final List<Label> labels = new ArrayList<>();
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    OverlayLabelsView(Context c) {
        super(c);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2f);
        borderPaint.setColor(ThemeUtil.labelBorder());
        textPaint.setFakeBoldText(true);
    }

    void setLabels(List<Label> newLabels) {
        labels.clear();
        labels.addAll(newLabels);
        int alpha = Math.round(255 * Prefs.labelAlpha(getContext()) / 100f);
        bgPaint.setColor(ThemeUtil.labelBg(getContext()));
        bgPaint.setAlpha(alpha);
        textPaint.setColor(ThemeUtil.labelText(getContext()));
        invalidate();
    }

    void clearLabels() { labels.clear(); invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float pad = 6f;
        for (Label l : labels) {
            RectF r = new RectF(l.box.left - pad, l.box.top - pad,
                    l.box.right + pad, l.box.bottom + pad);
            canvas.drawRoundRect(r, 10f, 10f, bgPaint);
            canvas.drawRoundRect(r, 10f, 10f, borderPaint);
            float availW = Math.max(40f, r.width() - pad * 2);
            float availH = Math.max(24f, r.height() - pad * 2);
            float size = Math.min(availH * 0.92f, 64f) * Prefs.labelScale(getContext()) / 100f;
            textPaint.setTextSize(size);
            while (size > 14f && textPaint.measureText(l.text) > availW) {
                size -= 2f;
                textPaint.setTextSize(size);
            }
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float baseline = r.centerY() - (fm.ascent + fm.descent) / 2f;
            canvas.save();
            canvas.clipRect(r);
            canvas.drawText(l.text, r.left + pad, baseline, textPaint);
            canvas.restore();
        }
    }
}
