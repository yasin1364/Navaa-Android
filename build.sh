#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_TOOLS:?Set ANDROID_TOOLS to the Android SDK build-tools directory}"
: "${ANDROID_JAR:?Set ANDROID_JAR to the Android 35 platform android.jar}"
: "${NAVAA_KEYSTORE:?Set NAVAA_KEYSTORE to the path to your APK signing keystore}"
: "${NAVAA_KEY_ALIAS:?Set NAVAA_KEY_ALIAS to its key alias}"
: "${NAVAA_STORE_PASSWORD:?Set NAVAA_STORE_PASSWORD before building}"

source_dir=app/src/main
out=build
mkdir -p "$out"/{generated,classes,dex,lib/arm64-v8a,lib/x86_64}

rust_lld="$(rustc --print sysroot)/lib/rustlib/$(rustc -vV | sed -n 's/^host: //p')/bin/rust-lld"
rustc --test "$source_dir/rust/rate.rs" -o "$out/rate-tests"
"$out/rate-tests"
for target in aarch64-linux-android x86_64-linux-android; do
    case "$target" in
        aarch64-*) abi=arm64-v8a ;;
        x86_64-*) abi=x86_64 ;;
    esac
    rustc --target "$target" --crate-type lib --emit=obj -O -C panic=abort \
        "$source_dir/rust/rate.rs" -o "$out/$abi.o"
    "$rust_lld" -flavor gnu -shared --no-undefined -z max-page-size=16384 \
        -soname libnavaa_rate.so "$out/$abi.o" -o "$out/lib/$abi/libnavaa_rate.so"
done

"$ANDROID_TOOLS/aapt2" compile --dir "$source_dir/res" -o "$out/resources.zip"
"$ANDROID_TOOLS/aapt2" link --rename-manifest-package app.navaa.mobile.linked -I "$ANDROID_JAR" --manifest "$source_dir/AndroidManifest.xml" \
    --java "$out/generated" -o "$out/unsigned.apk" "$out/resources.zip"

find "$source_dir/java" "$out/generated" -name '*.java' -print > "$out/sources.txt"
if [[ -n "${NAVAA_ECJ:-}" ]]; then
    java -jar "$NAVAA_ECJ" -source 8 -target 8 -encoding UTF-8 -proc:none \
        -classpath "$ANDROID_JAR" -d "$out/classes" "@$out/sources.txt"
else
    javac --release 8 -encoding UTF-8 -classpath "$ANDROID_JAR" \
        -d "$out/classes" "@$out/sources.txt"
fi
rm -f "$out/classes.jar"
(cd "$out/classes" && zip -q -r ../classes.jar .)
"$ANDROID_TOOLS/d8" --min-api 26 --lib "$ANDROID_JAR" --output "$out/dex" "$out/classes.jar"
(cd "$out/dex" && zip -q ../unsigned.apk classes.dex)
(cd "$out" && zip -q -0 -r unsigned.apk lib)
"$ANDROID_TOOLS/zipalign" -P 16 -f 4 "$out/unsigned.apk" "$out/aligned.apk"
"$ANDROID_TOOLS/apksigner" sign --ks "$NAVAA_KEYSTORE" --ks-key-alias "$NAVAA_KEY_ALIAS" \
    --ks-pass env:NAVAA_STORE_PASSWORD --out "$out/Navaa-Android-0.4.0.apk" "$out/aligned.apk"
"$ANDROID_TOOLS/apksigner" verify --verbose "$out/Navaa-Android-0.4.0.apk"
"$ANDROID_TOOLS/zipalign" -c -P 16 4 "$out/Navaa-Android-0.4.0.apk"

if [[ -n "${NAVAA_BUNDLETOOL:-}" ]]; then
    rm -rf "$out/module" "$out/base.zip" "$out/Navaa-Android-0.4.0.aab"
    mkdir -p "$out/module"/{manifest,dex}
    "$ANDROID_TOOLS/aapt2" link --proto-format -I "$ANDROID_JAR" \
        --manifest "$source_dir/AndroidManifest.xml" -o "$out/proto.apk" "$out/resources.zip"
    unzip -q "$out/proto.apk" -d "$out/module"
    mv "$out/module/AndroidManifest.xml" "$out/module/manifest/"
    cp "$out/dex/classes.dex" "$out/module/dex/"
    cp -R "$out/lib" "$out/module/"
    (cd "$out/module" && zip -q -r ../base.zip manifest dex lib res resources.pb)
    java -jar "$NAVAA_BUNDLETOOL" build-bundle --modules="$out/base.zip" \
        --output="$out/Navaa-Android-0.4.0.aab"
    java -jar "$NAVAA_BUNDLETOOL" validate --bundle="$out/Navaa-Android-0.4.0.aab"
fi
