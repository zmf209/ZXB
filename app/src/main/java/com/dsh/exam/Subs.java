package com.dsh.exam;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** 原始分 / 赋分 两种口径的统一处理 */
public class Subs {

    public static final String[] MODE_NAMES = {"原始分", "赋分"};
    /** 0 = 原始分，1 = 赋分 */
    public static int mode = 0;

    public static void load(Context c) {
        SharedPreferences sp = c.getSharedPreferences("view", Context.MODE_PRIVATE);
        mode = sp.getInt("scoreMode", 0);
    }

    public static void set(Context c, int m) {
        mode = m;
        c.getSharedPreferences("view", Context.MODE_PRIVATE).edit()
                .putInt("scoreMode", m).apply();
    }

    public static boolean hasScaled(JSONArray raw) {
        for (int i = 0; i < raw.length(); i++) {
            JSONObject o = raw.optJSONObject(i);
            if (o != null && o.optString("esubName").contains("赋分")) return true;
        }
        return false;
    }

    /**
     * 按当前口径返回每个科目一条记录：
     * 同一 subNo 若同时有「原卷分」和「(赋分)」两条，按 mode 选择；
     * 缺哪条就用另一条兜底。
     */
    public static List<JSONObject> pick(JSONArray raw, int m) {
        // 顺序完全沿用接口返回的首次出现顺序，保证雷达轴不旋转
        List<String> order = new ArrayList<String>();
        LinkedHashMap<String, JSONObject> baseRec = new LinkedHashMap<String, JSONObject>();
        LinkedHashMap<String, JSONObject> scaledRec = new LinkedHashMap<String, JSONObject>();
        for (int i = 0; i < raw.length(); i++) {
            JSONObject o = raw.optJSONObject(i);
            if (o == null) continue;
            String code = o.optString("subNo");
            if (!order.contains(code)) order.add(code);
            boolean isScaled = o.optString("esubName").contains("赋分");
            if (isScaled) scaledRec.put(code, o);
            else baseRec.put(code, o);
        }
        List<JSONObject> out = new ArrayList<JSONObject>();
        for (String code : order) {
            JSONObject chosen = null;
            if (m == 1) chosen = scaledRec.get(code);
            if (chosen == null) chosen = baseRec.get(code);
            if (chosen == null) chosen = scaledRec.get(code);
            if (chosen != null) out.add(chosen);
        }
        return out;
    }

    /** 科目显示名：去掉 "(赋分)" 后缀 */
    public static String name(JSONObject o) {
        return o.optString("esubName").replace("(赋分)", "").replace("（赋分）", "");
    }

    /** 该科目当前是否取自赋分记录 */
    public static boolean isScaled(JSONObject o) {
        return o.optString("esubName").contains("赋分");
    }

    /** 总分：按当前口径对各科求和；缺 score 的跳过 */
    public static String total(JSONArray raw, int m) {
        double sum = 0;
        boolean any = false;
        for (JSONObject o : pick(raw, m)) {
            try {
                sum += Double.parseDouble(o.optString("score"));
                any = true;
            } catch (Exception ignored) { }
        }
        if (!any) return "-";
        return fmt(sum);
    }

    /** 原始分合计与赋分合计（用于提示） */
    public static String totalBase(JSONArray raw) {
        return total(raw, 0);
    }

    public static String totalScaled(JSONArray raw) {
        return total(raw, 1);
    }

    static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.001) return String.valueOf((long) Math.rint(v));
        return String.format("%.1f", v);
    }
}
