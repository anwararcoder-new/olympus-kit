# Lessons from the approved corpus (reference/approved/corpus)

Distilled from LESSONS files of `change-resource-versioning`, `ferret-Keep only the rows LIMIT can read`,
`Drop old revisions…`, the full 17-version `hibernate-history`, and the saved checks/runs of the other 12 problems.
Read the originals when a rule here is not enough. Each bullet says where it bites.

## A. Idea (Stage 00)

- Six questions before any build (hibernate G1–G6):
  1. **Answer key**: which behaviour that already runs in the repo produces the expected result? Expected values must be
     produced by the repo while the test runs (a twin config, an existing door, a reader of a writer), never typed by hand.
  2. **Closed promise**: write it as a small table of surfaces × modes. Every cell gets a test; anything outside is named
     out of scope. "every mapping", "the way a browser does" are open → a judge finds a passing wrong solution.
  3. **Deep**: the core sits where grep-ing the request's nouns does not land, and several surfaces use it.
  4. **The miss**: name 3 wrong solutions a strong agent will ship and the sentence + test that fails each. Then try to write
     one wrong solution that passes every planned test; if you can, a family is missing.
  5. **Families**: 5–8, one sentence each, ≤ 10 asks total.
  6. **Allowed and new**: repo box, tasks already on the repo, licence, not a near-variant of an accepted task.
- Start the hunt from the issue tracker: features the maintainers filed themselves. ~50 probes that started from code gave nothing.
- Search your own records first; an idea parked once will be re-picked by mistake.
- Famous repos are neither needed nor safe (others already hold tasks there). 500 stars is enough.
- Probe base before writing any test: base quirks (aliasing, eval order, "+1" rows) become sentences or are removed from tests.

## B. Description (Stage 01)

- Approved texts: 200–334 words, 7–17 sentences, prose paragraphs, the asked capability first, exact public names only where tests call them.
- DQ counts requirements by **form**: lists, separate asks, repeated "it should also". One narrative paragraph per family, one general rule per family.
  ferret: 14–15 sentences passed, 16 failed twice; fix was deleting one whole sentence (and re-mapping its tests), not trimming words.
- The AI-written flag reads the **whole** text. Changing the opening never clears it. What cleared it: the author's own
  natural words, the repo's own javadoc/issue vocabulary, short plain prose. After a second AI flag, change method, not wording.
- Any base quirk a test depends on must be a sentence ("not obscured by a VAR declared by the SORT"), or the test goes.
- If every Orion run fails on the same line → the line is a wall the description must state, not a test to add.
- A clause with no observable outcome is an untested requirement forever: give it an outcome or delete it.
- Every code example in the text must run, word for word, as a hidden test.
- Write each clause in the words of the hidden test that pins it; then cross it with the reference before saving.
- Phrase from the user's point of view, never from base's ("no row yet" promised a case the reference never handled).
- Once runs exist, the text is frozen. Late text repairs failed 3/3 on one task.

## C. Tests (Stage 02)

- Assert only what the text promises for that exact case. "Changes nothing" promised for one refusal ≠ for all refusals.
- A category in the text needs a non-default member and every place it can occur (earlier revision, truncated revision, nested scope).
- No tolerance in bounds (`offset+count+2` was a hole; exact `+1`).
- Don't clear caches between the call and the assertions; read on the same handle right after the call.
- Physical-size checks: count only real data, exclude files changed by a mere open (`.lock`), avoid byte-exact layout equality.
- Compare identities, not labels (re-minted UUIDs).
- When a fix has a row-by-row fallback, add one many-row case asserting a bounded statement/allocation count.
- Test comments are read by judges: describe what Basic/base does and the sentence that covers it, never undocumented behaviour; no "hidden test" wording.
- Mutation gate: family A (wrong) must each die on a named test; family B (correct but different) must pass; family U (accepted gaps) recorded.
- Run a "config-only" mutant (change settings, do nothing else) for any conversion/rewrite task.
- Adding a test after rollouts → Re-evaluation re-grades existing trajectories; replay the new tests on run trees first (cost 0) and add only what every legitimately-correct run passes.
- Shared base test classes multiply counts in every subclass; match runner test lists by exact path, not substring.
- New tests behind a build tag / separate dir so `base` neither compiles nor runs them (ferret build tag, geode stashes the file in base mode).
- Upstream tests that need network or wall-clock timing: skip by exact name in base and say why in a comment.

## D. Solution (Stage 03)

- SQ crosses every named behaviour × every named mode. Before upload, run the reference on that whole cross-product (and seeded random histories for stateful stores: ~24 seeds caught 12/24 bugs once).
- List every persistent structure the promise covers (record pages, index leaves, overflow pages, side files) and push each one through the target's policy.
- Internal scratch state is the most re-flagged area: never delete or reserve user names; own only marked scratch; refuse, don't delete, when something unowned is in the way.
- Crash safety: one atomic commit point (e.g. ATOMIC_MOVE of config), keep the original aside, recover on next open.
- Base bugs on a reused path become your blocker: probe every boundary value the text accepts at base; fix in solution + add a test row.
- Documented repo invariants beat local preference (IDs "NOT reused").
- Cheap convention wins: CHANGELOG entry under Unreleased/Added, docs for new on-disk state, formatter on your lines only, reuse shared helpers, delete obsolete helpers, no lambdas in hot paths.
- SQ measures compile/run cost vs base on large inputs: measure allocations, not wall time.
- When a new instruction needs a value base loads later, let the runtime read it rather than loading it early/twice.
- A false-positive SQ finding still needs a one-line comment at that spot explaining why it is safe.

## E. Runs, Trial QA, submit

- Read runs **by family**: which tests did each failing run fail, which sentence covers them.
- Per-agent code comparison (reference vs each run, file by file) finds the real divergence when too many runs solve; blind edge probing doesn't.
- Every passing run: probe it against every sentence before Trial QA. One "pass" at 297K was ruled FAIL_FALSE_PASS.
- Re-eval verdicts can flip a pass to a fail.
- Plan levers before the first batch: 1–2 fair tests/sentences priced and ready, for when Orion solves too often or too short.
- Write predictions before buying a batch, score them after.
- Count runs from the readiness panel, not per-row stale flags. Runs can end "failed" platform-side; count the ended set.
- Memory: some repos' builds fill the 16 GiB sandbox (Vega deaths). A memory-aware `-j` in Dockerfile and test.sh is part of the task.

## F. Corpus at a glance

| Problem | Lang | Words | Ref size | Result |
|---|---|---|---|---|
| sirix drop revisions | jvm | 327 | 36 files +1907 | Orion 0/4 (328–437K all compacted), Vega 1/4 (Road W) |
| sirix change versioning | jvm | 218 | 8 files +1258 | Orion 1/4 @302K, Vega 0/4 |
| sirix fork resource | jvm | 326 | 22 files +1877 | accepted |
| sirix conditional writes | jvm | 210 | 61 files +1920 | Orion 1/4 @455K |
| geode move to disk store | jvm | 248 | 115 files +1345 | accepted |
| teavm wasm function cache | jvm | 334 | 32 files +2771 | accepted |
| ferret SORT+LIMIT (refactor) | go | 262 | 22 files +1174 | Orion 1/4 @362K (fails 205K/219K/333K), Vega 0/4 |
| ferret Invoke / ReplaceFunction / MockFunction | go | 269–298 | 18–49 files +770..+1465 | accepted |
| egglog fork schedule | rust | 200 | 13 files +1476 | accepted |
| fe range patterns | rust | 245 | 41 files +1595 | accepted |
| str0m FlexFEC | rust | 293 | 19 files +1312 | accepted |
| prql source map | rust | 225 | 32 files +3189 | accepted |
| rhai artifact modules | rust | 309 | 22 files +2995 | accepted |
| ladybug single-direction rels | cpp | 283 | 43 files +5364 | accepted |

## Kit additions (append dated lines here when a prediction fails or a check teaches something new)

- 2026-11-30: Shipd staff on requirement count: no fixed min/max; enough requirements to make the task unambiguous,
  usually covering core goal, inputs and options, invariants and output, constraints and edge cases. The kit caps at 10
  so each of those four areas gets one or two families and Description Quality's form-based count stays low.
- 2026-11-30: Repo scouting: many otherwise ideal engines now ship AI-tool folders (`.claude/`, `.codex/`, `.agents/`) or
  an AGENTS.md that restricts AI contributions (arcadedb, jena, greptimedb, fory, rdf4j, questdb, crate). Run
  `scripts/repo_gate.py` (it falls back to a shallow clone when the GitHub API is blocked) before reading any code.
- 2026-11-30: Accepted solutions DID touch pre-existing tests in a few cases (prql/fe snapshot regeneration, ferret compile
  fixes, ladybug's contract-changed copy.test kept out of base). Rule refined in RULES.md: only mechanical maintenance,
  never a file `base` runs.
- 2026-12-01: Search public forks and descendant projects for an implementation of the idea before anything else (killed goja `using` and wazero multi-memory). Measure collapse with a disposable shortcut before calling an idea LONG.
- 2026-12-02: hickory-dns IXFR (the shortlist's "better lead") died twice: a public fork (Guilt92/OutisCloud-hickory-dns) had implemented incremental deltas inside hickory a week earlier, and the real shortcuts were tiny (full-transfer fallback 4 lines passes an RFC-validity oracle; per-serial snapshot diff 51 lines passes deltas). Scan forks by default-branch commit messages (`compare main...fork:main`), not only branch names; and an RFC that allows a full-zone fallback means the oracle must also demand the incremental form.
