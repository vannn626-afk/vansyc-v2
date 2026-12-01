#!/usr/bin/env bash
set -euo pipefail

# Restores upstream Metrolist :shared module and exact settings.gradle.kts if missing
# (for example, when repository upload was truncated) and applies VANSYC's :shared overlay.

UPSTREAM_REPO="https://github.com/MetrolistGroup/Metrolist.git"
APP_VERSION="$(grep -E '^appVersion=' gradle.properties 2>/dev/null | head -n 1 | cut -d'=' -f2 | tr -d '[:space:]' || true)"

if [ ! -f "shared/build.gradle.kts" ]; then
    echo ">>> Modul :shared tidak ditemukan. Mengambil basis upstream Metrolist (${APP_VERSION:-main})..."
    TMP_DIR="$(mktemp -d)"
    trap 'rm -rf "$TMP_DIR"' EXIT

    if [ -n "$APP_VERSION" ] && git clone --depth 1 --branch "v${APP_VERSION}" "$UPSTREAM_REPO" "$TMP_DIR/upstream" 2>/dev/null; then
        echo ">>> Berhasil mengambil tag upstream v${APP_VERSION}"
    else
        echo ">>> Tag v${APP_VERSION:-none} tidak ditemukan, mengambil branch default upstream..."
        git clone --depth 1 "$UPSTREAM_REPO" "$TMP_DIR/upstream"
    fi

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

# 1. Install VansycTheme.kt into :shared if missing
THEME_TARGET="shared/src/commonMain/kotlin/com/metrolist/shared/ui/theme/VansycTheme.kt"
if [ -d "shared/src/commonMain/kotlin/com/metrolist/shared/ui/theme" ] && [ ! -f "$THEME_TARGET" ]; then
    echo ">>> Memasang VansycTheme.kt ke :shared..."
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
    # Find the sealed interface/class Screen block and insert before its closing brace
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

# Also register Screen.Posterr in any SerializersModule that lists Screen.Storage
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

# 3. Merge VANSYC string keys into shared/src/commonMain/composeResources/values/strings.xml
STRINGS_FILE="shared/src/commonMain/composeResources/values/strings.xml"
OVERLAY_STRINGS="scripts/vansyc-shared-overlay/vansyc_strings.xml"
if [ -f "$STRINGS_FILE" ] && [ -f "$OVERLAY_STRINGS" ]; then
    python3 - "$STRINGS_FILE" "$OVERLAY_STRINGS" <<'PYEOF'
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

base_path = Path(sys.argv[1])
overlay_path = Path(sys.argv[2])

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
else:
    print(">>> Semua string VANSYC sudah ada di strings.xml")
PYEOF
fi

echo ">>> Modul :shared dan overlay VANSYC siap untuk build."
