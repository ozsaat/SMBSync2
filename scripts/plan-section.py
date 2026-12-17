#!/usr/bin/env python3
"""Extract one phase/section from a mission plan instead of reading it whole.

Usage: plan-section.py HEADING_SUBSTRING [PLAN_PATH]

Prints ONLY the `### <heading-substring>...` section to stdout, ending
before the next `###` heading. Default plan:
`.opencode/plans/v3/MISSION_V3.md`; pass the v2 plan path explicitly for
historical context (MISSION_V2.md is the 55KB historical record —
extract from it, never read it whole).

Examples:
  plan-section.py phase34
  plan-section.py phase26 .opencode/plans/v2/MISSION_V2.md
  plan-section.py "Hard stops"

Section headings only (`###`); for top-level (`##`) sections pass
`--h2` first.
"""

import re
import sys


def extract(plan_text: str, needle: str, level: str = "###") -> str:
    pattern = rf"^{level} .*{re.escape(needle)}.*?(?=^{level} |\Z)"
    match = re.search(pattern, plan_text, re.M | re.S)
    return match.group(0).rstrip() + "\n" if match else ""


def main() -> int:
    args = [a for a in sys.argv[1:] if a != "--h2"]
    level = "##" if "--h2" in sys.argv else "###"
    if not args:
        sys.stderr.write(__doc__ or "")
        return 2
    needle, *rest = args
    plan = rest[0] if rest else ".opencode/plans/v3/MISSION_V3.md"
    try:
        text = open(plan, encoding="utf-8").read()
    except OSError as err:
        print(f"cannot read {plan}: {err}", file=sys.stderr)
        return 1
    section = extract(text, needle, level)
    if not section:
        print(f"no '{level}' section matching '{needle}' in {plan}", file=sys.stderr)
        return 1
    sys.stdout.write(section)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
