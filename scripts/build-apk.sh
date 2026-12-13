#!/usr/bin/env bash
# 不依赖 Gradle 的构建脚本：只用到 Android SDK 的 platform + build-tools
# 用法：
#   ANDROID_HOME=/path/to/sdk ./scripts/build-apk.sh
#   签名（可选）：KEYSTORE=xxx.jks KS_PASS=pass KEY_ALIAS=alias ./scripts/build-apk.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
: "${ANDROID_HOME:?请先设置 ANDROID_HOME 指向 Android SDK}"
SDK="$ANDROID_HOME"
BUILD_TOOLS_VERSION="${BUILD_TOOLS_VERSION:-34.0.0}"
BT="$SDK/build-tools/$BUILD_TOOLS_VERSION"
AJAR="$SDK/platforms/android-34/android.jar"

VERSION_CODE=57
VERSION_NAME=3.12.0
OUT="$ROOT/build"

[ -f "$AJAR" ] || { echo "缺少 $AJAR，请用 sdkmanager 安装 platforms;android-34"; exit 1; }
[ -x "$BT/d8" ] || { echo "缺少 build-tools $BUILD_TOOLS_VERSION"; exit 1; }

rm -rf "$OUT"; mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

# aapt1 需要 manifest 里带 package 属性；Gradle 工程用 namespace 代替，
# 这里生成一份带 package 的临时清单供 aapt 使用
sed 's|<manifest |<manifest package="com.dsh.exam" |' \
  "$ROOT/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"

echo "[1/6] 生成 R.java"
aapt package -f -m -J "$OUT/gen" \
  -M "$OUT/AndroidManifest.xml" \
  -S "$ROOT/app/src/main/res" -I "$AJAR"

echo "[2/6] 编译资源"
aapt package -f \
  -M "$OUT/AndroidManifest.xml" \
  -S "$ROOT/app/src/main/res" -I "$AJAR" \
  -F "$OUT/base.apk" \
  --min-sdk-version 21 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME"

echo "[3/6] 编译 Java"
javac -source 8 -target 8 -nowarn -encoding UTF-8 -classpath "$AJAR" \
  -d "$OUT/classes" \
  $(find "$ROOT/app/src/main/java" "$OUT/gen" -name '*.java')

echo "[4/6] 转 dex"
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 \
  --lib "$AJAR" --min-api 21 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

echo "[5/6] 打包"
python3 - "$OUT" <<'PY'
import sys, zipfile, shutil, os
out = sys.argv[1]
shutil.copy(os.path.join(out, "base.apk"), os.path.join(out, "unsigned.apk"))
z = zipfile.ZipFile(os.path.join(out, "unsigned.apk"), "a", zipfile.ZIP_DEFLATED)
z.write(os.path.join(out, "dex", "classes.dex"), "classes.dex")
z.close()
print("  packages ok")
PY
zipalign -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[6/6] 签名"
if [ -n "${KEYSTORE:-}" ]; then
  apksigner sign --ks "$KEYSTORE" --ks-pass "pass:${KS_PASS:-}" \
    --ks-key-alias "${KEY_ALIAS:-key}" --key-pass "pass:${KEY_PASS:-${KS_PASS:-}}" \
    --v1-signing-enabled true --v2-signing-enabled true \
    --out "$OUT/zaoyun-exam-$VERSION_NAME.apk" "$OUT/aligned.apk"
else
  cp "$OUT/aligned.apk" "$OUT/zaoyun-exam-$VERSION_NAME-unsigned.apk"
  echo "  未提供 KEYSTORE，输出未签名包"
fi

ls -lh "$OUT"/*.apk
