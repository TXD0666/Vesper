#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/obsidian-engine"
cargo ndk --platform 24 -t arm64-v8a -t armeabi-v7a -t x86_64 -o ../app/src/main/jniLibs build --release
