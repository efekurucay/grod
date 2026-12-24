#!/bin/sh
set -eu
cd "$(dirname "$0")"
ndk=${ANDROID_NDK_HOME:-"$HOME/Library/Android/sdk/ndk/27.1.12297006"}
compiler="$ndk/toolchains/llvm/prebuilt/darwin-x86_64/bin/aarch64-linux-android29-clang"
mkdir -p ../build/gesture
cc -Wall -Werror test.c -o ../build/gesture/test
../build/gesture/test
"$compiler" -O2 -Wall -Werror main.c -o ../build/gesture/grod-swipe
test "$(adb -d shell getprop ro.product.model | tr -d '\r')" = VOG-L09
adb -d shell 'killall grod-swipe 2>/dev/null || true'
adb -d push ../build/gesture/grod-swipe /data/local/tmp/grod-swipe
adb -d shell 'chmod 700 /data/local/tmp/grod-swipe && (nohup setsid /data/local/tmp/grod-swipe </dev/null >/dev/null 2>&1 &)'
sleep 1
adb -d shell pidof grod-swipe
