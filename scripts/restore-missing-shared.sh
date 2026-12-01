#!/usr/bin/env bash
set -euo pipefail

# Restores upstream Metrolist :shared module and exact settings.gradle.kts if missing
# (for example, when repository upload was truncated) and applies VANSYC 3.0's :shared overlay
# and complete user-facing branding cleanup across all localized string catalogs.

UPSTREAM_REPO="https://github.com/MetrolistGroup/Metrolist.git"

if [ ! -f "shared/build.gradle.kts" ]; then
    echo ">>> Modul :shared tidak ditemukan. Mengambil branch utama upstream Metrolist..."
    TMP_DIR="$(mktemp -d)"
    trap 'rm -rf "$TMP_DIR"' EXIT

    git clone --depth 1 "$UPSTREAM_REPO" "$TMP_DIR/upstream"

    rm -rf shared
    cp -a "$TMP_DIR/upstream/shared" ./shared

    if [ -f "$TMP_DIR/upstream/settings.gradle.kts" ]; then
        cp -f "$TMP_DIR/upstream/settings.gradle.kts" ./settings.gradle.kts
        python3 - <<'PYEOF'
from pathlib import Path
p = Path("settings.gradle.kts")
txt = p.read_text(encoding="utf-8")
txt = txt.replace('rootProject.name = "Metrolist"', 'rootProject.name = "VANSYC"')
p.write_text(txt, encoding="utf-8")
PYEOF
    fi
fi

# 1. Always install latest VansycTheme.kt into :shared
THEME_TARGET="shared/src/commonMain/kotlin/com/metrolist/shared/ui/theme/VansycTheme.kt"
if [ -d "shared/src/commonMain/kotlin/com/metrolist/shared/ui/theme" ]; then
    echo ">>> Memasang VansycTheme.kt terbaru ke :shared..."
    cp -f scripts/vansyc-shared-overlay/VansycTheme.kt "$THEME_TARGET"
fi

# 2. Ensure Screen.Posterr exists in Screen.kt
SCREEN_FILE="shared/src/commonMain/kotlin/com/metrolist/shared/ui/navigation/Screen.kt"
if [ -f "$SCREEN_FILE" ]; then
    python3 - "$SCREEN_FILE" <<'PYEOF'
import re, sys
from pathlib import Path

path = Path(sys.argv[1])
text = path.read_text(encoding="utf-8")

if "class Posterr" not in text and "object Posterr" not in text:
    is_sealed_class = bool(re.search(r"\bsealed\s+class\s+Screen\b", text))
    super_clause = "Screen()" if is_sealed_class else "Screen"
    snippet = (
        "\n    @Serializable\n"
        "    data class Posterr(\n"
        "        val playlistId: String? = null,\n"
        "        val seedSongIds: List<String> = emptyList(),\n"
        f"    ) : {super_clause}\n"
    )
    m = re.search(r"\bsealed\s+(?:interface|class)\s+Screen\b[^{]*\{", text)
    if m:
        depth = 0
        insert_pos = -1
        for idx in range(m.end() - 1, len(text)):
            ch = text[idx]
            if ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
                if depth == 0:
                    insert_pos = idx
                    break
        if insert_pos != -1:
            text = text[:insert_pos] + snippet + text[insert_pos:]
            path.write_text(text, encoding="utf-8")
            print(">>> Berhasil menambahkan Screen.Posterr ke Screen.kt")
        else:
            print("WARNING: Tidak dapat menemukan kurung tutup Screen.kt", file=sys.stderr)
    else:
        print("WARNING: Deklarasi sealed Screen tidak ditemukan di Screen.kt", file=sys.stderr)
else:
    print(">>> Screen.Posterr sudah ada di Screen.kt")

nav_dir = path.parent
for kt_file in nav_dir.glob("*.kt"):
    content = kt_file.read_text(encoding="utf-8")
    if "Screen.Storage" in content and "subclass(" in content and "Screen.Posterr" not in content:
        updated = re.sub(
            r"(subclass\(Screen\.Storage::class(?:,\s*Screen\.Storage\.serializer\(\))?\))",
            lambda m: m.group(1) + "\n" + (" " * 16) + m.group(1).replace("Screen.Storage", "Screen.Posterr"),
            content,
            count=1,
        )
        if updated != content:
            kt_file.write_text(updated, encoding="utf-8")
            print(f">>> Menambahkan Screen.Posterr ke SerializersModule di {kt_file.name}")
PYEOF
fi

# 3. Merge VANSYC string keys into base values/strings.xml AND scrub user-facing Metrolist branding
#    across ALL localized values*/strings.xml catalogs (preserving GPL/license/URL attribution).
RES_DIR="shared/src/commonMain/composeResources"
STRINGS_FILE="$RES_DIR/values/strings.xml"
OVERLAY_STRINGS="scripts/vansyc-shared-overlay/vansyc_strings.xml"
if [ -f "$STRINGS_FILE" ] && [ -f "$OVERLAY_STRINGS" ]; then
    python3 - "$RES_DIR" "$OVERLAY_STRINGS" <<'PYEOF'
import re, sys
import xml.etree.ElementTree as ET
from pathlib import Path

res_dir = Path(sys.argv[1])
overlay_path = Path(sys.argv[2])
base_path = res_dir / "values" / "strings.xml"

# 3a. Merge missing VANSYC keys into base English strings.xml
base_text = base_path.read_text(encoding="utf-8")
base_root = ET.fromstring(base_text)
existing_keys = {el.attrib.get("name") for el in base_root.findall("string")}

overlay_root = ET.parse(overlay_path).getroot()
to_add = []
for el in overlay_root.findall("string"):
    name = el.attrib.get("name")
    if name and name not in existing_keys:
        val = (el.text or "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        to_add.append(f'    <string name="{name}">{val}</string>')

if to_add:
    idx = base_text.rfind("</resources>")
    if idx != -1:
        merged = base_text[:idx] + "\n    <!-- VANSYC Overlay Strings -->\n" + "\n".join(to_add) + "\n" + base_text[idx:]
        base_path.write_text(merged, encoding="utf-8")
        print(f">>> Menambahkan {len(to_add)} string VANSYC ke {base_path}")

# 3b. Rebrand user-facing Metrolist strings to VANSYC across ALL values*/strings.xml
EXACT_OVERRIDES = {
    "app_name": "VANSYC",
    "side_menu_welcome": "WELCOME TO VANSYC",
    "welcome_to_metrolist": "WELCOME TO VANSYC",
    "about_metrolist": "ABOUT VANSYC",
    "settings_about": "ABOUT VANSYC",
    "about": "ABOUT VANSYC",
}

PRESERVE_KEY_SUBSTRINGS = ("license", "gpl", "copyright", "github", "source_code", "contributors", "acknowledg")

def replace_user_facing_brand(key: str, text: str) -> str:
    if key in EXACT_OVERRIDES:
        return EXACT_OVERRIDES[key]
    lower_key = key.lower()
    if any(p in lower_key for p in PRESERVE_KEY_SUBSTRINGS):
        return text
    if "http://" in text or "https://" in text or "github.com" in text or "GPL" in text:
        return text
    # Replace standalone Metrolist brand text while preserving placeholders
    updated = re.sub(r"\bMetrolist\b", "VANSYC", text)
    updated = re.sub(r"\bMETROLIST\b", "VANSYC", updated)
    return updated

string_tag_re = re.compile(r'(<string\s+name="([^"]+)"[^>]*>)(.*?)(</string>)', re.DOTALL)
touched_files = 0
for strings_xml in sorted(res_dir.glob("values*/strings.xml")):
    original = strings_xml.read_text(encoding="utf-8")
    def _sub(match):
        open_tag, key, body, close_tag = match.groups()
        new_body = replace_user_facing_brand(key, body)
        return f"{open_tag}{new_body}{close_tag}"
    rebranded = string_tag_re.sub(_sub, original)
    if rebranded != original:
        # Validate XML before writing so we never break resource compilation
        ET.fromstring(rebranded)
        strings_xml.write_text(rebranded, encoding="utf-8")
        touched_files += 1

print(f">>> Branding VANSYC 3.0 diterapkan ke {touched_files} katalog strings.xml di :shared.")
PYEOF
fi

echo ">>> Modul :shared dan overlay VANSYC 3.0 siap untuk build."
