#!/bin/bash
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO"
git config core.hooksPath .githooks
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
if [ -f local.properties ]; then
  configured=$(sed -n 's/^sdk[.]dir[[:space:]]*=[[:space:]]*//p' local.properties | head -1)
  SDK="${configured:-$SDK}"
fi
export ANDROID_HOME="$SDK"
if [ "${1:-}" = --claude-hook ] && [ -n "${CLAUDE_ENV_FILE:-}" ]; then
  printf 'export ANDROID_HOME=%q\n' "$SDK" >> "$CLAUDE_ENV_FILE"
fi
STATUS="$HOME/.pokeplan-setup"
exec 9> "$STATUS.lock"
flock -w 600 9
trap 'echo "failed at line $LINENO" | tee "$STATUS.failed" >&2' ERR
if [ "${1:-}" = --claude-hook ] && [ -f "$STATUS.done" ] && [ ! -s "$STATUS.done" ] && [ -d "$SDK/platforms/android-37.0" ] && [ -d "$SDK/build-tools/37.0.0" ] && [ -n "${configured:-}" ]; then
  exit 0
fi
rm -f "$STATUS.done" "$STATUS.failed"

if [ ! -d "$SDK/platforms/android-37.0" ] || [ ! -d "$SDK/build-tools/37.0.0" ]; then
  mkdir -p "$SDK/cmdline-tools"
  if [ ! -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ]; then
    tmp=$(mktemp -d)
    curl -fsSLo "$tmp/tools.zip" https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
    unzip -q "$tmp/tools.zip" -d "$tmp"
    [ ! -e "$SDK/cmdline-tools/latest" ] || { echo "Incomplete Android tools in $SDK/cmdline-tools/latest" >&2; exit 1; }
    mv "$tmp/cmdline-tools" "$SDK/cmdline-tools/latest"
    rm -rf "$tmp"
  fi
  (yes || true) | "$SDK/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK" "platform-tools" "platforms;android-37.0" "build-tools;37.0.0" > /dev/null
fi
if [ -z "${configured:-}" ]; then
  printf '\nsdk.dir=%s\n' "$SDK" >> local.properties
fi

INIT="${GRADLE_USER_HOME:-$HOME/.gradle}/init.d/mirror.gradle.kts"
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

if ! ./gradlew :composeApp:compileKotlinJvm --console=plain > "$STATUS.log" 2>&1 9>&-; then
  echo "Gradle warm-up failed, see $STATUS.log" >&2
  if [ "${1:-}" != --claude-hook ]; then
    echo "Gradle warm-up failed, see $STATUS.log" > "$STATUS.failed"
    exit 1
  fi
  echo "Gradle warm-up failed, see $STATUS.log" > "$STATUS.done"
else
  : > "$STATUS.done"
  echo "PokéLife setup complete."
fi
