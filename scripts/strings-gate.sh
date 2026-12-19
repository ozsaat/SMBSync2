#!/usr/bin/env bash
# strings-gate.sh — the S0 locale-parity gate (phase09, MISSION_V2 S0).
#
# Upstream disabled the MissingTranslation lint, so NOTHING else caught
# locale drift. This gate is the net. It checks, across EN
# (values/en_string_resource.xml) and the five translated locales
# (values-<lc>/<lc>_string_resource.xml):
#   (a) <string>/<string-array> NAME-SET parity vs EN (missing + extra)
#   (b) per-string POSITIONAL-PLACEHOLDER (%n$X, and bare %s/%d) multiset
#       parity vs EN (a missing %s is the EN-users-get-no-filename bug
#       class; an extra one is a MissingFormatArgumentException crash)
#   (c) every string VALUE shaped like an asset pointer (SMBSync2_*.md,
#       *.png) must resolve to a real file in SMBSync2/src/main/assets/
#   (d) ORPHAN names: defined-but-unreferenced strings must appear in the
#       committed allowlist (scripts/strings-orphan-allowlist.txt); the
#       count must EQUAL the allowlist — new orphans fail, deletions
#       ratchet it down (edit the allowlist in the same commit).
#   (e) COMPOSE LITERAL strings (phase38): Compose renders literal text
#       verbatim, bypassing resources and locale parity. Kotlin sources
#       (main + debug) are scanned for letter-bearing literals in the
#       user-visible UI sinks (Text("..."), text/contentDescription/
#       title/subtitle/label/placeholder/supportingText = "..."). Pure
#       punctuation/separator literals (", ", ": ") are exempt.
#
# Parsing is xml.etree.ElementTree (NOT regex over raw text — the first
# draft's regex missed the files' `</string-array >` closer (trailing
# space) and silently swallowed 22 settings names per locale into a
# neighbouring pseudo-value). ET is linear-time, immune to that class,
# and sees every name the resource compiler sees.
#
# Known limits (deliberate, documented): placeholder parity compares
# MULTISETS — a translation that swaps bare-%s order passes (positional
# %n$ reordering is legitimate); a lone unescaped '%' followed by a space
# or prose letter is not a placeholder for this gate (java.util.Formatter
# crash-class audits are future work); EN is treated as the canon, so
# EN-side drift is only visible when a locale or call site disagrees.
#
# Exit codes: 0 = green; 1 = findings (details in the report).
# The gate NEVER edits resources. Pure assertions.
#
# Called from scripts/verify.sh (strings gate). Standalone usage:
#   bash scripts/strings-gate.sh [--report-only]

set -uo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

RES="SMBSync2/src/main/res"
ASSETS="SMBSync2/src/main/assets"
LOCALES="fr it ja ru zh"
ALLOWLIST="scripts/strings-orphan-allowlist.txt"
REPORT_ONLY=0
[ "${1:-}" = "--report-only" ] && REPORT_ONLY=1

OUT="${VERIFY_OUT:-.verify}"
mkdir -p "$OUT"
REPORT="$OUT/strings-gate.log"

python3 - "$RES" "$ASSETS" "$LOCALES" "$ALLOWLIST" "$REPORT" "$REPORT_ONLY" <<'PYEOF'
import re, sys, os, glob
import xml.etree.ElementTree as ET

res, assets, locales_csv, allowlist_path, report_path, report_only = sys.argv[1:7]
report_only = int(report_only)
locales = locales_csv.split()
fail = False
lines = []

MAX_VALUE_LEN = 8192  # a committed string longer than this is a finding, not a victim of truncation

def say(msg, is_fail=False):
    global fail
    lines.append(msg)
    if is_fail: fail = True

def parse_file(path):
    """name -> value dict via ElementTree (sees exactly what aapt sees).
    Self-closing <string/> -> ''. Arrays -> values joined with \\n so
    their items participate in placeholder/pointer checks."""
    d = {}
    root = ET.parse(path).getroot()
    for el in root.iter('string'):
        name = el.get('name')
        if name is not None:
            d[name] = ''.join(el.itertext())
    for el in root.iter('string-array'):
        name = el.get('name')
        if name is not None:
            vals = [''.join(item.itertext()) for item in el]
            d[name] = '\n'.join(vals)
    return d

# --- value-length bound (ReDoS/pipeline hygiene: a giant string is a finding) ----
def check_value_lengths(tag_lc, vals):
    for n, v in vals.items():
        if len(v) > MAX_VALUE_LEN:
            say(f'FAIL value-length[{tag_lc}]: "{n}" is {len(v)} chars (bound {MAX_VALUE_LEN}) — truncate consciously or split it', True)

# --- (a) name parity ----------------------------------------------------------
en_path = f'{res}/values/en_string_resource.xml'
if not os.path.isfile(en_path):
    print(f'STRINGS GATE: FAIL\nFATAL: {en_path} missing')
    sys.exit(1)
en = parse_file(en_path)
say(f'EN defines {len(en)} string/string-array names ({en_path})')

for lc in locales:
    path = f'{res}/values-{lc}/{lc}_string_resource.xml'
    if not os.path.isfile(path):
        say(f'FAIL name-parity[{lc}]: {path} missing', True); continue
    tr = parse_file(path)
    check_value_lengths(lc, tr)
    missing = sorted(set(en) - set(tr))
    extra = sorted(set(tr) - set(en))
    for n in missing:
        say(f'FAIL name-parity[{lc}]: EN name "{n}" absent from {lc}', True)
    for n in extra:
        say(f'FAIL name-parity[{lc}]: {lc} defines "{n}" that EN does not (EN is the name canon)', True)
    if not missing and not extra:
        say(f'PASS name-parity[{lc}]: {len(tr)} names, exact set match with EN')
check_value_lengths('en', en)

# --- (b) placeholder parity ----------------------------------------------------
# Extract printf-style placeholders: %n$X (positional) and bare %X.
# %% is a literal percent, not a placeholder. Multiset compare.
PH_RE = re.compile(r'%(?:([0-9]+)\$)?([a-zA-Z])')

def placeholders(value):
    out = []
    idx = 0
    i = 0
    while i < len(value):
        c = value[i]
        if c == '%':
            if i + 1 < len(value) and value[i+1] == '%':
                i += 2; continue
            m = PH_RE.match(value, i)
            if m:
                pos = m.group(1)
                kind = m.group(2)
                if pos is None:
                    idx += 1; pos = str(idx)
                out.append(f'${pos}{kind.lower()}')
                i = m.end(); continue
        i += 1
    return sorted(out)

drift_total = 0
en_ph = {n: placeholders(v) for n, v in en.items()}
for lc in locales:
    path = f'{res}/values-{lc}/{lc}_string_resource.xml'
    if not os.path.isfile(path): continue
    vals = parse_file(path)
    for n in en:
        if n not in vals: continue  # already a name-parity FAIL
        t_ph = placeholders(vals[n])
        if t_ph != en_ph[n]:
            drift_total += 1
            say(f'FAIL placeholder-parity[{lc}]: "{n}" EN has {en_ph[n]}, {lc} has {t_ph}', True)
if drift_total == 0:
    say('PASS placeholder-parity: all locales x all names carry identical placeholder multisets')

# --- (c) asset-pointer resolution ----------------------------------------------
POINTER_RE = re.compile(r'(SMBSync2_[A-Za-z0-9_.]+?\.md|SMBSync_[A-Za-z0-9_.]+?\.png|SMBSync2_[A-Za-z0-9_.]+?\.png|[A-Za-z0-9_]+\.png)')
bad_pointers = 0
def check_pointers(tag_lc, vals):
    global bad_pointers
    for n, v in vals.items():
        for ptr in POINTER_RE.findall(v):
            target = f'{assets}/{ptr}'
            if not os.path.isfile(target):
                bad_pointers += 1
                say(f'FAIL asset-pointer[{tag_lc}]: "{n}" points at "{ptr}" — no such file in {assets}', True)
for lc in ['en'] + locales:
    path = f'{res}/values/en_string_resource.xml' if lc == 'en' else f'{res}/values-{lc}/{lc}_string_resource.xml'
    if os.path.isfile(path):
        check_pointers(lc, parse_file(path))
if bad_pointers == 0:
    say('PASS asset-pointers: every .md/.png pointer resolves to a real asset')

# --- (d) orphan allowlist ratchet ----------------------------------------------
# Referenced = R.string.X / R.array.X in Java or Kotlin, or @string/X /
# @array/X in ANY res xml including the manifest. The corpus has no getIdentifier /
# reflection / dynamic string lookups (audited phase09); if one ever
# appears, its string is a false orphan and the call site needs a gate
# exemption — consciously, in writing.
defined = set()
for f in glob.glob(f'{res}/values/*.xml') + glob.glob(f'{res}/values-*/*.xml'):
    try:
        defined |= set(parse_file(f).keys())
    except ET.ParseError as e:
        say(f'FAIL orphan-scan: {f} is not parseable XML ({e})', True)

refs = set()
# phase13-review fix: the scan must see Kotlin sources too — .kt files live
# under src/main/java by decision (same pin as the format/ktlint gates), and
# a .java-only glob was a silent-skip hole: a .kt R.string.* call site was
# invisible, corrupting the ratchet both ways (a converted file dropping a
# Java reference mints a fake orphan; gaining one hides a real orphan).
# phase35: src/debug joins the glob (the @Preview wrapper lives there);
# src/test/androidTest stay OUT by design — test code may reference
# string names without asserting locale parity of the app surface.
srcs = ['SMBSync2/src/main/java', 'SMBSync2/src/debug/java']
for f in [p for root in srcs for p in
          (glob.glob(f'{root}/**/*.java', recursive=True)
           + glob.glob(f'{root}/**/*.kt', recursive=True))]:
    for m in re.finditer(r'\bR\.(?:string|array)\.([A-Za-z0-9_]+)', open(f, encoding='utf-8', errors='replace').read()):
        refs.add(m.group(1))
for f in glob.glob(f'{res}/**/*.xml', recursive=True) + ['SMBSync2/src/main/AndroidManifest.xml']:
    for m in re.finditer(r'@(?:string|array)/([A-Za-z0-9_]+)', open(f, encoding='utf-8', errors='replace').read()):
        refs.add(m.group(1))

orphans = sorted(defined - refs)
allow = set()
if os.path.isfile(allowlist_path):
    for l in open(allowlist_path, encoding='utf-8').read().splitlines():
        l = l.strip()
        if l and not l.startswith('#'):
            allow.add(l)
else:
    say(f'FAIL orphan-allowlist: {allowlist_path} missing — create it with the current orphan set (the gate proves the count)', True)

new_orphans = sorted(set(orphans) - allow)
resurrected = sorted(allow - set(orphans))
for n in new_orphans:
    say(f'FAIL orphan-ratchet: "{n}" is now defined-but-unreferenced — add to {allowlist_path} in the same commit or delete the string from all 6 locales', True)
for n in resurrected:
    say(f'FAIL orphan-ratchet: allowlisted "{n}" is no longer an orphan (referenced again or deleted) — remove it from {allowlist_path} in the same commit', True)
say(f'INFO orphans: {len(orphans)} defined-but-unreferenced names, allowlist has {len(allow)} entries'
    + ('' if not (new_orphans or resurrected) else ' (MISMATCH)'))
if not new_orphans and not resurrected:
    say(f'PASS orphan-ratchet: orphan set == allowlist ({len(orphans)} names)')

# --- (e) Compose literal-string check ------------------------------------------
# phase38: literals passed to Compose UI sinks are user-visible text that
# never reaches the resource tables, so name/placeholder parity cannot see
# them. Scan Kotlin sources for literal sinks; letter-bearing values fail
# (pure punctuation/space separators like ",  " are layout glue).
literal_sinks = re.compile(
    r'(?:\bText\s*\(\s*|(?:text|contentDescription|title|subtitle|label|placeholder|supportingText)\s*=\s*)"((?:[^"\\\n]|\\.)*)"'
)
def strip_kotlin_comments(src):
    # preserve newlines so finding line numbers stay true
    src = re.sub(r'/\*.*?\*/', lambda m: '\n' * m.group(0).count('\n'), src, flags=re.S)
    return re.sub(r'//[^\n]*', '', src)
literal_hits = 0
for root in srcs:
    for f in (glob.glob(f'{root}/**/*.kt', recursive=True)):
        raw = open(f, encoding='utf-8', errors='replace').read()
        clean = strip_kotlin_comments(raw)
        for lineno, line in enumerate(clean.splitlines(), 1):
            for m in literal_sinks.finditer(line):
                val = m.group(1)
                if re.search(r'[A-Za-z]', val):
                    literal_hits += 1
                    say(f'FAIL compose-literal: {f}:{lineno} hardcodes "{val}" in a Compose UI sink — use a string resource', True)
if literal_hits == 0:
    say('PASS compose-literals: no hardcoded letter-bearing strings in Compose UI sinks')

# --- emit ------------------------------------------------------------------------
verdict = 'FAIL' if fail else 'PASS'
header = f'STRINGS GATE: {verdict}'
if report_only:
    print('\n'.join(lines))
else:
    open(report_path, 'w', encoding='utf-8').write(header + '\n' + '\n'.join(lines) + '\n')
    print(header)
    print('\n'.join(lines))
sys.exit(1 if fail else 0)
PYEOF
