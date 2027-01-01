#!/bin/bash
set -e
SDK="$(brew --prefix)/share/android-commandlinetools"
BT="$SDK/build-tools/35.0.0"
J="$SDK/platforms/android-34/android.jar"

rm -rf obj base.apk classes.dex && mkdir obj
"$BT/aapt" package -f -M AndroidManifest.xml -S res -I "$J" -F base.apk --min-sdk-version 26 --target-sdk-version 34
javac --release 8 -cp "$J" -d obj src/com/abhy/aoddot/*.java
"$BT/d8" --min-api 26 --lib "$J" --output . $(find obj -name '*.class')
zip -qj base.apk classes.dex
"$BT/zipalign" -f 4 base.apk aligned.apk
"$BT/apksigner" sign --ks k.jks --ks-pass pass:android --out AODDot.apk aligned.apk
echo "Built AODDot.apk"
