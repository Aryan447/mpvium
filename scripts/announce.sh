#!/usr/bin/env bash
set -euo pipefail

# Local trigger script for mpvium's GitHub Gist announcement feed.
# Updates announcements.json directly in the configured Gist via `gh gist edit`
# without creating any commits or pushes in the mpvium repository.

DEFAULT_GIST_ID="${MPVIUM_GIST_ID:-<GIST_ID>}"
GIST_FILENAME="announcements.json"

usage() {
  cat <<'EOF'
Usage:
  ./scripts/announce.sh [options] "Title" "Body" [url]
  ./scripts/announce.sh [options] --list
  ./scripts/announce.sh [options] --clear

Options:
  --type <announcement|update>   Entry type (default: announcement)
  --min-version <version>        Minimum app version (e.g. 1.6.0)
  --max-version <version>        Maximum app version (e.g. 1.6.2)
  --expires-at <iso8601>         Expiration timestamp (e.g. 2027-01-31T23:59:59Z)
  --gist-id <id>                 Override GitHub Gist ID (or set MPVIUM_GIST_ID)
  --list                         List current announcements in the Gist
  --clear                        Clear all announcements in the Gist
  -y, --yes                      Skip confirmation prompt
  -h, --help                     Show this help message

Examples:
  ./scripts/announce.sh "mpvium 1.6.3 is out" "Dolby Vision fixes and faster startup." "https://github.com/aryan447/mpvium/releases"
  ./scripts/announce.sh --type update --max-version 1.6.2 "Update available" "Tap to download the latest release." "https://github.com/aryan447/mpvium/releases/latest"
  ./scripts/announce.sh --list
  ./scripts/announce.sh --clear
EOF
}

require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Error: '$1' is required but not installed." >&2
    exit 1
  fi
}

resolve_gist_id() {
  local id="$1"
  if [[ "$id" != "<GIST_ID>" && -n "$id" ]]; then
    echo "$id"
    return 0
  fi

  local gradle_file
  gradle_file="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/app/build.gradle.kts"
  if [[ -f "$gradle_file" ]]; then
    local extracted
    extracted="$(grep -oE 'gist\.githubusercontent\.com/[^/]+/([^/]+)/raw/announcements\.json' "$gradle_file" | head -n1 | cut -d'/' -f3 || true)"
    if [[ -n "$extracted" && "$extracted" != "<GIST_ID>" ]]; then
      echo "$extracted"
      return 0
    fi
  fi

  echo "Error: Gist ID is not configured." >&2
  echo "Set MPVIUM_GIST_ID, pass --gist-id <id>, or replace <GIST_ID> in app/build.gradle.kts." >&2
  exit 1
}

fetch_current_json() {
  local gist_id="$1"
  local raw=""

  if raw="$(gh gist view "$gist_id" --raw --filename "$GIST_FILENAME" 2>/dev/null)"; then
    :
  else
    local raw_url
    raw_url="$(gh gist view "$gist_id" --raw 2>/dev/null | head -n1 || true)"
    if [[ -z "$raw" ]]; then
      raw="[]"
    fi
  fi

  if [[ -z "${raw//[[:space:]]/}" ]]; then
    raw="[]"
  fi

  if ! printf '%s' "$raw" | jq -e 'type == "array"' >/dev/null 2>&1; then
    echo "Error: Remote $GIST_FILENAME is not a valid JSON array." >&2
    exit 1
  fi

  printf '%s' "$raw"
}

confirm_action() {
  local prompt="$1"
  local auto_yes="$2"
  if [[ "$auto_yes" == "true" ]]; then
    return 0
  fi
  read -r -p "$prompt [y/N] " reply
  case "$reply" in
    [yY]|[yY][eE][sS]) return 0 ;;
    *) echo "Aborted."; exit 0 ;;
  esac
}

GIST_ID="$DEFAULT_GIST_ID"
TYPE="announcement"
MIN_VERSION=""
MAX_VERSION=""
EXPIRES_AT=""
ACTION="add"
AUTO_YES="false"
POSITIONAL=()

while [[ $# -gt 0 ]]; do
  case "$1" in
    --type)
      TYPE="${2:-}"
      shift 2
      ;;
    --min-version)
      MIN_VERSION="${2:-}"
      shift 2
      ;;
    --max-version)
      MAX_VERSION="${2:-}"
      shift 2
      ;;
    --expires-at)
      EXPIRES_AT="${2:-}"
      shift 2
      ;;
    --gist-id)
      GIST_ID="${2:-}"
      shift 2
      ;;
    --list)
      ACTION="list"
      shift
      ;;
    --clear)
      ACTION="clear"
      shift
      ;;
    -y|--yes)
      AUTO_YES="true"
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    --)
      shift
      POSITIONAL+=("$@")
      break
      ;;
    -*)
      echo "Unknown option: $1" >&2
      usage
      exit 1
      ;;
    *)
      POSITIONAL+=("$1")
      shift
      ;;
  esac
done

require_cmd gh
require_cmd jq

GIST_ID="$(resolve_gist_id "$GIST_ID")"

if [[ "$ACTION" == "list" ]]; then
  CURRENT_JSON="$(fetch_current_json "$GIST_ID")"
  COUNT="$(printf '%s' "$CURRENT_JSON" | jq 'length')"
  echo "Active announcements in Gist $GIST_ID ($COUNT):"
  printf '%s' "$CURRENT_JSON" | jq '.'
  exit 0
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT
TMP_FILE="$TMP_DIR/$GIST_FILENAME"

if [[ "$ACTION" == "clear" ]]; then
  CURRENT_JSON="$(fetch_current_json "$GIST_ID")"
  COUNT="$(printf '%s' "$CURRENT_JSON" | jq 'length')"
  echo "About to clear $COUNT announcement(s) from Gist $GIST_ID."
  confirm_action "Proceed with clearing $GIST_FILENAME?" "$AUTO_YES"
  printf '[]\n' > "$TMP_FILE"
  jq empty "$TMP_FILE"
  gh gist edit "$GIST_ID" --filename "$GIST_FILENAME" "$TMP_FILE"
  echo "Cleared $GIST_FILENAME in Gist $GIST_ID."
  exit 0
fi

if [[ ${#POSITIONAL[@]} -lt 2 || ${#POSITIONAL[@]} -gt 3 ]]; then
  echo "Error: Expected \"Title\" \"Body\" [url]." >&2
  usage
  exit 1
fi

TITLE="${POSITIONAL[0]}"
BODY="${POSITIONAL[1]}"
URL="${POSITIONAL[2]:-}"

if [[ "$TYPE" != "announcement" && "$TYPE" != "update" ]]; then
  echo "Error: --type must be 'announcement' or 'update' (got '$TYPE')." >&2
  exit 1
fi

TIMESTAMP="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"
SLUG="$(printf '%s' "$TITLE" | tr '[:upper:]' '[:lower:]' | sed -E 's/[^a-z0-9]+/-/g; s/^-+|-+$//g' | cut -c1-24)"
RAND_HEX="$(od -An -N2 -tx1 /dev/urandom | tr -d ' \n')"
ENTRY_ID="${TIMESTAMP}-${SLUG:-item}-${RAND_HEX}"

NEW_ENTRY="$(jq -n \
  --arg id "$ENTRY_ID" \
  --arg title "$TITLE" \
  --arg body "$BODY" \
  --arg type "$TYPE" \
  --arg url "$URL" \
  --arg minVersion "$MIN_VERSION" \
  --arg maxVersion "$MAX_VERSION" \
  --arg expiresAt "$EXPIRES_AT" \
  --arg createdAt "$TIMESTAMP" \
  '{
    id: $id,
    title: $title,
    body: $body,
    type: $type,
    createdAt: $createdAt
  }
  + (if $url != "" then {url: $url} else {} end)
  + (if $minVersion != "" then {minVersion: $minVersion} else {} end)
  + (if $maxVersion != "" then {maxVersion: $maxVersion} else {} end)
  + (if $expiresAt != "" then {expiresAt: $expiresAt} else {} end)')"

CURRENT_JSON="$(fetch_current_json "$GIST_ID")"
UPDATED_JSON="$(printf '%s' "$CURRENT_JSON" | jq --argjson entry "$NEW_ENTRY" '[$entry] + .')"

printf '%s\n' "$UPDATED_JSON" > "$TMP_FILE"
jq empty "$TMP_FILE"

echo "Preview of new announcement:"
printf '%s\n' "$NEW_ENTRY" | jq '.'
echo "Total entries after update: $(jq 'length' "$TMP_FILE")"

confirm_action "Publish this announcement to Gist $GIST_ID?" "$AUTO_YES"

gh gist edit "$GIST_ID" --filename "$GIST_FILENAME" "$TMP_FILE"
echo "Published announcement '$ENTRY_ID' to Gist $GIST_ID."
