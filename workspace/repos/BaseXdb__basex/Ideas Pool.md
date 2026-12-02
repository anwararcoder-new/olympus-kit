# Ideas Pool — BaseXdb/basex

Entry fields: name · eligibility (AVAILABLE / IDEA HOLD / DISQUALIFIED) · lifecycle (UNSELECTED / SELECTED / IN PROGRESS / APPROVED / RETIRED) · first seen · last reviewed · verified SHA · outcome · depth · families/requirements · length verdict · upstream clearance · probe result · rank reason · append-only status history

## 1. Available

### main-memory-parity
- Eligibility: **AVAILABLE (EDGE, one Orion quick check first)** · Lifecycle: IN PROGRESS (problem `basex-mainmem-parity`)
- First seen: 2026-12-02 · Last reviewed: 2026-12-02 · Verified SHA: `15d4e61884affecc68d60de0f88e4f627c9cb99d`
- Outcome: a main-memory database supports the full-text index and binary and value resources like a disk database,
  without any disk representation.
- Depth: storage I/O, full-text index, update log, data layer, resources (5 layers); oracle = disk twin.
- Families / requirements: 7 / 9.
- Length verdict: EDGE (model 231–289K); temp-dir shortcut = 35 lines, killed by the no-files test; next shortcut ≈ 800–1,250 lines.
- Upstream clearance: no PR/issue/fork implements it; maintainer has not rejected it; repo-fit risk from the
  "reduced main memory dependencies" remark and the 2026-11-19 guard commit f1f6c9a9c1.
- Probe: control `control_disk` PASS; probe `feature_mainmem` FAIL with NO_MAINMEM at CREATE INDEX fulltext.
- Rank reason: only available idea; strong oracle, real collapse resistance only with the no-files promise.
- History:
  - 2026-12-02: entered as AVAILABLE (EDGE). Evidence in `Stage 00 Record.md` §6.
  - 2026-12-02: SELECTED; PLAYBOOK step 3 novelty probe prepared in `workspace/problems/basex-mainmem-parity/probe/`.
    Found a pre-existing disk bug: value-resource rename drops the `.basex` suffix (see the problem LEDGER, Known gaps).
  - 2026-12-02: Step 3 prechecks: plagiarism PASS, Predicted Orion run length no < 200K warning, repo PASS → novelty gate GREEN; lifecycle → IN PROGRESS.

## 2. Selected or in progress

## 3. Hold

## 4. Approved

## 5. Disqualified or retired

### main-memory-fulltext-only (narrowing considered, not adopted)
- Eligibility: DISQUALIFIED (as a standalone idea) · Lifecycle: RETIRED · First seen / reviewed: 2026-12-02
- Reason: the full-text half alone reads ≈ 10–12K lines → model ≈ 185–208K: SHORT; no probe required.
- History:
  - 2026-12-02: disqualified as standalone (length), kept inside main-memory-parity.
