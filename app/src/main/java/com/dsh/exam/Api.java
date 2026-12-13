package com.dsh.exam;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** 助学帮 数据层：所有请求都直连官方接口 */
public class Api {

    public static final String BASE = "https://stuquery.wylkyj.com";
    public static final String UA = "okhttp/3.12.13";

    // 会话
    public static String token = "";
    /** 学情报告/考生信息用的 JWT（来自 AppLoginRegister） */
    public static String jwt = "";
    public static String mobile = "";
    public static String stuId = "";
    public static String stuName = "";
    public static String schId = "";
    public static String schName = "";
    public static String gradeName = "";
    public static String claName = "";
    public static String schNo = "";
    /** 当前选中的考试（详情页用） */
    public static String examNo = "";
    public static String examName = "";
    public static String kaoHao = "";

    // ---------------- 会话持久化 ----------------

    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    public static void saveSession(Context c) {
        sp(c).edit()
                .putString("token", token).putString("mobile", mobile)
                .putString("stuId", stuId).putString("stuName", stuName)
                .putString("schId", schId).putString("schName", schName)
                .putString("gradeName", gradeName)
                .putString("jwt", jwt).putString("schNo", schNo)
                .apply();
    }

    public static void loadSession(Context c) {
        SharedPreferences p = sp(c);
        token = p.getString("token", "");
        mobile = p.getString("mobile", "");
        stuId = p.getString("stuId", "");
        stuName = p.getString("stuName", "");
        schId = p.getString("schId", "");
        schName = p.getString("schName", "");
        gradeName = p.getString("gradeName", "");
        jwt = p.getString("jwt", "");
        schNo = p.getString("schNo", "");
    }

    public static void clearSession(Context c) {
        token = ""; jwt = ""; stuId = ""; stuName = ""; schId = ""; schName = ""; gradeName = "";
        sp(c).edit().clear().apply();
        c.getSharedPreferences("app", Context.MODE_PRIVATE).edit().remove("mobile").apply();
    }

    public static String post(String path, JSONObject body, boolean withExam) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(BASE + path).openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("User-Agent", UA);
            if (token.length() > 0) c.setRequestProperty("Token", token);
            if (stuId.length() > 0) c.setRequestProperty("stuId", stuId);
            if (withExam) {
                c.setRequestProperty("exam_no", examNo);
                c.setRequestProperty("exam_pno", "");
            }
            OutputStream os = c.getOutputStream();
            os.write((body == null ? "{}" : body.toString()).getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();
            InputStream is;
            try {
                is = c.getInputStream();
            } catch (Exception e) {
                is = c.getErrorStream();
            }
            if (is == null) return "{}";
            BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            Dbg.api(path, body == null ? "" : body.toString(), sb.toString());
            return sb.toString();
        } catch (Exception e) {
            Dbg.write("API", "!! " + path + " " + e.getClass().getSimpleName());
            return "{\"_err\":\"" + e.getClass().getSimpleName() + "\"}";
        } finally {
            if (c != null) c.disconnect();
        }
    }

    public static JSONObject obj(String s) {
        try { return new JSONObject(s == null ? "" : s); } catch (Exception e) { return new JSONObject(); }
    }

    public static JSONArray arr(JSONObject o, String key) {
        JSONArray a = o == null ? null : o.optJSONArray(key);
        return a == null ? new JSONArray() : a;
    }

    /** 登录 */
    public static boolean login(String m, String p) {
        JSONObject b = new JSONObject();
        try {
            b.put("mobile", m);
            b.put("password", p);
        } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v1/auth/LoginByPassword", b, false));
        JSONObject d = r.optJSONObject("datas");
        if (r.optInt("code") != 200 || d == null) return false;
        token = d.optString("token");
        mobile = m;
        return token.length() > 0;
    }

    /** 拉学生信息 */
    public static boolean loadStudent() {
        JSONObject r = obj(post("/api/v1/Mine/GetStudentList", new JSONObject(), false));
        JSONArray a = arr(r, "datas");
        if (a.length() == 0) return false;
        JSONObject st = a.optJSONObject(0);
        stuId = st.optString("id");
        stuName = st.optString("stuName");
        schId = st.optString("schId");
        schName = st.optString("schName");
        gradeName = st.optString("gradeName");
        claName = st.optString("claName");
        return stuId.length() > 0;
    }

    /** 我的考试（已关联） */
    public static JSONArray myExams() {
        JSONObject b = new JSONObject();
        try {
            b.put("pageIndex", 1);
            b.put("pageSize", 30);
            b.put("stuId", Integer.parseInt(stuId.isEmpty() ? "0" : stuId));
        } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v2/exam/GetStuExamList", b, false));
        JSONObject d = r.optJSONObject("datas");
        return arr(d, "list");
    }

    /** 全校考试项目（主动查询用） */
    public static JSONArray searchProjects() {
        JSONObject b = new JSONObject();
        try {
            b.put("schId", Integer.parseInt(schId.isEmpty() ? "0" : schId));
        } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v2/exam/SearchExam", b, false));
        return arr(r, "datas");
    }

    /** 绑定准考证号，返回提示文案；成功为空串 */
    public static String bindExam(long examNoVal, String kao) {
        JSONObject b = new JSONObject();
        try {
            b.put("examNo", examNoVal);
            b.put("stuId", Integer.parseInt(stuId.isEmpty() ? "0" : stuId));
            b.put("stuNo", kao);
        } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v1/exam/BindStuExam", b, false));
        if (r.optInt("code") == 200) return "";
        String msg = r.optString("message");
        return msg.isEmpty() ? ("错误码 " + r.optInt("code")) : msg;
    }

    /** 用 JWT 调当前用户相关接口 */
    static String postJwt(String path, JSONObject body) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(BASE + path).openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("User-Agent", "okhttp/3.12.0");
            if (jwt.length() > 0) c.setRequestProperty("token", jwt);
            if (stuId.length() > 0) c.setRequestProperty("stuid", stuId);
            OutputStream os = c.getOutputStream();
            os.write((body == null ? "{}" : body.toString()).getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();
            InputStream is;
            try { is = c.getInputStream(); } catch (Exception e) { is = c.getErrorStream(); }
            if (is == null) return "{}";
            BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            Dbg.api(path + " (jwt)", body == null ? "" : body.toString(), sb.toString());
            return sb.toString();
        } catch (Exception e) {
            Dbg.write("API", "!! " + path + " " + e.getClass().getSimpleName());
            return "{\"_err\":\"" + e.getClass().getSimpleName() + "\"}";
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /** 登录后换取 JWT（返回 "Bearer eyJ..."） */
    public static boolean fetchJwt(String mobile, String pwd) {
        JSONObject b = new JSONObject();
        try {
            b.put("mobile", mobile);
            b.put("password", pwd);
        } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v1/auth/AppLoginRegister", b, false));
        Object d = r.opt("datas");
        if (d instanceof String && ((String) d).startsWith("Bearer")) {
            jwt = (String) d;
            return true;
        }
        return false;
    }

    /** 已有 UUID token 时补取 JWT（AppLoginRegister 带 Token 头 + mobile 即可，不需要密码） */
    public static boolean ensureJwt(String mobileArg) {
        if (jwt != null && jwt.startsWith("Bearer")) return true;
        if (token.length() == 0) return false;
        JSONObject b = new JSONObject();
        try { b.put("mobile", mobileArg); } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v1/auth/AppLoginRegister", b, false));
        Object d = r.opt("datas");
        if (d instanceof String && ((String) d).startsWith("Bearer")) {
            jwt = (String) d;
            return true;
        }
        return false;
    }

    /** 本人档案（JWT）：含 schNo 学校代号 */
    public static boolean fetchStudentInfo() {
        ensureJwt(mobile);
        JSONObject r = obj(postJwt("/api/v2/Mine/GetStudentInfo", new JSONObject()));
        JSONObject d = r.optJSONObject("datas");
        if (d == null) return false;
        schNo = d.optString("schNo");
        if (claName.length() == 0) claName = d.optString("claName");
        return schNo.length() > 0;
    }

    /** 考生信息：学校 / 姓名 / 班级 / 考号（需 JWT；已关联的场次会返回 -6000） */
    public static JSONObject examStuInfo(String examNoStr, String kao) {
        JSONObject b = new JSONObject();
        try {
            b.put("examNo", Long.parseLong(examNoStr));
            b.put("stuId", Integer.parseInt(stuId.isEmpty() ? "0" : stuId));
            b.put("stuNo", kao);
        } catch (Exception ignored) { }
        return obj(postJwt("/api/v1/exam/GetStuExamInfo", b));
    }

    /** 考试状态（含当前绑定的学生姓名） */
    public static JSONObject checkState(String examNo, String kao) {
        JSONObject b = new JSONObject();
        try {
            b.put("examNo", examNo);
            b.put("stuNo", kao);
        } catch (Exception ignored) { }
        return obj(post("/api/v2/exam/CheckExamState", b, false)).optJSONObject("datas");
    }

    /** 单场各科成绩 */
    public static JSONObject subScores(String kao) {
        JSONObject b = new JSONObject();
        try {
            b.put("stuNo", kao);
            b.put("source", 1);
        } catch (Exception ignored) { }
        return obj(post("/api/v2/Score/GetStuSubScores", b, true)).optJSONObject("datas");
    }

    /** 套餐 */
    public static JSONObject packageInfo() {
        JSONObject r = obj(post("/api/v1/Mine/GetStuPackageInfo", new JSONObject(), true));
        return r.optJSONObject("datas");
    }

    /** 单场解锁价格 */
    public static JSONObject singlePackage(String exam) {
        JSONObject b = new JSONObject();
        try { b.put("examNo", exam); } catch (Exception ignored) { }
        return obj(post("/api/v1/user/GetSinglePackage", b, true)).optJSONObject("datas");
    }

    /** 小题分状态（一般被套餐拦住） */
    public static String queScoreMsg(String kao, String esubNo) {
        JSONObject b = new JSONObject();
        try {
            b.put("stuNo", kao);
            b.put("esubNo", esubNo);
            b.put("source", 1);
        } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v1/Score/GetStuQueScoreList", b, true));
        return r.optString("message");
    }

    /** 答题卡图片地址数组（已签名） */
    public static JSONArray sheetImages(String kao, String esubNo) {
        JSONObject b = new JSONObject();
        try {
            b.put("stuNo", kao);
            b.put("esubNo", esubNo);
        } catch (Exception ignored) { }
        JSONObject r = obj(post("/api/v1/Score/GetStuAnswersheetWatermark", b, true));
        Object d = r.opt("datas");
        if (d instanceof JSONObject) return arr((JSONObject) d, "images");
        return new JSONArray();
    }
}
