#!/usr/bin/env bash
# Runs the whole basex-core test suite in a checkout and keeps its surefire reports.
set -u
repo="$1"; out="$2"
cd "$repo" || exit 2
rm -rf basex-core/target/surefire-reports
timeout 5400 mvn -o -B -ntp -pl basex-core test -Dmaven.test.failure.ignore=true \
  -Dsurefire.failIfNoSpecifiedTests=false > "$out.log" 2>&1
echo "rc=$?" >> "$out.log"
rm -rf "$out.reports" && cp -r basex-core/target/surefire-reports "$out.reports"
