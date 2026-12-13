package com.dsh.exam;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.view.Window;
import android.view.WindowManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;

public class MainActivity extends Activity {

    FrameLayout frame;
    ImageView bgImg;
    View scrim;
    LinearLayout root, content;
    int pickedProject = 0;
    TextView projDisplay;
    View navBar;
    boolean kbShown = false;
    int frameFullHeight = 0;
    TextView tvTitle, tvPill, tabIcon[], tabLabel[];
    int tab = 0;
    JSONArray exams = new JSONArray();
    JSONArray projects = new JSONArray();
    JSONArray chartExams = new JSONArray();
    int chartPick = 0;
    int restoreTab = 0;
    final ArrayList<String> projNames = new ArrayList<String>();
    static final int REQ_PICK = 1001;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) {
            restoreTab = b.getInt("tab", 0);
            chartPick = b.getInt("chartPick", 0);
        }
        Theme.load(this);
        frame = new FrameLayout(this);
        bgImg = new ImageView(this);
        bgImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        scrim = new View(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        frame.addView(bgImg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        frame.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        frame.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        applyWallpaper();

        // 键盘弹出会改变 frame 高度；把壁纸高度锁在"无键盘时的整屏"，
        // 这样 CENTER_CROP 不会因为窗口变矮而重新裁切
        frame.post(new Runnable() {
            public void run() {
                frameFullHeight = frame.getHeight();
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) bgImg.getLayoutParams();
                lp.height = frameFullHeight;
                lp.gravity = Gravity.TOP;
                bgImg.setLayoutParams(lp);
                FrameLayout.LayoutParams slp = (FrameLayout.LayoutParams) scrim.getLayoutParams();
                slp.height = frameFullHeight;
                slp.gravity = Gravity.TOP;
                scrim.setLayoutParams(slp);
            }
        });

        frame.getViewTreeObserver().addOnGlobalLayoutListener(
                new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            public void onGlobalLayout() {
                android.graphics.Rect r = new android.graphics.Rect();
                frame.getWindowVisibleDisplayFrame(r);
                boolean shown = r.height() < frameFullHeight * 0.82;
                if (shown != kbShown) {
                    kbShown = shown;
                    applyKeyboardState();
                }
            }
        });

        Api.loadSession(this);
        Subs.load(this);
        Dbg.init(this);
        Dbg.installCrashHandler();

        if (Api.token.length() > 0) {
            // 有 token：先静默校验一次，过期就回登录页
            rebuild("成绩", "载入中…");
            content.removeAllViews();
            content.addView(Ui.tv(this, "正在恢复登录状态…", 12f, Ui.ON_SURFACE_VAR, false),
                    Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 10));
            new Thread(new Runnable() {
                public void run() {
                    if (Api.jwt.length() == 0) Api.ensureJwt(Api.mobile);
                    final boolean ok = Api.loadStudent();
                    if (ok && Api.schNo.length() == 0) Api.fetchStudentInfo();
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (ok) {
                                showMain();
                            } else {
                                Api.clearSession(MainActivity.this);
                                showLogin("");
                            }
                        }
                    });
                }
            }).start();
        } else {
            showLogin(getSharedPreferences("app", MODE_PRIVATE).getString("mobile", ""));
        }
    }

    void applyWallpaper() {
        if (Theme.wallpaper.isEmpty()) {
            bgImg.setImageDrawable(null);
            scrim.setBackgroundColor(Ui.BG);
            return;
        }
        if (Theme.wallpaper.startsWith("g")) {
            int idx = 0;
            try { idx = Integer.parseInt(Theme.wallpaper.substring(1)); } catch (Exception ignored) { }
            int[][] gs = {
                    {0xFFE8F0FE, 0xFFFDF3F7},
                    {0xFFF3E8FF, 0xFFE8F6FF},
                    {0xFFFFF4E5, 0xFFEAF6EA},
            };
            int[] pair = gs[Math.max(0, Math.min(gs.length - 1, idx))];
            bgImg.setImageDrawable(null);
            scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, pair));
            return;
        }
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(Theme.wallpaper, o);
            int sw = getResources().getDisplayMetrics().widthPixels;
            int sh = getResources().getDisplayMetrics().heightPixels;
            int target = Math.max(sw, sh);
            int sample = 1;
            while (o.outWidth / sample > target || o.outHeight / sample > target) sample *= 2;
            o.inJustDecodeBounds = false;
            o.inSampleSize = sample;
            Bitmap b = BitmapFactory.decodeFile(Theme.wallpaper, o);
            if (b == null) { scrim.setBackgroundColor(Ui.BG); return; }

            if (Theme.blur > 0) {
                int div = Theme.blur == 1 ? 3 : 6;          // 1/3 柔和，1/6 磨砂
                int r = Theme.blur == 1 ? 6 : 10;
                int bw = Math.max(16, b.getWidth() / div);
                int bh = Math.max(16, b.getHeight() / div);
                Bitmap small = Bitmap.createScaledBitmap(b, bw, bh, true);
                Bitmap blurred = boxBlur(boxBlur(small, r), r);
                b = Bitmap.createScaledBitmap(blurred, b.getWidth(), b.getHeight(), true);
            }
            bgImg.setImageBitmap(b);

            int[] alphas = {0x14, 0x55, 0x8C};
            scrim.setBackgroundColor(Ui.alpha(0xFFFFFF, alphas[Math.max(0, Math.min(2, Theme.scrim))]));
        } catch (Exception e) {
            bgImg.setImageDrawable(null);
            scrim.setBackgroundColor(Ui.BG);
        }
    }

    /** 两遍滑动窗口 box blur，比缩放糊清晰得多 */
    static Bitmap boxBlur(Bitmap in, int radius) {
        int w = in.getWidth(), h = in.getHeight();
        int[] src = new int[w * h];
        in.getPixels(src, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        int[] out = new int[w * h];
        int div = radius * 2 + 1;

        for (int y = 0; y < h; y++) {
            int r = 0, g = 0, b = 0;
            for (int i = -radius; i <= radius; i++) {
                int x = Math.min(w - 1, Math.max(0, i));
                int c = src[y * w + x];
                r += (c >> 16) & 0xFF; g += (c >> 8) & 0xFF; b += c & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                tmp[y * w + x] = 0xFF000000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
                int xa = Math.min(w - 1, x + radius + 1);
                int xs = Math.max(0, x - radius);
                int ca = src[y * w + xa], cs = src[y * w + xs];
                r += ((ca >> 16) & 0xFF) - ((cs >> 16) & 0xFF);
                g += ((ca >> 8) & 0xFF) - ((cs >> 8) & 0xFF);
                b += (ca & 0xFF) - (cs & 0xFF);
            }
        }
        for (int x = 0; x < w; x++) {
            int r = 0, g = 0, b = 0;
            for (int i = -radius; i <= radius; i++) {
                int y = Math.min(h - 1, Math.max(0, i));
                int c = tmp[y * w + x];
                r += (c >> 16) & 0xFF; g += (c >> 8) & 0xFF; b += c & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                out[y * w + x] = 0xFF000000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
                int ya = Math.min(h - 1, y + radius + 1);
                int ys = Math.max(0, y - radius);
                int ca = tmp[ya * w + x], cs = tmp[ys * w + x];
                r += ((ca >> 16) & 0xFF) - ((cs >> 16) & 0xFF);
                g += ((ca >> 8) & 0xFF) - ((cs >> 8) & 0xFF);
                b += (ca & 0xFF) - (cs & 0xFF);
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888);
    }

    // ---------------- 顶栏 ----------------

    void buildChrome(String title, String pill) {
        root.removeAllViews();

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int hp = Ui.dp(this, 18);
        bar.setPadding(hp, Ui.dp(this, 14), hp, Ui.dp(this, 6));

        tvTitle = Ui.tv(this, title, 17f, Ui.ON_SURFACE, true);
        bar.addView(tvTitle);

        tvPill = Ui.tv(this, pill, 11.5f, Theme.s.onPrimaryContainer, true);
        tvPill.setBackground(Ui.round(this, Theme.s.primaryContainer, 100));
        tvPill.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = Ui.dp(this, 10);
        bar.addView(tvPill, plp);

        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView search = Ui.tv(this, "⌕", 20f, Ui.ON_SURFACE, false);
        search.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        search.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setTab(1); }
        });
        TextView gear = Ui.tv(this, "⚙", 18f, Ui.ON_SURFACE, false);
        gear.setPadding(Ui.dp(this, 8), 0, 0, 0);
        gear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setTab(3); }
        });
        bar.addView(search);
        bar.addView(gear);
        root.addView(bar);

        FrameLayout holder = new FrameLayout(this);
        ScrollView sv = new ScrollView(this);
        if (content.getParent() != null)
            ((ViewGroup) content.getParent()).removeView(content);
        sv.addView(content);
        holder.addView(sv);
        root.addView(holder, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        navBar = buildNav();
        root.addView(navBar);
        applyKeyboardState();
    }

    LinearLayout buildNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable nb = new GradientDrawable();
        nb.setColor(Ui.alpha(Theme.s.surfaceC, Theme.wallpaper.isEmpty() ? 0xFF : 0xC2));
        if (Theme.floatingNav) {
            nb.setCornerRadius(Ui.dp(this, 28));
        } else {
            nb.setCornerRadii(new float[]{Ui.dp(this, 20), Ui.dp(this, 20),
                    Ui.dp(this, 20), Ui.dp(this, 20), 0, 0, 0, 0});
        }
        nav.setBackground(nb);
        nav.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 12));
        if (Theme.floatingNav) {
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.leftMargin = Ui.dp(this, 16);
            nlp.rightMargin = Ui.dp(this, 16);
            nlp.bottomMargin = Ui.dp(this, 12);
            nav.setLayoutParams(nlp);
            nav.setElevation(Ui.dp(this, 10));
        }

        String[] icons = {"◉", "⌕", "◈", "◍"};
        String[] labels = {"成绩", "查询", "图表", "我的"};
        tabIcon = new TextView[4];
        tabLabel = new TextView[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { setTab(idx); }
            });
            TextView ic = Ui.tv(this, icons[i], 17f, Ui.ON_SURFACE_VAR, false);
            ic.setGravity(Gravity.CENTER);
            ic.setWidth(Ui.dp(this, 46));
            ic.setHeight(Ui.dp(this, 30));
            TextView lb = Ui.tv(this, labels[i], 10.5f, Ui.ON_SURFACE_VAR, false);
            lb.setGravity(Gravity.CENTER);
            item.addView(ic);
            item.addView(lb);
            nav.addView(item, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tabIcon[i] = ic;
            tabLabel[i] = lb;
        }
        return nav;
    }

    /** 键盘弹出时把底栏滑出屏幕，收起时滑回；壁纸不再跟着动 */
    void applyKeyboardState() {
        if (navBar == null) return;
        float h = Ui.dp(this, 76);
        if (kbShown) {
            navBar.animate().translationY(h).alpha(0f).setDuration(150).start();
            navBar.postDelayed(new Runnable() {
                public void run() {
                    if (kbShown) navBar.setVisibility(View.GONE);
                }
            }, 160);
        } else {
            navBar.setVisibility(View.VISIBLE);
            navBar.animate().translationY(0f).alpha(1f).setDuration(180).start();
        }
    }

    void setTab(int idx) {
        tab = idx;
        for (int i = 0; i < 4; i++) {
            boolean on = i == idx;
            tabIcon[i].setTextColor(on ? Ui.PRIMARY : Ui.ON_SURFACE_VAR);
            tabLabel[i].setTextColor(on ? Ui.PRIMARY : Ui.ON_SURFACE_VAR);
            tabLabel[i].setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            tabIcon[i].setBackground(on ? Ui.round(this, Ui.PRIMARY_CONT, 100) : null);
            if (on) {
                tabIcon[i].setScaleX(0.86f);
                tabIcon[i].setScaleY(0.86f);
                tabIcon[i].animate().scaleX(1f).scaleY(1f).setDuration(180)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f))
                        .start();
            }
        }
        if (idx == 0) pageScores();
        else if (idx == 1) pageSearch();
        else if (idx == 2) pageChart();
        else pageMine();
        animateIn();
        // 保证导航在底部：内容区已在 buildChrome 里，这里只需重绘 content
    }

    /** 页面切换动画：按用户选定的过渡模式播放 */
    void animateIn() {
        int mode = Theme.transition;
        content.setAlpha(0f);
        content.setTranslationY(0f);
        content.setTranslationX(0f);
        content.setScaleX(1f);
        content.setScaleY(1f);
        android.view.ViewPropertyAnimator a = content.animate().alpha(1f).setDuration(230)
                .setInterpolator(new android.view.animation.DecelerateInterpolator());
        if (mode == 0) {                       // zoom
            content.setScaleX(0.985f);
            content.setScaleY(0.985f);
            content.setTranslationY(Ui.dp(this, 8));
            a.scaleX(1f).scaleY(1f).translationY(0f).setDuration(240);
        } else if (mode == 2) {                 // rightToLeft
            content.setTranslationX(Ui.dp(this, 28));
            a.translationX(0f);
        } else if (mode == 3) {                 // leftToRight
            content.setTranslationX(-Ui.dp(this, 28));
            a.translationX(0f);
        } else if (mode == 4) {                 // upToDown
            content.setTranslationY(-Ui.dp(this, 20));
            a.translationY(0f);
        } else if (mode == 5) {                 // downToUp
            content.setTranslationY(Ui.dp(this, 20));
            a.translationY(0f);
        } else if (mode == 6) {                 // none
            content.setAlpha(1f);
            return;
        }
        a.start();
    }

    /** 进入新 Activity 时按模式选动画 */
    void openWithTransition(Intent it) {
        startActivity(it);
        switch (Theme.transition) {
            case 0: overridePendingTransition(R.anim.zoom_in, R.anim.hold); break;
            case 1: overridePendingTransition(R.anim.fade_in, R.anim.hold); break;
            case 2: overridePendingTransition(R.anim.slide_in_right, R.anim.hold); break;
            case 3: overridePendingTransition(R.anim.slide_in_left, R.anim.hold); break;
            case 4: overridePendingTransition(R.anim.slide_in_top, R.anim.hold); break;
            case 5: overridePendingTransition(R.anim.slide_in_bottom, R.anim.hold); break;
            default: break;
        }
    }

    void rebuild(String title, String pill) {
        buildChrome(title, pill);
        for (int i = 0; i < 4; i++) {
            boolean on = i == tab;
            tabIcon[i].setTextColor(on ? Ui.PRIMARY : Ui.ON_SURFACE_VAR);
            tabLabel[i].setTextColor(on ? Ui.PRIMARY : Ui.ON_SURFACE_VAR);
            tabLabel[i].setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            tabIcon[i].setBackground(on ? Ui.round(this, Ui.PRIMARY_CONT, 100) : null);
        }
    }

    // ---------------- 登录 ----------------

    void showLogin(String savedMobile) {
        root.removeAllViews();
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 0.4f));

        LinearLayout c = Ui.card(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(this, 20);
        clp.rightMargin = Ui.dp(this, 20);

        c.addView(Ui.tv(this, "成绩助手", 26f, Ui.ON_SURFACE, true));
        c.addView(Ui.tv(this, "助学帮 · 第三方客户端 · 无广告", 11.5f, Ui.ON_SURFACE_VAR, false));

        final EditText m = Ui.field(this, "手机号", InputType.TYPE_CLASS_PHONE);
        m.setText(savedMobile);
        final EditText p = Ui.field(this, "密码", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final TextView btn = Ui.button(this, "登录", false);

        c.addView(m, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16));
        c.addView(p, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        c.addView(btn, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18));

        root.addView(c, clp);

        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String mm = m.getText().toString().trim();
                final String pp = p.getText().toString().trim();
                if (mm.length() == 0 || pp.length() == 0) {
                    Toast.makeText(MainActivity.this, "手机号和密码都要填", Toast.LENGTH_SHORT).show();
                    return;
                }
                btn.setText("登录中…");
                new Thread(new Runnable() {
                    public void run() {
                        boolean okLogin = Api.login(mm, pp);
                        if (okLogin) Api.fetchJwt(mm, pp);
                        okLogin = okLogin && Api.loadStudent();
                        if (okLogin) { Api.ensureJwt(mm); Api.fetchStudentInfo(); }
                        final boolean ok = okLogin;
                        runOnUiThread(new Runnable() {
                            public void run() {
                                if (ok) {
                                    getSharedPreferences("app", MODE_PRIVATE).edit()
                                            .putString("mobile", mm).apply();
                                    Api.saveSession(MainActivity.this);
                                    showMain();
                                } else {
                                    btn.setText("登录");
                                    Toast.makeText(MainActivity.this, "登录失败，检查账号密码",
                                            Toast.LENGTH_LONG).show();
                                }
                            }
                        });
                    }
                }).start();
            }
        });
    }

    void showMain() {
        rebuild("成绩", "☾ " + Api.stuName);
        // 主题/口径切换会 recreate，这里恢复到原来那个 tab
        setTab(Math.max(0, Math.min(3, restoreTab)));
        restoreTab = 0;
    }

    // ---------------- 组件 ----------------

    View sectionHeader(String title, boolean chevron) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(Ui.tv(this, title, 14.5f, Ui.ON_SURFACE, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (chevron) h.addView(Ui.tv(this, "›", 20f, Ui.ON_SURFACE_VAR, false));
        return h;
    }

    /** 列表行：左侧圆角缩略块 + 两行文字 + 右侧符号 */
    View row(String thumb, String title, String sub, String trail, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(Ui.round(this, Ui.alpha(Theme.s.surfaceC, Theme.wallpaper.isEmpty() ? 0xFF : 0xAA), 16));
        r.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 8);
        r.setLayoutParams(rlp);

        TextView t = Ui.tv(this, thumb, 15f, 0xFFFFFFFF, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(this, Ui.PRIMARY, 10));
        r.addView(t, new LinearLayout.LayoutParams(Ui.dp(this, 46), Ui.dp(this, 46)));

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0);
        mid.addView(Ui.tv(this, title, 14.5f, Ui.ON_SURFACE, true));
        mid.addView(Ui.tv(this, sub, 11f, Ui.ON_SURFACE_VAR, false));
        r.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (trail != null && trail.length() > 0)
            r.addView(Ui.tv(this, trail, 15f, Ui.ON_SURFACE_VAR, false));

        if (l != null) r.setOnClickListener(l);
        return r;
    }

    // ---------------- 成绩 ----------------

    void pageScores() {
        rebuild("成绩", "☾ " + Api.stuName);
        content.removeAllViews();

        LinearLayout hero = Ui.card(this);
        hero.addView(Ui.tv(this, Api.stuName + " · " + Api.gradeName, 17f, Ui.ON_SURFACE, true));
        hero.addView(Ui.tv(this, Api.schName, 11.5f, Ui.ON_SURFACE_VAR, false));
        final JSONObject[] heroData = new JSONObject[]{null};
        LinearLayout totalRow = new LinearLayout(this);
        totalRow.setOrientation(LinearLayout.HORIZONTAL);
        totalRow.setGravity(Gravity.CENTER_VERTICAL);
        final TextView totalLine = Ui.tv(this, "总分 ——", 26f, Ui.PRIMARY, true);
        totalRow.addView(totalLine, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hero.addView(totalRow, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        final LinearLayout heroToggle = new LinearLayout(this);
        hero.addView(heroToggle);
        final TextView cmpLine = Ui.tv(this, "正在读取最近一场…", 11f, Ui.ON_SURFACE_VAR, false);
        hero.addView(cmpLine);
        content.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content.addView(sectionHeader("最近考试", true),
                Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 18));

        final LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(listBox);

        new Thread(new Runnable() {
            public void run() {
                final JSONArray ex = Api.myExams();
                JSONObject latest = null;
                String latestName = null;
                if (ex.length() > 0) {
                    JSONObject first = ex.optJSONObject(0);
                    Api.examNo = first.optString("examNo");
                    Api.kaoHao = first.optString("stuNo");
                    latest = Api.subScores(Api.kaoHao);
                    latestName = first.optString("examName");
                }
                final JSONObject fd = latest;
                final String fn = latestName;
                runOnUiThread(new Runnable() {
                    public void run() {
                        exams = ex;
                        heroData[0] = fd;
                        if (fd != null) {
                            JSONArray raws = fd.optJSONArray("stuSubScoreDtos");
                            if (raws == null) raws = new JSONArray();
                            totalLine.setText("总分 " + Subs.total(raws, Subs.mode));
                            heroToggle.removeAllViews();
                            if (Subs.hasScaled(raws)) {
                                heroToggle.addView(Ui.modeToggle(MainActivity.this,
                                        new Runnable() {
                                            public void run() { pageScores(); }
                                        }));
                            }
                        }
                        if (fn != null) cmpLine.setText(fn);
                        listBox.removeAllViews();
                        for (int i = 0; i < ex.length(); i++) {
                            final JSONObject e = ex.optJSONObject(i);
                            String name = e.optString("examName");
                            if (name.length() == 0) name = "考试";
                            String tp = e.optString("examType");
                            String thumb = tp.length() > 0 ? tp.substring(0, 1) : "考";
                            View rv = row(thumb,
                                    name,
                                    "考号 " + e.optString("stuNo") + " · " + e.optString("scorePublishTime"),
                                    "›",
                                    new View.OnClickListener() {
                                        public void onClick(View v) {
                                            openDetail(e);
                                        }
                                    });
                            rv.setAlpha(0f);
                            rv.setTranslationY(Ui.dp(MainActivity.this, 16));
                            rv.animate().alpha(1f).translationY(0f)
                                    .setStartDelay(40L * i).setDuration(240)
                                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                    .start();
                            listBox.addView(rv);
                        }
                    }
                });
            }
        }).start();
    }

    void openDetail(JSONObject e) {
        Api.examNo = e.optString("examNo");
        Api.examName = e.optString("examName");
        Api.kaoHao = e.optString("stuNo");
        openWithTransition(new Intent(this, DetailActivity.class));
    }

    // ---------------- 查询 ----------------

    void pageSearch() {
        rebuild("搜索考试项目", "只能查本人考试");
        content.removeAllViews();

        LinearLayout c = Ui.card(this);
        c.addView(Ui.tv(this, "学生信息", 13f, Ui.ON_SURFACE, true));
        c.addView(Ui.tv(this, Api.stuName + " | " + Api.gradeName + " | " + Api.schName,
                13f, Ui.ON_SURFACE, false));
        if (Api.schNo.length() > 0) {
            c.addView(Ui.tv(this, "本校代号 " + Api.schNo + "　考号前四位即学校代号",
                    10.5f, Ui.ON_SURFACE_VAR, false),
                    Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 4));
        }

        c.addView(Ui.tv(this, "考试项目", 13f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 16));
        LinearLayout projRow = new LinearLayout(this);
        projRow.setOrientation(LinearLayout.HORIZONTAL);
        projRow.setGravity(Gravity.CENTER_VERTICAL);
        projRow.setBackground(Ui.round(this, Theme.s.surfaceHighest, 12));
        projRow.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 13));
        projDisplay = Ui.tv(this, projNames.isEmpty() ? "请选择考试项目" : projNames.get(pickedProject),
                14f, Ui.ON_SURFACE, false);
        projRow.addView(projDisplay, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        projRow.addView(Ui.tv(this, "⌄", 15f, Ui.ON_SURFACE_VAR, false));
        projRow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showProjectPicker(); }
        });
        c.addView(projRow, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        c.addView(Ui.tv(this, "准考证号", 13f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 16));
        final EditText kao = Ui.field(this, "请输入准考证号", InputType.TYPE_CLASS_NUMBER);
        c.addView(kao, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6));

        final TextView btn = Ui.button(this, "立即查询", false);
        c.addView(btn, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 22));

        TextView link = Ui.tv(this, "无法查询学情报告？", 13f, Ui.PRIMARY, false);
        link.setGravity(Gravity.CENTER);
        link.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Toast.makeText(MainActivity.this,
                        "逐题分析属官方付费模块；各科分数与答题卡免费。", Toast.LENGTH_LONG).show();
            }
        });
        c.addView(link, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        content.addView(c);
        final LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        final JSONObject[] lastResult = new JSONObject[]{null};
        final String[] lastKao = new String[]{""};
        content.addView(result, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        if (projNames.isEmpty()) {
            new Thread(new Runnable() {
                public void run() {
                    projects = Api.searchProjects();
                    final ArrayList<String> tmp = new ArrayList<String>();
                    for (int i = 0; i < projects.length(); i++)
                        tmp.add(projects.optJSONObject(i).optString("examName"));
                    runOnUiThread(new Runnable() {
                        public void run() {
                            projNames.clear();
                            projNames.addAll(tmp);
                            if (projDisplay != null)
                                projDisplay.setText(projNames.isEmpty()
                                        ? "请选择考试项目" : projNames.get(pickedProject));
                        }
                    });
                }
            }).start();
        }

        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String k = kao.getText().toString().trim();
                if (projNames.isEmpty()) {
                    Toast.makeText(MainActivity.this, "项目还没加载完", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (k.length() == 0) {
                    Toast.makeText(MainActivity.this, "请先填准考证号", Toast.LENGTH_SHORT).show();
                    return;
                }
                btn.setText("查询中…");
                new Thread(new Runnable() {
                    public void run() {
                        int pos = Math.max(0, Math.min(pickedProject,
                                Math.max(projects.length() - 1, 0)));
                        JSONObject proj = projects.optJSONObject(pos);
                        if (proj == null) proj = new JSONObject();
                        long en = 0;
                        try { en = Long.parseLong(proj.optString("examNo")); } catch (Exception ignored) { }
                        final String examNoStr = proj.optString("examNo");
                        final String examName = proj.optString("examName");
                        Api.examNo = examNoStr;
                        Api.examName = examName;
                        Api.kaoHao = k;

                        // 先确保拿到 JWT（会话恢复的场景下可能是空的）
                        Api.ensureJwt(Api.mobile);
                        // 先查考生信息（JWT 接口），确认后再绑定
                        JSONObject info = Api.examStuInfo(examNoStr, k);
                        int code = info.optInt("code");
                        final JSONObject d = info.optJSONObject("datas");
                        final int fcode = code;

                        runOnUiThread(new Runnable() {
                            public void run() {
                                btn.setText("立即查询");
                                if (fcode == 200 && d != null) {
                                    showConfirmDialog(examName,
                                            d.optString("schName"),
                                            d.optString("stuName"),
                                            d.optString("claName"),
                                            d.optString("stuNo"),
                                            new Runnable() {
                                                public void run() { doBindThenLoad(examNoStr, k, result); }
                                            });
                                    return;
                                }
                                if (fcode == -1000) {
                                    Toast.makeText(MainActivity.this, "准考证号不存在",
                                            Toast.LENGTH_LONG).show();
                                    return;
                                }
                                // -6000：该场已关联，用当前绑定者信息兜底
                                new Thread(new Runnable() {
                                    public void run() {
                                        JSONObject st = Api.checkState(examNoStr, k);
                                        final String who = st == null ? "" : st.optString("stuName");
                                        final String cla = (who.length() > 0 && who.equals(Api.stuName))
                                                ? Api.claName : "";
                                        runOnUiThread(new Runnable() {
                                            public void run() {
                                                if (who.length() == 0) {
                                                    Toast.makeText(MainActivity.this,
                                                            "该场已关联，但服务端未返回考生信息；请确认准考证号",
                                                            Toast.LENGTH_LONG).show();
                                                }
                                                showConfirmDialog(examName, Api.schName, who, cla, k,
                                                        new Runnable() {
                                                            public void run() {
                                                                doBindThenLoad(examNoStr, k, result);
                                                            }
                                                        });
                                            }
                                        });
                                    }
                                }).start();
                            }
                        });
                    }
                }).start();
            }
        });
    }

    /** 确认后绑定 + 拉成绩 */
    void doBindThenLoad(final String examNoStr, final String kao, final LinearLayout result) {
        result.removeAllViews();
        result.addView(Ui.tv(this, "查询中…", 12f, Ui.ON_SURFACE_VAR, false));
        new Thread(new Runnable() {
            public void run() {
                long en = 0;
                try { en = Long.parseLong(examNoStr); } catch (Exception ignored) { }
                Api.bindExam(en, kao);
                final JSONObject datas = Api.subScores(kao);
                runOnUiThread(new Runnable() {
                    public void run() {
                        result.removeAllViews();
                        result.addView(Ui.tv(MainActivity.this,
                                Api.examName + " · 考号 " + kao, 14f, Ui.ON_SURFACE, true),
                                Ui.lpm(MainActivity.this, ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT, 10));
                        Scores.render(MainActivity.this, result, datas, kao, null);
                    }
                });
            }
        }).start();
    }

    /** 兼容旧调用（确认后拉取成绩） */
    void loadAndShowResult(final String kao, final LinearLayout result) {
        result.removeAllViews();
        result.addView(Ui.tv(this, "查询中…", 12f, Ui.ON_SURFACE_VAR, false));
        new Thread(new Runnable() {
            public void run() {
                final JSONObject datas = Api.subScores(kao);
                runOnUiThread(new Runnable() {
                    public void run() {
                        result.removeAllViews();
                        result.addView(Ui.tv(MainActivity.this,
                                Api.examName + " · 考号 " + kao, 14f, Ui.ON_SURFACE, true),
                                Ui.lpm(MainActivity.this, ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT, 10));
                        Scores.render(MainActivity.this, result, datas, kao, null);
                    }
                });
            }
        }).start();
    }

    void showLogDialog() {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.s.surfaceC);
        g.setCornerRadius(Ui.dp(this, 24));
        box.setBackground(g);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 12));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.tv(this, "调试日志", 16f, Ui.ON_SURFACE, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = Ui.tv(this, "✕", 15f, Ui.ON_SURFACE_VAR, false);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        });
        head.addView(close);
        box.addView(head);

        long kb = Dbg.size() / 1024;
        box.addView(Ui.tv(this, "大小 " + kb + " KB　" + Dbg.path(this), 9.5f,
                Ui.ON_SURFACE_VAR, false), Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4));

        TextView tv = Ui.tv(this, Dbg.readAll(), 9.5f, Ui.ON_SURFACE, false);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        box.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 380)));

        TextView copy = Ui.button(this, "复制全部", false);
        copy.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                android.content.ClipboardManager cm = (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("log", Dbg.readAll()));
                Toast.makeText(MainActivity.this, "已复制", Toast.LENGTH_SHORT).show();
            }
        });
        box.addView(copy, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setDimAmount(0.35f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    void showProjectPicker() {
        if (projNames.isEmpty()) {
            Toast.makeText(this, "项目列表还没加载完", Toast.LENGTH_SHORT).show();
            return;
        }
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.s.surfaceC);
        g.setCornerRadii(new float[]{Ui.dp(this, 24), Ui.dp(this, 24),
                Ui.dp(this, 24), Ui.dp(this, 24), 0, 0, 0, 0});
        box.setBackground(g);
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 12));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.tv(this, "选择考试项目", 16f, Ui.ON_SURFACE, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = Ui.tv(this, "✕", 15f, Ui.ON_SURFACE_VAR, false);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        });
        head.addView(close);
        box.addView(head, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4));

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < projNames.size(); i++) {
            final int idx = i;
            boolean on = i == pickedProject;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
            if (on) row.setBackground(Ui.round(this, Theme.s.secondaryContainer, 12));
            row.addView(Ui.tv(this, projNames.get(i), 13.5f,
                            on ? Theme.s.onSecondaryContainer : Ui.ON_SURFACE, on),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (on) row.addView(Ui.tv(this, "✓", 14f, Theme.s.onSecondaryContainer, true));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    pickedProject = idx;
                    if (projDisplay != null) projDisplay.setText(projNames.get(idx));
                    d.dismiss();
                }
            });
            list.addView(row, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, i == 0 ? 6 : 0));
        }
        sv.addView(list);
        box.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 420)));

        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setDimAmount(0.35f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    /** MD3 二级确认：请确认考生信息 */
    void showConfirmDialog(final String examName, final String school, final String name,
                           final String cla, final String kao, final Runnable onConfirm) {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.s.surfaceC);
        g.setCornerRadius(Ui.dp(this, 28));
        box.setBackground(g);
        box.setPadding(Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 24), Ui.dp(this, 18));

        TextView title = Ui.tv(this, "请确认考生信息", 19f, Ui.ON_SURFACE, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4));

        TextView examTv = Ui.tv(this, examName, 11.5f, Ui.ON_SURFACE_VAR, false);
        examTv.setGravity(Gravity.CENTER);
        box.addView(examTv, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 6));

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setBackground(Ui.round(this, Theme.s.surfaceHighest, 16));
        rows.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        if (school != null && school.length() > 0 && !school.equals("null"))
            addInfoRow(rows, "所属学校", school);
        if (name != null && name.length() > 0 && !name.equals("null"))
            addInfoRow(rows, "考生姓名", name);
        if (cla != null && cla.length() > 0 && !cla.equals("null"))
            addInfoRow(rows, "所属班级", cla);
        addInfoRow(rows, "准考证号", kao);
        box.addView(rows, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 16));

        TextView ok = Ui.button(this, "确认信息，立即查询", false);
        ok.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                d.dismiss();
                onConfirm.run();
            }
        });
        box.addView(ok, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18));

        TextView cancel = Ui.tv(this, "信息有误？返回搜索考试", 12.5f, Ui.PRIMARY, false);
        cancel.setGravity(Gravity.CENTER);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        });
        box.addView(cancel, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 12));

        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout(Ui.dp(this, 320), ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.4f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    void addInfoRow(LinearLayout parent, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView l = Ui.tv(this, label + "：", 12.5f, Ui.ON_SURFACE_VAR, false);
        l.setWidth(Ui.dp(this, 82));
        row.addView(l);
        row.addView(Ui.tv(this, value == null || value.length() == 0 ? "—" : value,
                13f, Ui.ON_SURFACE, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 7));
    }

    // ---------------- 图表 ----------------

    void pageChart() {
        rebuild("成绩雷达", "可切换场次");
        content.removeAllViews();

        // 场次选择行
        LinearLayout sel = Ui.card(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(Ui.tv(this, "考试场次", 11f, Ui.ON_SURFACE_VAR, false));
        final TextView nameTv = Ui.tv(this, "加载中…", 14f, Ui.ON_SURFACE, true);
        left.addView(nameTv);
        row.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sw = Ui.tv(this, "切换", 12f, Theme.s.onSecondaryContainer, true);
        sw.setBackground(Ui.round(this, Theme.s.secondaryContainer, 100));
        sw.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
        row.addView(sw);
        sel.addView(row);
        content.addView(sel);

        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        content.addView(box, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        sw.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (chartExams.length() == 0) {
                    Toast.makeText(MainActivity.this, "考试列表还没加载完", Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] names = new String[chartExams.length()];
                for (int i = 0; i < chartExams.length(); i++)
                    names[i] = chartExams.optJSONObject(i).optString("examName");
                pickOne("切换考试场次", names, chartPick, new OnPick() {
                    public void onPick(int idx) {
                        chartPick = idx;
                        pageChart();
                    }
                });
            }
        });

        final boolean needLoad = chartExams.length() == 0;
        new Thread(new Runnable() {
            public void run() {
                if (needLoad) chartExams = Api.myExams();
                final JSONArray ex = chartExams;
                JSONObject d = null;
                String nm = "";
                if (ex.length() > 0) {
                    int idx = Math.max(0, Math.min(chartPick, ex.length() - 1));
                    JSONObject f = ex.optJSONObject(idx);
                    nm = f.optString("examName");
                    Api.examNo = f.optString("examNo");
                    Api.kaoHao = f.optString("stuNo");
                    d = Api.subScores(f.optString("stuNo"));
                }
                final JSONObject fd = d;
                final String fn = nm;
                runOnUiThread(new Runnable() {
                    public void run() {
                        nameTv.setText(fn.length() == 0 ? "无考试记录" : fn);
                        box.removeAllViews();
                        if (fd == null) {
                            box.addView(Ui.tv(MainActivity.this, "没有成绩数据", 12f, Ui.ERROR, false));
                            return;
                        }
                        JSONArray subs = fd.optJSONArray("stuSubScoreDtos");
                        if (subs == null) subs = new JSONArray();

                        if (Subs.hasScaled(subs)) {
                            box.addView(Ui.modeToggle(MainActivity.this, new Runnable() {
                                public void run() { pageChart(); }
                            }), Ui.lpm(MainActivity.this, ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT, 6));
                        }

                        java.util.List<JSONObject> picked = Subs.pick(subs, Subs.mode);
                        int n = picked.size();
                        String[] names = new String[n];
                        String[] labels = new String[n];
                        float[] vals = new float[n];
                        float[] avg = new float[n];
                        for (int i = 0; i < n; i++) {
                            JSONObject o = picked.get(i);
                            names[i] = Subs.name(o);
                            labels[i] = Ui.fmt(o.optString("score"));
                            try { vals[i] = Float.parseFloat(o.optString("scoreRate")); } catch (Exception ignored) { }
                            double full = 1, a = 0;
                            try { full = Double.parseDouble(o.optString("subScore")); } catch (Exception ignored) { }
                            try { a = Double.parseDouble(o.optString("schSubAvg")); } catch (Exception ignored) { }
                            avg[i] = (float) (a * 100.0 / Math.max(full, 1));
                        }

                        LinearLayout card = Ui.card(MainActivity.this);
                        card.addView(Ui.tv(MainActivity.this, "得分率雷达", 13f, Ui.ON_SURFACE, true));
                        card.addView(Ui.tv(MainActivity.this,
                                (Subs.mode == 1 ? "赋分" : "原始分") + " · 顶点为实得分，半径按得分率",
                                10.5f, Ui.ON_SURFACE_VAR, false));
                        RadarView rv = new RadarView(MainActivity.this);
                        rv.setData(names, vals, labels);
                        card.addView(rv, Ui.lpm(MainActivity.this,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 6));
                        box.addView(card);

                        LinearLayout bar = Ui.card(MainActivity.this);
                        bar.addView(Ui.tv(MainActivity.this, "得分率对比", 13f, Ui.ON_SURFACE, true));
                        ChartView cv = new ChartView(MainActivity.this);
                        cv.setData(names, vals, avg);
                        bar.addView(cv, Ui.lpm(MainActivity.this,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 6));
                        box.addView(bar, Ui.lpm(MainActivity.this,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 10));
                    }
                });
            }
        }).start();
    }

    interface OnPick {
        void onPick(int idx);
    }

    /** MD3 底部单选面板，供过渡动画/考试场次复用 */
    void pickOne(String title, String[] items, int selected, final OnPick cb) {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.s.surfaceC);
        g.setCornerRadii(new float[]{Ui.dp(this, 24), Ui.dp(this, 24),
                Ui.dp(this, 24), Ui.dp(this, 24), 0, 0, 0, 0});
        box.setBackground(g);
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 12));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.tv(this, title, 16f, Ui.ON_SURFACE, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = Ui.tv(this, "✕", 15f, Ui.ON_SURFACE_VAR, false);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); }
        });
        head.addView(close);
        box.addView(head, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 4));

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            boolean on = i == selected;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
            if (on) row.setBackground(Ui.round(this, Theme.s.secondaryContainer, 12));
            row.addView(Ui.tv(this, items[i], 13.5f,
                            on ? Theme.s.onSecondaryContainer : Ui.ON_SURFACE, on),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (on) row.addView(Ui.tv(this, "✓", 14f, Theme.s.onSecondaryContainer, true));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    d.dismiss();
                    cb.onPick(idx);
                }
            });
            list.addView(row, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, i == 0 ? 6 : 0));
        }
        sv.addView(list);
        box.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 420)));
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setDimAmount(0.35f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    static String shortName(String s) {
        if (s == null) return "";
        if (s.startsWith("化学")) return "化学";
        if (s.startsWith("生物")) return "生物";
        return s;
    }

    // ---------------- 我的 ----------------

    void pageMine() {
        rebuild("我的", Api.gradeName);
        content.removeAllViews();

        LinearLayout c = Ui.card(this);
        c.addView(Ui.tv(this, Api.stuName, 19f, Ui.ON_SURFACE, true));
        c.addView(Ui.tv(this, mask(Api.mobile) + " · " + Api.schName, 11.5f, Ui.ON_SURFACE_VAR, false));
        if (Api.schNo.length() > 0) {
            c.addView(Ui.tv(this, "学校代号 " + Api.schNo + "（考号前四位）", 11f,
                    Ui.ON_SURFACE_VAR, false));
        }
        content.addView(c);

        // 外观
        LinearLayout look = Ui.card(this);
        look.addView(Ui.tv(this, "外观", 14f, Ui.ON_SURFACE, true));

        LinearLayout dyn = new LinearLayout(this);
        dyn.setOrientation(LinearLayout.HORIZONTAL);
        dyn.setGravity(Gravity.CENTER_VERTICAL);
        dyn.addView(Ui.tv(this, "动态调色（从壁纸取色）", 12.5f, Ui.ON_SURFACE, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final android.widget.Switch sw = new android.widget.Switch(this);
        sw.setChecked(Theme.dynamic);
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                Theme.dynamic = v;
                Theme.save(MainActivity.this);
                Theme.refresh(MainActivity.this);
                recreate();
            }
        });
        dyn.addView(sw);
        look.addView(dyn, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));
        String seedText = Theme.dynamic
                ? "当前种子 #" + String.format("%06X", Theme.seed & 0xFFFFFF) + "（壁纸取色）"
                : "当前种子 " + Theme.SEED_NAMES[Theme.seedIndex]
                  + " #" + String.format("%06X", Theme.seed & 0xFFFFFF);
        look.addView(Ui.tv(this, seedText, 10.5f, Ui.ON_SURFACE_VAR, false));

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 10; col++) {
                final int idx = row * 10 + col;
                if (idx >= Theme.SEEDS.length) break;
                TextView dot = Ui.tv(this, idx == Theme.seedIndex ? "✓" : "", 11f, 0xFFFFFFFF, true);
                dot.setGravity(Gravity.CENTER);
                dot.setBackground(Ui.round(this, Theme.SEEDS[idx], 100));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        Ui.dp(this, 26), Ui.dp(this, 26));
                lp.rightMargin = Ui.dp(this, 8);
                line.addView(dot, lp);
                dot.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Theme.seedIndex = idx;
                        Theme.dynamic = false;
                        Theme.save(MainActivity.this);
                        Theme.refresh(MainActivity.this);
                        recreate();
                    }
                });
            }
            grid.addView(line, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 8));
        }
        look.addView(grid);

        look.addView(Ui.tv(this, "壁纸", 12.5f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        LinearLayout walls = new LinearLayout(this);
        walls.setOrientation(LinearLayout.HORIZONTAL);
        String[] wnames = {"无", "晨雾", "紫夜", "暖阳", "相册"};
        for (int i = 0; i < wnames.length; i++) {
            final int idx = i;
            boolean on = Theme.wallpaper.equals(wallKey(i));
            TextView w = Ui.tv(this, wnames[i], 11.5f,
                    on ? Theme.s.onPrimary : Theme.s.onPrimaryContainer, true);
            w.setGravity(Gravity.CENTER);
            w.setBackground(Ui.round(this, on ? Theme.s.primary : Theme.s.primaryContainer, 100));
            w.setPadding(Ui.dp(this, 11), Ui.dp(this, 6), Ui.dp(this, 11), Ui.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            walls.addView(w, lp);
            w.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (idx == 4) pickImage();
                    else {
                        Theme.wallpaper = wallKey(idx);
                        Theme.save(MainActivity.this);
                        Theme.refresh(MainActivity.this);
                        recreate();
                    }
                }
            });
        }
        look.addView(walls, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        look.addView(Ui.tv(this, "壁纸效果", 12.5f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        LinearLayout effs = new LinearLayout(this);
        effs.setOrientation(LinearLayout.HORIZONTAL);
        String[] effNames = {"清晰", "柔和", "磨砂"};
        for (int i = 0; i < effNames.length; i++) {
            final int idx = i;
            boolean on = Theme.blur == i;
            TextView t = Ui.tv(this, effNames[i], 11.5f,
                    on ? Theme.s.onPrimary : Theme.s.onPrimaryContainer, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(this, on ? Theme.s.primary : Theme.s.primaryContainer, 100));
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            effs.addView(t, lp);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Theme.blur = idx;
                    Theme.save(MainActivity.this);
                    recreate();
                }
            });
        }
        look.addView(effs, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        look.addView(Ui.tv(this, "遮罩浓度", 12.5f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        LinearLayout scrims = new LinearLayout(this);
        scrims.setOrientation(LinearLayout.HORIZONTAL);
        String[] scNames = {"淡", "中", "浓"};
        for (int i = 0; i < scNames.length; i++) {
            final int idx = i;
            boolean on = Theme.scrim == i;
            TextView t = Ui.tv(this, scNames[i], 11.5f,
                    on ? Theme.s.onPrimary : Theme.s.onPrimaryContainer, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(this, on ? Theme.s.primary : Theme.s.primaryContainer, 100));
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            scrims.addView(t, lp);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Theme.scrim = idx;
                    Theme.save(MainActivity.this);
                    recreate();
                }
            });
        }
        look.addView(scrims, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        // 调色板风格
        look.addView(Ui.tv(this, "调色板风格", 12.5f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        LinearLayout pals = new LinearLayout(this);
        pals.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < Theme.PALETTE_NAMES.length; i++) {
            final int idx = i;
            boolean on = Theme.palette == i;
            TextView t = Ui.tv(this, Theme.PALETTE_NAMES[i], 11.5f,
                    on ? Theme.s.onPrimary : Theme.s.onPrimaryContainer, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(this, on ? Theme.s.primary : Theme.s.primaryContainer, 100));
            t.setPadding(Ui.dp(this, 11), Ui.dp(this, 6), Ui.dp(this, 11), Ui.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 6);
            pals.addView(t, lp);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Theme.palette = idx;
                    Theme.save(MainActivity.this);
                    Theme.refresh(MainActivity.this);
                    recreate();
                }
            });
        }
        look.addView(pals, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        // 页面过渡动画
        look.addView(Ui.tv(this, "页面过渡动画", 12.5f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        LinearLayout transRow = new LinearLayout(this);
        transRow.setGravity(Gravity.CENTER_VERTICAL);
        transRow.setBackground(Ui.round(this, Theme.s.surfaceHighest, 12));
        transRow.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        transRow.addView(Ui.tv(this, "当前：" + Theme.TRANS_NAMES[Theme.transition], 12.5f,
                        Ui.ON_SURFACE, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        transRow.addView(Ui.tv(this, "›", 16f, Ui.ON_SURFACE_VAR, false));
        transRow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pickOne("页面过渡动画", Theme.TRANS_NAMES, Theme.transition, new OnPick() {
                    public void onPick(int idx) {
                        Theme.transition = idx;
                        Theme.save(MainActivity.this);
                        recreate();
                    }
                });
            }
        });
        look.addView(transRow, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        // 底栏样式
        look.addView(Ui.tv(this, "底栏样式", 12.5f, Ui.ON_SURFACE, true),
                Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 14));
        LinearLayout navStyles = new LinearLayout(this);
        navStyles.setOrientation(LinearLayout.HORIZONTAL);
        String[] navNames = {"贴底", "悬浮"};
        for (int i = 0; i < navNames.length; i++) {
            final int idx = i;
            boolean on = (idx == 1) == Theme.floatingNav;
            TextView t = Ui.tv(this, navNames[i], 11.5f,
                    on ? Theme.s.onPrimary : Theme.s.onPrimaryContainer, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(this, on ? Theme.s.primary : Theme.s.primaryContainer, 100));
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(this, 8);
            navStyles.addView(t, lp);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Theme.floatingNav = idx == 1;
                    Theme.save(MainActivity.this);
                    recreate();
                }
            });
        }
        look.addView(navStyles, Ui.lpm(this, ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));
        content.addView(look, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        // 套餐
        final LinearLayout pk = Ui.card(this);
        pk.addView(Ui.tv(this, "套餐", 14f, Ui.ON_SURFACE, true));
        final TextView pkv = Ui.tv(this, "读取中…", 11.5f, Ui.ON_SURFACE_VAR, false);
        pk.addView(pkv);
        content.addView(pk, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        new Thread(new Runnable() {
            public void run() {
                final JSONObject p = Api.packageInfo();
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (p == null) { pkv.setText("读取失败"); return; }
                        JSONArray mods = p.optJSONArray("moduleNames");
                        StringBuilder sb = new StringBuilder();
                        if (mods != null) for (int i = 0; i < mods.length(); i++)
                            sb.append(mods.optString(i)).append("　");
                        pkv.setText("已购 " + (p.optInt("isBuy") == 1 ? "是" : "否")
                                + "　本场 " + (p.optBoolean("isPer") ? "已解锁" : "未解锁")
                                + "\n" + sb);
                    }
                });
            }
        }).start();

        // 调试
        LinearLayout dbgCard = Ui.card(this);
        dbgCard.addView(Ui.tv(this, "调试", 14f, Ui.ON_SURFACE, true));
        LinearLayout dbgRow = new LinearLayout(this);
        dbgRow.setGravity(Gravity.CENTER_VERTICAL);
        dbgRow.addView(Ui.tv(this, "记录接口请求 / 崩溃日志", 12f, Ui.ON_SURFACE, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final android.widget.Switch dbgSw = new android.widget.Switch(this);
        dbgSw.setChecked(Dbg.isEnabled());
        dbgSw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                Dbg.setEnabled(MainActivity.this, v);
                Toast.makeText(MainActivity.this, v ? "已开启调试日志" : "已关闭调试日志",
                        Toast.LENGTH_SHORT).show();
            }
        });
        dbgRow.addView(dbgSw);
        dbgCard.addView(dbgRow, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 8));

        LinearLayout dbgActions = new LinearLayout(this);
        dbgActions.setOrientation(LinearLayout.HORIZONTAL);
        TextView viewLog = Ui.button(this, "查看日志", true);
        TextView clearLog = Ui.button(this, "清空", true);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        b1.rightMargin = Ui.dp(this, 8);
        dbgActions.addView(viewLog, b1);
        dbgActions.addView(clearLog, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        dbgCard.addView(dbgActions, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));
        viewLog.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showLogDialog(); }
        });
        clearLog.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Dbg.clear();
                Toast.makeText(MainActivity.this, "已清空", Toast.LENGTH_SHORT).show();
                pageMine();
            }
        });
        content.addView(dbgCard, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        LinearLayout about = Ui.card(this);
        about.addView(Ui.tv(this, "关于", 14f, Ui.ON_SURFACE, true));
        about.addView(Ui.tv(this, "版本 " + versionName() + "\n"
                + "· 数据直连助学帮官方接口\n· 不保存密码，仅本地存 token\n"
                + "· 界面参考 HFSPro / md3Music / PiliPlus\n· 逐题小题分属官方付费模块，不绕过",
                11.5f, Ui.ON_SURFACE_VAR, false));
        content.addView(about, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        TextView out = Ui.button(this, "退出登录", true);
        out.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Api.clearSession(MainActivity.this);
                showLogin("");
            }
        });
        content.addView(out, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 18));
    }

    static String wallKey(int i) {
        if (i == 0) return "";
        if (i == 1) return "g0";
        if (i == 2) return "g1";
        if (i == 3) return "g2";
        return "pick";
    }

    void pickImage() {
        Intent it = new Intent(Intent.ACTION_GET_CONTENT);
        it.setType("image/*");
        startActivityForResult(it, REQ_PICK);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
        out.putInt("chartPick", chartPick);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream is = getContentResolver().openInputStream(data.getData());
                File f = new File(getFilesDir(), "wallpaper.jpg");
                FileOutputStream os = new FileOutputStream(f);
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
                os.close();
                is.close();
                Theme.wallpaper = f.getAbsolutePath();
                Theme.save(this);
                recreate();
            } catch (Exception e) {
                Toast.makeText(this, "设置壁纸失败", Toast.LENGTH_SHORT).show();
            }
        }
    }

    String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "3.12.0";
        }
    }

    static String mask(String m) {
        if (m == null || m.length() < 7) return m;
        return m.substring(0, 3) + "****" + m.substring(m.length() - 4);
    }
}
