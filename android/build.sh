#!/usr/bin/env bash
# Builds Android-Sky-Patcher.apk (the patcher app itself, not the game). Takes well under a minute.
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME=/Volumes/PWBuild/jdk/jdk-17.0.20.1+1/Contents/Home; export PATH=$JAVA_HOME/bin:$PATH
SDK=/Volumes/PWBuild/sdk; BT=$SDK/build-tools/36.1.0; AJ=$SDK/platforms/android-36/android.jar
EXT=$SDK/cmdline-tools/latest/lib/external
OUT=$PWD/../out; B=${TMPDIR:-/tmp}/android-sky-patcher-build   # local disk: the external drive adds ._ files that break the tools
rm -rf $B; mkdir -p $B/classes $B/dex $B/assets/payload $B/lib $OUT

# libraries: Google's APK signing code (only its apksig part), the dex library and Guava
(cd $B/lib && mkdir x && cd x && unzip -q $BT/lib/apksigner.jar 'com/android/apksig/*' && zip -qr ../apksig.jar . && cd .. && rm -rf x)
LIBS=$B/lib/apksig.jar:$EXT/com/android/tools/smali/smali-dexlib2/3.0.3/smali-dexlib2-3.0.3.jar:$EXT/com/google/guava/guava/31.1-jre/guava-31.1-jre.jar:$EXT/com/google/guava/failureaccess/1.0.1/failureaccess-1.0.1.jar

# license texts for the libraries inside (assets/licenses)
mkdir -p $B/assets/licenses && cp ../licenses/*.txt $B/assets/licenses/

# patch data (skip macOS ._ files)
(cd ../payload && find . -type f ! -name '._*' ! -name '.DS_Store' | while read f; do mkdir -p "$B/assets/payload/$(dirname "$f")"; cp "$f" "$B/assets/payload/$f"; done)

mkdir -p $B/res && (cd res && find . -type f ! -name '._*' | while read f; do mkdir -p "$B/res/$(dirname "$f")"; cp "$f" "$B/res/$f"; done)
$BT/aapt2 compile --dir $B/res -o $B/res.zip
$BT/aapt2 link -o $B/unsigned.apk -I $AJ --manifest AndroidManifest.xml -A $B/assets $B/res.zip --min-sdk-version 29 --target-sdk-version 34 -0 so
javac --release 8 -nowarn -classpath "$AJ:$LIBS" -d $B/classes $(find ../src/core src -name '*.java' ! -name '._*') 2>&1 | grep -v '^Note:' || true
$BT/d8 --release --min-api 29 --lib $AJ --output $B/dex $(find $B/classes -name '*.class') ${LIBS//:/ } 2>&1 | grep -v -i 'warning' | head -20 || true
(cd $B/dex && zip -q ../unsigned.apk classes*.dex)
$BT/zipalign -P 16 -f 4 $B/unsigned.apk $B/aligned.apk
$BT/apksigner sign --ks /Volumes/PWBuild/keys/debug.keystore --ks-pass pass:android --ks-key-alias androiddebugkey --out $OUT/Android-Sky-Patcher.apk $B/aligned.apk
$BT/apksigner verify $OUT/Android-Sky-Patcher.apk && ls -la $OUT/Android-Sky-Patcher.apk && echo PATCHER-OK
