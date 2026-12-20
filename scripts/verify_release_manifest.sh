#!/usr/bin/env bash
set -euo pipefail

# Post-R8 release APK manifest verifier for health ++ (E01-REQ-01, E01-REQ-02, E01-REQ-04, E01-REQ-15).
# Checks merged manifest via apkanalyzer (preferred) or aapt2 fallback.

APK_PATH="${1:-}"
if [[ -z "${APK_PATH}" ]]; then
  if [[ -f "app/build/outputs/apk/release/app-release.apk" ]]; then
    APK_PATH="app/build/outputs/apk/release/app-release.apk"
  elif [[ -f "app/build/outputs/apk/release/app-release-unsigned.apk" ]]; then
    APK_PATH="app/build/outputs/apk/release/app-release-unsigned.apk"
  else
    echo "ERROR: No release APK path provided and none found under app/build/outputs/apk/release/." >&2
    exit 1
  fi
fi

if [[ ! -f "${APK_PATH}" ]]; then
  echo "ERROR: APK file not found: ${APK_PATH}" >&2
  exit 1
fi

SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"

find_tool() {
  local name="$1"
  if command -v "${name}" >/dev/null 2>&1; then
    command -v "${name}"
    return 0
  fi
  if [[ -n "${SDK_ROOT}" && -d "${SDK_ROOT}" ]]; then
    local found=""
    if [[ "${name}" == "apkanalyzer" ]]; then
      found="$(find "${SDK_ROOT}/cmdline-tools" -type f -name apkanalyzer 2>/dev/null | sort -V | tail -n1 || true)"
    elif [[ "${name}" == "aapt2" ]]; then
      found="$(find "${SDK_ROOT}/build-tools" -type f -name aapt2 2>/dev/null | sort -V | tail -n1 || true)"
    fi
    if [[ -n "${found}" && -x "${found}" ]]; then
      echo "${found}"
      return 0
    fi
  fi
  return 1
}

MANIFEST_DUMP=""
MODE=""

if APKANALYZER="$(find_tool apkanalyzer)"; then
  MODE="apkanalyzer"
  MANIFEST_DUMP="$("${APKANALYZER}" manifest print "${APK_PATH}")"
elif AAPT2="$(find_tool aapt2)"; then
  MODE="aapt2"
  MANIFEST_DUMP="$("${AAPT2}" dump xmltree "${APK_PATH}" --file AndroidManifest.xml)"
else
  echo "ERROR: Neither apkanalyzer nor aapt2 found in PATH or ANDROID_HOME/ANDROID_SDK_ROOT." >&2
  exit 1
fi

echo "Verifying merged release manifest (${MODE}): ${APK_PATH}"

FAILURES=0

fail() {
  echo "FAIL: $1" >&2
  FAILURES=$((FAILURES + 1))
}

MANIFEST_FILE="$(mktemp)"
trap 'rm -f "${MANIFEST_FILE}"' EXIT
printf '%s\n' "${MANIFEST_DUMP}" > "${MANIFEST_FILE}"

# 1. Zero forbidden network/wifi permissions or features (INV-1, E01-REQ-01)
for forbidden in \
  "android.permission.INTERNET" \
  "android.permission.ACCESS_NETWORK_STATE" \
  "android.permission.ACCESS_WIFI_STATE" \
  "android.hardware.wifi"; do
  if grep -qF "\"${forbidden}\"" "${MANIFEST_FILE}"; then
    fail "Forbidden declaration found in merged manifest: ${forbidden}"
  fi
done

# 2. Strict Health Connect read-only enforcement (INV-2, E01-REQ-02)
HC_PERMS="$(grep -oE 'android\.permission\.health\.[A-Z0-9_]+' "${MANIFEST_FILE}" | sort -u || true)"
if [[ -z "${HC_PERMS}" ]]; then
  fail "No android.permission.health.* permissions found in merged manifest."
else
  while IFS= read -r perm; do
    [[ -z "${perm}" ]] && continue
    if [[ "${perm}" != android.permission.health.READ_* ]]; then
      fail "Non-READ Health Connect permission found: ${perm}"
    fi
    if [[ "${perm}" == android.permission.health.WRITE_* ]]; then
      fail "Forbidden WRITE Health Connect permission found: ${perm}"
    fi
    if [[ "${perm}" == android.permission.health.READ_MEDICAL_DATA_* ]]; then
      fail "Medical/FHIR permission must stay deferred to E09: ${perm}"
    fi
  done <<< "${HC_PERMS}"
fi

# 3. Backup must stay disabled (E01-REQ-06)
if [[ "${MODE}" == "apkanalyzer" ]]; then
  if grep -qE 'android:allowBackup="true"' "${MANIFEST_FILE}"; then
    fail "android:allowBackup must be false in merged manifest."
  fi
  if ! grep -qE 'android:allowBackup="false"' "${MANIFEST_FILE}"; then
    fail "android:allowBackup=\"false\" missing from merged manifest."
  fi
else
  if grep -qE 'android:allowBackup\([^)]*\)=(\(type 0x12\)0xffffffff|true)' "${MANIFEST_FILE}"; then
    fail "android:allowBackup must be false in merged manifest."
  fi
  if ! grep -qE 'android:allowBackup\([^)]*\)=(\(type 0x12\)0x0|false)' "${MANIFEST_FILE}"; then
    fail "android:allowBackup=false missing from merged manifest."
  fi
fi

# 4. Structured verification of Health Connect rationale activity & Android 14+ alias (E01-REQ-04, E01-REQ-15)
if ! python3 - "${MODE}" "${MANIFEST_FILE}" >&2 <<'PYEOF'
import re
import sys
import xml.etree.ElementTree as ET

mode = sys.argv[1]
with open(sys.argv[2], "r", encoding="utf-8") as fh:
    raw = fh.read()
NS_A = "{http://schemas.android.com/apk/res/android}"

def normalize_name(name, pkg):
    if not name:
        return ""
    if name.startswith(".") and pkg:
        return pkg + name
    if "." not in name and pkg:
        return f"{pkg}.{name}"
    return name

def is_true(val):
    if val is None:
        return False
    v = val.strip().lower()
    return v in ("true", "0xffffffff", "(type 0x12)0xffffffff")

def parse_apkanalyzer(text):
    root = ET.fromstring(text)
    pkg = root.attrib.get("package", "")
    app = root.find("application")
    if app is None:
        return pkg, [], []
    activities = []
    aliases = []
    for tag, target in (("activity", activities), ("activity-alias", aliases)):
        for el in app.findall(tag):
            filters = []
            for f in el.findall("intent-filter"):
                actions = {a.attrib.get(f"{NS_A}name", "") for a in f.findall("action")}
                categories = {c.attrib.get(f"{NS_A}name", "") for c in f.findall("category")}
                filters.append((actions, categories))
            target.append({
                "name": normalize_name(el.attrib.get(f"{NS_A}name", ""), pkg),
                "exported": is_true(el.attrib.get(f"{NS_A}exported")),
                "permission": el.attrib.get(f"{NS_A}permission", ""),
                "targetActivity": normalize_name(el.attrib.get(f"{NS_A}targetActivity", ""), pkg),
                "filters": filters,
            })
    return pkg, activities, aliases

def parse_aapt2_attr_value(val):
    raw_m = re.search(r'\(Raw:\s*"([^"]*)"\)', val)
    if raw_m:
        return raw_m.group(1)
    q_m = re.match(r'^"([^"]*)"', val.strip())
    if q_m:
        return q_m.group(1)
    return val.strip()

def parse_aapt2(text):
    root = {"tag": "__root__", "attrs": {}, "children": []}
    stack = [(-1, root)]
    for line in text.splitlines():
        if not line.strip():
            continue
        indent = len(line) - len(line.lstrip(" "))
        stripped = line.strip()
        if stripped.startswith("E: "):
            tag = stripped[3:].split(" ", 1)[0]
            node = {"tag": tag, "attrs": {}, "children": []}
            while stack and stack[-1][0] >= indent:
                stack.pop()
            stack[-1][1]["children"].append(node)
            stack.append((indent, node))
        elif stripped.startswith("A: ") and len(stack) > 1:
            body = stripped[3:]
            if "=" not in body:
                continue
            key_part, val_part = body.split("=", 1)
            key = key_part.split("(", 1)[0].strip()
            if ":" in key:
                key = key.rsplit(":", 1)[1]
            stack[-1][1]["attrs"][key] = parse_aapt2_attr_value(val_part)

    manifest = next((c for c in root["children"] if c["tag"] == "manifest"), None)
    if manifest is None:
        return "", [], []
    pkg = manifest["attrs"].get("package", "")
    app = next((c for c in manifest["children"] if c["tag"] == "application"), None)
    if app is None:
        return pkg, [], []
    activities = []
    aliases = []
    for tag, target in (("activity", activities), ("activity-alias", aliases)):
        for el in app["children"]:
            if el["tag"] != tag:
                continue
            filters = []
            for f in el["children"]:
                if f["tag"] != "intent-filter":
                    continue
                actions = {c["attrs"].get("name", "") for c in f["children"] if c["tag"] == "action"}
                categories = {c["attrs"].get("name", "") for c in f["children"] if c["tag"] == "category"}
                filters.append((actions, categories))
            target.append({
                "name": normalize_name(el["attrs"].get("name", ""), pkg),
                "exported": is_true(el["attrs"].get("exported")),
                "permission": el["attrs"].get("permission", ""),
                "targetActivity": normalize_name(el["attrs"].get("targetActivity", ""), pkg),
                "filters": filters,
            })
    return pkg, activities, aliases

try:
    pkg, activities, aliases = parse_apkanalyzer(raw) if mode == "apkanalyzer" else parse_aapt2(raw)
except Exception as exc:
    print(f"FAIL: Could not parse merged manifest ({mode}): {exc}")
    sys.exit(1)

expected_rationale = normalize_name(".PermissionsRationaleActivity", pkg)
expected_alias = normalize_name(".ViewPermissionUsageActivity", pkg)

errs = []
rationale = next((a for a in activities if a["name"] == expected_rationale), None)
if rationale is None:
    errs.append(f"Missing activity {expected_rationale or 'PermissionsRationaleActivity'}")
else:
    if not rationale["exported"]:
        errs.append("PermissionsRationaleActivity must have android:exported=\"true\"")
    if not any("androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" in acts for acts, _ in rationale["filters"]):
        errs.append("PermissionsRationaleActivity missing intent-filter action androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE")

alias = next((a for a in aliases if a["name"] == expected_alias), None)
if alias is None:
    errs.append(f"Missing activity-alias {expected_alias or 'ViewPermissionUsageActivity'}")
else:
    if not alias["exported"]:
        errs.append("ViewPermissionUsageActivity alias must have android:exported=\"true\"")
    if alias["targetActivity"] != expected_rationale:
        errs.append(f"ViewPermissionUsageActivity targetActivity must be {expected_rationale}, got {alias['targetActivity']!r}")
    if alias["permission"] != "android.permission.START_VIEW_PERMISSION_USAGE":
        errs.append("ViewPermissionUsageActivity missing android:permission=\"android.permission.START_VIEW_PERMISSION_USAGE\"")
    if not any(
        "android.intent.action.VIEW_PERMISSION_USAGE" in acts
        and "android.intent.category.HEALTH_PERMISSIONS" in cats
        for acts, cats in alias["filters"]
    ):
        errs.append("ViewPermissionUsageActivity missing intent-filter with VIEW_PERMISSION_USAGE and HEALTH_PERMISSIONS")

if errs:
    for e in errs:
        print(f"FAIL: {e}")
    sys.exit(1)
PYEOF
then
  FAILURES=$((FAILURES + 1))
fi

if [[ "${FAILURES}" -gt 0 ]]; then
  echo "Manifest verification failed with ${FAILURES} error(s)." >&2
  exit 1
fi

HC_COUNT="$(grep -c . <<< "${HC_PERMS}" || true)"
echo "PASS: Release manifest verified (0 network/wifi, ${HC_COUNT} READ_* HC permissions, rationale + alias present, allowBackup=false)."
