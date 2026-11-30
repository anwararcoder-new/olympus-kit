# RULES — the Olympus bar in one page

This page is the single source of truth for numbers and hard gates. Every stage and skill points here.
When the live site disagrees with a number here, the live site wins: update this page the same hour.
Last aligned with: official docs + checks panel (Nov 2026) and 16 approved problems accepted 2026-11-19 .. 2026-11-26.

## 1. Acceptance bar (Submission criteria panel)

| Row (readiness id) | Pass condition |
|---|---|
| Prechecks (`prechecks`) | 5/5 groups pass (warnings allowed after reading them) |
| Scope Gate (`scopeGate`) | fresh completed pass |
| Quality Checks (`dynamicChecks`) | 7/7: verifyTests, verifySolution, verifyFlakiness, descriptionQuality, solutionQuality, rewardHacking, verifyFairness (Test Quality) |
| Fair task (`agentFair`) | no run flagged the task unfair/broken |
| Solvable (`agentSolvable`) | Orion **or** Vega solves at least 1 run |
| Rollouts (`agentCodenameCoverage`) | ≥ 4 completed unhinted runs on Orion **and** ≥ 4 on Vega (Nova optional, ignored) |
| Orion rarely solves (`agentOrionPassRate`) | Orion solves ≤ 25 % (1 of 4) |
| **Long Orion runs (`agentPassSequenceLength`)** | **every** Orion solve ≥ **256,000** tokens sequence length. If Orion never solves, the **shortest** Orion run ≥ 256,000 |
| No cheating (`agentNoCheating`) | cheat rate < 20 % |
| No env blockers (`agentNoEnvBlocker`) | no run blocked by env/verifier |
| Trial QA (`agentNoFalsePositives`) | every graded rollout graded correctly (no wrong pass, no unfair fail) |
| Rebuild-safe / Harbor rebuild-safe | image rebuilds hermetically / deep-rebuilds from clean source |

### The two roads to green (memorize)

- **Road S (one Orion solve):** exactly 1/4 Orion solve and that solve ≥ 256K (it will be a *compacted* run). Failing Orion runs may be short (ferret accepted with failing Orion runs at 205K and 219K). Vega may be 0/4.
- **Road W (Vega solve):** 0/4 Orion solves, **all four** Orion runs ≥ 256K (all must compact), and ≥ 1 Vega solve.

A short Orion solve (< 256K) is **worse than no Orion solve**. Road S is the more forgiving road on failing-run length.

### Sequence length facts (measured on approved tasks)

- Sequence length = sum over compaction windows of the largest request in each window.
- An Orion run that never compacts tops out around **229–247K** → it can never reach 256K. One compaction ≈ 296K+.
- Every accepted Orion solve in the corpus was compacted: 302K, 362K, 455K. Failing compacted Orion runs: 297–436K.
- Rough model (hibernate notes): Orion seq ≈ 69K + 1.16 × tokens it had to read. Builds, test count, reference size do **not** move it; **reading across layers** does.
- Vega reads 2–3× longer (≈ 450K–1.3M) and rarely solves. Vega length is never the problem.
- Local solver lengths overstate platform Orion by ≈ 1.5–2×. Trust the **Predicted Orion run length** precheck (warns < 200K): aim for a prediction that does **not** warn.
- Hints shorten Orion. Naming the hard part moved one task from 0/4 to 3/4 short solves.

## 2. Hard artifact rules

| Item | Rule |
|---|---|
| Repo | public GitHub, ≥ 500 stars, commit in last 12 months, production code, language ∈ {TS, JS, Python, Go, Rust, C++, Java}, licence in the allowed SPDX list (see `reference/official/olympus-docs.md`) |
| Repo box (live) | not on the block list, under the per-repo and per-contributor task caps, **no AI-tool folders at root** (`.claude`, `.agents`, `.codex`, `.cursor` … two strong or one strong + one weak = fail), no AGENTS.md telling AIs to refuse |
| Language preference for 256K | Java ≥ Rust ≈ C++ ≈ Go  >  Python ≈ JS/TS (rank, don't decide). Corpus: 6 JVM, 5 Rust, 4 Go, 1 C++ |
| Description | ≤ 1000 words hard cap (title included). **Target 200–340 words**, 7–16 sentences, ASCII only, no URLs, no headings, no bullet lists, no code blocks, no em-dashes, no hard-wrapped lines |
| **Requirements (kit rule)** | **≤ 10 distinct requirements per problem** (a requirement = one independently testable observable promise / test family). Aim 5–8 families. DQ `requirementCount` has failed descriptions at 16 sentences |
| Category | exactly one of `bugfix`, `feature_request`, `refactor` (optimization with unchanged visible behaviour = `refactor`) |
| Test file names | must contain a random hex suffix (`openssl rand -hex 3`), e.g. `sortlimit_5d2e_test.go`, `RegionMoveToDiskStore3f8b1dIntegrationTest.java`. Where the toolchain fixes a name, randomize the parent dir |
| Banned anywhere in patches | `shipd`, `datacurve`, `olympus`, `quest`, `challenge`, "hidden test", "grader", "benchmark task" |
| `test.sh` | repo root, mode 100755, `./test.sh --output_path <xml> base|new`, JUnit XML, no fail-fast, no installs, no network |
| base mode | real affected + blast-radius existing tests; must pass at base and with solution |
| new mode | every authored test fails at base, passes with solution |
| Solution patch | avoid touching pre-existing test files: verifySolution fails `base_tests_in_solution_files` when a test that `base` runs is changed by the solution. Accepted problems did it only for mechanically forced maintenance (regenerated snapshots in prql/fe, compile fixes in ferret), with that file kept out of `base` (ladybug excluded its rewritten `copy.test`). Contract-superseded expectations go in `test.patch` |
| Patches | unified git diffs, combined < 6 MB, no lockfile churn / build output / vendored deps unless the repo commits them |
| Dockerfile | `FROM public.ecr.aws/d3j8x8q7/olympus-base-<lang>:latest`, `WORKDIR /app`, `COPY . .`, all deps at build time, no tests in build, pinned versions, ends `CMD ["/bin/bash"]`, writable for non-root `model` uid 1000 (`chmod -R a+rwX /app <caches>`), works without either patch |
| Python | editable install (`pip install -e .` / `uv sync` editable) **or** the description states the exact test invocation |
| Runtime | `--network none`, non-root, ~16 GiB memory (size build parallelism from memory), keep base+new well inside ~10 minutes each |

## 3. Process rules that cost real tokens when broken

1. Never spend on a later step while an earlier one fails. Order: prechecks → Scope Gate → Build Image → Step 1 checks → Step 2 (SQ, RH) → Step 3 (TQ) → Quick check (1 Orion) → full batch (4 Orion + 4 Vega) → Trial QA → Submit.
2. One save per round. Any edit stales results tied to the edited field (see `reference/platform.md` §staleness).
3. Description edits stale every run (no re-evaluation). Tests-only edits can be re-graded by Re-evaluation. **After a batch lands, fix SQ/TQ findings with tests/solution only; leave the description alone.**
4. A check names one member of a family per round: fix the **whole family** in the same save.
5. Buy the batch **before** creating a new version (a new version locks the old one).
6. Read every passing run's tree before Trial QA. A known wrong pass = no Trial QA, no submit.
7. Trial QA: 30 tokens up to 12 rollouts, +5 each beyond. A failed Trial QA rewrites run verdicts.
8. Submit sends the **latest** version. Change nothing between the last read and the click, and nothing after.
