# LEDGER — basex-mainmem-parity

Private authoring record. Never upload. Never copy into the repo.

## Requirements (<= 10)
| R# | observable promise | sentence in meta.md (quote) | basis (SELECTED / REPOSITORY / AUTHORITY) |
|---|---|---|---|
| R1 | the full-text index is built on a main-memory database by FTINDEX at creation, CREATE INDEX and optimizing with the option on; dropped the same ways; INFO INDEX / INFO DB / db:info report it like the disk counterpart | "It can be removed the same ways, and `INFO INDEX`, `INFO DB` and `db:info` indicate its presence as they do for the disk equivalent" | SELECTED (routes: REPOSITORY) |
| R2 | full-text expressions and `ft` functions return the disk counterpart's results for every language/stemming/case/diacritics/stop-word setting, wildcards and fuzzy | "full-text expressions and the `ft` functions return the same results as the disk equivalent" | SELECTED (oracle: disk counterpart) |
| R3 | full-text results stay equal to the disk counterpart after document add/replace/delete and node updates, UPDINDEX on and off, and after optimize | "This holds after documents are inserted, updated or deleted, after node updates with and without `UPDINDEX`, and after a subsequent `OPTIMIZE`" | SELECTED |
| R4 | binary resources: store, read, replace, rename, delete via commands and db functions like disk | "Binary and value resources may be added, written, retrieved, overwritten, moved and removed using the corresponding commands and `db` functions" | SELECTED |
| R5 | value resources: store, read, replace, delete like disk (value rename untested: disk oracle bug, see Known gaps) | "Binary and value resources may be added, written, retrieved, overwritten, moved and removed" | SELECTED |
| R6 | listings (DIR, db:dir, db:list, db:list-details), INFO DB / db:info counts and EXPORT / db:export show resources like the disk counterpart | "They appear in listings and resource details, are counted in the database information, and binaries are exported as on the disk equivalent" | SELECTED |
| R7 | a document, binary or value at the same path is handled as on disk (replacement across kinds, rename onto a path) | "Where a document, binary or value is stored under the same path, it is treated as on the disk equivalent" | REPOSITORY (disk rules) |
| R8 | every refusal raises the disk counterpart's error code | "wherever the disk equivalent fails with an error here, the main-memory database fails with the same error" | REPOSITORY |
| R9 | no file is created under DBPATH or the temp dir while a main-memory database is in use (incl. files deleted again); exports write only to their target | "No new files will appear under the database path or within the temp folder while it is in use, even if they are immediately removed. Files are only produced by an export (`EXPORT` or `db:export`), and only into the target path" | SELECTED + maintainer statement "no disk representation" |

## Rule matrix (every authored test id appears exactly once here)
| test id | R# | oracle | base-red reason | wrong implementation it kills |
|---|---|---|---|---|
| fullTextIndexLifecycle | R1 | disk twin (same commands/queries) | CREATE DB with FTINDEX and CREATE INDEX FULLTEXT fail with NO_MAINMEM | index built by one route only; drop or optimize routes not wired; INFO/db:info not reporting it |
| fullTextIndexOptions | R2 | disk twin, 32 combinations of language x stemming x case x diacritics x stop words | CREATE DB with FTINDEX fails | index ignoring language/stemming/case/diacritics/stop words; wildcard/fuzzy/phrase search not supported |
| fullTextIndexIncludes | R2 | disk twin, FTINCLUDE x FTMIXED | CREATE DB with FTINDEX fails | index ignoring included elements or mixed content ("identical settings") |
| fullTextIndexUpdates | R3 | disk twin, UPDINDEX on/off, document and node updates, OPTIMIZE | CREATE DB with FTINDEX fails | index built once and not maintained; stale or missing hits after updates |
| fullTextIndexHistories | R3 | disk twin, 4 seeds x UPDINDEX on/off, 40 random updates, small segment threshold | CREATE DB with FTINDEX fails | broken segment writes, merges, renames or buffer logs in main memory |
| binaryResources | R4 | disk twin | BINARY PUT fails with NO_MAINMEM, db:put-binary with db:mainmem | binaries stored but not readable, replaceable, renamable or deletable through commands and functions |
| rawResources | R4 | disk twin (raw ADD, db:add binary/value/raw parser, CREATE DB with ADDRAW) | ADD with raw parser fails with NO_MAINMEM, db:add with db:mainmem | raw input and db:add of resources still refused ("added") |
| valueResources | R5 | disk twin | db:put-value fails with db:mainmem | values not stored, not replaced, map form of db:get-value missing, delete not wired |
| resourceListings | R6 | disk twin (DIR, db:dir sorted, db:list, db:list-details, INFO DB, db:info, db:type/content-type/exists) | BINARY PUT fails | resources stored but missing in listings, details or counts |
| resourceExport | R6 | disk twin (EXPORT, db:export; documents and binaries only) | BINARY PUT fails | binaries not exported |
| samePath | R7 | disk twin | db:put-binary fails with db:mainmem | documents, binaries and values at one path not replacing each other as on disk; REPLACE false ignored |
| resourceErrors | R8 | disk twin (error codes only) | db:put-binary fails with db:mainmem, so the codes differ | different error codes for missing resources, directory paths, file parents, conflicts, renames |
| noFiles | R9 | WatchService on DBPATH and the temp folder (creations seen even if removed), database directory absent; disk twin for results | CREATE DB with FTINDEX fails | temp-directory shortcut (35 lines, measured at Stage 00); spill files; temporary databases on disk |

## Blind read (fresh subagent, description + clean repo only)
2026-12-02, fresh general-purpose subagent, inputs: meta.md v1 + clean clone at the pin (no tests, no target/).
15 behaviours listed, matching R1-R9 (it also found the FT split files and streamed temp files on its own).
| # | phrase | UNSURE reading | resolution |
|---|---|---|---|
| B1 | "by optimizing with the option turned on" | does it include OPTIMIZE ALL? | OPTIMIZE ALL refuses every main-memory db at the pin (OptimizeAll.java:83). Text now says `OPTIMIZE` and `db:optimize`; OPTIMIZE ALL named out of scope |
| B2 | "Wherever the disk counterpart raises an error" | every op (copy, alter, backup) must succeed? | text now says "for any of this"; no test outside R1-R9 operations |
| B3 | "database information ... the way the disk counterpart does" | INFO DB SIZE equals the disk size? impossible | text now says "database information counts them"; tests never compare SIZE or other byte sizes of the database |
| B4 | "resource details" | value size = serialized length as on disk? modified-date? | SURE-ENOUGH for size (disk counterpart); tests compare resource type, content type and size, never modified-date |
| B5 | "every ... stop word setting" | snapshot the stop-word file vs re-read it | no test changes the stop-word file after indexing |
| B7 | thesaurus | needs a main-memory thesaurus index? | not stated, not tested |
Blind read 2 (2026-12-02, fresh subagent, meta.md v3 = author's v2 merged): 12 behaviours, all inside R1-R9.
| # | phrase | UNSURE reading | resolution |
|---|---|---|---|
| C1 | "report it as they do" | presence only vs byte-equal INFO INDEX text (Size/segments come from file lengths) | text now "indicate its presence"; tests compare presence only (db:info ftindex, INFO DB FTINDEX, INFO INDEX "not available" vs entries) |
| C2 | FTINDEX flag after updates without UPDINDEX (ftadopt rule in MetaData.update) | must the flag follow disk? | tests compare full-text RESULTS after updates, never the flag after updates |
| C3 | "written ... corresponding commands" | does it cover ADD / CREATE DB with raw input and db:add of binaries? | text now "added, written, ..."; tests do cover raw ADD and db:add (needed anyway: contract-superseded CommandTest.addBinaryMainMem, DbModuleTest.addMainMem) |
| C4 | value node identity (`is` after db:get-value) | copy vs reference | never tested |
| C5 | value size in resource details (= serialized .basex length on disk) | serialized length vs other | tests compare value type and content type only; size compared for binaries only; modified-date never |
| C6 | "counted in the database information" | counts vs SIZE | counts only (BINARIES, VALUES) |
| C7 | "exported as on the disk equivalent" silently excludes values (Export copies raw/ only) | export values or not | text now "binaries are exported as on the disk equivalent"; tests check exported documents and binaries only, never the absence of values |
SURE-ENOUGH items (B6 languages, B8 values not exported, B9 index state after updates follows disk, B10 MAINMEM route) are settled by the disk counterpart.
Wording notes taken: the "disk counterpart" definition stays (house style: define a term, reuse it). Option list stays (modes, WHAT).
"including files that are deleted again right away" stays: it is the outcome that kills the measured 35-line temp-dir
shortcut. Stage 02 must make it observable (watch DBPATH and the temp dir during the scenario, not only diff before/after).
| item the reader would build / UNSURE point | action (sentence fixed / test dropped / accepted risk) |
|---|---|

## Crossing table (every clause x every named mode, run on the reference)
| clause | mode | reference result | ok? |
|---|---|---|---|

## Mutation gate
| id | family (A wrong / B correct-different / U accepted gap) | mutation | expected | observed (test that died) |
|---|---|---|---|---|
| A1 | A | temp file created and removed whenever an in-memory file is written | die: noFiles (+ watch in all) | died: all 13 |
| A2 | A | headline path only: full-text index works, put-binary/BINARY PUT still refused | die: resource tests | died: binaryResources, valueResources, resourceListings, resourceExport, samePath, resourceErrors, noFiles |
| A3 | A | resources only: CREATE INDEX FULLTEXT still refused | die: full-text tests | died: fullTextIndexLifecycle, Options, Includes, Updates, Histories, noFiles |
| A4 | A | index built once, updates not applied (no finishUpdate) | die: fullTextIndexUpdates/Histories | died: fullTextIndexUpdates, fullTextIndexHistories, noFiles |
| A5 | A | stemming ignored for main-memory indexes | die: fullTextIndexOptions | died: fullTextIndexOptions |
| A7 | A | resources missing in DIR and db:dir | die: resourceListings | died: resourceListings |
| A8 | A | binaries not exported | die: resourceExport | died: resourceExport |
| A9 | A | resources of another type at the same path not deleted | die: samePath | died: samePath, binaryResources, valueResources, noFiles |
| A10 | A | no error for a resource stored below a file | die: resourceErrors | died: resourceErrors |
| A11 | A | config-only: MAINMEM ignored, CREATE DB builds a disk database | die: all (database directory, watch) | died: all 13 |
| A12 | A | segment renames lost in main memory | die: fullTextIndexUpdates/Histories | died: fullTextIndexUpdates, fullTextIndexHistories, noFiles |
| A13 | A | RENAME moves a directory into its own subdirectory (SQ probe finding, fixed in MemFiles.move) | die: resourceErrors | died: resourceErrors |
| B1 | B | exact growth of in-memory files | pass | passed 13/13 |
| B2 | B | directory entries listed in reverse order | pass | passed 13/13 |
| B3 | B | INFO DB SIZE reports the size of the files in main memory | pass | passed 13/13 |
| B4 | B | value resources report size 0 | pass | passed 13/13 |
| U1 | U | stop words re-read from the file instead of the snapshot | not tested (file never changes during a test) | - |
| U2 | U | value rename (disk oracle drops the .basex suffix) | not tested | - |
| U3 | U | modified dates, directory sizes, value sizes | not compared | - |
| U4 | U | disk deletes a binary file when a missing path below it is deleted (IOFile.deleteEmpty deletes a file parent) | not tested; main memory keeps the file | - |
| U5 | U | state after an update that fails while applying several renames (DBRename applies in HashMap order) | not tested | - |

## Known gaps (family U, priced levers ready)
- Disk oracle bug 1 (pre-existing, upstream): `db:rename` of a value resource on a disk database drops the `.basex`
  suffix (file `values/v/y` instead of `v/y.basex`); afterwards `db:dir`/`db:list` throw
  StringIndexOutOfBoundsException in `ResourceType.dbPath`. The disk twin cannot be the oracle for value rename.
  Decide at Stage 01: leave value rename out of the text, or state it (then the solution fixes the disk side too).
- Contract-superseded tests (go in test.patch at Stage 02): `CommandTest.addBinaryMainMem`, `DbModuleTest.addMainMem`.

- Pre-existing disk bug (not tested): `PUT` with `PARSER raw` crashes with IndexOutOfBoundsException (empty clip), on disk
  and in main memory alike. Found when the superseded CommandTest.addBinaryMainMem leaked PARSER raw.
- Test constraints from the blind reads: db:dir entries are sorted (disk order is filesystem order); value sizes,
  modified dates, INFO DB SIZE and directory sizes are never compared; value rename is never tested.
- Every test also checks R9 (watch in compare()); the R9 row is the dedicated heavy case.

## Solution map
| R# | public route | semantic owner | code | evidence |
|---|---|---|---|---|
| R1 | CREATE DB + FTINDEX, CREATE/DROP INDEX, OPTIMIZE, db:optimize, INFO INDEX/DB, db:info | MemData.createIndex/dropIndex/finishUpdate | MemData builds FTBuilder like DiskData; index files live in MetaData's MemFiles | fullTextIndexLifecycle |
| R2 | contains text, ft:search/count/tokens/mark | FTIndex/FTSegment/FTList (unchanged logic) | DataAccess over MemFile (Storage seam); MetaData.access/output/input/length/exists; StopWords snapshot in memory | fullTextIndexOptions, fullTextIndexIncludes |
| R3 | XQUF updates, ADD/PUT/DELETE, db:add/put/delete, OPTIMIZE, UPDINDEX | SegmentedIndex/IndexBuffer/IndexSegment | log append/truncate/read, segment rename/orphans/drop by name through MetaData; MemData.finishUpdate flushes indexes like DiskData | fullTextIndexUpdates, fullTextIndexHistories |
| R4 | BINARY PUT/GET, RENAME, DELETE, raw ADD, CREATE DB ADDRAW, db:put-binary/get-binary/rename/delete/add | Resources, Binaries, update primitives | memory routes over MemFiles at the disk-relative paths raw/...; Builder.binary writes into memory; DBNew builds in memory for main-memory targets | binaryResources, rawResources |
| R5 | db:put-value/get-value/delete/add | DBPut, DbGetValue, Resources | values/....basex in MemFiles, read through IOContent | valueResources |
| R6 | DIR, db:dir, db:list, db:list-details, INFO DB, db:info, EXPORT, db:export | Binaries.paths/children, MetaData.resources/diskStats, Export | memory listings and counts; export copies memory binaries | resourceListings, resourceExport |
| R7 | same-path replacement across documents/binaries/values | DbNew.putFile/deleteFiles, BinaryPut, Resources.delete | Resources.exists/io/delete shared by disk and memory | samePath |
| R8 | error codes | existing checks reused; MemFiles.create/move refuse a file parent like the file system | IOException -> FOUP0002 / NAME_INVALID as on disk | resourceErrors |
| R9 | no files | MetaData (dir == null -> MemFiles) | no temporary database, no spill builder, no index files on disk for main-memory targets | noFiles + watch in every test |

## Predictions (write BEFORE every paid step)
| date | step | prediction | actual | lesson |
|---|---|---|---|---|
| 2026-12-02 | Step 3 novelty probe (Prechecks only, 0.5) | plagiarism PASS (distinct idea, no score >= 0.9); Predicted Orion run length: no < 200K warning, ~55 % confident (EDGE idea, 158-word sketch); repo compliance PASS; test patch sanity PASS; Dockerfile guidelines PASS or one warning on the extra JDK 21 next to the base image JDK | plagiarism PASS (LLM review ran, PASS); length PASS, no warning; repo PASS; Dockerfile WARNING on the JDK 21 download; test patch FAIL because `xyz` was uploaded instead of probe/test.patch | Gate items right. Base image (registry config) = OpenJDK 17 + Temurin 25.0.3+9 + Maven 3.9.9; check the base image config before adding any toolchain |

## Runs
| run | agent | verdict | seq | compacted | failed tests | family | fair? |
|---|---|---|---|---|---|---|---|

## History (append-only: every upload fingerprint, what changed, what went stale)
- 2026-12-02: Step 3 novelty probe prepared (not uploaded). `probe/`: Title.txt, Category.txt, Sketch.md (158 words,
  desc_lint OK), test.patch (test.sh 100755 + MainMemDatabaseef072fTest.java, 3 tests). Dockerfile at problem root
  (Temurin 21.0.13.1+2, Maven 3.9.16, checksummed; repo /opt/m2). Local offline proof without docker (no daemon):
  empty Maven repo warmed with the Dockerfile's exact steps, then clean pristine clone + test.patch, `mvn -o`:
  base 185/185 PASS, new 3/3 FAIL for the feature reason (NO_MAINMEM at CREATE INDEX FULLTEXT, DB_MAINMEM_X on
  put-binary/put-value), disk twin branch green in all 3. Image build itself UNPROVEN.
- 2026-12-02: Step 3 prechecks read (site/prechecks-probe-2026-12-02.md). Gate GREEN: plagiarism PASS (LLM review
  PASS), Predicted Orion run length no warning, repo PASS. Test patch FAIL was the placeholder `xyz` upload; solution
  patch empty by design. Dockerfile WARNING on the JDK 21 download → base image config read from the registry:
  OpenJDK 17 (default) + Temurin 25.0.3+9 (/opt/jdk-25) + Maven 3.9.9; BaseX CI runs Temurin 21 and 25. Dockerfile
  switched to the preinstalled JDK 25 + Maven 3.9.9 (no downloads); JDK 21 variant kept in probe/Dockerfile.jdk21.
  Local offline proof with Temurin 25.0.3+9 + Maven 3.9.9 (warm on pristine, then test.patch): base 185/185 PASS,
  new 3/3 FAIL (feature reason). Image build still UNPROVEN (no docker daemon).
- 2026-12-02: Stage 01 drafted. Title/Category/meta.md written (337 words, 14 sentences, 4 paragraphs, desc_lint OK,
  leak_scan OK). Humanizer (embedded, prompt-style.md): removed a self-referring opener and a clipped negative tail.
  Blind read: 4 UNSURE items fixed in the text (B1-B3) or kept out of tests (B4-B7). Waiting for the author's read.
- 2026-12-02: author sent v2 of the description (drafts/meta.v2-author.md: 316 words, 16 sentences, lint WARN 16
  sentences + hint word "included"). Merged into v3 keeping the author's voice, restoring 9 load-bearing points
  (ft functions not only "matches", error-code parity, INFO reports, counts not sizes, path not "key", db:export,
  "while it is in use", OPTIMIZE ALL wording, one stable term "disk equivalent"); 14 sentences. Blind read 2 → v4
  (drafts/meta.v4-final.md = meta.md): 340 words, 14 sentences, desc_lint OK, leak_scan OK.
- 2026-12-02: Stages 02-03. Reference: in-memory file store (Storage/MemFile/MemFiles) behind DataAccess and MetaData
  by-name file operations; full-text index code shared unchanged; resource sites routed to the store; 42 files,
  +~1,080 lines. Tests: MainMemDatabaseef072fTest (13 tests, disk twin + WatchService), CommandTest.addBinaryMainMem
  and DbModuleTest.addMainMem removed (contract superseded, covered by rawResources). Bugs found on the way: own
  regression in db:get-value map form (value and directory with the same name) fixed; pre-existing raw PUT crash noted.
  Mutation gate rerun without concurrent JVMs: 11 A died on named tests, 4 B passed. new x3 green.
- 2026-12-02: SQ cross-product probe (work/mutation, disposable SqProbeef072fTest, never in a patch): 24 full-text
  histories (80 updates, UPDINDEX/FTMIXED/AUTOOPTIMIZE varied, threshold 64) parity; 24 resource histories found
  (1) disk deleteEmpty deletes a file parent (U4, disk bug), (2) DBRename apply order after a failure (U5),
  (3) value-rename disk bug (U2), and (4) a real reference bug: RENAME of a directory into its own subdirectory
  succeeded in main memory. Fixed in MemFiles.move, test steps added to resourceErrors, mutant A13 dies on it.
  Probe rerun with U2/U4/U5 kept out: parity on all 48 histories.

- 2026-12-02: Step 5 frozen results (final test + solution files, sequential runs, no concurrent JVMs):
  tests-only new 13/13 red (feature reason, no compile error); tests-only base 967 passed + 1 pre-existing skip / 968;
  tests+solution base 967 + 1 skip / 968; tests+solution new 13/13 green x3. ledger_check OK (9 req, 13 tests).
  Evidence: work/proof/*.xml, work/mutation/results.tsv. Next: Step 6 (Stages 04-05, patches + Docker).

- upload fingerprint d72091eb35bd3403: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 3df5727e01025ddf; test.patch aa51e7f5804d71ae; solution.patch d3b87649090e95fa; Dockerfile 78736bf7730045c2; Base 2957ba144860dc08; Repo.txt 54800faf9e25435f; .tree.test 090b89aba01f9730f7d109ee53cb13d820cdd0c9; .tree.solution d82300fa71985cf4b13ffeafbab0ab23e3e8590f; .tree.combined dde1facf15f63c53d1cbb77a22352c73b1f08509
- 2026-12-02: Step 6 (Stages 04-05). Exported from repo/.olympus-owners (test 4 paths incl. test.sh 100755; solution 42
  paths; disjoint). IDE-generated Eclipse residue reverted (backup work/ide-residue/), apt prefs excluded.
  verify_patches ALL PASS (test/solution/test->sol/sol->test trees, 137221 bytes). Semantic binding re-run on
  patch-reconstructed pristine clones (git apply, mvn -o, uid 1000, no docker): test-base 967+1skip/968 rc0;
  test-new 13/13 red rc1 (all "Step N differs", feature reason); combined-base 967+1skip/968 rc0; combined-new 13/13
  rc0 (site/local-*.xml). local_gate.sh UNPROVEN: docker daemon inactive on this host (needs sudo). The current
  Dockerfile (Temurin 25 from the base image, sha 78736bf7730045c2) has never been built: the probe precheck built the
  JDK 21 variant (probe/Dockerfile.jdk21). First site precheck = its first build; Stage 05 static review OK.
  Fingerprint d72091eb35bd3403. No site action taken.

- upload fingerprint a58f5b1bf77986dd: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 3df5727e01025ddf; test.patch aa51e7f5804d71ae; solution.patch d3b87649090e95fa; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt 54800faf9e25435f; .tree.test 090b89aba01f9730f7d109ee53cb13d820cdd0c9; .tree.solution d82300fa71985cf4b13ffeafbab0ab23e3e8590f; .tree.combined dde1facf15f63c53d1cbb77a22352c73b1f08509
- 2026-12-02: Stage 05 proven with docker (Docker Desktop 29.9.3; engine DNS set in ~/.docker/daemon.json because the
  VM resolver failed). First real build exposed a Dockerfile defect: root-owned target/ made uid 1000 fail resources
  copy ("Operation not permitted"), so every cell failed and test-new was red for the wrong reason. Fix: delete all
  target/ dirs before the final chmod (dependencies stay in /opt/m2; test.sh rebuilds offline). local_gate.sh fixed
  too (rc>=125 = container never ran; all-fail check now gates; temp dir under $HOME for Docker Desktop sharing).
  local_gate ALL 4 CELLS PASS (--network none, uid 1000): test-base 967+1skip/968 rc0; test-new 13/13 red rc1, all
  "Step N differs"; combined-base 967+1skip/968 rc0; combined-new 13/13 rc0. Fingerprint a58f5b1bf77986dd supersedes
  d72091eb35bd3403 (only the Dockerfile changed). No site action taken.
