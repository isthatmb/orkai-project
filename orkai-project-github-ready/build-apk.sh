#!/bin/bash
set -euo pipefail
echo "Building GymClass Mod Menu debug APK..."
gradle --no-daemon assembleDebug
echo "APK: app/build/outputs/apk/debug/app-debug.apk"
