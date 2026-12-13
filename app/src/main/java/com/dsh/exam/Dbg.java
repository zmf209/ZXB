package com.dsh.exam;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 调试日志：开关打开后记录所有接口请求/响应与崩溃栈，写入私有目录 */
public class Dbg {

    static boolean enabled = false;
    static File file;
    static final long MAX = 1024 * 512;      // 512KB 上限，超出滚动截断
    static final SimpleDateFormat FMT =
            new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);

    public static void init(Context c) {
        file = new File(c.getFilesDir(), "debug.log");
        enabled = c.getSharedPreferences("debug", Context.MODE_PRIVATE)
                .getBoolean("enabled", false);
    }

    public static void setEnabled(Context c, boolean on) {
        enabled = on;
        c.getSharedPreferences("debug", Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", on).apply();
        if (on) write("SYS", "调试日志已开启");
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static String path(Context c) {
        if (file == null) init(c);
        return file == null ? "" : file.getAbsolutePath();
    }

    public static long size() {
        return file != null && file.exists() ? file.length() : 0;
    }

    public static synchronized void write(String tag, String msg) {
        if (!enabled || file == null) return;
        try {
            if (file.length() > MAX) {
                // 简单滚动：保留后半段
                byte[] buf = new byte[(int) (MAX / 2)];
                FileInputStream in = new FileInputStream(file);
                in.skip(file.length() - buf.length);
                int n = in.read(buf);
                in.close();
                FileOutputStream out = new FileOutputStream(file);
                out.write(buf, 0, Math.max(n, 0));
                out.close();
            }
            FileOutputStream os = new FileOutputStream(file, true);
            String line = FMT.format(new Date()) + " [" + tag + "] " + msg + "\n";
            os.write(line.getBytes("UTF-8"));
            os.close();
        } catch (Exception ignored) { }
    }

    public static void api(String path, String reqBody, String resp) {
        if (!enabled) return;
        write("API", "→ " + path + " " + clip(reqBody, 600));
        write("API", "← " + clip(resp, 1200));
    }

    static String clip(String s, int max) {
        if (s == null) return "";
        s = s.replace("\n", " ");
        return s.length() <= max ? s : s.substring(0, max) + "…(" + s.length() + "B)";
    }

    public static String readAll() {
        if (file == null || !file.exists()) return "(还没有日志)";
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    new FileInputStream(file), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            r.close();
            return sb.length() == 0 ? "(空)" : sb.toString();
        } catch (Exception e) {
            return "读取失败: " + e;
        }
    }

    public static void clear() {
        if (file != null) {
            try { file.delete(); } catch (Exception ignored) { }
        }
    }

    /** 装一个全局崩溃记录，便于排查闪退 */
    public static void installCrashHandler() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                if (enabled) {
                    write("CRASH", "线程 " + t.getName() + " 抛出 " + e);
                    StackTraceElement[] st = e.getStackTrace();
                    for (int i = 0; i < Math.min(st.length, 30); i++)
                        write("CRASH", "    at " + st[i]);
                    Throwable c = e.getCause();
                    if (c != null) write("CRASH", "caused by " + c);
                }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }
}
