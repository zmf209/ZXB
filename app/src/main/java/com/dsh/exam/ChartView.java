package com.dsh.exam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** 极简横向对比图：我的得分率 vs 年级平均得分率 */
public class ChartView extends View {

    String[] names = new String[0];
    float[] mine = new float[0];
    float[] avg = new float[0];

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ChartView(Context c) {
        super(c);
        txt.setTextSize(Ui.dp(c, 11));
        txt.setColor(Ui.ON_SURFACE_VAR);
    }

    public void setData(String[] n, float[] m, float[] a) {
        names = n; mine = m; avg = a;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int height = Ui.dp(getContext(), 26) * Math.max(names.length, 1) + Ui.dp(getContext(), 10);
        setMeasuredDimension(MeasureSpec.getSize(w), height);
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (names.length == 0) return;
        int rowH = Ui.dp(getContext(), 26);
        int labelW = Ui.dp(getContext(), 62);
        int right = getWidth() - Ui.dp(getContext(), 6);
        int barH = Ui.dp(getContext(), 6);

        for (int i = 0; i < names.length; i++) {
            int top = i * rowH + Ui.dp(getContext(), 6);
            txt.setColor(Ui.ON_SURFACE_VAR);
            c.drawText(names[i], 0, top + Ui.dp(getContext(), 12), txt);

            int x0 = labelW;
            int w = Math.max(right - x0, Ui.dp(getContext(), 40));

            p.setColor(0xFFE3E8F1);
            RectF bg = new RectF(x0, top + Ui.dp(getContext(), 1), right, top + Ui.dp(getContext(), 1) + barH);
            c.drawRoundRect(bg, barH / 2f, barH / 2f, p);

            p.setColor(Ui.PRIMARY);
            float mw = w * Math.min(mine[i], 100f) / 100f;
            if (mw > barH) c.drawRoundRect(new RectF(x0, top, x0 + mw, top + barH), barH / 2f, barH / 2f, p);

            p.setColor(0xFF9BB6D4);
            float aw = w * Math.min(avg[i], 100f) / 100f;
            if (aw > barH)
                c.drawRoundRect(new RectF(x0, top + barH + Ui.dp(getContext(), 3),
                        x0 + aw, top + barH * 2 + Ui.dp(getContext(), 3)), barH / 2f, barH / 2f, p);

            txt.setColor(Ui.ON_SURFACE);
            c.drawText(String.format("%.0f%%", mine[i]), right - Ui.dp(getContext(), 34),
                    top + Ui.dp(getContext(), 10), txt);
        }
    }
}
