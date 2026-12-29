// SPDX-License-Identifier: GPL-3.0-only
package io.github.warage.autoscreentranslate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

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
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final List<StaticLayout> textLayouts = new ArrayList<>();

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
        textLayouts.clear();
        float scale = Prefs.labelScale(getContext()) / 100f;
        for (Label label : labels) {
            int width = Math.max(1, label.box.width());
            int height = Math.max(1, label.box.height());
            float size = Math.max(10f, Math.min(height * 0.92f, 64f) * scale);
            StaticLayout candidate = LabelTextLayout.build(label.text, textPaint, width, height, size);
            textLayouts.add(candidate);
        }
        invalidate();
    }

    void clearLabels() { labels.clear(); textLayouts.clear(); invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float pad = 6f;
        for (int i = 0; i < labels.size(); i++) {
            Label l = labels.get(i);
            RectF r = new RectF(l.box.left - pad, l.box.top - pad,
                    l.box.right + pad, l.box.bottom + pad);
            canvas.drawRoundRect(r, 10f, 10f, bgPaint);
            canvas.drawRoundRect(r, 10f, 10f, borderPaint);
            StaticLayout layout = textLayouts.get(i);
            canvas.save();
            canvas.clipRect(l.box);
            canvas.translate(l.box.left, l.box.top + Math.max(0, (l.box.height() - layout.getHeight()) / 2f));
            layout.draw(canvas);
            canvas.restore();
        }
    }
}
