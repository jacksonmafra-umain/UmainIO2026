#!/usr/bin/env bash
#
# UmainIO2026 Compose-Remote server update + restart script.
#
# Stops any running Ktor instance on the port we expect the Android client
# to hit, rebuilds the server module, and relaunches it in the background.
#
# The port is derived from `umain.server.baseUrl` in this project's
# `gradle.properties` so the host app and the server can never disagree on
# what 8080 means.
#
# Usage:
#   ./update_server.sh              # stop, build, start, then return
#   ./update_server.sh --stop       # stop the running server and exit
#   ./update_server.sh --logs       # start (if needed) and tail server.log
#   ./update_server.sh --help
#
# The Ktor server is a standalone Gradle project at `./server/`. Override
# the path via the `UMAIN_SERVER_DIR` env var or a positional argument if
# you keep it elsewhere:
#
#   UMAIN_SERVER_DIR=~/code/other-server ./update_server.sh
#   ./update_server.sh ~/code/other-server

set -euo pipefail

# ---------- knobs ----------------------------------------------------------

readonly REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
readonly DEFAULT_SERVER_DIR="${REPO_ROOT}/server"
readonly GRADLE_PROPERTIES="${REPO_ROOT}/gradle.properties"

# ---------- args -----------------------------------------------------------

mode="run"
server_dir_arg=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --stop) mode="stop"; shift ;;
        --logs) mode="logs"; shift ;;
        --help|-h)
            sed -n '1,30p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
            exit 0
            ;;
        --*) echo "Unknown flag: $1" >&2; exit 64 ;;
        *) server_dir_arg="$1"; shift ;;
    esac
done

# ---------- helpers --------------------------------------------------------

log()  { printf '\033[36m[server]\033[0m %s\n' "$*"; }
warn() { printf '\033[33m[server]\033[0m %s\n' "$*" >&2; }
die()  { printf '\033[31m[server]\033[0m %s\n' "$*" >&2; exit 1; }

resolve_server_dir() {
    local dir="${server_dir_arg:-${UMAIN_SERVER_DIR:-${DEFAULT_SERVER_DIR}}}"
    [[ -d "$dir" ]] || die "Server directory '$dir' not found. Set UMAIN_SERVER_DIR or pass the path as an argument."
    [[ -x "$dir/gradlew" ]] || die "'$dir/gradlew' is not executable — is this a Gradle project?"
    (cd "$dir" && pwd)
}

# Reads `umain.server.port` from this project's gradle.properties.
# That property names the local port the Ktor process binds to. It's
# intentionally separate from `umain.server.baseUrl` (which is the
# public URL the Android client hits) so that ngrok / cloudflared
# tunnels don't confuse the local stop/wait logic.
resolve_port() {
    [[ -f "$GRADLE_PROPERTIES" ]] || die "Missing $GRADLE_PROPERTIES"
    local port
    port="$(grep -E '^umain\.server\.port=' "$GRADLE_PROPERTIES" | tail -n 1 | cut -d= -f2-)"
    [[ -n "$port" ]] || die "umain.server.port is not defined in gradle.properties"
    [[ "$port" =~ ^[0-9]+$ ]] || die "umain.server.port is not numeric: '$port'"
    echo "$port"
}

stop_on_port() {
    local port="$1"
    local pid
    pid="$(lsof -ti ":${port}" || true)"
    if [[ -z "$pid" ]]; then
        log "Port ${port} already free."
    else
        warn "Killing existing process on port ${port} (pid ${pid})"
        kill -9 ${pid}
        # Give the kernel a moment to release the socket so the rebuild can rebind.
        sleep 1
    fi
}

wait_for_port() {
    local port="$1"
    local tries=40
    while (( tries-- > 0 )); do
        if nc -z localhost "$port" 2>/dev/null; then
            log "Server is accepting connections on :${port}"
            return 0
        fi
        sleep 0.5
    done
    die "Server failed to come up on :${port} within 20s — check server.log"
}

# ---------- modes ----------------------------------------------------------

PORT="$(resolve_port)"

if [[ "$mode" == "stop" ]]; then
    log "Stopping Ktor server on :${PORT}"
    stop_on_port "$PORT"
    exit 0
fi

if [[ "$mode" == "logs" ]]; then
    SERVER_DIR="$(resolve_server_dir)"
    LOG_FILE="${SERVER_DIR}/server.log"
    [[ -f "$LOG_FILE" ]] || die "No server.log at $LOG_FILE — start the server first."
    exec tail -f "$LOG_FILE"
fi

SERVER_DIR="$(resolve_server_dir)"
LOG_FILE="${SERVER_DIR}/server.log"

log "Server dir : ${SERVER_DIR}"
log "Port       : ${PORT} (from gradle.properties)"

stop_on_port "$PORT"

log "Building (./gradlew clean build -x test)"
(cd "$SERVER_DIR" && ./gradlew clean build -x test)

log "Starting Ktor in background — logs at ${LOG_FILE}"
(cd "$SERVER_DIR" && nohup ./gradlew run > "$LOG_FILE" 2>&1 &)

wait_for_port "$PORT"
log "Done. Tail logs with: ./update_server.sh --logs"
