#!/bin/bash
set -euo pipefail

if [ "${CLAUDE_CODE_REMOTE:-}" != "true" ]; then
  exit 0
fi

echo '{"async": true, "asyncTimeout": 600000}'
STATUS="$HOME/.pokeplan-setup"
exec 9> "$STATUS.lock"
flock -w 5 9 || exit 0
trap 'echo "failed at line $LINENO" > "$STATUS.failed"' ERR

SDK="$HOME/android-sdk"
REPO="${CLAUDE_PROJECT_DIR:-$(pwd)}"
if [ -n "${CLAUDE_ENV_FILE:-}" ]; then
  echo "export ANDROID_HOME=\"$SDK\"" >> "$CLAUDE_ENV_FILE"
fi
if [ -f "$STATUS.done" ] && [ ! -s "$STATUS.done" ] && [ -d "$SDK/platforms/android-37.0" ] && [ -d "$SDK/build-tools/37.0.0" ] && [ -f "$REPO/local.properties" ]; then
  exit 0
fi
rm -f "$STATUS.done" "$STATUS.failed"

if [ ! -d "$SDK/platforms/android-37.0" ] || [ ! -d "$SDK/build-tools/37.0.0" ]; then
  mkdir -p "$SDK/cmdline-tools"
  if [ ! -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ]; then
    tmp=$(mktemp -d)
    curl -sSfo "$tmp/tools.zip" https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
    unzip -q "$tmp/tools.zip" -d "$tmp"
    rm -rf "$SDK/cmdline-tools/latest"
    mv "$tmp/cmdline-tools" "$SDK/cmdline-tools/latest"
    rm -rf "$tmp"
  fi
  (yes || true) | "$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" "platform-tools" "platforms;android-37.0" "build-tools;37.0.0" > /dev/null
fi
[ -f "$REPO/local.properties" ] || echo "sdk.dir=$SDK" > "$REPO/local.properties"

INIT="$HOME/.gradle/init.d/mirror.gradle.kts"
if [ ! -f "$INIT" ]; then
  mkdir -p "$(dirname "$INIT")"
  cat > "$INIT" <<'EOF'
val mirror = "https://maven-central.storage-download.googleapis.com/maven2"
fun RepositoryHandler.addMirrorFirst() {
    if (isEmpty() || any { it.name == "CentralMirror" }) return
    val m = maven { url = uri(mirror); name = "CentralMirror" }
    remove(m); addFirst(m)
}
settingsEvaluated {
    pluginManagement.repositories.addMirrorFirst()
    dependencyResolutionManagement.repositories.addMirrorFirst()
}
allprojects {
    afterEvaluate { repositories.addMirrorFirst() }
    buildscript.repositories.addMirrorFirst()
}
EOF
fi

python3 -c 'import PIL' 2> /dev/null || python3 -m pip install --user --break-system-packages pillow==13.0.0 > /dev/null

WARM=""
(cd "$REPO" && ./gradlew :composeApp:compileKotlinJvm --console=plain > "$STATUS.log" 2>&1 9>&-) || WARM="The Gradle warm-up failed, see $STATUS.log"

printf '%s' "$WARM" > "$STATUS.done"
