#!/usr/bin/env bash
# ==========================================================================
# custom/apply.sh
# Applies Videos rebranding, MX-style UI layout overlay, and env-based
# release signing cleanly onto an upstream anilbeesetti/nextplayer checkout.
#
# Usage:
#   bash custom/apply.sh /path/to/nextplayer
# ==========================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OVERLAY_DIR="${SCRIPT_DIR}/overlay"
TARGET="${1:-$PWD}"
APP_NAME="${APP_NAME:-Videos}"
APP_ID="${APP_ID:-com.irexanon.videos}"

if [ ! -f "$TARGET/app/build.gradle.kts" ] || [ ! -d "$TARGET/feature/videopicker" ]; then
  echo "❌ Target does not look like an anilbeesetti/nextplayer checkout: $TARGET" >&2
  exit 1
fi

echo "→ Applying Videos patch overlay onto: $TARGET (APP_NAME=$APP_NAME, APP_ID=$APP_ID)"

# 1. Copy MX-style UI & navigation Kotlin overlay files
cp -r "${OVERLAY_DIR}/." "${TARGET}/"

# 2. Apply surgical patches to Gradle config, strings, and default preferences
python3 - "$TARGET" "$APP_NAME" "$APP_ID" <<'PY'
import re
import sys
from pathlib import Path

target = Path(sys.argv[1])
app_name = sys.argv[2]
app_id = sys.argv[3]

# --- settings.gradle.kts: rootProject.name ---
settings_gradle = target / "settings.gradle.kts"
sg = settings_gradle.read_text(encoding="utf-8")
sg, n = re.subn(r'rootProject\.name\s*=\s*"[^"]+"', f'rootProject.name = "{app_name}"', sg, count=1)
if n != 1:
    raise SystemExit("Failed to update rootProject.name in settings.gradle.kts")
settings_gradle.write_text(sg, encoding="utf-8")

# --- app/build.gradle.kts: applicationId + env-based release signingConfig ---
app_gradle = target / "app/build.gradle.kts"
ag = app_gradle.read_text(encoding="utf-8")

ag, n = re.subn(
    r'applicationId\s*=\s*"[^"]+"',
    f'applicationId = "{app_id}"',
    ag,
    count=1,
)
if n != 1:
    raise SystemExit("Failed to update applicationId in app/build.gradle.kts")

# Ensure signingConfigs precedes buildTypes and includes env-backed `release` signing config
signing_block = """    signingConfigs {
        getByName("debug") {
            storeFile = file("${project.rootDir}/app/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val ksPath = System.getenv("KEYSTORE_PATH") ?: System.getenv("KEYSTORE")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }"""

ag = re.sub(
    r'\n\s*signingConfigs\s*\{[\s\S]*?\n    \}',
    '',
    ag,
    count=1,
)
ag, n = re.subn(
    r'(    buildTypes\s*\{)',
    signing_block + "\n\n" + r'\1',
    ag,
    count=1,
)
if n != 1:
    raise SystemExit("Failed to inject signingConfigs before buildTypes in app/build.gradle.kts")

release_sign_snippet = """            val ksPath = System.getenv("KEYSTORE_PATH") ?: System.getenv("KEYSTORE")
            if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
                signingConfig = signingConfigs.getByName("release")
            }"""

ag, n = re.subn(
    r'(getByName\("release"\)\s*\{\s*\n\s*isMinifyEnabled\s*=\s*true\s*\n\s*isShrinkResources\s*=\s*true)',
    r'\1\n' + release_sign_snippet,
    ag,
    count=1,
)
if n != 1:
    raise SystemExit("Failed to wire release signingConfig in app/build.gradle.kts")
app_gradle.write_text(ag, encoding="utf-8")

# --- core/ui strings.xml (main + debug) ---
main_strings = target / "core/ui/src/main/res/values/strings.xml"
ms = main_strings.read_text(encoding="utf-8")
ms, n = re.subn(
    r'(<string\s+name="app_name"[^>]*>)[^<]*(</string>)',
    rf'\g<1>{app_name}\g<2>',
    ms,
    count=1,
)
if n != 1:
    raise SystemExit("Failed to update app_name in core/ui values/strings.xml")

ms = ms.replace("The Next Player app needs", f"The {app_name} app needs")
ms = re.sub(
    r'(<string\s+name="title_activity_player"[^>]*>)[^<]*(</string>)',
    rf'\g<1>{app_name} Player\g<2>',
    ms,
    count=1,
)
if 'name="view_mode"' not in ms:
    ms = ms.replace(
        "</resources>",
        '    <string name="view_mode">View Mode</string>\n    <string name="layout">Layout</string>\n</resources>',
        1,
    )
main_strings.write_text(ms, encoding="utf-8")

debug_strings = target / "core/ui/src/debug/res/values/strings.xml"
if debug_strings.exists():
    ds = debug_strings.read_text(encoding="utf-8")
    ds = re.sub(
        r'(<string\s+name="app_name"[^>]*>)[^<]*(</string>)',
        rf'\g<1>{app_name} Debug\g<2>',
        ds,
        count=1,
    )
    debug_strings.write_text(ds, encoding="utf-8")

# --- ApplicationPreferences.kt: hide folder duration & path by default ---
prefs_path = target / "core/model/src/main/java/dev/anilbeesetti/nextplayer/core/model/ApplicationPreferences.kt"
pr = prefs_path.read_text(encoding="utf-8")
pr = re.sub(r'(val showFolderDurationField:\s*Boolean\s*=\s*)true', r'\1false', pr, count=1)
pr = re.sub(r'(val showPathField:\s*Boolean\s*=\s*)true', r'\1false', pr, count=1)
prefs_path.write_text(pr, encoding="utf-8")

print("✅ Videos patch overlay applied cleanly.")
PY
