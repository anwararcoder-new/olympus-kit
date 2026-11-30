#!/usr/bin/env bash
# Make the kit's skills visible to Claude Code (project scope) and make the scripts executable.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p .claude/skills
for s in skills/*/; do
  n="$(basename "$s")"
  rm -rf ".claude/skills/$n"
  ln -s "../../skills/$n" ".claude/skills/$n" 2>/dev/null || cp -r "skills/$n" ".claude/skills/$n"
done
chmod +x scripts/*.sh scripts/*.py templates/test-sh/test.sh.template
cp -f CLAUDE.md AGENTS.md
echo "skills linked into .claude/skills: $(ls .claude/skills | tr '\n' ' ')"
command -v gh >/dev/null && gh auth status >/dev/null 2>&1 && echo "gh: authenticated" || echo "gh: not authenticated (scripts/repo_gate.py needs gh auth login or GITHUB_TOKEN)"
command -v docker >/dev/null && echo "docker: found" || echo "docker: missing (scripts/local_gate.sh cannot prove the 4 cells)"
command -v shipd >/dev/null && echo "shipd CLI: found" || echo "shipd CLI: missing (npm install -g @shipd-ai/cli; the account owner signs in)"
