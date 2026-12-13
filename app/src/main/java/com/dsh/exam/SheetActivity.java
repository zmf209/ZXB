package com.dsh.exam;

import android.app.Activity;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class SheetActivity extends Activity {

    ZoomView img;
    TextView pager;
    ProgressBar loading;
    String kao, esubNo, esubName;
    JSONArray urls = new JSONArray();
    int page = 0;
    Bitmap bmp;
    int seq = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.load(this);
        kao = getIntent().getStringExtra("kao");
        esubNo = getIntent().getStringExtra("esubNo");
        esubName = getIntent().getStringExtra("esubName");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF111418);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(this, 14);
        bar.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 8));
        TextView back = Ui.tv(this, "‹", 26f, 0xFFFFFFFF, false);
        back.setPadding(0, 0, Ui.dp(this, 12), 0);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
                Ui.exitTransition(SheetActivity.this);
            }
        });
        bar.addView(back);
        bar.addView(Ui.tv(this, esubName + " 答题卡", 15f, 0xFFFFFFFF, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView save = Ui.tv(this, "保存", 13f, 0xFFD1E4FF, false);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { save(); }
        });
        bar.addView(save);
        root.addView(bar);

        FrameLayout holder = new FrameLayout(this);
        img = new ZoomView(this);
        img.setAlpha(0f);
        holder.addView(img, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        loading = new ProgressBar(this);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(
                Ui.dp(this, 36), Ui.dp(this, 36));
        llp.gravity = Gravity.CENTER;
        holder.addView(loading, llp);
        loading.setVisibility(View.GONE);

        pager = Ui.tv(this, "1/1", 12f, 0xFFFFFFFF, false);
        pager.setBackground(Ui.round(this, 0x66000000, 100));
        pager.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        plp.topMargin = Ui.dp(this, 10);
        holder.addView(pager, plp);

        img.setOnSwipe(new ZoomView.OnSwipe() {
            public void onPrev() { prev(); }
            public void onNext() { next(); }
        });

        root.addView(holder, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        new Thread(new Runnable() {
            public void run() {
                urls = Api.sheetImages(kao, esubNo);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (urls.length() == 0) {
                            Toast.makeText(SheetActivity.this, "学校暂未上传答题卡",
                                    Toast.LENGTH_LONG).show();
                            pager.setText("0/0");
                            loading.setVisibility(View.GONE);
                            return;
                        }
                        showPage(0, 0);
                    }
                });
            }
        }).start();
    }

    void next() {
        if (page + 1 < urls.length()) showPage(page + 1, 1);
        else bounce();
    }

    void prev() {
        if (page > 0) showPage(page - 1, -1);
        else bounce();
    }

    /** 已经在两端还继续滑：轻微回弹提示 */
    void bounce() {
        float from = img.getTranslationX();
        img.animate().translationX(0f).setDuration(120).start();
    }

    /**
     * 切页：旧图按方向淡出滑走 → 加载新图 → 新图按方向滑入并淡入
     * dir: 1 表示往后翻（新图从右进），-1 表示往前翻（新图从左进）
     */
    void showPage(final int idx, final int dir) {
        page = idx;
        pager.setText((idx + 1) + "/" + urls.length());
        final int my = ++seq;

        if (dir == 0) {
            // 首次进入：直接加载，加载完淡入
            startLoad(idx, my, 0);
            return;
        }
        float out = Ui.dp(this, 36) * (dir > 0 ? -1 : 1);
        img.animate().alpha(0f).translationX(out).setDuration(120)
                .withEndAction(new Runnable() {
                    public void run() {
                        startLoad(idx, my, dir);
                    }
                }).start();
    }

    void startLoad(final int idx, final int my, final int dir) {
        loading.setVisibility(View.VISIBLE);
        final String u = urls.optString(idx);
        new Thread(new Runnable() {
            public void run() {
                final Bitmap b = fetch(u);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (my != seq) return;          // 已被更快的操作取代
                        loading.setVisibility(View.GONE);
                        if (b == null) {
                            Toast.makeText(SheetActivity.this, "图片加载失败",
                                    Toast.LENGTH_SHORT).show();
                            img.animate().alpha(1f).translationX(0f).setDuration(160).start();
                            return;
                        }
                        bmp = b;
                        img.setImageBitmap(b);
                        img.fit();
                        // 入场动画：从相反方向滑入 + 淡入 + 轻微放大
                        float in = Ui.dp(SheetActivity.this, 28) * (dir >= 0 ? 1 : -1);
                        img.setTranslationX(in);
                        img.setAlpha(0f);
                        img.setScaleX(0.985f);
                        img.setScaleY(0.985f);
                        img.animate()
                                .alpha(1f)
                                .translationX(0f)
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(230)
                                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                .start();
                    }
                });
            }
        }).start();
    }

    Bitmap fetch(String u) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(25000);
            c.setRequestProperty("User-Agent", Api.UA);
            InputStream is = c.getInputStream();
            Bitmap b = BitmapFactory.decodeStream(is);
            is.close();
            return b;
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    void save() {
        if (bmp == null) {
            Toast.makeText(this, "还没有图片", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            String name = "答题卡_" + esubName + "_" + (page + 1) + ".png";
            OutputStream os;
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                cv.put(MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/DSH-Go");
                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                os = getContentResolver().openOutputStream(uri);
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_PICTURES), "DSH-Go");
                if (!dir.exists()) dir.mkdirs();
                os = new FileOutputStream(new File(dir, name));
            }
            bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            Toast.makeText(this, "已保存到相册 DSH-Go", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "保存失败: " + e.getClass().getSimpleName(),
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        Ui.exitTransition(this);
    }
}
