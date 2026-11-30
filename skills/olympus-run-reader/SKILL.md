---
name: olympus-run-reader
description: Analyse Olympus agent runs (Orion/Vega) - sequence lengths, compaction, solves, the 256K roads, failing-test families, fairness of each failure, and false-pass risk of each pass. Use after any Quick check or batch, before Trial QA, and when deciding how to harden or clarify a task.
---

# Reading agent runs

Inputs: `site/runs-list.json` or `runs-index.tsv`, and per-run folders (`eval-result.json`, `junit-new.xml`,
`junit-baseline.xml`, `solution-patch.patch`, `test-log.txt`, `trajectory.json`). Download with
`shipd runs download <ID> --run <RUN> --all-artifacts -d <problem>/site/agent-runs` (never `--all`).

1. `python3 -I scripts/runs_summary.py <problem>/site` — table per run + road check:
   - Road S: exactly 1/4 Orion solve and it is ≥ 256,000.
   - Road W: 0 Orion solves, shortest Orion ≥ 256,000, ≥ 1 Vega solve.
   - Flags: short Orion solve (< 256K) = blocker; > 1/4 Orion solves = too easy; 0 solves anywhere = too hard/unfair.
2. **Families** — group failing tests by the requirement R# in `LEDGER.md`. Good shape: each failing run misses 1–3
   tests on sentences the text states plainly (fair). Bad shapes:
   - every run fails the same test → wall → state it in the text (Stage 01) or remove the test;
   - fails on something no sentence states (`FAIL_UNDOCUMENTED_REQUIREMENT`) → relax test or add the sentence;
   - environment / harness errors → Stage 02/05 owner.
3. **Passes** — for each pass, diff its `solution-patch.patch` against the reference file by file; probe it against
   every sentence (disposable script). A violation of a stated sentence = missing test (Trial QA would call it
   FAIL_FALSE_PASS): add the smallest fair test (tests-only save → re-evaluation).
4. **Too many / too short Orion solves** — per-agent code comparison to find the central promise the short run skipped;
   only a licensed, fair test or a natural (not padded) scope item may be added. Replay candidate tests on all run trees
   first; keep only tests that every legitimately-correct run passes.
5. **Length** — read `trajectory.json` to see where compaction happened and how much was read before it. Runs that never
   compact ≤ ~247K: if Orion solves without compacting, the task is too local; go back to Stage 00 §length.

Write the conclusion into `LEDGER.md` § Runs with the predictions you made before the batch and how they scored.
