# Repo shortlist — 2026-12-02 (PLAYBOOK step 1, partial step 2)

Checked with `scripts/repo_gate.py` (clone fallback), GitHub pages for stars, and a code probe for each lead.
Not checked: site block list / task caps, forks of each repo (first job of Stage 00), predicted Orion length.

## Picks

| # | Repo | Lang | Stars | Licence | Last commit | Root AI markers | Lead (probed) |
|---|---|---|---|---|---|---|---|
| 1 | hickory-dns/hickory-dns | Rust | 5.4k | Apache-2.0 / MIT | 2026-11-30 | none | DNS Cookies (RFC 7873 + RFC 9018) across proto, server and resolver |
| 2 | BaseXdb/basex | Java | 768 | BSD-3-Clause | 2026-11-29 | none | full-text index for main-memory databases |
| 3 | orientechnologies/orientdb | Java | 5.0k | Apache-2.0 | 2026-11-30 | none | no strong lead yet (MATCH NOT gaps look local) |

### 1. hickory-dns — DNS Cookies

**Length forecast (added 02:20): EDGE leaning SHORT — do not start Stage 01 on this idea.**
- Grep lands on the choke points directly: outgoing requests go through `NameServer::send`
  (`crates/resolver/src/name_server.rs:155`), responses get their EDNS in one place
  (`crates/server/src/zone_handler/message_response.rs:507`), and `EdnsCode::Cookie` / `BADCOOKIE` already exist.
- Minimal shortcut estimate: cookie option type (~80 lines) + server cookie and check (~200) + client cookie and
  BADCOOKIE retry in `NameServer::send` (~200) ≈ 500 lines in ~6 files: "one path per layer".
- Necessary reading ≈ 6-8K lines (~70-90K tokens) → model 69K + 1.16 × read ≈ 150-175K: no compaction expected.
- Widening to every transport (h2.rs builds EDNS in 6 places) is repetitive transcription, not depth.
- Better lead in the same repo: real IXFR (journal history in the sqlite store, in-memory serial history, multi-message
  TCP streaming, client-side apply, fallback to AXFR; oracle = applying the diffs to the old zone equals the new AXFR).
  Needs its own forecast before it counts.

- Evidence: `crates/proto/src/rr/rdata/opt.rs` knows `EdnsCode::Cookie` but its own test decodes the option as
  `EdnsOption::Unknown(10, ...)`; `BADCOOKIE` exists only as a response code (proto, net error mapping, server metrics).
  No server cookie generation/validation, no client cookie handling in the resolver.
- Layers: proto (COOKIE option type, malformed-length rules), server (RFC 9018 server cookie, validation, BADCOOKIE,
  TCP behaviour), resolver/net (client cookie per server, remember server cookie, retry on BADCOOKIE).
- Oracle: RFC 9018 test vectors (exact server cookies from fixed inputs) + RFC 7873 §5 response rules; a hickory client
  against a hickory server in-process.
- Risks: the `domain` crate (NLnet Labs) implements cookies — another project, not a fork, but read it for Scope Gate
  "publicly solved" risk; tests need an injectable clock for the timestamp window; keep ≤ 10 requirements.
- Second lead in the same repo: real incremental IXFR (RFC 1995) — the sqlite store answers IXFR like AXFR today.

### 2. BaseX — main-memory full-text index
- Evidence: `MemData.createIndex` throws `NO_MAINMEM` for `FULLTEXT` (line 88) while TEXT/ATTRIBUTE/TOKEN use `MemValuesBuilder`.
- Note: the disk full-text index is updatable (`FTBuffer extends IndexBuffer`), so the in-memory one must stay correct after updates.
- Main risk: collapse via an in-memory `DataAccess`/`DataOutput` shim that reuses `FTBuilder`/`FTIndex` — measure first.

### 3. orientdb — repo is strong, idea still open
- Java multi-model DB, very active (288 commits by the lead maintainer since June).
- `OMatchExecutionPlanner.manageNotPatterns` rejects three NOT-pattern shapes, but the fix sits in one method: likely SHORT.
  ArcadeDB is an OrientDB descendant: check it for this and any other lead (public-implementation risk).

## Leads disqualified today (do not retry)

| Repo | Lead | Why |
|---|---|---|
| nickel-lang/nickel | `rec force` / `rec default` recursive priorities | disabled on purpose since 1.2.0, maintainers say semantics must be rethought (RFC005): no fair oracle, Scope Gate "removed on purpose" |
| gluesql/gluesql | transactions for Memory/SharedMemory storage | collapses: clone state at BEGIN, restore at ROLLBACK |
| graphhopper/graphhopper | `custom_model` on `/spt`, `/isochrone`, `/match` (#2261) | mostly request plumbing around one shared weighting factory |
| oxigraph/oxigraph | JSON-LD `@list` / `@json` generation | one crate, one layer |

## Repos rejected by the gate today

opa, tinkerpop (AGENTS.md restricts AI contributions) · pebble, gitoxide (AI folders) · xodus (no commit in 12 months) ·
go-git, jackrabbit-oak (two or more weak markers: borderline) · nickel, starlark-rust, jOOQ, commons-jexl pass the
gate but no lead found yet.

## Update 02:40 — BaseX widened to "main-memory parity" (length forecast: LONG on paper)

Outcome: a main-memory database behaves like a disk database, without any disk representation: it can build, use, drop
and keep current a full-text index, and it can store, list, rename, delete, read and export binary and value resources.
Oracle: the same commands and queries on a disk database (ladybug shape: a second storage mode equal to the first).

Evidence of the gaps at head 2026-11-29: `MemData.createIndex`/`dropIndex` throw `NO_MAINMEM` for FULLTEXT;
`Builder` throws `NO_MAINMEM` without a binaries dir; `DbGetValue`/`DbNew` throw `DB_MAINMEM_X`; `DBAdd` refuses
non-XML input in memory; `BinaryPut` errors on in-memory data.

Length forecast:
- Layers reworked: full-text index (1.9K lines, file-bound `DataAccess`/`DataOutput`, updatable `FTBuffer`), index update
  path (`IndexBuffer` 400, `MemValues` sibling), data (`Data`/`MemData`/`DiskData`), full-text query and lexer
  (`query/expr/ft`, `util/ft`, `StopWords` has a main-memory branch), resources (~4K lines in ~25 files, all `IOFile`
  based: commands, `db:` functions, update primitives, export, `Resources`/`Binaries`).
- Reading load ≈ 12-15K lines of Java ≈ 150-200K tokens → model 69K + 1.16 × read ≈ 240-300K: one compaction expected.
- Collapse probe (thought experiment, not yet run): the cheap shortcut is "give main-memory databases a temp directory".
  It collapses both halves, so the description must promise "no disk representation" (already the documented nature of
  main-memory databases) and a test must observe that nothing is written under DBPATH or the temp dir.
- Verdict: LONG on paper. Confirm with the site's Predicted Orion run length (prechecks probe) and one Orion quick check.

Risks:
- Maintainer stance (basex-talk, Christian Grün): "Step by step, we reduced internal main memory dependencies, as we would
  have to implement many things twice" — not a rejection, but a repo-fit argument the Scope Gate may use.
- Issue #948 ("Open databases in main memory when MAINMEM=true") was closed in favour of `db:open('db') update {}`:
  keep that out of scope (do not promise opening existing databases in memory).
- Requirement budget: FT build/drop/options, FT queries identical, FT after updates, binary resources, value resources,
  listing/rename/delete, export, errors identical, no disk representation ≈ 9.

## Update 02:55 — long-horizon-256k.md §3 checklist for BaseX main-memory parity

| §3 item | Status | Result |
|---|---|---|
| 1. Layers reworked | measured (code read) | full-text index (1.9K, file-bound), index update log (`IndexBuffer`, file-bound), data layer, full-text query/lexer, resources (~4K lines / ~25 files, `IOFile`-bound) |
| 2. Reading load | estimated from file sizes | 12-15K lines Java ≈ 150-200K tokens → model ≈ 240-300K |
| 3. Modes | listed | main-memory vs disk twin; UPDINDEX/AUTOOPTIMIZE on/off; full-text options (stemming, case, diacritics, language, stopwords, wildcards, fuzzy); binary vs value resources; commands vs `db:` functions; export |
| 4. Shortcut test | **static only, not run** | "temp directory" shortcut: `MetaData(MainOptions)` passes `dir = null` (line 145); giving it a temp dir + removing ~8 guards + `FULLTEXT -> new FTBuilder(this)` in `MemData` ≈ 40-60 lines makes both halves work. **Without a "no disk representation" sentence the idea is SHORT.** With it, the next shortcut is an in-memory variant of `DataAccess` (final, 862 lines, RandomAccessFile-bound) + `IndexBuffer` log + an in-memory resource store replacing `IOFile` in ~25 files: real work |
| 5. Language weight | Java | highest in the corpus |
| 6. Verdict | | **LONG on paper, conditional** on the "no disk representation" promise and a test that observes no files; not run here because Maven Central is blocked in this sandbox |

To finish item 4 for real (on a machine with Maven): build at the pin, implement the temp-dir shortcut in a disposable
branch, count lines, confirm it passes FT + binary scenarios; then confirm a no-files test kills it.

## Update 03:50 — second scout (shapes (a) DB-mode parity and (b) compiler/VM only)

Gate runs: `scripts/repo_gate.py` on 36 repos. Forks searched by default-branch commit messages (compare API) before any
shortcut. Shortcuts built and run for real on disposable branches; diffs kept next to each checkout.

### Finalist (1): boa-dev/boa — ES decorators + `accessor` (Rust, 7.7k, MIT, head 2d8a534c 2026-11-24)

- Gap: no decorator code at all; `test262_config.toml` lists `decorators` under pending proposals.
  Upstream: 0 issues / PRs / branches. Forks: 348 pushed since 2025-06, 38 ahead of main, 0 decorator commits
  (largest fork ieee0824/boa, 303 ahead, scanned in full).
- Oracle: proposal semantics, checked against a twin (the same class with the decorator applied by hand) run on Boa
  itself. test262 has only ~20 decorator files (syntax), so it cannot be the main oracle.
- **Measured shortcut** (`boa-dev__boa/probe-decorators-shortcut.diff`, probes in `boa-dev__boa/probe-js/`):
  `@` token + decorator lists on methods/class + application in `bytecompiler/class.rs` = **157 lines, 7 files**.
  Passes: public/static method, getter, class decorators, stacking order. Fails: `addInitializer`, field decorators,
  `accessor` (syntax error), private elements + `context.access`.
- Layers a full solution reworks: lexer/parser (class_decl 1,299 · statement 1,050 · export 371), AST (class 903 ·
  visitor 712 · scope_analyzer 2,581 · printer), bytecompiler (class 724 · mod 2,841), runtime (function 1,227 instance
  fields/initializers · private element opcodes ~830 · jsobject 1,339).
- Reading ≈ 13-15K lines ≈ 130-150K tokens → model ≈ 220-245K before the code it writes.
- Cheapest full route: a parser-level desugar plus a JS helper (Babel/TS style). It skips the VM and is the main length risk.
- **§3 verdict: EDGE.** Needs one Orion quick-check first. Build 4 min (debug CLI).

### Measured and discarded

| Repo / lead | Shortcut measured | Result |
|---|---|---|
| dolthub/doltgresql — `CREATE/REFRESH MATERIALIZED VIEW` | CTAS + hidden view with the query + REFRESH = DROP + CTAS: **56 lines, 3 files** (`dolthub__doltgresql/probe-matview-shortcut.diff`) | passes contents = SELECT, joins/aggregates, refresh, per-branch commits → **SHORT** |

### Disqualified without a build (do not retry)

| Repo / lead | Why |
|---|---|
| boa-dev/boa — explicit resource management (`using`) | open upstream PR #5079 + issue #4445 |
| traefik/yaegi — range-over-func (#1743) | engine replaced by yaegi v2 (go/types based, Go 1.26/1.27) on 2026-11-12 |
| rune-rs/rune — or-patterns / pattern features | or-patterns merged 2026-11-09 (#1055) |
| luau-lang/luau — classes / export RFCs | being built upstream behind `DebugLuauUserDefinedClasses` / `LuauExportValueSyntax` |
| apple/pkl — accepted SPICEs | all accepted SPICEs implemented; varargs (#1155) has no settled syntax; nested types (#563) maintainer "bearish" |
| cue-lang/cue — proposals | all open proposals are Discuss/NeedsDecision (author-invented policy) |
| nutsdb/nutsdb — in-memory mode | removed on purpose upstream; engine ~11K lines (too little to read) |
| dgraph-io/badger — InMemory parity | already at parity (only value-log GC refused) |
| dolthub/doltgresql — statement-level triggers + transition tables | one execution iterator (`trigger_execution.go` 311 lines): collect rows + temp table = one path per layer |

### Gate results (new today)

Eligible: boa, hyrise (C++; full rebuild of encoding headers too slow for test.sh), nutsdb, expr, starlark-go, cue,
gopher-lua, tengo, rune, go-mysql-server, doltgresql, gojq, luau, badger, pkl, kcl, steel, koto.
Check: immudb, javaparser (licence by hand), sqlc (CLAUDE.md), redb (AGENTS.md + CLAUDE.md), gleam (AI policy in
CONTRIBUTING), hugegraph / xgo (AGENTS.md), slang (AI policy), lobster (no licence detected).
Reject: rhino (MPL-2.0 + two weak markers), h2 (MPL/EPL), noir / cairo / turso / iotdb / daScript / groovy (AI folders),
souffle (UPL-1.0), inko (MPL-2.0), risinglight / chai (no commit in 12 months), eclipse-store (stars, EPL).
Not explored yet: kcl-lang/kcl (Rust config language: parser → resolver → evaluator → fmt/LSP), mattwparas/steel.
