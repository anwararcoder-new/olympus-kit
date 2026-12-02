# Stage 00 Record — BaseXdb/basex

## 1. Repository decision

**ELIGIBLE** — every static gate passes at the refreshed head (Java, 768 stars, BSD-3-Clause, commit 2026-12-01, no AI-tool markers).

## 2. Repository facts (observed 2026-12-02T00:40Z)

| Fact | Value | Source |
|---|---|---|
| URL | https://github.com/BaseXdb/basex | `scripts/repo_gate.py` |
| Stars | 768 | repo_gate (GitHub API) |
| Last commit | 2026-12-01 20:57 +01:00, Christian Grün, "[MOD] Build: drop Checkstyle run from Maven" | `git log -1` |
| Archived / fork | no / no | repo_gate |
| Language | Java (Maven, multi-module: basex-core, basex-api, basex-tests, ...) | repo_gate, pom.xml |
| Licence | BSD-3-Clause (allowed) | LICENSE, repo_gate |
| AI-tool markers at root | none (`.github .mvn .gitattributes .gitignore` only) | `ls -a` |
| Maturity | XML database + XQuery 4 processor, releases since 2007, version 13.2-SNAPSHOT | pom.xml |
| Build | `mvn -pl basex-core -am install -DskipTests` green with Temurin 21.0.13.1 + Maven 3.9.16 | local build |

## 3. Analysis head

`main` @ `15d4e61884affecc68d60de0f88e4f627c9cb99d`, first observed 2026-12-02T00:40:52Z, re-verified with
`git ls-remote` at 2026-12-02T00:50:11Z (unchanged). Clean checkout in `checkout/` matches.

## 4. Project map (only the seams this idea needs)

- **Main-memory databases**: `MAINMEM=true` builds a `MemData` (table in `TableMemAccess`, value indexes in
  `MemValues`); `MetaData(MainOptions)` passes `dir = null`. Documented nature (maintainer, basex-talk): "If a
  main-memory database is created, it has no disk representation". Code comments: "main memory mode: never write to
  disk" (`core/cmd/Add.java`, `query/up/primitives/DBNew.java`).
- **Full-text index**: `index/ft` (FTBuilder, FTIndex, FTSegment, FTSegmentWriter, FTList, FTBuffer, FTFuzzy ≈ 1.9K
  lines) is file-bound: every segment is written through `DataOutput(IOFile)` and read through `DataAccess(IOFile)`
  (862 lines, `RandomAccessFile` reader pool); incremental updates go through the file-backed `IndexBuffer` log (407).
  Query side: `query/expr/ft`, `query/func/ft`, `util/ft` (lexer, stemming, stop words with a main-memory branch).
- **Resources**: binary and value resources live in `<db>/raw` and `<db>/values` and are reached through `IOFile`
  in ~32 files (commands `BINARY GET/PUT`, `DIR`, `EXPORT`, `INFO DB`, `db:` functions, update primitives,
  `Resources`, `Binaries`).
- **Guards at the head**: `MemData.createIndex/dropIndex(FULLTEXT)` throw `NO_MAINMEM`; `BinaryGet/BinaryPut` and
  `Builder.binary` throw `NO_MAINMEM`; `DBAdd` (non-XML), `DbNew.putFile`, `DbGetValue` throw `DB_MAINMEM_X`;
  `Binaries`, `Dir`, `DbDir`, `Export` skip file resources for main-memory data.

## 5. Repository opportunity

Asymmetry: a main-memory database supports XML documents, value indexes and updates, but not the full-text index
and not binary or value resources, although the disk database supports both. The repository itself is the oracle:
the same commands and queries on a disk database (`MAINMEM=false`).

## 6. Idea analysis — "main-memory parity"

### Idea card

Repo: BaseXdb/basex @ 15d4e61884affecc68d60de0f88e4f627c9cb99d (observed 2026-12-02T00:50Z)   Language: Java   Category guess: feature_request

**Outcome.** A main-memory database behaves like a disk database for the full-text index and for binary and value
resources, while it still has no disk representation.

**G1 Answer key.** The disk twin: the same command/query sequence with `MAINMEM=false` produces every expected value
while the test runs (index presence in `db:info`, `ft:search` / `contains text` results, resource listings, bytes,
values, error codes). Only R9 is a literal (an empty file-set difference).

**G2 Closed promise — surfaces × modes**

| surface \ mode | commands | XQuery `db:`/`ft:` | UPDINDEX on | UPDINDEX off + OPTIMIZE | FT options (stemming, case, diacritics, language, stop words, wildcards, fuzzy) |
|---|---|---|---|---|---|
| full-text index create / drop / info | CREATE INDEX, DROP INDEX, CREATE DB with FTINDEX, INFO INDEX | db:optimize, db:info | x | x | x |
| full-text queries via the index | — | `contains text`, ft:search, ft:count, ft:tokens | x | x | x |
| binary resources | BINARY PUT/GET, DELETE, RENAME, DIR | db:put-binary, db:get-binary, db:delete, db:rename, db:dir | — | — | — |
| value resources | — | db:put-value, db:get-value, db:delete, db:rename, db:dir | — | — | — |
| export / info | EXPORT, INFO DB, LIST | db:export, db:info | — | — | — |
| no files | every row above | every row above | x | x | — |

Out of scope, to be named in the text: opening an existing disk database in main memory (closed upstream as #948
in favour of `db:get('db') update {}`), the thesaurus index, persistence across restarts.

**G3 Depth — layers that must be reworked (not just touched)**
1. Storage I/O: `io/random/DataAccess.java` (862) and `io/out/DataOutput.java` (264), or a native in-memory
   full-text structure beside `index/value/MemValues.java` (321).
2. Full-text index: `index/ft/*` (1.9K) incl. segment merge, drop, size, fuzzy/wildcard access.
3. Index update log: `index/IndexBuffer.java` (407, file log) and `FTBuffer` (122) for UPDINDEX.
4. Data layer: `data/MemData.java`, `data/MetaData.java` (dir = null), `data/Data.java`.
5. Resources: an in-memory binary/value store reached by ~15–20 of the 32 resource files (commands, `db:` functions,
   update primitives, `Resources`, `Binaries`, export).

**G4 The miss — wrong solutions a strong agent will ship**

| wrong solution | observable divergence | sentence | test |
|---|---|---|---|
| temp directory for main-memory data (measured: 35 lines, 12 files) | files appear under the temp dir | "no disk representation" (R9) | file-set + open-fd snapshot |
| full-text built once, not maintained under updates | `ft:search` misses inserted/replaced text, finds deleted text | R3 | update matrix vs disk twin |
| full-text index ignoring FT options (stemming/case/diacritics/wildcards/fuzzy) | different hits than the disk twin | R2 | option matrix vs disk twin |
| resources stored but not listed/exported/renamed | `db:dir`, EXPORT, `db:rename` differ | R4–R7 | listing/export vs disk twin |
| new errors or messages different from disk | different error codes for path conflicts / missing resources | R8 | error-code parity |

Can I write a wrong solution that passes every planned test? An unlinked temp file (created, opened, deleted) or a
`/dev/shm` file evades a directory listing. Planned mitigation: R9 test also diffs `/proc/self/fd` targets before
and after the scenario (Linux container). Kept as family U if the fd check proves flaky.

**G5 Families and requirements (9 requirements, 7 families)**

| R# | requirement (observable promise) | family | modes |
|---|---|---|---|
| R1 | the full-text index can be created, reported and dropped on a main-memory database exactly as on disk | FT lifecycle | commands, XQuery, CREATE DB with FTINDEX |
| R2 | full-text queries use the index and return the disk twin's results | FT query | every FT option |
| R3 | the index stays current after updates (UPDINDEX) and after OPTIMIZE | FT updates | UPDINDEX on/off |
| R4 | binary resources can be stored, read, listed, renamed and deleted | binary | commands, XQuery |
| R5 | value resources can be stored, read, listed, renamed and deleted | value | XQuery |
| R6 | export and info report main-memory resources like disk ones | export/info | EXPORT, db:export, INFO DB, db:info |
| R7 | documents and resources at the same path follow the disk rules (replace, conflicts) | path rules | commands, XQuery |
| R8 | every refusal raises the same error as on disk | errors | all |
| R9 | a main-memory database never creates a file (DBPATH, temp dir) | no disk | all |

**G6 Allowed and new**
- Repo box: ELIGIBLE (section 2). Site block list / task caps: unknown until prechecks.
- Upstream (searched 2026-12-02, `gh search issues/prs` with 10 phrasings, git log, basex-talk):
  - No PR (open, merged or closed) implements a main-memory full-text index or main-memory resources.
  - #975 (2014): "optimization of the main memory index structures has not been implemented yet" → fixed for value indexes only (61ed87e2d0).
  - #948 (2014) closed in favour of `db:open(...) update {}` → out of scope.
  - #2143 (2022) "Relax $db argument" discarded as "too dangerous" → different mechanism, not a ruling on this idea.
  - basex-talk, Christian Grün (maintainer): "Step by step, we reduced internal main memory dependencies, as we
    would have to implemented many things twice" and "If a main-memory database is created, it has no disk
    representation" (https://mailman.uni-konstanz.de/mailman3/hyperkitty/list/basex-talk@mailman.uni-konstanz.de/message/KKGU2XAXI62EVF3E7OJRVUFIQI4UIUSM/).
    Not a rejection of the capability; it is a repo-fit argument the Scope Gate may use.
  - **f1f6c9a9c1 (2026-11-19, Christian Grün) "[FIX] Core, XQuery: raw files in main-memory databases"**: made the
    limitation explicit (`NO_MAINMEM` in `Builder.binary`, `DB_MAINMEM_X` in `DBAdd` for non-XML input) and added
    tests asserting those errors (`CommandTest.addBinaryMainMem`, `DbModuleTest.addMainMem`). A fresh maintainer
    decision about current behaviour, not a rejection of the feature. Those two tests become contract-superseded
    (test.patch) if this idea proceeds.
  - Active area: 12 full-text commits by the maintainer in Oct–Nov 2026 (spec conformance, index, options) → upstream
    collision risk is real.
- Forks (100 most recent, every branch compared with `main`): no fork implements either half. Only related:
  `vincentml:java-nio` (2015-era storage refactor of `DataAccess`, disk only), `BenEngbers:8.6.8` (FT sync fix),
  `dominikk:2141` (FT window/ordered query fix). Descendant projects: none known (BaseX has no maintained fork).

### Collapse probe (long-horizon §3 item 4) — run, not estimated

Disposable branch `tempdir-shortcut` in `shortcut/` (removed after the run):
- `MetaData(MainOptions)` gets `Files.createTempDirectory("basex-mem")` instead of `null`, plus a `dbDir()` getter;
- `MemData.createIndex/dropIndex(FULLTEXT)` → `FTBuilder` / close + drop;
- the 9 resource guards removed or pointed at the temp dir (`BinaryGet`, `BinaryPut`, `Add`, `DBNew`, `DBAdd`,
  `Binaries`, `Dir`, `DbDir`, `DbNew`, `DbGetValue`).

Size: **12 files, +20 / −15 = 35 changed lines.**

| tree | control_disk | feature_mainmem (FT create + query + update + drop, binary put/get ×2, value put/get) | feature_mainmemNoFiles |
|---|---|---|---|
| pristine head | PASS | FAIL: `BaseXException: Command is not available in main memory mode.` (NO_MAINMEM) | FAIL (same cause) |
| temp-dir shortcut | PASS | **PASS** | **FAIL**: new files `/tmp/basex-mem…/raw/b.bin`, `raw/c.bin`, `values/v.basex`, `swl.basex`, … |

Conclusion: without the "no disk representation" promise the idea is **SHORT** (35 lines). With it, the shortcut dies
on one fair test whose basis is the maintainer's own documented nature of main-memory databases.

**Next shortcut (estimated, not built):**
- Full-text without files: a byte-array storage behind `DataAccess`/`DataOutput` (≈ 250–400) + wiring FTSegmentWriter,
  FTSegment, FTList, FTIndex.drop/size, IndexBuffer/FTBuffer log (≈ 150–250) → **≈ 400–650 lines**; or a native
  in-memory full-text index beside `MemValues` with positions, wildcards, fuzzy and updates → ≈ 600–900.
- Resources without files: an in-memory binary/value store + rewiring ~15–20 of the 32 resource files → **≈ 400–600**.
- Total **≈ 800–1,250 lines in ~20–30 files**, inside the approved range (+770 … +5,364).

### Length forecast (reference/long-horizon-256k.md §3)

| item | result |
|---|---|
| 1. Layers reworked | 5: storage I/O, full-text index, update log, data layer, resources (G3) |
| 2. Reading load (measured line counts) | data/io core 4.9K; full-text stack 10.8K in 86 files of which ≈ 5–6K is necessary; resource + guard code 13.7K in 53 files of which ≈ 4–5K is necessary; tests to read ≈ 2–3K. **Necessary ≈ 14–19K lines ≈ 140–190K tokens** |
| model | 69K + 1.16 × (140–190K) = **231–289K** |
| 3. Modes | MAINMEM vs disk, UPDINDEX on/off, 7 FT options, commands vs XQuery, binary vs value |
| 4. Shortcut test | temp-dir shortcut measured at 35 lines and killed by the R9 test; next shortcut ≈ 800–1,250 lines |
| 5. Language weight | Java (highest) |
| 6. **Verdict** | **EDGE** — the lower half of the range does not compact (≤ ~247K). Needs the site's Predicted Orion run length without a < 200K warning, then **one Orion quick check first** |

### Disposable failing probe + passing control (step-2 requirement)

Run at `15d4e61884af` in a disposable clone (`probe/`, removed after the run):

```
mvn -B -pl basex-core clean test -Dtest=MainMemParityProbeTest -Dsurefire.failIfNoSpecifiedTests=false
```
- control `control_disk` (scenario with MAINMEM=false): **PASS**
- probe `feature_mainmem` (same scenario, MAINMEM=true): **FAIL** at `CREATE INDEX fulltext` with
  `BaseXException: Command is not available in main memory mode.` — the feature reason, not environment.

### Risks

1. **Repo fit / Scope Gate (high)**: maintainer said main-memory dependencies were reduced on purpose, and made the
   resource limitation explicit 13 days before the head. Not a rejection, but the Scope Gate may read it as one.
2. **Coherence (medium)**: full-text and resources are two halves; DQ may count them as two asks. The unifying promise
   is "everything a disk database stores, without a disk representation", closed by the G2 table.
3. **Length (medium)**: EDGE; the FT-only narrowing would be SHORT, so the resources half is load-bearing for length.
4. **Upstream collision (medium)**: maintainer is active in full-text code (Oct–Nov 2026).
5. **R9 evasion (low)**: unlinked temp files; mitigated by an open-fd check.

### Disposition

**AVAILABLE (EDGE, gated)** — absent at head, no implementing PR or fork, no explicit maintainer rejection, oracle is
the disk twin, 9 requirements, probe red for the feature reason with a green control. Gate note: **one Orion quick
check first**, and a 0.5-token prechecks probe (PLAYBOOK step 3) before any build; drop on a Scope Gate "misfit".

## 7. Ranking of AVAILABLE ideas

1. main-memory parity — only available idea; EDGE.

## 8. Open facts

- Site block list / per-repo task caps / existing Olympus tasks on BaseX: unknown until prechecks.
- Predicted Orion run length: unknown until prechecks.

## 9. Run changes

- 2026-12-02: first Stage 00 record for this repo. Idea "main-memory parity" analysed, collapse probe run
  (35-line shortcut, killed by the no-files test), disposable probe and control run and removed.
