package com.dsh.exam;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** MD3 风格小工具 */
public class Ui {

    public static int PRIMARY = 0xFF36618E;
    public static int ON_PRIMARY = 0xFFFFFFFF;
    public static int PRIMARY_CONT = 0xFFD1E4FF;
    public static int ON_PRIMARY_CONT = 0xFF1A4975;
    public static int SECOND_CONT = 0xFFD7E3F8;
    public static int TERTIARY_CONT = 0xFFF3DAFF;
    public static int TERTIARY = 0xFF6B5778;
    public static int SURFACE = 0xFFFFFFFF;
    public static int SURFACE_VAR = 0xFFEEF1F8;
    public static int BG = 0xFFF8F9FF;
    public static int ON_SURFACE = 0xFF1A1C1E;
    public static int ON_SURFACE_VAR = 0xFF5C5F66;
    public static int OUTLINE = 0xFFC7CBD6;
    public static int ERROR = 0xFFBA1A1A;
    public static final int UP = 0xFF2E7D32;
    public static final int DOWN = 0xFFC62828;

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static TextView tv(Context c, String text, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(c, 2), 1f);
        return t;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(alpha(Theme.s.surfaceC, Theme.wallpaper.isEmpty() ? 0xFF : 0xB3));
        g.setCornerRadius(dp(c, 18));
        g.setStroke(dp(c, 1), alpha(Theme.s.outlineVariant, 0x88));
        l.setBackground(g);
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        return l;
    }

    /** 给颜色加透明度（0-255） */
    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0x00FFFFFF);
    }

    /** 顶栏/导航用的表面色块 */
    public static GradientDrawable surface(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpm(Context c, int w, int h, float mt) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(c, mt);
        return p;
    }

    public static GradientDrawable round(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static TextView pill(Context c, String text, int bgColor, int fgColor) {
        TextView t = tv(c, text, 11.5f, fgColor, false);
        t.setBackground(round(c, bgColor, 100));
        int px = dp(c, 10), py = dp(c, 4);
        t.setPadding(px, py, px, py);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Theme.s.outlineVariant);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        p.topMargin = dp(c, 10);
        p.bottomMargin = dp(c, 10);
        v.setLayoutParams(p);
        return v;
    }

    public static TextView button(Context c, String text, boolean ghost) {
        TextView b = tv(c, text, 14.5f, ghost ? Theme.s.onSecondaryContainer : Theme.s.onPrimary, true);
        b.setBackground(round(c, ghost ? Theme.s.secondaryContainer : Theme.s.primary, 100));
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, dp(c, 13), 0, dp(c, 13));
        return b;
    }

    public static android.widget.EditText field(Context c, String hint, int inputType) {
        android.widget.EditText t = new android.widget.EditText(c);
        t.setHint(hint);
        t.setTextSize(14f);
        t.setTextColor(ON_SURFACE);
        t.setHintTextColor(ON_SURFACE_VAR);
        t.setBackground(round(c, Theme.s.surfaceHighest, 12));
        t.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        t.setInputType(inputType);
        t.setSingleLine(true);
        return t;
    }

    /** 按用户选择的过渡模式播放退出动画 */
    public static void exitTransition(android.app.Activity a) {
        switch (Theme.transition) {
            case 0: a.overridePendingTransition(R.anim.hold, R.anim.zoom_out); break;
            case 1: a.overridePendingTransition(R.anim.hold, R.anim.fade_out); break;
            case 2: a.overridePendingTransition(R.anim.hold, R.anim.slide_out_left); break;
            case 3: a.overridePendingTransition(R.anim.hold, R.anim.slide_out_right); break;
            case 4: a.overridePendingTransition(R.anim.hold, R.anim.slide_out_top); break;
            case 5: a.overridePendingTransition(R.anim.hold, R.anim.slide_out_bottom); break;
            default: break;
        }
    }

    /** 原始分 / 赋分 分段切换；没有赋分数据时调用方不要显示 */
    public static android.view.View modeToggle(final android.app.Activity a, final Runnable onChange) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackground(round(a, SURFACE_VAR, 100));
        box.setPadding(dp(a, 3), dp(a, 3), dp(a, 3), dp(a, 3));
        for (int i = 0; i < Subs.MODE_NAMES.length; i++) {
            final int idx = i;
            boolean on = Subs.mode == i;
            TextView t = tv(a, Subs.MODE_NAMES[i], 11f,
                    on ? ON_PRIMARY : ON_SURFACE_VAR, on);
            t.setGravity(android.view.Gravity.CENTER);
            t.setBackground(on ? round(a, PRIMARY, 100) : null);
            t.setPadding(dp(a, 12), dp(a, 5), dp(a, 12), dp(a, 5));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            box.addView(t, lp);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (Subs.mode == idx) return;
                    Subs.set(a, idx);
                    android.widget.Toast.makeText(a, "已切换：" + Subs.MODE_NAMES[idx],
                            android.widget.Toast.LENGTH_SHORT).show();
                    // 整页重建：避免任何页面持有旧数据/旧视图导致图形不刷新
                    a.recreate();
                }
            });
        }
        return box;
    }

    public static String fmt(String s) {
        if (s == null || s.equals("null") || s.isEmpty() || s.equals("-")) return "-";
        return s;
    }
}
