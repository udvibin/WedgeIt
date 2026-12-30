#!/usr/bin/env bash
set -euo pipefail

# Idempotent bootstrap for Antigravity Remote Agents (Linux cloud sandboxes).
# Installs JDK 17 (if missing and apt is available), the official Android CLI,
# Android SDK API 35 packages, and writes local.properties when a Gradle root exists.

export PATH="$HOME/.local/bin:$HOME/.android/cli:$HOME/AndroidCLI:$PATH"

log() {
  echo "[cloud-setup] $*"
}

has_jdk17() {
  if ! command -v java >/dev/null 2>&1; then
    return 1
  fi
  local ver
  ver="$(java -version 2>&1 | head -n 1 | sed -E 's/.*version "([0-9]+).*/\1/')"
  [[ "$ver" =~ ^[0-9]+$ ]] && (( ver >= 17 ))
}

# 1. Ensure JDK 17+
if has_jdk17; then
  log "Java ready: $(java -version 2>&1 | head -n 1)"
else
  log "JDK 17+ not found; attempting installation..."
  if command -v apt-get >/dev/null 2>&1; then
    if [[ "$(id -u)" -eq 0 ]]; then
      apt-get update -qq && DEBIAN_FRONTEND=noninteractive apt-get install -y -qq openjdk-17-jdk-headless unzip curl
    elif command -v sudo >/dev/null 2>&1; then
      sudo apt-get update -qq && sudo DEBIAN_FRONTEND=noninteractive apt-get install -y -qq openjdk-17-jdk-headless unzip curl
    else
      log "WARNING: Cannot install JDK 17 automatically (no root/sudo). Install JDK 17 manually."
    fi
  else
    log "WARNING: apt-get not available; ensure JDK 17+ is installed."
  fi
fi

# 2. Ensure Android CLI
if command -v android >/dev/null 2>&1; then
  log "Android CLI already installed: $(android --version 2>/dev/null || echo 'unknown')"
else
  ARCH="$(uname -m)"
  case "$ARCH" in
    x86_64|amd64)
      CLI_URL="https://dl.google.com/android/cli/latest/linux_x86_64/install.sh"
      ;;
    aarch64|arm64)
      CLI_URL="https://dl.google.com/android/cli/latest/linux_arm64/install.sh"
      ;;
    *)
      log "WARNING: Unsupported architecture '$ARCH' for Android CLI."
      CLI_URL=""
      ;;
  esac

  if [[ -n "$CLI_URL" ]]; then
    log "Installing Android CLI from $CLI_URL ..."
    curl -fsSL "$CLI_URL" | bash
    export PATH="$HOME/.local/bin:$HOME/.android/cli:$HOME/AndroidCLI:$PATH"
  fi
fi

# 3. Install Android SDK API 35 packages (if android CLI is available)
if command -v android >/dev/null 2>&1; then
  log "Ensuring SDK packages: platforms/android-35, build-tools/35.0.1, platform-tools"
  yes | android sdk install platforms/android-35 build-tools/35.0.1 platform-tools >/dev/null 2>&1 || \
    log "NOTE: 'android sdk install' returned non-zero (packages may already be installed or require license acceptance)."
fi

# 4. Detect Android SDK location
SDK_DIR=""
for candidate in \
  "${ANDROID_HOME:-}" \
  "${ANDROID_SDK_ROOT:-}" \
  "$HOME/Android/Sdk" \
  "/opt/android-sdk" \
  "/usr/local/android-sdk"; do
  if [[ -n "$candidate" && -d "$candidate" ]]; then
    SDK_DIR="$candidate"
    break
  fi
done

if [[ -z "$SDK_DIR" ]] && command -v android >/dev/null 2>&1; then
  SDK_DIR="$(android info 2>/dev/null | sed -nE 's/.*[Ss][Dd][Kk][^:]*:[[:space:]]*(.+)$/\1/p' | head -n 1 | xargs || true)"
fi

# 5. Write local.properties if Gradle project exists at repo root
if [[ -n "$SDK_DIR" && ( -f "settings.gradle.kts" || -f "settings.gradle" ) && ! -f "local.properties" ]]; then
  printf 'sdk.dir=%s\n' "$SDK_DIR" > local.properties
  log "Wrote local.properties -> sdk.dir=$SDK_DIR"
fi

# 6. Ensure gradlew is executable if present
if [[ -f "gradlew" ]]; then
  chmod +x gradlew
fi

log "Summary:"
log "  java:    $(java -version 2>&1 | head -n 1 || echo 'missing')"
log "  android: $(android --version 2>/dev/null || echo 'missing')"
log "  sdk.dir: ${SDK_DIR:-not found}"
