#!/usr/bin/env bash
set -euo pipefail

# Local zero-Android-Studio Wireless Debugging (adb) helper for health ++.
# Builds the side-by-side debug APK (.debug suffix) and installs + launches
# directly on a paired Android phone over Wi-Fi.
# Never pushes to git or touches your Obtainium release install.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}"

DEBUG_APK="app/build/outputs/apk/debug/app-debug.apk"
DEBUG_PKG="io.github.dasavarambharadwaj.healthplusplus.debug"
MAIN_ACTIVITY="io.github.dasavarambharadwaj.healthplusplus.MainActivity"
LOCAL_JDK="${HOME}/.local/jdk-17"
LOCAL_GRADLE="${HOME}/.local/gradle-9.6.0"
LOCAL_SDK="${HOME}/Android/Sdk"

load_local_env() {
  if [[ -z "${JAVA_HOME:-}" && -d "${LOCAL_JDK}" ]]; then
    export JAVA_HOME="${LOCAL_JDK}"
    export PATH="${JAVA_HOME}/bin:${PATH}"
  fi
  if [[ -z "${ANDROID_HOME:-}" && -d "${LOCAL_SDK}" ]]; then
    export ANDROID_HOME="${LOCAL_SDK}"
  fi
  if [[ -n "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" ]]; then
    export ANDROID_SDK_ROOT="${ANDROID_HOME}"
  fi
  if [[ -n "${ANDROID_HOME:-}" ]]; then
    export PATH="${ANDROID_HOME}/platform-tools:${ANDROID_HOME}/cmdline-tools/latest/bin:${PATH}"
  fi
  if [[ -d "${LOCAL_GRADLE}/bin" ]]; then
    export PATH="${LOCAL_GRADLE}/bin:${PATH}"
  fi
}

gradle_cmd() {
  if [[ -f "${ROOT_DIR}/gradle/wrapper/gradle-wrapper.jar" ]]; then
    echo "./gradlew"
  else
    echo "gradle"
  fi
}

usage() {
  cat <<'EOF'
Usage: ./scripts/phone_preview.sh [COMMAND | OPTIONS]

Commands:
  pair                  Interactive Android Wireless Debugging pairing + connect
  connect <ip:port>     Reconnect adb to a previously paired phone
  status                Show CLI toolchain, adb devices, and latest debug APK

Options (default: build debug APK, install, and launch via adb):
  --no-build            Reuse existing app-debug.apk without rebuilding
  --no-daemon           Stop Gradle from keeping a background daemon in RAM
  -h, --help            Show this help message
EOF
}

require_tool() {
  local tool="$1"
  local hint="$2"
  if ! command -v "${tool}" >/dev/null 2>&1; then
    echo "ERROR: '${tool}' not found. ${hint}" >&2
    exit 1
  fi
}

ensure_local_properties() {
  if [[ ! -f "${ROOT_DIR}/local.properties" && -n "${ANDROID_HOME:-}" ]]; then
    printf 'sdk.dir=%s\n' "${ANDROID_HOME}" > "${ROOT_DIR}/local.properties"
    echo "Wrote local.properties (sdk.dir=${ANDROID_HOME})"
  fi
}

cmd_status() {
  echo "=== health ++ Wireless Debugging Status ==="
  printf 'JAVA_HOME:    %s\n' "${JAVA_HOME:-<not set>}"
  printf 'ANDROID_HOME: %s\n' "${ANDROID_HOME:-<not set>}"
  printf 'java:         %s\n' "$(command -v java || echo '<missing>')"
  printf 'gradle:       %s\n' "$(command -v gradle || echo '<missing>')"
  printf 'adb:          %s\n' "$(command -v adb || echo '<missing>')"
  printf 'gradlew:      %s\n' "$([[ -f "${ROOT_DIR}/gradle/wrapper/gradle-wrapper.jar" ]] && echo 'present' || echo 'missing (using system gradle)')"
  echo
  if [[ -f "${DEBUG_APK}" ]]; then
    ls -lh "${DEBUG_APK}"
  else
    echo "Debug APK:    not built yet"
  fi
  echo
  if command -v adb >/dev/null 2>&1; then
    adb devices -l || true
  fi
}

cmd_pair() {
  require_tool adb "Install Android platform-tools under ${LOCAL_SDK}."
  cat <<'EOF'
On your Android phone:
  1. Settings -> Developer options -> Wireless debugging -> ON
  2. Tap "Pair device with pairing code"
EOF
  echo
  read -r -p "Pairing IP:port (e.g. 192.168.1.42:37123): " PAIR_ADDR
  read -r -p "6-digit pairing code: " PAIR_CODE
  adb pair "${PAIR_ADDR}" "${PAIR_CODE}"
  echo
  echo "Now look at the main Wireless debugging screen on your phone for the Connect IP:port."
  read -r -p "Connect IP:port (e.g. 192.168.1.42:41234): " CONNECT_ADDR
  adb connect "${CONNECT_ADDR}"
  echo
  adb devices -l
}

cmd_connect() {
  local addr="${1:-}"
  require_tool adb "Install Android platform-tools under ${LOCAL_SDK}."
  if [[ -z "${addr}" ]]; then
    echo "Usage: ./scripts/phone_preview.sh connect <ip:port>" >&2
    exit 1
  fi
  adb connect "${addr}"
  adb devices -l
}

connected_adb_device() {
  if ! command -v adb >/dev/null 2>&1; then
    return 1
  fi
  adb devices | awk 'NR>1 && $2=="device" { print $1; exit }'
}

build_debug_apk() {
  local no_daemon="$1"
  require_tool java "Install JDK 17 under ${LOCAL_JDK}."
  require_tool "$(gradle_cmd)" "Install Gradle 9.6.0 under ${LOCAL_GRADLE}."
  ensure_local_properties

  local args=(
    ":app:assembleDebug"
    "-Dorg.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8"
  )
  if [[ "${no_daemon}" -eq 1 ]]; then
    args+=("--no-daemon")
  fi

  echo "Building debug APK (no Android Studio, no R8 minification)..."
  "$(gradle_cmd)" "${args[@]}"

  if [[ ! -f "${DEBUG_APK}" ]]; then
    echo "ERROR: Expected APK not found at ${DEBUG_APK}" >&2
    exit 1
  fi
  ls -lh "${DEBUG_APK}"
}

install_via_adb() {
  local serial="$1"
  echo "Installing ${DEBUG_APK} to ${serial}..."
  adb -s "${serial}" install -r -t "${DEBUG_APK}"
  echo "Launching ${DEBUG_PKG}/${MAIN_ACTIVITY}..."
  adb -s "${serial}" shell am start -n "${DEBUG_PKG}/${MAIN_ACTIVITY}"
  echo "Launched on ${serial}!"
}

load_local_env

DO_BUILD=1
NO_DAEMON=0

case "${1:-}" in
  pair)
    cmd_pair
    exit 0
    ;;
  connect)
    cmd_connect "${2:-}"
    exit 0
    ;;
  status)
    cmd_status
    exit 0
    ;;
esac

while [[ $# -gt 0 ]]; do
  case "$1" in
    --no-build) DO_BUILD=0 ;;
    --no-daemon) NO_DAEMON=1 ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      usage
      exit 1
      ;;
  esac
  shift
done

if [[ "${DO_BUILD}" -eq 1 ]]; then
  build_debug_apk "${NO_DAEMON}"
elif [[ ! -f "${DEBUG_APK}" ]]; then
  echo "ERROR: --no-build set, but ${DEBUG_APK} does not exist yet." >&2
  exit 1
fi

require_tool adb "Install Android platform-tools under ${LOCAL_SDK}."
SERIAL="$(connected_adb_device || true)"
if [[ -z "${SERIAL}" ]]; then
  echo "No wireless/USB device connected yet." >&2
  echo "Run: ./scripts/phone_preview.sh pair" >&2
  exit 1
fi
install_via_adb "${SERIAL}"
