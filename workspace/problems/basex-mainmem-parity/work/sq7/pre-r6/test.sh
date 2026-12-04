#!/usr/bin/env bash
# Runs the basex-core tests for storage, indexes, full-text, updates, commands and the db/ft modules
# (base), or the tests for main-memory databases (new), and writes one JUnit report.
#
#   ./test.sh --output_path <junit.xml> {base|new}
#
# base: random access files, data, indexes, builders, full-text queries, index queries, updates,
#       CommandTest, XMLCommandTest, DbModuleTest, FtModuleTest
#       (StoppableInputStreamTest is left out: it depends on wall-clock delays over HTTP;
#        the server variants of the command and module tests are left out: they bind fixed ports)
# new:  MainMemDatabaseef072fTest, with a small segment threshold so that full-text index updates
#       write and merge segments, and with a private temporary directory, so that only files of
#       the test JVM are seen; a test only counts as passed if it has run to its end
set -uo pipefail

usage() { echo "usage: $0 --output_path <junit.xml> {base|new}" >&2; exit 2; }

OUTPUT_PATH=""
MODE=""
while [ $# -gt 0 ]; do
  case "$1" in
    --output_path | --output-path)
      [ $# -ge 2 ] || usage
      [ -z "$OUTPUT_PATH" ] || [ "$OUTPUT_PATH" = "$2" ] || usage
      OUTPUT_PATH="$2"; shift 2 ;;
    --output_path=* | --output-path=*)
      OUTPUT_PATH="${1#*=}"; shift ;;
    base | new)
      [ -z "$MODE" ] || [ "$MODE" = "$1" ] || usage
      MODE="$1"; shift ;;
    *) usage ;;
  esac
done
[ -n "$OUTPUT_PATH" ] && [ -n "$MODE" ] || usage
case "$OUTPUT_PATH" in /*) ;; *) OUTPUT_PATH="$PWD/$OUTPUT_PATH" ;; esac
if [ -d "$OUTPUT_PATH" ] || [ -L "$OUTPUT_PATH" ]; then echo "output path must be a regular file" >&2; exit 2; fi
mkdir -p "$(dirname "$OUTPUT_PATH")" || exit 2
rm -f "$OUTPUT_PATH"

cd "$(dirname "${BASH_SOURCE[0]}")" || exit 2
ROOT="$PWD"
export TZ=UTC LANG=C.UTF-8 LC_ALL=C.UTF-8

SCRATCH="$(mktemp -d "${TMPDIR:-/tmp}/repo-tests.XXXXXX")" || exit 2
cleanup() { rm -rf "$SCRATCH"; }
trap cleanup EXIT INT TERM
LOG="$SCRATCH/run.log"
REPORTS="$SCRATCH/reports"
COMPLETED="$SCRATCH/completed"
mkdir -p "$REPORTS" "$COMPLETED" "$SCRATCH/tmp"

# Build parallelism from available memory (about 2 GB per job), never above the CPU count.
mem_kb=$(awk '/MemAvailable/ {print $2}' /proc/meminfo 2>/dev/null || echo 4194304)
if [ -r /sys/fs/cgroup/memory.max ] && [ "$(cat /sys/fs/cgroup/memory.max)" != max ]; then
  cg_kb=$(( $(cat /sys/fs/cgroup/memory.max) / 1024 )); [ "$cg_kb" -lt "$mem_kb" ] && mem_kb=$cg_kb
fi
JOBS=$(( mem_kb / 2097152 )); [ "$JOBS" -ge 1 ] || JOBS=1
CPUS=$(nproc 2>/dev/null || echo 1); [ "$JOBS" -le "$CPUS" ] || JOBS=$CPUS
export JOBS

# ---- BLOCK 1: identities -------------------------------------------------------------------------
MVN=(mvn -o -B -ntp -pl basex-core -Dsurefire.failIfNoSpecifiedTests=false -DtrimStackTrace=false)
[ -d /opt/m2 ] && MVN+=(-Dmaven.repo.local=/opt/m2)
NEW_FILES=( "basex-core/src/test/java/org/basex/core/MainMemDatabaseef072fTest.java" )
NEW_ID_REGEX='@Test\s+public\s+void\s+(\w+)\('
MIN_BASE_CASES=900
REPORT_DIR="basex-core/target/surefire-reports"
# ---- END BLOCK 1 ---------------------------------------------------------------------------------

# ---- BLOCK 2: base ------------------------------------------------------------------------------
run_base() {
  rm -rf "$REPORT_DIR"
  "${MVN[@]}" test -Dtest='org.basex.io.random.*Test,org.basex.data.*Test,org.basex.index.**.*Test,'\
'org.basex.build.*Test,org.basex.query.ft.*Test,org.basex.query.index.*Test,org.basex.query.up.*Test,'\
'CommandTest,XMLCommandTest,DbModuleTest,FtModuleTest'
  local s=$?
  cp "$REPORT_DIR"/TEST-*.xml "$REPORTS"/ 2>/dev/null
  return $s
}
# ---- END BLOCK 2 ---------------------------------------------------------------------------------

# ---- BLOCK 3: new -------------------------------------------------------------------------------
run_new() {
  rm -rf "$REPORT_DIR"
  "${MVN[@]}" test -Dtest='MainMemDatabaseef072fTest' "-DargLine=-Dorg.basex.segmentthreshold=64 \
-Djava.io.tmpdir=$SCRATCH/tmp -Def072f.completed=$COMPLETED"
  local s=$?
  cp "$REPORT_DIR"/TEST-*.xml "$REPORTS"/ 2>/dev/null
  return $s
}
# ---- END BLOCK 3 ---------------------------------------------------------------------------------

if [ "$MODE" = new ]; then run_new >"$LOG" 2>&1 </dev/null; else run_base >"$LOG" 2>&1 </dev/null; fi
STATUS=$?
cat "$LOG"

python3 - "$MODE" "$REPORTS" "$OUTPUT_PATH.part" "$LOG" "$NEW_ID_REGEX" "$MIN_BASE_CASES" "$STATUS" "$COMPLETED" "${NEW_FILES[@]}" <<'PY'
import glob, os, re, sys
import xml.etree.ElementTree as ET
mode, reports, out, log, id_re, min_base, status, completed = sys.argv[1:9]
new_files = sys.argv[9:]
root = ET.Element("testsuites")
seen = set()
for path in sorted(glob.glob(os.path.join(reports, "**", "*.xml"), recursive=True)):
    try:
        r = ET.parse(path).getroot()
    except ET.ParseError:
        continue
    suites = [r] if r.tag == "testsuite" else r.findall("testsuite")
    for s in suites:
        root.append(s)
        for c in s.iter("testcase"):
            if c.find("skipped") is None:
                seen.add(c.get("name"))
tail = open(log, errors="replace").read()[-4000:]
def add_failures(name, names, msg):
    s = ET.SubElement(root, "testsuite", name=name, tests=str(len(names)), failures=str(len(names)), errors="0")
    for n in names:
        c = ET.SubElement(s, "testcase", classname=name, name=n)
        ET.SubElement(c, "failure", message=msg).text = tail
if mode == "new":
    declared = []
    for f in new_files:
        if os.path.exists(f):
            declared += re.findall(id_re, open(f, errors="replace").read())
    # a new test that is reported as successful must have run to its end
    for c in root.iter("testcase"):
        name = c.get("name")
        if name in declared and all(c.find(t) is None for t in ("failure", "error", "skipped")) \
                and not os.path.isfile(os.path.join(completed, name)):
            ET.SubElement(c, "failure", message="the test did not run to its end").text = tail
    missing = [n for n in dict.fromkeys(declared) if n not in seen]
    if missing:
        add_failures("not-run", missing, "the test did not run (build, collection or crash); see log tail")
    if not declared and not seen:
        add_failures("harness", ["new_tests_selected"], "no new tests were found")
else:
    total = sum(1 for _ in root.iter("testcase"))
    if total < int(min_base):
        add_failures("harness", ["base_tests_selected"], f"only {total} base tests ran")
ET.ElementTree(root).write(out, encoding="utf-8", xml_declaration=True)
bad = any(c.find("failure") is not None or c.find("error") is not None for c in root.iter("testcase"))
sys.exit(1 if bad else 0)
PY
REPORT_STATUS=$?
mv -f "$OUTPUT_PATH.part" "$OUTPUT_PATH" 2>/dev/null || { echo "could not write report" >&2; exit 2; }
if [ "$STATUS" -ne 0 ]; then exit "$STATUS"; fi
exit "$REPORT_STATUS"
