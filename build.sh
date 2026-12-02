#!/usr/bin/env bash
# 手工构建 APK：aapt2 → javac → d8 → zipalign → apksigner（不依赖 Gradle）
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT="$ROOT/build"
APP="angle-rad"
VERSION="${VERSION:-1.2}"
MIN_API="${MIN_API:-24}"

die() { echo "错误：$*" >&2; exit 1; }

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[[ -n "$SDK" ]] || die "请设置 ANDROID_HOME 指向 Android SDK"

if [[ -z "${BT:-}" ]]; then
    BT="$(find "$SDK/build-tools" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -V | tail -1)"
fi
[[ -n "$BT" && -d "$BT" ]] || die "找不到 Android build-tools"

if [[ -z "${ANDROID_JAR:-}" ]]; then
    ANDROID_JAR="$(find "$SDK/platforms" -name android.jar 2>/dev/null | sort -V | tail -1)"
fi
[[ -f "$ANDROID_JAR" ]] || die "找不到 android.jar，请安装 Android SDK Platform"

AAPT2="${AAPT2:-$(command -v aapt2 || true)}"
[[ -x "$AAPT2" ]] || AAPT2="$BT/aapt2"
ZIPALIGN="${ZIPALIGN:-$(command -v zipalign || true)}"
[[ -x "$ZIPALIGN" ]] || ZIPALIGN="$BT/zipalign"
D8="$BT/d8"
APKSIGNER="$BT/apksigner"

for f in "$AAPT2" "$ZIPALIGN" "$D8" "$APKSIGNER"; do
    [[ -e "$f" ]] || die "缺少工具：$f"
done

KEYSTORE="${KEYSTORE:-$HOME/.android/debug.keystore}"
if [[ ! -f "$KEYSTORE" ]]; then
    echo "生成调试签名：$KEYSTORE"
    mkdir -p "$(dirname "$KEYSTORE")"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" -noprompt
fi

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/6] 编译资源"
"$AAPT2" compile --dir "$ROOT/res" -o "$OUT/res.zip"

echo "[2/6] 链接资源"
"$AAPT2" link -o "$OUT/base.apk" -I "$ANDROID_JAR" \
    --manifest "$ROOT/AndroidManifest.xml" -R "$OUT/res.zip" \
    --java "$OUT/gen" --auto-add-overlay

echo "[3/6] 编译 Java"
find "$ROOT/src" "$OUT/gen" -name '*.java' > "$OUT/sources.txt"
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 \
    -bootclasspath "$ANDROID_JAR" -d "$OUT/classes" @"$OUT/sources.txt"

echo "[4/6] 转 dex"
"$D8" --release --min-api "$MIN_API" --lib "$ANDROID_JAR" \
    --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

echo "[5/6] 打包对齐"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -j "$OUT/unsigned.apk" classes.dex)
"$ZIPALIGN" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[6/6] 签名"
APK="$ROOT/$APP-v$VERSION.apk"
"$APKSIGNER" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
    --out "$APK" "$OUT/aligned.apk"
"$APKSIGNER" verify "$APK"
ls -lh "$APK"
