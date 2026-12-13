package com.dsh.exam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** 成绩雷达图（科目数自动成形，6 科即六边形） */
public class RadarView extends View {

    String[] names = new String[0];
    float[] values = new float[0];   // 0..100，决定半径
    String[] labels = null;          // 顶点上显示的文字（默认显示 values）

    final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint valTxt = new Paint(Paint.ANTI_ALIAS_FLAG);

    public RadarView(Context c) {
        super(c);
        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(Ui.dp(c, 1));
        grid.setColor(0xFFDCE3EE);

        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0x6636618E);

        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(Ui.dp(c, 2));
        line.setColor(Ui.PRIMARY);

        dot.setStyle(Paint.Style.FILL);
        dot.setColor(Ui.PRIMARY);

        txt.setTextSize(Ui.dp(c, 11));
        valTxt.setTextSize(Ui.dp(c, 11));
        valTxt.setTextAlign(Paint.Align.LEFT);
        txt.setColor(Ui.ON_SURFACE_VAR);
        txt.setAntiAlias(true);
    }

    public void setData(String[] n, float[] v) {
        setData(n, v, null);
    }

    /** labels 为顶点文字，可为 null（则显示得分率数值） */
    public void setData(String[] n, float[] v, String[] labelsArr) {
        names = n;
        values = v;
        labels = labelsArr;
        post(new Runnable() {
            public void run() {
                requestLayout();
                invalidate();
            }
        });
    }

    @Override
    protected void onMeasure(int w, int h) {
        int size = MeasureSpec.getSize(w);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int n = names.length;
        if (n < 3) return;

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        // 留出足够边距，避免轴端文字被裁掉或与相邻轴粘连
        float r = Math.min(cx, cy) - Ui.dp(getContext(), 54);
        float pad = Ui.dp(getContext(), 6);

        // 网格
        for (int ring = 1; ring <= 4; ring++) {
            Path p = new Path();
            float rr = r * ring / 4f;
            for (int i = 0; i < n; i++) {
                double a = -Math.PI / 2 + 2 * Math.PI * i / n;
                float x = cx + (float) (Math.cos(a) * rr);
                float y = cy + (float) (Math.sin(a) * rr);
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.close();
            c.drawPath(p, grid);
        }
        // 轴线
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / n;
            c.drawLine(cx, cy, cx + (float) (Math.cos(a) * r), cy + (float) (Math.sin(a) * r), grid);
        }

        // 数据多边形
        Path data = new Path();
        float[][] pts = new float[n][2];
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / n;
            float v = Math.max(0, Math.min(100, values[i])) / 100f;
            float x = cx + (float) (Math.cos(a) * r * v);
            float y = cy + (float) (Math.sin(a) * r * v);
            pts[i][0] = x;
            pts[i][1] = y;
            if (i == 0) data.moveTo(x, y); else data.lineTo(x, y);
        }
        data.close();
        c.drawPath(data, fill);
        c.drawPath(data, line);

        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / n;

            // 轴端：只放科目名，水平居中并夹在视图内
            float lx = cx + (float) (Math.cos(a) * (r + Ui.dp(getContext(), 22)));
            float ly = cy + (float) (Math.sin(a) * (r + Ui.dp(getContext(), 22)));
            String label = names[i];
            txt.setColor(Ui.ON_SURFACE_VAR);
            float tw = txt.measureText(label);
            float drawX = lx - tw / 2f;
            if (drawX < pad) drawX = pad;
            if (drawX + tw > getWidth() - pad) drawX = getWidth() - pad - tw;
            c.drawText(label, drawX, ly + Ui.dp(getContext(), 4), txt);

            // 顶点：数值直接标在数据点旁，绿点定位
            c.drawCircle(pts[i][0], pts[i][1], Ui.dp(getContext(), 3f), dot);
            String val = (labels != null && i < labels.length && labels[i] != null)
                    ? labels[i] : String.format("%.0f", values[i]);
            valTxt.setColor(Ui.PRIMARY);
            valTxt.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            float vw = valTxt.measureText(val);
            float vx = pts[i][0] - vw / 2f;
            float vy = pts[i][1] - Ui.dp(getContext(), 9);
            // 顶点在上半区时数字放上方，下半区放下方，避免压住多边形
            if (vy < Ui.dp(getContext(), 12)) vy = pts[i][1] + Ui.dp(getContext(), 18);
            if (vx < pad) vx = pad;
            if (vx + vw > getWidth() - pad) vx = getWidth() - pad - vw;
            c.drawText(val, vx, vy, valTxt);
        }
    }
}
