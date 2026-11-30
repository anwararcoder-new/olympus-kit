#!/usr/bin/env -S python3 -I
"""Summarize Olympus agent runs and check the 256K roads.

    python3 -I scripts/runs_summary.py <dir> [--all]

<dir> may contain runs-list.json (shipd runs list --json), runs-index.tsv, and/or agent-runs/<run>/ folders with
eval-result.json and junit-new.xml. Only `current` (non-stale) runs count unless --all.
Prints one row per run, the failing new tests per run, test families (tests failed by many runs), and the road verdict.
"""
import collections
import csv
import glob
import json
import os
import sys
import xml.etree.ElementTree as ET

BAR = 256_000
root = sys.argv[1]
show_all = "--all" in sys.argv
runs = {}


def num(v):
    try:
        return int(str(v).replace(",", ""))
    except (TypeError, ValueError):
        return None


for p in glob.glob(os.path.join(root, "**", "runs-index.tsv"), recursive=True):
    for r in csv.DictReader(open(p, encoding="utf-8"), delimiter="\t"):
        runs[r["run"]] = dict(id=r["run"], agent=r.get("agent"), status=r.get("status"), verdict=r.get("verdict"),
                              seq=num(r.get("sequence_length")), compacted=str(r.get("compacted")).lower() in ("true", "1", "yes"),
                              state=r.get("state"), reeval=r.get("re_eval_round"))
for p in glob.glob(os.path.join(root, "**", "runs-list.json"), recursive=True):
    data = json.load(open(p, encoding="utf-8"))
    rows = data if isinstance(data, list) else data.get("runs") or data.get("items") or []
    for r in rows:
        rid = r.get("id") or r.get("_id") or r.get("runId")
        if not rid:
            continue
        e = runs.setdefault(rid, dict(id=rid))
        e.setdefault("agent", r.get("agentCodename") or r.get("agent") or r.get("codename"))
        e.setdefault("verdict", r.get("verdict") or (r.get("evaluation") or {}).get("verdict"))
        e.setdefault("status", r.get("status"))
        e.setdefault("seq", num(r.get("sequenceLength") or r.get("sequence_length")))
        e.setdefault("compacted", bool(r.get("compacted")))
        if "state" not in e or e["state"] is None:
            e["state"] = "stale" if r.get("stale") else "current"
for evp in glob.glob(os.path.join(root, "**", "eval-result.json"), recursive=True):
    folder = os.path.dirname(evp)
    rid = os.path.basename(folder)
    e = runs.setdefault(rid, dict(id=rid, state="current"))
    try:
        ev = json.load(open(evp, encoding="utf-8"))
    except Exception:
        continue
    e["summary"] = ev.get("summary", "")
    det = ev.get("details") or {}
    import re as _re
    m = _re.search(r"(PASS|FAIL)_[A-Z_]+", rid)
    if not e.get("verdict"):
        e["verdict"] = m.group(0).rstrip("_") if m else det.get("kind")
    e["category"] = det.get("primary_category")
    tr = ev.get("test_results") or {}
    e["passed_all"] = tr.get("new_tests_passed") and tr.get("baseline_passed")
    if not e.get("agent"):
        e["agent"] = "Orion" if "orion" in rid.lower() else ("Vega" if "vega" in rid.lower() else "?")
for jp in glob.glob(os.path.join(root, "**", "junit-new.xml"), recursive=True):
    rid = os.path.basename(os.path.dirname(jp))
    e = runs.setdefault(rid, dict(id=rid, state="current"))
    try:
        cases = list(ET.parse(jp).getroot().iter("testcase"))
    except ET.ParseError:
        continue
    e["new_total"] = len(cases)
    e["failed_tests"] = [c.get("name") for c in cases if c.find("failure") is not None or c.find("error") is not None]

sel = [r for r in runs.values() if show_all or (r.get("state") or "current") == "current"]
sel.sort(key=lambda r: (str(r.get("agent")), r.get("seq") or 0))


def solved(r):
    v = str(r.get("verdict") or "").upper()
    if v.startswith("PASS"):
        return True
    if r.get("passed_all") and not v.startswith("FAIL"):
        return True
    return False


print(f"{'agent':6} {'verdict':32} {'seq':>10} cmp  fails  run")
for r in sel:
    f = r.get("failed_tests")
    ft = f"{len(f)}/{r.get('new_total')}" if f is not None else "-"
    print(f"{str(r.get('agent')):6} {str(r.get('verdict'))[:32]:32} {(format(r['seq'], ',') if r.get('seq') is not None else '?'):>10} {'Y' if r.get('compacted') else ' '}    {ft:6} {r['id']}")

fam = collections.Counter(t for r in sel for t in (r.get("failed_tests") or []))
failing_runs = [r for r in sel if r.get("failed_tests")]
if fam:
    print("\nfailing new tests across runs (test: number of runs):")
    for t, n in fam.most_common(25):
        wall = "  <- every failing run: WALL? state it or drop it" if n == len(failing_runs) and n >= 3 else ""
        print(f"  {n:>2}  {t}{wall}")

orion = [r for r in sel if str(r.get("agent")).lower().startswith("orion")]
vega = [r for r in sel if str(r.get("agent")).lower().startswith("vega")]
o_solves = [r for r in orion if solved(r)]
v_solves = [r for r in vega if solved(r)]
print(f"\nOrion runs={len(orion)} solves={len(o_solves)}   Vega runs={len(vega)} solves={len(v_solves)}")
issues = []
if len(orion) < 4 or len(vega) < 4:
    issues.append(f"need >= 4 completed runs each (Orion {len(orion)}, Vega {len(vega)})")
if orion and len(o_solves) / len(orion) > 0.25:
    issues.append(f"Orion solves {len(o_solves)}/{len(orion)} > 25%: too easy")
if not o_solves and not v_solves:
    issues.append("nobody solved: check fairness (walls, undocumented requirements, env) before hardening anything")
unknown = [r for r in sel if r.get("seq") is None]
if unknown:
    print(f"NOTE {len(unknown)} runs have no sequence length here; add runs-list.json (shipd runs list <ID> --json) to judge the 256K row")
short_solves = [r for r in o_solves if r.get("seq") is not None and r["seq"] < BAR]
if short_solves:
    issues.append("Orion solve(s) under 256K: " + ", ".join(f"{r['id']}={r.get('seq')}" for r in short_solves) + " (worse than no solve)")
if not o_solves and orion:
    known = [r["seq"] for r in orion if r.get("seq") is not None]
    shortest = min(known) if known else None
    if shortest is not None and shortest < BAR:
        issues.append(f"no Orion solve and shortest Orion run {shortest:,} < 256K (Road W blocked)")
road = "S (one long Orion solve)" if len(o_solves) == 1 and not short_solves else (
    "W (Vega solve, all Orion long)" if not o_solves and v_solves else "none yet")
print("road:", road)
for i in issues:
    print("ISSUE", i)
if not issues and unknown:
    print("No blocking issue found, but the 256K row cannot be judged without sequence lengths.")
elif not issues:
    print("Run criteria look satisfied. Next: probe every passing run against every sentence, then Trial QA.")
unfair = [r for r in sel if "UNDOCUMENTED" in str(r.get("verdict")).upper() or "FALSE_PASS" in str(r.get("verdict")).upper()]
for r in unfair:
    print(f"UNFAIR/FALSE-PASS signal: {r['id']} {r.get('verdict')} :: {str(r.get('summary', ''))[:300]}")
