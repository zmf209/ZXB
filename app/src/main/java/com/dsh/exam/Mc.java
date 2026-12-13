package com.dsh.exam;

/** MD3 动态配色：由种子色生成色调板（OKLab 近似 HCT），再组装 ColorScheme */
public class Mc {

    /** 完整配色角色（浅色） */
    public static class Scheme {
        public int primary, onPrimary, primaryContainer, onPrimaryContainer;
        public int secondary, onSecondary, secondaryContainer, onSecondaryContainer;
        public int tertiary, onTertiary, tertiaryContainer, onTertiaryContainer;
        public int error, onError, errorContainer, onErrorContainer;
        public int surface, onSurface, onSurfaceVariant, surfaceVariant;
        public int surfaceDim, surfaceBright;
        public int surfaceLowest, surfaceLow, surfaceC, surfaceHigh, surfaceHighest;
        public int outline, outlineVariant;
        public int inverseSurface, inverseOnSurface, inversePrimary;
    }

    // ---------- 色彩空间 ----------

    static double[] toLinear(int c) {
        double r = ((c >> 16) & 0xFF) / 255.0;
        double g = ((c >> 8) & 0xFF) / 255.0;
        double b = (c & 0xFF) / 255.0;
        return new double[]{lin(r), lin(g), lin(b)};
    }

    static double lin(double v) {
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    static double gam(double v) {
        return v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - 0.055;
    }

    /** linear RGB -> OKLab */
    static double[] linToOklab(double[] c) {
        double l = 0.4122214708 * c[0] + 0.5363325363 * c[1] + 0.0514459929 * c[2];
        double m = 0.2119034982 * c[0] + 0.6806995451 * c[1] + 0.1073969566 * c[2];
        double s = 0.0883024619 * c[0] + 0.2817188376 * c[1] + 0.6299787005 * c[2];
        l = Math.cbrt(l); m = Math.cbrt(m); s = Math.cbrt(s);
        return new double[]{
                0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s};
    }

    /** OKLab -> linear RGB */
    static double[] oklabToLin(double[] lab) {
        double l = lab[0] + 0.3963377774 * lab[1] + 0.2158037573 * lab[2];
        double m = lab[0] - 0.1055613458 * lab[1] - 0.0638541728 * lab[2];
        double s = lab[0] - 0.0894841775 * lab[1] - 1.2914855480 * lab[2];
        l = l * l * l; m = m * m * m; s = s * s * s;
        return new double[]{
                4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
                -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
                -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s};
    }

    /** linear RGB -> CIE L* （0..100） */
    static double lstar(double[] c) {
        double y = 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
        y = Math.max(0, Math.min(1, y));
        double fy = y > 0.008856 ? Math.cbrt(y) : (7.787 * y + 16.0 / 116);
        return 116 * fy - 16;
    }

    static boolean inGamut(double[] c) {
        for (double v : c) if (v < -0.001 || v > 1.001) return false;
        return true;
    }

    static int clamp8(double v) {
        int i = (int) Math.round(v * 255);
        return Math.max(0, Math.min(255, i));
    }

    /** 由种子色取色相与彩度 */
    public static double[] seedToLch(int seed) {
        double[] lab = linToOklab(toLinear(seed));
        double L = lab[0];
        double C = Math.sqrt(lab[1] * lab[1] + lab[2] * lab[2]);
        double h = Math.atan2(lab[2], lab[1]);
        return new double[]{L, C, h};
    }

    /** 指定色相/彩度（OKLCH），求 L* 约等于 tone 的颜色；超色域时降彩度 */
    static int tone(double hue, double chroma, double targetL) {
        for (double ch = chroma; ch > 0.0005; ch -= chroma / 18.0) {
            double lo = 0, hi = 1;
            for (int i = 0; i < 26; i++) {
                double mid = (lo + hi) / 2;
                double[] rgb = oklabToLin(new double[]{mid, Math.cos(hue) * ch, Math.sin(hue) * ch});
                if (lstar(rgb) < targetL) lo = mid; else hi = mid;
            }
            double L = (lo + hi) / 2;
            double[] rgb = oklabToLin(new double[]{L, Math.cos(hue) * ch, Math.sin(hue) * ch});
            if (inGamut(rgb)) return toArgb(rgb);
        }
        // 灰度兜底
        double lo = 0, hi = 1;
        for (int i = 0; i < 26; i++) {
            double mid = (lo + hi) / 2;
            double[] g = {mid, mid, mid};
            if (lstar(g) < targetL) lo = mid; else hi = mid;
        }
        double v = (lo + hi) / 2;
        return toArgb(new double[]{v, v, v});
    }

    static int toArgb(double[] linRgb) {
        int r = clamp8(gam(Math.max(0, Math.min(1, linRgb[0]))));
        int g = clamp8(gam(Math.max(0, Math.min(1, linRgb[1]))));
        int b = clamp8(gam(Math.max(0, Math.min(1, linRgb[2]))));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** 由种子生成 MD3 浅色配色；variant 0=Material 1=Rainbow 2=Expressive 3=Neutral */
    public static Scheme fromSeed(int seed) {
        return fromSeed(seed, 0);
    }

    public static Scheme fromSeed(int seed, int variant) {
        double[] lch0 = seedToLch(seed);
        double h0 = lch0[2];
        double cScale = 1.0, hSecShift = 8, hTerShift = 60;
        if (variant == 1) {            // Rainbow：更饱和、色相分布更开
            cScale = 1.35; hSecShift = 40; hTerShift = 110;
        } else if (variant == 2) {     // Expressive：主色更饱满、第三色偏大角度
            cScale = 1.55; hSecShift = 25; hTerShift = 145;
        } else if (variant == 3) {     // Neutral：整体低饱和
            cScale = 0.55; hSecShift = 4; hTerShift = 24;
        }
        double h = h0;
        double cP = 0.13 * cScale, cS = 0.045 * cScale, cT = 0.075 * cScale;
        double hSec = h + Math.toRadians(hSecShift);
        double hTer = h + Math.toRadians(hTerShift);

        Scheme s = new Scheme();
        s.primary = tone(h, cP, 40);
        s.onPrimary = tone(h, cP, 100);
        s.primaryContainer = tone(h, cP, 90);
        s.onPrimaryContainer = tone(h, cP, 10);

        s.secondary = tone(hSec, cS, 40);
        s.onSecondary = tone(hSec, cS, 100);
        s.secondaryContainer = tone(hSec, cS, 90);
        s.onSecondaryContainer = tone(hSec, cS, 10);

        s.tertiary = tone(hTer, cT, 40);
        s.onTertiary = tone(hTer, cT, 100);
        s.tertiaryContainer = tone(hTer, cT, 90);
        s.onTertiaryContainer = tone(hTer, cT, 10);

        s.error = tone(Math.toRadians(25), 0.22, 40);
        s.onError = tone(Math.toRadians(25), 0.22, 100);
        s.errorContainer = tone(Math.toRadians(25), 0.22, 90);
        s.onErrorContainer = tone(Math.toRadians(25), 0.22, 10);

        s.surface = tone(h, 0.008, 98);
        s.onSurface = tone(h, 0.008, 10);
        s.surfaceVariant = tone(h, 0.02, 90);
        s.onSurfaceVariant = tone(h, 0.02, 30);
        s.surfaceDim = tone(h, 0.008, 87);
        s.surfaceBright = tone(h, 0.008, 98);
        s.surfaceLowest = tone(h, 0.008, 100);
        s.surfaceLow = tone(h, 0.008, 96);
        s.surfaceC = tone(h, 0.008, 94);
        s.surfaceHigh = tone(h, 0.008, 92);
        s.surfaceHighest = tone(h, 0.008, 90);

        s.outline = tone(h, 0.02, 50);
        s.outlineVariant = tone(h, 0.02, 80);
        s.inverseSurface = tone(h, 0.008, 20);
        s.inverseOnSurface = tone(h, 0.008, 95);
        s.inversePrimary = tone(h, cP, 80);
        return s;
    }

    /** 从壁纸取主色（饱和优先的加权众数） */
    public static int dominant(android.graphics.Bitmap bmp) {
        if (bmp == null) return 0xFF5CB67B;
        int w = Math.min(bmp.getWidth(), 48);
        int h = Math.min(bmp.getHeight(), 48);
        android.graphics.Bitmap small = android.graphics.Bitmap.createScaledBitmap(bmp, w, h, true);
        int[] bins = new int[1 << 15];
        long[] sum = new long[1 << 15];
        int[] cnt = new int[1 << 15];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = small.getPixel(x, y);
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, bl = c & 0xFF;
                int mx = Math.max(r, Math.max(g, bl));
                int mn = Math.min(r, Math.min(g, bl));
                float sat = mx == 0 ? 0 : (float) (mx - mn) / mx;
                if (mx < 24 || mn > 246) continue;         // 跳过纯黑纯白
                int key = ((r >> 3) << 10) | ((g >> 3) << 5) | (bl >> 3);
                int weight = 1 + (int) (sat * 6);
                bins[key] += weight;
                sum[key] += ((long) r << 16) | ((long) g << 8) | bl;
                cnt[key]++;
            }
        }
        int bestKey = -1, best = 0;
        for (int i = 0; i < bins.length; i++) {
            if (bins[i] > best) { best = bins[i]; bestKey = i; }
        }
        if (bestKey < 0) return 0xFF5CB67B;
        long acc = sum[bestKey];
        int n = Math.max(1, cnt[bestKey]);
        int r = (int) (((acc >> 16) & 0xFF) / n);
        int g = (int) (((acc >> 8) & 0xFF) / n);
        int bl = (int) ((acc & 0xFF) / n);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
