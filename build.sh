#!/bin/sh
set -eu
cd "$(dirname "$0")"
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
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/app.apk" -I "$PLATFORM" --manifest AndroidManifest.xml --java "$OUT/resjava" -A assets "$OUT/res.zip"
P=cn/wikjx/xingyao
javac -J-XX:TieredStopAtLevel=1 -J-Xmx512m -encoding UTF-8 -source 8 -target 8 -bootclasspath "$BT/core-lambda-stubs.jar:$PLATFORM" -classpath "$OUT/zxing.jar:$OUT/scrypt.jar" -d "$OUT/classes" src/$P/*.java "$OUT/resjava/$P/R.java"
jar cf "$OUT/app.jar" -C "$OUT/classes" .
if [ -n "${TESTDIR:-}" ]; then cp "$OUT/app.jar" "$TESTDIR/app.jar"; cp "$OUT/app.apk" "$TESTDIR/resources.apk"; fi
java -XX:TieredStopAtLevel=1 -Xmx900m -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$PLATFORM" --output "$OUT/dex" "$OUT/app.jar" "$OUT/zxing.jar" "$OUT/scrypt.jar"
(cd "$OUT/dex" && zip -q ../app.apk classes*.dex)
"$BT/zipalign" -f 4 "$OUT/app.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "${KEYSTORE:?provide KEYSTORE}" --ks-pass "file:${PASSFILE:?provide PASSFILE}" --out "$BASE/Xingyao-1.2.0.apk" "$OUT/aligned.apk"
APK=$BASE/Xingyao-1.2.0.apk
"$BT/zipalign" -c 4 "$APK"
unzip -t "$APK" >/dev/null
"$BT/aapt2" dump badging "$APK" > "$OUT/meta"
rg "^package: name='cn.wikjx.xingyao'" "$OUT/meta"
rg "^launchable-activity: name='cn.wikjx.xingyao.Main'" "$OUT/meta"
"$BT/aapt2" dump permissions "$APK"
"$BT/apksigner" verify --verbose --print-certs "$APK"
sha256sum "$APK"
wc -c "$APK"
echo 'STATUS=VERIFIED'
