# PLAYBOOK — from repo suggestion to an accepted Olympus problem

The orchestrator follows this file step by step. Every step has a prompt (what the user pastes), the work, and a
**GATE**. Never start a step while the previous gate is red. Going back to step 2 is always cheaper than pushing a weak idea.

Status of each step goes in `workspace/problems/<slug>/LEDGER.md` § History (or the repo's `Stage 00 Record.md` before a
problem folder exists). Write a prediction in `LEDGER.md` § Predictions before every step that spends site tokens.

---

## Phase 1 — Repo and idea

### Step 1. Suggest repos
Prompt: `/olympus-scout suggest repos`
Work: `skills/olympus-repo-scout` §1; `scripts/repo_gate.py` on every candidate; latest `workspace/repos/SHORTLIST-*.md`.
**GATE:** chosen repo is ELIGIBLE · Java / Rust / C++ / Go preferred · no AI-tool folders or AI-restricting AGENTS.md ·
not a repo of the approved corpus · not mostly "similar idea" on the site (if known).

### Step 2. Ideas for the chosen repo (Stage 00)
Prompt:
```
/olympus-scout <owner/repo>
Search public forks and descendant projects for every idea first. Measure collapse risk with a disposable shortcut before calling anything LONG.
```
Work, in this order for each serious idea:
1. **Public implementations**: upstream PRs (open, merged, closed), issues, discussions, mailing lists, **forks and
   descendant projects**, other engines' ports into this repo. Any complete public implementation of the core → DISQUALIFIED.
2. **Collapse probe**: write the most mechanical shortcut a solver could take (reuse/redirect existing code, a shim,
   one-route fix) in a disposable tree. If it reaches the outcome in a few hundred lines → SHORT → DISQUALIFIED.
3. Idea card (`templates/problem/IDEA-CARD.md`): oracle from the repo, closed surfaces × modes table, layers reworked,
   3 likely wrong solutions, 5–8 families with **≤ 10 requirements**, length forecast.
4. Disposable failing probe + passing control.
**GATE:** idea is AVAILABLE · length verdict LONG (EDGE only with an explicit "one Orion quick check first" note) ·
≤ 10 requirements · repo-produced oracle · probe red for the feature reason, control green.
If no idea passes: next repo (back to step 1).

### Step 3. Site novelty probe (0.5 token)
Prompt:
```
Prepare a minimal novelty probe for <idea>: a 3-sentence sketch description and the smallest honest failing test file with the hash in its name, plus a skeleton test.sh. Do not write the solution.
```
User uploads to a new draft and presses **Prechecks** only, then exports Checks.json →
`python3 -I scripts/checks_summary.py <file>`.
**GATE:** plagiarism not "duplicate" and not mostly "similar idea" · **Predicted Orion run length** shows no
"< 200K" warning · repo compliance PASS. Warning → back to step 2.

---

## Phase 2 — Build the problem

### Step 4. Description (Stage 01)
Prompt:
```
/olympus-new <owner/repo> <idea>
Start with Stage 01 only and stop after showing me the description, lint result and blind read.
```
Work: `skills/olympus-description` (humanizer with `reference/prompt-style.md`, `scripts/desc_lint.py`, blind read).
**GATE (user reads it):** 200–340 words, prose only, no lists/headings/URLs · first sentence asks for the change ·
no internal names, no hints, no "the hard part" · every requirement has its sentence · blind read has no UNSURE item a
test will depend on · `desc_lint.py` OK. **This is the last cheap moment to change the text.**

### Step 5. Tests and reference solution (Stages 02–03)
Prompt:
```
Continue: Stage 02 and Stage 03. Run the SQ cross-product probe on the reference and the mutation gate. Show me the rule matrix, mutation gate table and base/new results.
```
**GATE:**
- `scripts/ledger_check.py` passes (every test mapped, every requirement tested, ≤ 10).
- Pristine + tests: `base` green; `new` red for every authored id for the feature reason (not only a compile error).
- Tests + solution: `base` and `new` green; `new` repeated 3× with identical results.
- Mutation gate: every family-A mutant dies on a named test; every family-B variant passes; the config-only and
  headline-path-only mutants die.
- Reference run on every named behaviour × every named mode with no wrong output.
- Solution leaves pre-existing tests alone (except mechanical maintenance kept out of `base`).

### Step 6. Patches, Docker, local gates (Stages 04–05)
Prompt:
```
Continue: Stage 04 and Stage 05, then run all local gates and give me the exact upload set with the fingerprint.
```
**GATE:** `verify_patches.sh` ALL PASS · `leak_scan.py` OK · `desc_lint.py` OK · `local_gate.sh` ALL 4 CELLS PASS
(needs docker; without it, stop and say UNPROVEN) · `fingerprint.py` recorded in LEDGER.

---

## Phase 3 — Site

After every site step the user exports evidence:
```bash
shipd checks view <ID> --json > workspace/problems/<slug>/site/checks.json
```
and pastes:
```
/olympus-iterate workspace/problems/<slug>/site/checks.json
```
Work: `skills/olympus-site-iteration` → one evidence read, one root-cause map, one repair batch in a single save,
targeted sanity, new upload set, list of what went stale. Then the user repeats the step.

### Step 7. First upload: Prechecks → Scope Gate → Build Image
**GATE:** 5/5 prechecks (warnings read and accepted) · Scope Gate fresh pass · image built.
Scope Gate **drop** → the idea is dead; back to step 2 (never reword to get past it).

### Step 8. Quality checks
Step 1 (Verify Tests, Verify Solution, Flakiness, Task Prompt Quality) → Step 2 (Solution Quality, Reward Hacking) →
Step 3 (Test Quality).
**GATE:** all 7 PASS and not stale. Every finding is treated as a family: fix all siblings in the same save.

### Step 9. Quick check — ONE Orion run
Before: write the prediction (solve? length? failing family?). After:
```bash
shipd runs list <ID> --json > workspace/problems/<slug>/site/runs-list.json
shipd runs download <ID> --run <RUN> --all-artifacts -d workspace/problems/<slug>/site/agent-runs
```
Prompt: `/olympus-iterate workspace/problems/<slug>/site`
**GATE:**
- Solved and < 256K → task too short/easy: **stop**; harden with a fair test on a central promise the run skipped, or rethink the idea.
- Failed fairly (on a stated sentence) and compacted → continue.
- Failed unfairly / environment → fix first.

### Step 10. Full batch — 4 Orion + 4 Vega
Prediction first. Then the same export + `/olympus-iterate`.
**GATE (one road):**
- **Road S:** exactly 1/4 Orion solve and that solve ≥ 256K.
- **Road W:** 0 Orion solves, every Orion run ≥ 256K, ≥ 1 Vega solve.
- Every failing run misses 1–3 tests on sentences the description states plainly.
Repairs: Orion > 1/4 → one fair test on what the solving run skipped (tests-only save → Re-evaluation) ·
all runs fail the same test → wall: state it in the text or drop the test · undocumented-requirement fail → relax the test or add the sentence.

### Step 11. Before Trial QA
Prompt:
```
Probe every passing run against every sentence of the description and compare its patch with the reference file by file. Tell me if any pass is a false pass.
```
**GATE:** no known false pass · every readiness row except Trial QA is green · runs current (not stale).
A false pass → add the smallest fair test, back to step 10.

### Step 12. Trial QA → Submit
Trial QA takes 20–120 minutes; save, edit and buy nothing while it runs. On failure: fix what the report names in one
round (reference fault / missing test / unfair test), back to step 10. On pass: if it says it could not review every
rollout, press it again (free). Then Submit with **no save in between** — Submit sends the latest version, and editing
a pending submission cancels it.

---

## Five rules that are never broken

1. No spending on a step while an earlier step is red.
2. One save per round; price what goes stale before saving (`reference/platform.md` §2).
3. Once runs exist, the description is frozen; fix with tests or the solution.
4. A written prediction before every paid step, scored after; a wrong prediction becomes a line in `reference/lessons-from-approved.md`.
5. When in doubt about an idea, go back to step 2.
