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

# 1. Copy MX-style UI & menu overlay files
cp -r "${OVERLAY_DIR}/." "${TARGET}/"

# 2. Apply surgical patches across Gradle config, strings, prefs, nav graphs, and MediaPicker
python3 - "$TARGET" "$APP_NAME" "$APP_ID" <<'PY'
import re
import sys
from pathlib import Path

target = Path(sys.argv[1])
app_name = sys.argv[2]
app_id = sys.argv[3]


def must_sub(text: str, pattern: str, repl: str, desc: str, flags: int = 0) -> str:
    new_text, count = re.subn(pattern, repl, text, count=1, flags=flags)
    if count != 1:
        raise SystemExit(f"Failed patch step ({desc}): pattern matched {count} times")
    return new_text


# --- settings.gradle.kts: rootProject.name ---
settings_gradle = target / "settings.gradle.kts"
sg = settings_gradle.read_text(encoding="utf-8")
sg = must_sub(sg, r'rootProject\.name\s*=\s*"[^"]+"', f'rootProject.name = "{app_name}"', "settings.gradle.kts rootProject.name")
settings_gradle.write_text(sg, encoding="utf-8")

# --- app/build.gradle.kts: applicationId + env-based release signingConfig ---
app_gradle = target / "app/build.gradle.kts"
ag = app_gradle.read_text(encoding="utf-8")
ag = must_sub(ag, r'applicationId\s*=\s*"[^"]+"', f'applicationId = "{app_id}"', "app/build.gradle.kts applicationId")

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

ag = re.sub(r'\n\s*signingConfigs\s*\{[\s\S]*?\n    \}', '', ag, count=1)
ag = must_sub(ag, r'(    buildTypes\s*\{)', signing_block + "\n\n" + r'\1', "inject signingConfigs before buildTypes")

release_sign_snippet = """            val ksPath = System.getenv("KEYSTORE_PATH") ?: System.getenv("KEYSTORE")
            if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
                signingConfig = signingConfigs.getByName("release")
            }"""

ag = must_sub(
    ag,
    r'(getByName\("release"\)\s*\{\s*\n\s*isMinifyEnabled\s*=\s*true\s*\n\s*isShrinkResources\s*=\s*true)',
    r'\1\n' + release_sign_snippet,
    "wire release signingConfig",
)
app_gradle.write_text(ag, encoding="utf-8")

# --- core/ui strings.xml (main + debug) ---
main_strings = target / "core/ui/src/main/res/values/strings.xml"
ms = main_strings.read_text(encoding="utf-8")
ms = must_sub(ms, r'(<string\s+name="app_name"[^>]*>)[^<]*(</string>)', rf'\g<1>{app_name}\g<2>', "app_name")
ms = ms.replace("The Next Player app needs", f"The {app_name} app needs")
ms = must_sub(ms, r'(<string\s+name="title_activity_player"[^>]*>)[^<]*(</string>)', rf'\g<1>{app_name} Player\g<2>', "title_activity_player")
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

# --- MediaNavGraph.kt: forward onPlaylistsClick & onMoreClick ---
media_nav = target / "app/src/main/java/dev/anilbeesetti/nextplayer/navigation/MediaNavGraph.kt"
mn = media_nav.read_text(encoding="utf-8")
mn = must_sub(
    mn,
    r'fun EntryProviderScope<NavKey>\.mediaNavGraph\(context: Context, backStack: NavBackStack<NavKey>\)',
    """fun EntryProviderScope<NavKey>.mediaNavGraph(
    context: Context,
    backStack: NavBackStack<NavKey>,
    onPlaylistsClick: () -> Unit = {},
    onMoreClick: () -> Unit = {},
)""",
    "MediaNavGraph signature",
)
mn = must_sub(
    mn,
    r'(onVaultClick = backStack::navigateToVault,)',
    r'\1\n        onPlaylistsClick = onPlaylistsClick,\n        onMoreClick = onMoreClick,',
    "MediaNavGraph mediaPickerEntry args",
)
media_nav.write_text(mn, encoding="utf-8")

# --- PlaylistNavGraph.kt & PlaylistNavigation.kt: forward onNavigateUp ---
pl_nav_graph = target / "app/src/main/java/dev/anilbeesetti/nextplayer/navigation/PlaylistNavGraph.kt"
png = pl_nav_graph.read_text(encoding="utf-8")
png = must_sub(
    png,
    r'(fun EntryProviderScope<NavKey>\.playlistNavGraph\(\s*\n\s*context: Context,\s*\n\s*backStack: NavBackStack<NavKey>,)',
    r'\1\n    onNavigateUp: () -> Unit = {},',
    "PlaylistNavGraph signature",
)
png = must_sub(
    png,
    r'(onSettingsClick = backStack::navigateToSettings,)',
    r'\1\n        onNavigateUp = onNavigateUp,',
    "PlaylistNavGraph playlistListEntry arg",
)
pl_nav_graph.write_text(png, encoding="utf-8")

pl_nav = target / "feature/playlist/src/main/java/dev/anilbeesetti/nextplayer/feature/playlist/navigation/PlaylistNavigation.kt"
pn = pl_nav.read_text(encoding="utf-8")
pn = must_sub(
    pn,
    r'(fun EntryProviderScope<NavKey>\.playlistListEntry\(\s*\n\s*onPlaylistClick: \(Long\) -> Unit,\s*\n\s*onSettingsClick: \(\) -> Unit,)',
    r'\1\n    onNavigateUp: () -> Unit = {},',
    "PlaylistNavigation playlistListEntry signature",
)
pn = must_sub(
    pn,
    r'(openSettings = onSettingsClick,)',
    r'\1\n            navigateUp = onNavigateUp,',
    "PlaylistNavigation Output navigateUp",
)
pl_nav.write_text(pn, encoding="utf-8")

# --- MediaPickerViewModel.kt: openPlaylists & openMore ---
mp_vm = target / "feature/videopicker/src/main/java/dev/anilbeesetti/nextplayer/feature/videopicker/screens/mediapicker/MediaPickerViewModel.kt"
vm = mp_vm.read_text(encoding="utf-8")
vm = must_sub(
    vm,
    r'(val openVault: \(\) -> Unit,)',
    r'\1\n        val openPlaylists: () -> Unit = {},\n        val openMore: () -> Unit = {},',
    "MediaPickerViewModel Output",
)
vm = must_sub(
    vm,
    r'(is MediaPickerAction\.OnVaultClick -> output\.openVault\(\))',
    r'\1\n\n            is MediaPickerAction.OnPlaylistsClick -> output.openPlaylists()\n\n            is MediaPickerAction.OnMoreClick -> output.openMore()',
    "MediaPickerViewModel onAction",
)
vm = must_sub(
    vm,
    r'(data object OnVaultClick : MediaPickerAction)',
    r'\1\n    data object OnPlaylistsClick : MediaPickerAction\n    data object OnMoreClick : MediaPickerAction',
    "MediaPickerAction declarations",
)
mp_vm.write_text(vm, encoding="utf-8")

# --- MediaPickerScreen.kt: hide homescreen floating Play FAB, MX-style top bar (Playlists + Layout + MenuHub) ---
mp_screen = target / "feature/videopicker/src/main/java/dev/anilbeesetti/nextplayer/feature/videopicker/screens/mediapicker/MediaPickerScreen.kt"
ms_kt = mp_screen.read_text(encoding="utf-8")

# Remove BindTopLevelFab / TopLevelFabKey imports and invocation on homescreen
ms_kt = re.sub(r'^import dev\.anilbeesetti\.nextplayer\.core\.ui\.components\.BindTopLevelFab\n', '', ms_kt, flags=re.MULTILINE)
ms_kt = re.sub(r'^import dev\.anilbeesetti\.nextplayer\.core\.ui\.components\.TopLevelFabKey\n', '', ms_kt, flags=re.MULTILINE)
ms_kt = must_sub(
    ms_kt,
    r'\n[ \t]*if \(state\.folderName == null\) \{\s*\n\s*BindTopLevelFab\(\s*\n\s*key = TopLevelFabKey\.MEDIA,\s*\n\s*icon = NextIcons\.Play,\s*\n\s*onClick = onFabClick,\s*\n\s*\)\s*\n\s*\}\s*\n',
    '\n',
    "remove homescreen BindTopLevelFab",
)

# Root title: Folders / Videos instead of app_name
if "val rootTitle = when (state.preferences.mediaViewMode)" not in ms_kt:
    ms_kt = must_sub(
        ms_kt,
        r'state\.folderName \?: stringResource\(R\.string\.app_name\)',
        """state.folderName ?: when (state.preferences.mediaViewMode) {
            MediaViewMode.VIDEOS -> stringResource(R.string.videos)
            MediaViewMode.FOLDERS, MediaViewMode.FOLDER_TREE -> stringResource(R.string.folders)
        }""",
        "root top bar title",
    )

# Top bar actions: add Playlists icon, LayoutOptions icon, and MenuHub icon on root
old_actions_tail = r"""(onClick = \{ onAction\(MediaPickerAction\.OnSearchClick\) \},[\s\S]*?contentDescription = stringResource\(id = R\.string\.search\),\s*\)\s*\})"""
playlists_btn = """
                    if (state.folderName == null) {
                        IconButton(
                            onClick = { onAction(MediaPickerAction.OnPlaylistsClick) },
                            modifier = topBarDownModifier.tvFocusRing(isTv = isTv),
                        ) {
                            Icon(
                                imageVector = NextIcons.Playlist,
                                contentDescription = stringResource(id = R.string.playlists),
                            )
                        }
                    }"""
ms_kt = must_sub(ms_kt, old_actions_tail, r'\1' + playlists_btn, "add Playlists top bar button")
ms_kt = must_sub(ms_kt, r'imageVector = NextIcons\.DashBoard,', 'imageVector = NextIcons.LayoutOptions,', "use LayoutOptions icon")
ms_kt = must_sub(
    ms_kt,
    r"""IconButton\(\s*\n\s*onClick = \{ onAction\(MediaPickerAction\.OnSettingsClick\) \},\s*\n\s*modifier = topBarDownModifier\.tvFocusRing\(isTv = isTv\),\s*\n\s*\) \{\s*\n\s*Icon\(\s*\n\s*imageVector = NextIcons\.Settings,\s*\n\s*contentDescription = stringResource\(id = R\.string\.settings\),\s*\n\s*\)\s*\n\s*\}""",
    """IconButton(
                        onClick = {
                            if (state.folderName == null) {
                                onAction(MediaPickerAction.OnMoreClick)
                            } else {
                                onAction(MediaPickerAction.OnSettingsClick)
                            }
                        },
                        modifier = topBarDownModifier.tvFocusRing(isTv = isTv),
                    ) {
                        Icon(
                            imageVector = if (state.folderName == null) {
                                NextIcons.MenuHub
                            } else {
                                NextIcons.Settings
                            },
                            contentDescription = stringResource(
                                id = if (state.folderName == null) R.string.more else R.string.settings,
                            ),
                        )
                    }""",
    "switch root Settings button to MenuHub",
)
mp_screen.write_text(ms_kt, encoding="utf-8")

print("✅ Videos patch overlay applied cleanly.")
PY
