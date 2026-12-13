package com.dsh.exam;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

/** 主题：种子色 / 壁纸取色（动态调色）/ 壁纸 */
public class Theme {

    /** 种子色列表参考 PiliPlus theme_color_type.dart */
    public static final int[] SEEDS = {
            0xFF5CB67B, 0xFFFF7299, 0xFFF44336, 0xFFFF9800, 0xFFFFC107,
            0xFFFFEB3B, 0xFFCDDC39, 0xFF8BC34A, 0xFF4CAF50, 0xFF009688,
            0xFF00BCD4, 0xFF03A9F4, 0xFF2196F3, 0xFF3F51B5, 0xFF9C27B0,
            0xFF673AB7, 0xFF607D8B, 0xFF795548, 0xFF9E9E9E,
    };
    public static final String[] SEED_NAMES = {
            "默认绿", "粉红", "红", "橙", "琥珀", "黄", "酸橙", "浅绿", "绿", "青",
            "蓝绿", "浅蓝", "天蓝", "靛蓝", "紫", "深紫", "蓝灰", "棕", "灰",
    };

    public static int seedIndex = 0;
    public static boolean dynamic = false;   // 动态调色：跟随壁纸
    public static String wallpaper = "";     // "" 无 / g0..g2 / 图片路径
    public static int blur = 0;              // 0 清晰 / 1 柔和 / 2 磨砂
    public static int scrim = 0;             // 0 淡 / 1 中 / 2 浓
    public static int transition = 0;        // 过渡动画模式
    public static int palette = 0;           // 调色板风格
    public static boolean floatingNav = false; // 悬浮底栏

    public static final String[] TRANS_NAMES = {
            "zoom", "fade", "rightToLeft", "leftToRight", "upToDown", "downToUp", "none"};
    public static final String[] PALETTE_NAMES = {"Material", "Rainbow", "Expressive", "Neutral"};
    public static int seed = SEEDS[0];
    public static Mc.Scheme s = Mc.fromSeed(SEEDS[0]);

    public static void load(Context c) {
        SharedPreferences sp = c.getSharedPreferences("theme", Context.MODE_PRIVATE);
        seedIndex = sp.getInt("seedIndex", 0);
        dynamic = sp.getBoolean("dynamic", false);
        wallpaper = sp.getString("wallpaper", "");
        blur = sp.getInt("blur", 0);
        scrim = sp.getInt("scrim", 0);
        transition = sp.getInt("transition", 0);
        palette = sp.getInt("palette", 0);
        floatingNav = sp.getBoolean("floatingNav", false);
        refresh(c);
    }

    public static void save(Context c) {
        c.getSharedPreferences("theme", Context.MODE_PRIVATE).edit()
                .putInt("seedIndex", seedIndex)
                .putBoolean("dynamic", dynamic)
                .putString("wallpaper", wallpaper)
                .putInt("blur", blur)
                .putInt("scrim", scrim)
                .putInt("transition", transition)
                .putInt("palette", palette)
                .putBoolean("floatingNav", floatingNav)
                .apply();
    }

    /** 计算当前种子并套用到 Ui 的颜色字段 */
    public static void refresh(Context c) {
        if (dynamic && !wallpaper.isEmpty()) {
            Bitmap b = null;
            int[] gp = {0xFF8FA9C9, 0xFF8E7BB5, 0xFFD7A26B};   // 与预设渐变对应
            try {
                if (wallpaper.startsWith("g")) {
                    int idx = 0;
                    try { idx = Integer.parseInt(wallpaper.substring(1)); } catch (Exception ignored) { }
                    seed = gp[Math.max(0, Math.min(gp.length - 1, idx))];
                    b = null;
                } else {
                    b = BitmapFactory.decodeFile(wallpaper);
                }
            } catch (Exception ignored) { }
            if (b != null) seed = Mc.dominant(b);
        } else {
            seed = SEEDS[Math.max(0, Math.min(SEEDS.length - 1, seedIndex))];
        }
        s = Mc.fromSeed(seed, palette);
        applyToUi();
    }

    public static void applyToUi() {
        Ui.PRIMARY = s.primary;
        Ui.ON_PRIMARY = s.onPrimary;
        Ui.PRIMARY_CONT = s.primaryContainer;
        Ui.ON_PRIMARY_CONT = s.onPrimaryContainer;
        Ui.SECOND_CONT = s.secondaryContainer;
        Ui.TERTIARY = s.tertiary;
        Ui.TERTIARY_CONT = s.tertiaryContainer;
        Ui.SURFACE = s.surfaceC;
        Ui.SURFACE_VAR = s.surfaceHighest;
        Ui.BG = s.surface;
        Ui.ON_SURFACE = s.onSurface;
        Ui.ON_SURFACE_VAR = s.onSurfaceVariant;
        Ui.OUTLINE = s.outlineVariant;
        Ui.ERROR = s.error;
    }
}
