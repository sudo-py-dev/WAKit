#!/usr/bin/env bash
# Gets a new computer ready: checks the tools, then builds and tests the app once.
set -euo pipefail
cd "$(dirname "$0")/.."
command -v java > /dev/null || { echo "Install Java 21 first."; exit 1; }
if [ ! -f local.properties ] && [ -z "${ANDROID_HOME:-}" ]; then
  echo "Install Android Studio, or set ANDROID_HOME to the Android SDK."
  exit 1
fi
./gradlew ktlintCheck testGithubDebugUnitTest assembleGithubDebug
echo "Ready: app/build/outputs/apk/github/debug/app-github-debug.apk"
