---
name: olympus-site-iteration
description: Read an Olympus Checks.json / readiness export and agent-run evidence, decide COMPLETE / READY_FOR_SITE_RERUN / NEEDS_FRESH_EVIDENCE / BLOCKED, and make one batched causal repair (Stage 06). Use whenever the user brings site check results, DQ/SQ/TQ/RH reports, Trial QA results, or asks what to press next.
---

# Site checks and feedback iteration (Stage 06)

Rules: `stages/06-site-iteration.md`, `reference/platform.md`, `RULES.md` §1 and §3.

1. Fingerprint the current upload: `python3 -I scripts/fingerprint.py <problem>`.
2. Summarize: `python3 -I scripts/checks_summary.py <Checks.json>` (handles CLI and site-export schemas). It prints the
   readiness vector, every non-pass, DQ verdictBasis/requirementCount, SQ/TQ/RH blocking items, scope verdict,
   Trial QA / fpReview state.
3. If runs exist: `python3 -I scripts/runs_summary.py <problem>/site` → roads S/W, shortest Orion, solves, compaction,
   failing tests per run, family clusters, verdict labels (use skill `olympus-run-reader`).
4. Build the finding ledger (Stage 06 §2), root causes, owners. Decide terminal outcome.
5. One repair batch in dependency order (contract → description → tests → solution → patches → Docker), targeted
   sanity only (Stage 06 §9), re-export, new fingerprint, list what went stale, list exact upload set. Stop.

Press-order advice to give the user (never press yourself without an explicit request):
prechecks → Scope Gate → Build Image → Step 1 → (VS pass) Step 2 → (SQ pass) Step 3 → Quick check (1 Orion) →
batch → Trial QA → Submit. Write predictions in `LEDGER.md` before each paid press.

Price every save before making it (what goes stale, `reference/platform.md` §2). After a batch exists, prefer tests-only
fixes (re-evaluable); never edit the description unless fairness requires it.
