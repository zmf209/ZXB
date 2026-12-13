package com.dsh.exam;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

public class DetailActivity extends Activity {

    LinearLayout content;
    JSONObject lastDatas;
    JSONObject lastPkg;
    JSONObject lastSingle;

    /** 只重绘，不重新请求 */
    void reload() {
        content.removeAllViews();
        Scores.render(this, content, lastDatas, Api.kaoHao, new Runnable() {
            public void run() { reload(); }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        Ui.exitTransition(DetailActivity.this);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.load(this);
        Subs.load(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(this, 14);
        bar.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 8));
        TextView back = Ui.tv(this, "‹", 26f, Ui.ON_SURFACE, false);
        back.setPadding(0, 0, Ui.dp(this, 12), 0);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                finish();
                Ui.exitTransition(DetailActivity.this);
            }
        });
        bar.addView(back);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(Ui.tv(this, "学情报告", 12f, Ui.ON_SURFACE_VAR, false));
        titles.addView(Ui.tv(this, Api.examName, 15f, Ui.ON_SURFACE, true));
        bar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bar);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(p, 0, p, Ui.dp(this, 24));
        ScrollView sv = new ScrollView(this);
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        TextView loading = Ui.tv(this, "加载成绩中…", 12f, Ui.ON_SURFACE_VAR, false);
        content.addView(loading, Ui.lpm(this, ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, 10));

        new Thread(new Runnable() {
            public void run() {
                final JSONObject pkg = Api.packageInfo();
                final JSONObject single = Api.singlePackage(Api.examNo);
                final JSONObject datas = Api.subScores(Api.kaoHao);
                runOnUiThread(new Runnable() {
                    public void run() {
                        lastDatas = datas;
                        content.removeAllViews();
                        Scores.render(DetailActivity.this, content, datas, Api.kaoHao,
                                new Runnable() {
                                    public void run() { reload(); }
                                });

                        if (single != null) {
                            LinearLayout c = Ui.card(DetailActivity.this);
                            c.addView(Ui.tv(DetailActivity.this, "本场更多分析", 13f,
                                    Ui.ON_SURFACE, true));
                            JSONArray mods = single.optJSONArray("modules");
                            StringBuilder sb = new StringBuilder();
                            if (mods != null) for (int i = 0; i < mods.length(); i++)
                                sb.append(mods.optJSONObject(i).optString("moduleName")).append("　");
                            c.addView(Ui.tv(DetailActivity.this,
                                    "官方单场解锁 ¥" + single.optString("price")
                                            + "，含 " + (mods == null ? 0 : mods.length()) + " 个模块：",
                                    11.5f, Ui.ON_SURFACE_VAR, false));
                            c.addView(Ui.tv(DetailActivity.this, sb.toString(), 11.5f,
                                    Ui.TERTIARY, false));
                            c.addView(Ui.tv(DetailActivity.this,
                                    "逐题小题分由官方套餐控制，本应用不绕过", 10.5f,
                                    Ui.ON_SURFACE_VAR, false));
                            content.addView(c, Ui.lpm(DetailActivity.this,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT, 10));
                        }
                        if (pkg != null) {
                            TextView tip = Ui.tv(DetailActivity.this,
                                    "已购：" + (pkg.optInt("isBuy") == 1 ? "是" : "否")
                                            + "　本场：" + (pkg.optBoolean("isPer") ? "已解锁" : "未解锁"),
                                    10.5f, Ui.ON_SURFACE_VAR, false);
                            content.addView(tip, Ui.lpm(DetailActivity.this,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT, 6));
                        }
                    }
                });
            }
        }).start();
    }
}
