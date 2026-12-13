# 成绩助手（Zaoyun Exam）

<p align="center">
  <img src="docs/screenshots/home.png" width="220" alt="home">
  <img src="docs/screenshots/detail.png" width="220" alt="detail">
  <img src="docs/screenshots/chart.png" width="220" alt="chart">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-5.0%2B-3DDC84?style=flat-square" alt="Android">
  <img src="https://img.shields.io/badge/Material%20Design-3-6750A4?style=flat-square" alt="MD3">
  <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT">
</p>

一个第三方、无广告的「助学帮」成绩查询客户端。用 Material Design 3 重做了界面，把官方藏在付费墙后的**免费数据**（各科分数、得分率、年级均分与最高分、答题卡）一次性摆出来，并补上了官方没有的几个实用功能。

> **免责声明**
> 1. 本项目为非官方第三方客户端，与「助学帮」官方无关。
> 2. 所有请求均直接发往官方服务器，仅用于查看本人有权查看的成绩数据。
> 3. 不包含、不破解、不绕过任何付费内容：逐题小题分、AI 学情解读等属于官方付费模块，本项目只如实展示服务端返回的「未解锁」状态。
> 4. 请勿用于批量获取他人数据，由此产生的一切后果由使用者自负。

---

## ✨ 功能

### 成绩
- 各科得分 / 满分 / 得分率 / **年级均分** / **年级最高** / 与上次相比升降
- **原始分与赋分一键切换**：总分、各科、雷达图、对比条同步换算（如化学原始 71 / 赋分 91）
- 成绩雷达图：轴端为科目、顶点为**实得分**、半径按得分率归一，六科即正六边形
- 得分率对比条：我的得分率 vs 年级平均

### 答题卡
- 官方扫描件直接查看，**双指缩放 / 双击放大 / 单指平移**
- 拖动越界有阻尼，松手惯性 + 回弹整定
- 放大后顶到边界继续大幅滑动即可翻页；未放大时左右滑、点左右两侧翻页
- 切页带方向感过渡动画，图片淡入而不是硬切
- 一键保存到相册

### 主动查询
- 按「考试项目 + 准考证号」查询任意已发布考试
- 查询前弹出 **MD3 考生信息确认**：学校 / 姓名 / 班级 / 准考证号，确认后才发请求
- 确认框出现在绑定之前，点「信息有误」不产生任何副作用

### 外观
- **动态取色**：从壁纸主色生成整套 MD3 色调板（OKLab/OKLCH 近似 HCT）
- 19 个预设种子色 + 4 种调色板风格（Material / Rainbow / Expressive / Neutral）
- 壁纸支持相册图片，可调模糊程度与遮罩浓度，卡片半透明透出背景
- 7 种页面过渡动画（zoom / fade / rightToLeft / leftToRight / upToDown / downToUp / none）
- 底栏支持贴底与悬浮两种样式

### 其它
- 登录保持：token 本地持久化，重启免登录；密码不落盘
- 调试日志开关：记录接口请求 / 响应 / 崩溃栈，可查看、复制、清空

---

## 📱 截图

| 成绩 | 详情 | 图表 | 答题卡 | 查询 | 外观 |
|---|---|---|---|---|---|
| ![](docs/screenshots/home.png) | ![](docs/screenshots/detail.png) | ![](docs/screenshots/chart.png) | ![](docs/screenshots/sheet.png) | ![](docs/screenshots/search.png) | ![](docs/screenshots/theme.png) |

> 截图放在 `docs/screenshots/`，文件名见该目录下的说明。

---

## 🔧 构建

### 方式一：Gradle（推荐）

```bash
git clone https://github.com/<your-name>/zaoyun-exam.git
cd zaoyun-exam

# 仓库未内置 gradle-wrapper.jar（二进制文件不入库），首次先生成 wrapper
gradle wrapper --gradle-version 8.7

./gradlew assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

需要 Android SDK Platform 34 与 JDK 17。项目**不依赖任何第三方库**，只用 Android Framework。

### 方式二：无 Gradle 脚本（适合精简环境，如手机上的 Ubuntu proot）

```bash
ANDROID_HOME=/path/to/sdk ./scripts/build-apk.sh
# 需要签名时：
KEYSTORE=release.jks KS_PASS=yourpass KEY_ALIAS=key ./scripts/build-apk.sh
```

脚本使用系统 `aapt` / `zipalign` / `apksigner` 与 SDK 自带的 `d8`，流程与 Gradle 等价。

### 自己的签名

仓库不包含任何签名文件。发布前请自行生成：

```bash
keytool -genkeypair -keystore release.jks -alias key \
        -keyalg RSA -keysize 2048 -validity 10000
```

---

## 🗂 项目结构

```
app/src/main/java/com/dsh/exam/
├── MainActivity.java     四个 Tab（成绩 / 查询 / 图表 / 我的）+ 登录 + 主题设置
├── DetailActivity.java   单场详情
├── SheetActivity.java    答题卡查看器（缩放 / 翻页 / 保存）
├── Api.java              所有接口调用与会话持久化
├── Subs.java             原始分 / 赋分口径切换
├── Scores.java           成绩渲染：总分卡 + 各科卡 + 雷达 + 对比条
├── Mc.java               MD3 配色：种子色 → 色调板 → ColorScheme
├── Theme.java            主题 / 壁纸 / 过渡模式 / 底栏样式
├── RadarView.java        成绩雷达（自绘）
├── ChartView.java        得分率对比条（自绘）
├── ZoomView.java         可缩放拖动图片控件
├── Ui.java               MD3 小组件与配色常量
└── Dbg.java              调试日志
```

## 🔌 使用的官方接口

> 全部为只读查询，字段名来自逆向与抓包分析。

| 用途 | 接口 |
|---|---|
| 登录 | `POST /api/v1/auth/LoginByPassword` |
| 换取 JWT | `POST /api/v1/auth/AppLoginRegister` |
| 学生信息 | `POST /api/v1/Mine/GetStudentList`、`/api/v2/Mine/GetStudentInfo` |
| 我的考试 | `POST /api/v2/exam/GetStuExamList` |
| 考试项目 | `POST /api/v2/exam/SearchExam` |
| 考生信息（确认框） | `POST /api/v1/exam/GetStuExamInfo` |
| 绑定场次 | `POST /api/v1/exam/BindStuExam` |
| 各科成绩 | `POST /api/v2/Score/GetStuSubScores` |
| 答题卡 | `POST /api/v1/Score/GetStuAnswersheetWatermark` |
| 套餐状态 | `POST /api/v1/Mine/GetStuPackageInfo`、`/api/v1/user/GetSinglePackage` |

成绩接口需要 `exam_no` / `exam_pno` 请求头；考生信息接口需要 `token` + `stuid` 并使用 JWT。

---

## ⚠️ 已知限制

- **逐题小题分无法显示**：`/api/v1/Score/GetStuQueScoreList` 由服务端按套餐拦截，返回「您当前套餐暂不支持解锁此功能」，`datas` 为空。这不是客户端能绕过的，本项目也不会尝试绕过。
- **班级字段**：仅在查询对象是本人且接口返回时才显示；官方对已关联场次不返回考生信息。
- **同场次只能绑定一个学生**：切换查询对象会覆盖原绑定，这是服务端行为。

## 📄 License

[MIT](LICENSE)

## 🙏 致谢

界面风格参考了 [PiliPlus](https://github.com/bggRGjQaUbCoE/PiliPlus)（Material 3 与动态取色思路）与 [HFSPro](https://github.com/CYQawa/HFSPro)（第三方成绩客户端的交互范式）。
