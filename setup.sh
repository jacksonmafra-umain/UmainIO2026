#!/usr/bin/env bash
#
# UmainIO2026 developer setup script.
#
# Verifies the Android toolchain on the host, installs any missing SDK
# components, then builds + installs the debug APK on a connected
# device. Designed to be run from the project root:
#
#     ./setup.sh                 # check + install missing packages + build
#     ./setup.sh --check         # check only, no installs / no build
#     ./setup.sh --install-apk   # full path, end by installing the APK
#     ./setup.sh --avd           # also create an API 37 google_apis x86_64 AVD
#     ./setup.sh --android-cli   # also wire the `android` agent CLI + skills
#     ./setup.sh --help
#
# Designed for macOS + Linux. Works whether the Android SDK lives at
# $ANDROID_HOME, $ANDROID_SDK_ROOT, ~/Library/Android/sdk (macOS default)
# or ~/Android/Sdk (Linux default).

set -euo pipefail

# ---------- knobs ----------------------------------------------------------

# The SDK platform image is referenced as
# `release(37) { minorApiLevel = 0 }` in libs.versions.toml — sdkmanager
# packages that as `platforms;android-37.0`. AGP picks the matching
# build-tools automatically; we don't need to mandate a specific version.
readonly REQUIRED_SDK_PLATFORM="platforms;android-37.0"
readonly REQUIRED_PLATFORM_TOOLS="platform-tools"
readonly REQUIRED_CMDLINE_TOOLS="cmdline-tools;latest"
readonly OPTIONAL_EMULATOR="emulator"
readonly OPTIONAL_SYSTEM_IMAGE="system-images;android-37;google_apis;x86_64"
readonly AVD_NAME="UmainIO2026_API37"

# Android CLI — the `android` agent binary from
# https://developer.android.com/tools/agents/android-cli . The download
# itself is gated on the developer.android.com download page (device
# detection), so the script only verifies the binary is on PATH and
# wires it into the project; it never blindly curls a binary onto the
# host.
readonly ANDROID_CLI_DOWNLOAD_URL="https://developer.android.com/tools/agents"
readonly ANDROID_CLI_DOCS_URL="https://developer.android.com/tools/agents/android-cli"
readonly ANDROID_SKILLS_DOCS_URL="https://developer.android.com/tools/agents/android-skills"

# ---------- output helpers -------------------------------------------------

if [[ -t 1 ]]; then
    BOLD=$'\033[1m'; DIM=$'\033[2m'; RESET=$'\033[0m'
    GREEN=$'\033[32m'; YELLOW=$'\033[33m'; RED=$'\033[31m'; BLUE=$'\033[34m'
else
    BOLD=""; DIM=""; RESET=""; GREEN=""; YELLOW=""; RED=""; BLUE=""
fi

ok()    { printf "  %s✓%s %s\n" "$GREEN" "$RESET" "$1"; }
warn()  { printf "  %s!%s %s\n" "$YELLOW" "$RESET" "$1"; }
fail()  { printf "  %s✗%s %s\n" "$RED"   "$RESET" "$1"; }
step()  { printf "\n%s%s%s\n" "$BOLD" "$1" "$RESET"; }
note()  { printf "  %s%s%s\n" "$DIM" "$1" "$RESET"; }

# ---------- argv -----------------------------------------------------------

CHECK_ONLY=0
INSTALL_APK=0
CREATE_AVD=0
WIRE_ANDROID_CLI=0

usage() {
    sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//'
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        -h|--help)        usage; exit 0 ;;
        --check)          CHECK_ONLY=1 ;;
        --install-apk)    INSTALL_APK=1 ;;
        --avd)            CREATE_AVD=1 ;;
        --android-cli)    WIRE_ANDROID_CLI=1 ;;
        *) fail "Unknown flag: $1"; usage; exit 2 ;;
    esac
    shift
done

# ---------- SDK location ---------------------------------------------------

resolve_sdk_root() {
    if [[ -n "${ANDROID_HOME:-}" && -d "$ANDROID_HOME" ]]; then
        echo "$ANDROID_HOME"; return
    fi
    if [[ -n "${ANDROID_SDK_ROOT:-}" && -d "$ANDROID_SDK_ROOT" ]]; then
        echo "$ANDROID_SDK_ROOT"; return
    fi
    case "$(uname -s)" in
        Darwin) [[ -d "$HOME/Library/Android/sdk" ]] && { echo "$HOME/Library/Android/sdk"; return; } ;;
        Linux)  [[ -d "$HOME/Android/Sdk"        ]] && { echo "$HOME/Android/Sdk";        return; } ;;
    esac
    return 1
}

SDK_ROOT="$(resolve_sdk_root || true)"

# ---------- environment check ---------------------------------------------

step "Toolchain check"

if command -v java >/dev/null 2>&1; then
    JAVA_VERSION=$(java -version 2>&1 | head -1 | sed -E 's/.*"([^"]+)".*/\1/')
    ok "java on PATH ($JAVA_VERSION)"
else
    fail "java not on PATH — install a JDK (21+) and re-run"
    exit 1
fi

if [[ -n "$SDK_ROOT" ]]; then
    ok "Android SDK: $SDK_ROOT"
else
    fail "Android SDK not found"
    note "Set ANDROID_HOME, or install via Android Studio → SDK Manager."
    exit 1
fi

SDKMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
AVDMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/avdmanager"
ADB="$SDK_ROOT/platform-tools/adb"

if [[ -x "$SDKMANAGER" ]]; then
    ok "sdkmanager: $SDKMANAGER"
else
    fail "sdkmanager not found at $SDKMANAGER"
    note "Install via Android Studio → SDK Manager → \"Android SDK Command-line Tools (latest)\""
    exit 1
fi

if [[ -x "$ADB" ]]; then
    ok "adb: $ADB"
else
    warn "adb not found (will install platform-tools below)"
fi

# ---------- SDK component check -------------------------------------------

step "Required SDK components"

# Cache one listing call.
INSTALLED_PACKAGES="$("$SDKMANAGER" --list_installed 2>/dev/null | awk 'NF && $1 !~ /^(Installed|---|Path)/ {print $1}' || true)"

is_installed() {
    grep -Fxq "$1" <<<"$INSTALLED_PACKAGES"
}

MISSING=()
for pkg in \
    "$REQUIRED_PLATFORM_TOOLS" \
    "$REQUIRED_CMDLINE_TOOLS" \
    "$REQUIRED_SDK_PLATFORM"
do
    if is_installed "$pkg"; then
        ok "$pkg"
    else
        warn "$pkg — missing"
        MISSING+=("$pkg")
    fi
done

if (( CREATE_AVD )); then
    for pkg in "$OPTIONAL_EMULATOR" "$OPTIONAL_SYSTEM_IMAGE"; do
        if is_installed "$pkg"; then
            ok "$pkg (for AVD)"
        else
            warn "$pkg — missing (needed for --avd)"
            MISSING+=("$pkg")
        fi
    done
fi

# ---------- early-exit / install --------------------------------------

if (( CHECK_ONLY )); then
    if [[ ${#MISSING[@]} -gt 0 ]]; then
        step "Result"
        warn "Missing: ${MISSING[*]}"
        exit 1
    fi
    step "Result"
    ok "Toolchain looks complete."
    exit 0
fi

if [[ ${#MISSING[@]} -gt 0 ]]; then
    step "Installing missing components via sdkmanager"
    note "This will accept the Android SDK licences on your behalf."
    yes 2>/dev/null | "$SDKMANAGER" --licenses >/dev/null || true
    "$SDKMANAGER" "${MISSING[@]}"
    ok "Installed: ${MISSING[*]}"
fi

# ---------- AVD ----------------------------------------------------------

if (( CREATE_AVD )); then
    step "Android Virtual Device"
    if "$AVDMANAGER" list avd 2>/dev/null | grep -q "Name: $AVD_NAME"; then
        ok "AVD '$AVD_NAME' already exists"
    else
        note "Creating AVD '$AVD_NAME' (API 37 google_apis, x86_64)"
        echo "no" | "$AVDMANAGER" create avd \
            --name "$AVD_NAME" \
            --package "$OPTIONAL_SYSTEM_IMAGE" \
            --device "pixel_7" >/dev/null
        ok "AVD '$AVD_NAME' created"
        note "Launch it with: $SDK_ROOT/emulator/emulator -avd $AVD_NAME"
    fi
fi

# ---------- Android CLI + Agent Skills -----------------------------------

if (( WIRE_ANDROID_CLI )); then
    step "Android CLI (developer.android.com/tools/agents/android-cli)"
    if command -v android >/dev/null 2>&1; then
        ANDROID_BIN="$(command -v android)"
        ok "android CLI: $ANDROID_BIN"
        note "Running \`android init\` (idempotent)…"
        # `android init` writes ~/.androidrc; safe to re-run on every setup.
        android init >/dev/null 2>&1 || warn "android init returned non-zero (already initialised?)"
        note "Active SDK info:"
        android info 2>&1 | sed 's/^/    /' || true
        note ""
        note "Skill catalog (.skills/ at the repo root):"
        if [[ -d ".skills" ]]; then
            find .skills -mindepth 2 -maxdepth 2 -name SKILL.md -print | \
                while read -r skill; do
                    skill_dir="$(dirname "$skill" | sed 's|^\./||')"
                    printf "    %s\n" "$skill_dir"
                done
        else
            warn "No .skills/ directory at the repo root."
        fi
        note ""
        note "Browse the Google-curated catalog:  android skills list"
        note "Install a remote skill:             android skills add --skill <name>"
    else
        warn "android CLI not found on PATH."
        note "Download it from $ANDROID_CLI_DOWNLOAD_URL and re-run with --android-cli."
        note "Once on PATH, the script will run \`android init\` and surface the"
        note "\`.skills/\` catalog that ships in this repo."
        note "Docs:   $ANDROID_CLI_DOCS_URL"
        note "Skills: $ANDROID_SKILLS_DOCS_URL"
    fi
fi

# ---------- build --------------------------------------------------------

step "Building debug APK"
./gradlew :app:assembleDebug
ok "APK at app/build/outputs/apk/debug/app-debug.apk"

# ---------- install ------------------------------------------------------

if (( INSTALL_APK )); then
    step "Installing on connected device"
    if [[ ! -x "$ADB" ]]; then
        fail "adb missing — re-run without --check to install platform-tools"
        exit 1
    fi
    if [[ -z "$("$ADB" devices | awk 'NR>1 && $2=="device" {print $1}')" ]]; then
        fail "No device connected. Plug a phone in (USB debugging on) or start an emulator."
        exit 1
    fi
    ./gradlew :app:installDebug
    ok "Installed. Launch it with:"
    note "  $ADB shell am start -n com.umain.io2026/.MainActivity"
fi

step "Next steps"
note "Run unit tests:                   ./gradlew :app:testDebugUnitTest"
note "Run instrumentation tests:        ./gradlew :app:connectedDebugAndroidTest"
note "Pull the App Functions schema:    adb shell pm path com.umain.io2026"
note "Compose stability snapshot:       ./gradlew :app:debugStabilityDump"
note "Wire the Android agent CLI:       ./setup.sh --android-cli"
note "  Docs: $ANDROID_CLI_DOCS_URL"
note "  Skills: $ANDROID_SKILLS_DOCS_URL"
