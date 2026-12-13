package com.dsh.exam;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** 成绩渲染：总分 + 各科 + 雷达 + 对比条 + 答题卡入口（支持原始分/赋分切换） */
public class Scores {

    public static void render(final Activity a, LinearLayout host, JSONObject datas,
                              final String kao, final Runnable onModeChange) {
        if (datas == null) {
            host.addView(Ui.tv(a, "没有拿到成绩数据", 13f, Ui.ERROR, false));
            return;
        }
        JSONArray raw = datas.optJSONArray("stuSubScoreDtos");
        if (raw == null) raw = new JSONArray();
        final boolean hasScaled = Subs.hasScaled(raw);

        // ---- 总分卡 ----
        LinearLayout total = Ui.card(a);
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.addView(Ui.tv(a, "总分", 12f, Ui.ON_SURFACE_VAR, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (hasScaled && onModeChange != null) head.addView(Ui.modeToggle(a, onModeChange));
        total.addView(head);

        TextView big = Ui.tv(a, Subs.total(raw, Subs.mode), 34f, Ui.ON_PRIMARY_CONT, true);
        total.addView(big);
        TextView sub = Ui.tv(a, Subs.mode == 1 ? "赋分口径合计" : "原始分合计",
                11f, Ui.ON_SURFACE_VAR, false);
        total.addView(sub);
        if (hasScaled) {
            total.addView(Ui.tv(a, "原始 " + Subs.totalBase(raw) + "　赋分 " + Subs.totalScaled(raw),
                    10.5f, Ui.ON_SURFACE_VAR, false));
        }
        host.addView(total);

        List<JSONObject> subs = Subs.pick(raw, Subs.mode);

        // ---- 各科 ----
        for (int i = 0; i < subs.size(); i++) {
            final JSONObject s = subs.get(i);
            LinearLayout c = Ui.card(a);
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            LinearLayout left = new LinearLayout(a);
            left.setOrientation(LinearLayout.VERTICAL);
            LinearLayout nameRow = new LinearLayout(a);
            nameRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            nameRow.addView(Ui.tv(a, Subs.name(s), 15f, Ui.ON_SURFACE, true));
            if (hasScaled) {
                TextView badge = Ui.pill(a, Subs.isScaled(s) ? "赋分" : "原始",
                        Subs.isScaled(s) ? Theme.s.tertiaryContainer : Theme.s.surfaceHighest,
                        Subs.isScaled(s) ? Theme.s.tertiary : Ui.ON_SURFACE_VAR);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.leftMargin = Ui.dp(a, 6);
                nameRow.addView(badge, blp);
            }
            left.addView(nameRow);
            String code = s.optString("subNo");
            if (code.length() > 0)
                left.addView(Ui.tv(a, "科目编码 " + code, 10.5f, Ui.ON_SURFACE_VAR, false));
            row.addView(left, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(Ui.tv(a, Ui.fmt(s.optString("score")) + " / " + Ui.fmt(s.optString("subScore")),
                    17f, Ui.PRIMARY, true));
            c.addView(row);
            c.addView(Ui.divider(a));

            LinearLayout metrics = new LinearLayout(a);
            metrics.setOrientation(LinearLayout.HORIZONTAL);
            metrics.addView(metric(a, "得分率", Ui.fmt(s.optString("scoreRate")) + "%"));
            metrics.addView(metric(a, "年级均分", Ui.fmt(s.optString("schSubAvg"))));
            metrics.addView(metric(a, "年级最高", Ui.fmt(s.optString("schSubMax"))));
            c.addView(metrics);

            String cmp = s.optString("compareScore");
            if (cmp.length() > 0 && !cmp.equals("null")) {
                float v = 0;
                try { v = Float.parseFloat(cmp); } catch (Exception ignored) { }
                c.addView(Ui.tv(a, (v >= 0 ? "较上次 ↑ " : "较上次 ↓ ") + Math.abs(v),
                        11.5f, v >= 0 ? Ui.UP : Ui.DOWN, false));
            }

            final String esubNo = s.optString("esubNo");
            final String esubName = Subs.name(s);
            TextView sheet = Ui.button(a, "查看答题卡", true);
            sheet.setTextSize(12.5f);
            sheet.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
            sheet.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Intent it = new Intent(a, SheetActivity.class);
                    it.putExtra("kao", kao);
                    it.putExtra("esubNo", esubNo);
                    it.putExtra("esubName", esubName);
                    a.startActivity(it);
                    a.overridePendingTransition(R.anim.sheet_in, R.anim.hold);
                }
            });
            c.addView(sheet, Ui.lpm(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10));

            host.addView(c, Ui.lpm(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        }

        // ---- 雷达 ----
        int n = subs.size();
        if (n >= 3) {
            LinearLayout radarCard = Ui.card(a);
            radarCard.addView(Ui.tv(a, "成绩雷达", 13f, Ui.ON_SURFACE, true));
            radarCard.addView(Ui.tv(a, (Subs.mode == 1 ? "赋分" : "原始分")
                            + " · 顶点为实得分，半径按得分率",
                    10.5f, Ui.ON_SURFACE_VAR, false));
            String[] names = new String[n];
            String[] labels = new String[n];
            float[] vals = new float[n];
            for (int i = 0; i < n; i++) {
                JSONObject s = subs.get(i);
                names[i] = Subs.name(s);
                vals[i] = (float) parse(s.optString("scoreRate"));
                labels[i] = Ui.fmt(s.optString("score"));   // 顶点显示实得分
            }
            RadarView rv = new RadarView(a);
            rv.setData(names, vals, labels);
            radarCard.addView(rv, Ui.lpm(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 4));
            host.addView(radarCard, Ui.lpm(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10));

            LinearLayout chartCard = Ui.card(a);
            chartCard.addView(Ui.tv(a, "得分率对比", 13f, Ui.ON_SURFACE, true));
            chartCard.addView(Ui.tv(a, "上：我的　下：年级平均", 10.5f, Ui.ON_SURFACE_VAR, false));
            float[] avg = new float[n];
            for (int i = 0; i < n; i++) {
                JSONObject s = subs.get(i);
                double full = parse(s.optString("subScore"));
                double av = parse(s.optString("schSubAvg"));
                avg[i] = (float) (av * 100.0 / Math.max(full, 1));
            }
            ChartView cv = new ChartView(a);
            cv.setData(names, vals, avg);
            chartCard.addView(cv, Ui.lpm(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 6));
            host.addView(chartCard, Ui.lpm(a, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        }
    }

    static double parse(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return 0; }
    }

    static LinearLayout metric(Activity a, String label, String value) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(Ui.tv(a, label, 10.5f, Ui.ON_SURFACE_VAR, false));
        l.addView(Ui.tv(a, value, 13.5f, Ui.ON_SURFACE, true));
        return l;
    }
}
