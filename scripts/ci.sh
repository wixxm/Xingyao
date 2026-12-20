#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
export DEST="$PWD/build" DEPS="$work" BT="$work/android-15" PLATFORM="$work/android-35/android.jar" TESTDIR="$work"
mkdir -p "$DEST" "$work/testout"
fetch() {
  curl --fail --silent --show-error --location --proto '=https' --retry 3 --max-time 100 "$1" -o "$work/$2"
  echo "$3  $work/$2" | sha256sum -c -
}
sdk=https://dl.google.com/android/repository
maven=https://repo.maven.apache.org/maven2
fetch "$sdk/platform-35_r02.zip" platform.zip 0988cacad01b38a18a47bac14a0695f246bc76c1b06c0eeb8eb0dc825ab0c8e0
fetch "$sdk/build-tools_r35.0.1_linux.zip" tools.zip 5993499f3229a021b89f87088c57242aeefaa62316bf3d69da7de40bfd5350f1
fetch "$maven/com/google/zxing/core/3.5.3/core-3.5.3.jar" zxing.jar 8d8064c1636fdaef7189dd9055c7d59950a8940a12f2293956446ec3c109fd82
fetch "$maven/com/lambdaworks/scrypt/1.4.0/scrypt-1.4.0.jar" scrypt.jar 9a82d218099fb14c10c0e86e7eefeebd8c104de920acdc47b8b4b7a686fb73b4
fetch "$maven/org/json/json/20240303/json-20240303.jar" json.jar 3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed
unzip -q "$work/platform.zip" -d "$work"
unzip -q "$work/tools.zip" -d "$work"
if [[ -z ${APP_VERSION:-} || -z ${APP_CODE:-} ]]; then
  python3 scripts/release.py
  APP_VERSION=$(cat build/version.txt)
  APP_CODE=$(cat build/code.txt)
  export APP_VERSION APP_CODE
fi
sh scripts/build.sh --unsigned
cp="$work/app.jar:$work/zxing.jar:$work/scrypt.jar:$work/json.jar:$work/testout"
javac -encoding UTF-8 -cp "$cp" -d "$work/testout" app/src/test/java/cn/wikjx/xingyao/{Check,Upgrade,Dense,Sweep}.java
(
  cd "$work"
  for t in Check Upgrade Dense Sweep; do
    java -Xmx512m -cp "$cp" "cn.wikjx.xingyao.$t" sample.json | tee "$t.log"
  done
  [[ $(tail -n 1 Sweep.log) == 'Failure count 0' ]]
)
if [[ -e .git ]]; then git rev-parse HEAD > "$DEST/commit.txt"; else echo archive > "$DEST/commit.txt"; fi
(cd "$DEST" && sha256sum "Xingyao-$APP_VERSION-unsigned.apk" > SHA256SUMS)
