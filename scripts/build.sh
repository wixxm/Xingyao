#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
APP=app/src/main
BASE=$(cd .. && pwd)
BT=${BT:-$BASE/android-15}
PLATFORM=${PLATFORM:-$BASE/android-35/android.jar}
DEPS=${DEPS:-$BASE}
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
mkdir -p "$OUT"/resjava "$OUT"/classes "$OUT"/dex
cp "$DEPS/zxing.jar" "$DEPS/scrypt.jar" "$OUT/"
(cd "$OUT"; echo '9a82d218099fb14c10c0e86e7eefeebd8c104de920acdc47b8b4b7a686fb73b4  scrypt.jar
8d8064c1636fdaef7189dd9055c7d59950a8940a12f2293956446ec3c109fd82  zxing.jar' | sha256sum -c -)
if [ -z "${APP_VERSION:-}" ] || [ -z "${APP_CODE:-}" ]; then
  python3 scripts/release.py
  APP_VERSION=$(cat build/version.txt)
  APP_CODE=$(cat build/code.txt)
fi
VERSION=$APP_VERSION
case "$VERSION" in ''|*[!0-9.]*) echo 'Invalid version' >&2; exit 1;; esac
case "$APP_CODE" in ''|*[!0-9]*) echo 'Invalid code' >&2; exit 1;; esac
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/app.apk" -I "$PLATFORM" --manifest "$APP/AndroidManifest.xml" --replace-version --version-code "$APP_CODE" --version-name "$VERSION" --java "$OUT/resjava" -A "$APP/assets" "$OUT/res.zip"
P=cn/wikjx/xingyao
javac -J-XX:TieredStopAtLevel=1 -J-Xmx512m -encoding UTF-8 -source 8 -target 8 -bootclasspath "$BT/core-lambda-stubs.jar:$PLATFORM" -classpath "$OUT/zxing.jar:$OUT/scrypt.jar" -d "$OUT/classes" "$APP/java/$P/"*.java "$OUT/resjava/$P/R.java"
jar cf "$OUT/app.jar" -C "$OUT/classes" .
if [ -n "${TESTDIR:-}" ]; then cp "$OUT/app.jar" "$TESTDIR/app.jar"; cp "$OUT/app.apk" "$TESTDIR/resources.apk"; fi
java -XX:TieredStopAtLevel=1 -Xmx900m -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$PLATFORM" --output "$OUT/dex" "$OUT/app.jar" "$OUT/zxing.jar" "$OUT/scrypt.jar"
(cd "$OUT/dex" && zip -q ../app.apk classes*.dex)
"$BT/zipalign" -f 4 "$OUT/app.apk" "$OUT/aligned.apk"
case "${1:-}" in
  --unsigned)
    APK=${DEST:-$BASE}/Xingyao-$VERSION-unsigned.apk
    cp "$OUT/aligned.apk" "$APK" ;;
  '')
    APK=${DEST:-$BASE}/Xingyao-$VERSION.apk
    "$BT/apksigner" sign --ks "${KEYSTORE:?provide KEYSTORE}" --ks-pass "file:${PASSFILE:?provide PASSFILE}" --out "$APK" "$OUT/aligned.apk" ;;
  *) echo 'Usage: sh scripts/build.sh [--unsigned]' >&2; exit 1 ;;
esac
"$BT/zipalign" -c 4 "$APK"
unzip -t "$APK" >/dev/null
"$BT/aapt2" dump badging "$APK" > "$OUT/meta"
python3 - "$OUT/meta" "$VERSION" "$APP_CODE" <<'PY'
import sys
meta=open(sys.argv[1]).read()
assert "package: name='cn.wikjx.xingyao'" in meta and "versionName='%s'" % sys.argv[2] in meta
assert "launchable-activity: name='cn.wikjx.xingyao.Main'" in meta
assert "versionCode='%s'" % sys.argv[3] in meta
assert 'android.permission.INTERNET' not in meta
print(meta.splitlines()[0])
PY
"$BT/aapt2" dump permissions "$APK"
if [ "${1:-}" = --unsigned ]; then
  echo 'STATUS=UNSIGNED FOR LOCAL SIGNING'
else
  "$BT/apksigner" verify --verbose --print-certs "$APK"
  echo 'STATUS=VERIFIED'
fi
sha256sum "$APK"
wc -c "$APK"
