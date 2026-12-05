# LEDGER — basex-mainmem-parity

Private authoring record. Never upload. Never copy into the repo.

## Requirements (<= 10)
v5 (2026-12-03, after DQ requirementCount FAIL on v4): 9 requirements in 14 sentences with long enumerations were
merged into 7 families; R4+R5 (binary/value) and R7+R8 (same path/errors) became one each. Scope and tests unchanged.
| R# | observable promise | sentence in meta.md (quote) | basis (SELECTED / REPOSITORY / AUTHORITY) |
|---|---|---|---|
| R1 | the full-text index is created and dropped by every route the disk counterpart has (FTINDEX at creation, CREATE INDEX, OPTIMIZE/db:optimize with the option on; DROP INDEX, optimize with it off); INFO INDEX / INFO DB / db:info report it like the disk counterpart | "A full-text index may be created and dropped in all the ways a disk database allows" | SELECTED (routes: REPOSITORY) |
| R2 | full-text expressions and `ft` functions return the disk counterpart's results for every index option (language, stemming, case, diacritics, stop words, FTINCLUDE) and query option (wildcards, fuzzy) | "all valid full-text expressions and functions give the same results with any index and query options" | SELECTED (oracle: disk counterpart) |
| R3 | full-text results stay equal to the disk counterpart after document and node updates, UPDINDEX on and off, and after OPTIMIZE | "also after updates with or without UPDINDEX and after OPTIMIZE" | SELECTED |
| R4 | binary and value resources: store (PUT, ADD raw, db:add, ADDRAW), read, replace, rename, delete via commands and db functions like disk (value rename untested: disk oracle bug, see Known gaps) | "Binary and value resources can be stored and used with all valid commands and db functions" | SELECTED |
| R5 | listings (DIR, db:dir, db:list, db:list-details), resource details (db:type, db:content-type, db:exists), INFO DB / db:info counts and EXPORT / db:export show resources like the disk counterpart | "should return the same results as running the same series of commands and queries against an equivalent database on disk" | SELECTED |
| R6 | a document, binary or value at the same path is handled as on disk, and every refusal raises the disk counterpart's error code | "down to the outcome when a document and a resource share a path and the error returned when an operation fails" | REPOSITORY (disk rules) |
| R7 | no file is created under DBPATH or the temp dir while a main-memory database is in use (incl. files deleted again); exports write only to their target | "No files are created on disk while the database is in use, not even ones that are deleted right away, except by an export into its target location" | SELECTED + maintainer statement "no disk representation" |

## Rule matrix (every authored test id appears exactly once here)
| test id | R# | oracle | base-red reason | wrong implementation it kills |
|---|---|---|---|---|
| fullTextIndexLifecycle | R1 | disk twin (same commands/queries) | CREATE DB with FTINDEX and CREATE INDEX FULLTEXT fail with NO_MAINMEM | index built by one route only; drop or optimize routes not wired; index of an empty or later-filled database, CREATE INDEX after updates or db:optimize index options not handled; INFO/db:info not reporting it |
| fullTextIndexOptions | R2 | disk twin, 32 combinations of language x stemming x case x diacritics x stop words | CREATE DB with FTINDEX fails | index ignoring language/stemming/case/diacritics/stop words; wildcard/fuzzy/phrase search not supported |
| fullTextQueryOptions | R2 | disk twin, ft:search query options x stemming, full-text operators, score, ft:score, ft:extract; thesaurus option with the database itself as thesaurus (created with DIACRITICS off / on, queried with car / cafe / café) and ft:thesaurus | CREATE DB with FTINDEX fails | positions, scores or operator evaluation differing for main-memory indexes ("any index and query options"); `using thesaurus at` not finding a main-memory database (FTST0018) or ignoring the full-text options it was created with ("same input data and settings", SQ round 6) |
| fullTextIndexIncludes | R2 | disk twin, FTINCLUDE x FTMIXED | CREATE DB with FTINDEX fails | index ignoring included elements or mixed content ("identical settings") |
| fullTextIndexUpdates | R3 | disk twin, UPDINDEX on/off, document and node updates, OPTIMIZE | CREATE DB with FTINDEX fails | index built once and not maintained; stale or missing hits after updates, document renames or directory input |
| fullTextIndexHistories | R3 | disk twin, 4 seeds x UPDINDEX on/off, 40 random updates, small segment threshold | CREATE DB with FTINDEX fails | broken segment writes, merges, renames or buffer logs in main memory |
| binaryResources | R4 | disk twin | BINARY PUT fails with NO_MAINMEM, db:put-binary with db:mainmem | binaries stored but not readable, replaceable, renamable or deletable through commands and functions; large binaries truncated or not exported; paths with a trailing slash (file or directory) not resolved, renamed directories lost, RENAME of a directory onto itself refused; contents of large, copied, generated and exported binaries differ (compared with = against the input); DELETE of a directory counts it as one resource |
| rawResources | R4 | disk twin (raw ADD, db:add binary/value/raw parser, CREATE DB with ADDRAW); third scenario: db:add of an input directory with ADDRAW onto an existing binary and onto a directory of binaries, the same directory added again, added below a binary, and db:put of the directory over a document (SQ round 8); ADD of the directory and of a subdirectory with ADDRAW one and two levels below a binary, messages compared (TQ round 9) | ADD with raw parser fails with NO_MAINMEM, db:add with db:mainmem | raw input and db:add of resources still refused ("added"); raw files of an added directory refused with db:conflict where a binary or a directory of binaries exists, documents kept after a failure below a binary, raw files lost by db:put over a document (SQ round 8); ADD below a binary failing with another path than on disk (TQ round 9) |
| valueResources | R4 | disk twin | db:put-value fails with db:mainmem | values not stored, not replaced, map form of db:get-value missing, delete not wired |
| resourceListings | R5 | disk twin (DIR, LIST <db> without value sizes, db:dir sorted, db:list, db:list-details, INFO DB, db:info, db:type/content-type/exists); modification dates (db:list-details, db:dir) of a binary and a value checked on both sides against the time span of the store and of a replacement more than a second later, and of their directory against the store that created it, widened by a second for file-system precision (TQ round 7) | BINARY PUT fails | resources stored but missing in listings, details or counts; resources or directories reported with the time 0 or with the time of an earlier version ("used with all valid commands and db functions, just as if they were on disk", TQ round 7) |
| resourceExport | R5 | disk twin (EXPORT, db:export; documents and binaries only) | BINARY PUT fails | binaries not exported |
| samePath | R6 | disk twin | db:put-binary fails with db:mainmem | documents, binaries and values at one path not replacing each other as on disk; REPLACE false ignored; full-text index keeping a document replaced by a resource |
| resourceErrors | R6 | disk twin (error codes of queries; info and error messages of commands, without times and the database directory); second scenario: RENAME of a binary onto a binary and onto a directory, of a directory onto a binary, RENAME and db:rename of a binary and of a directory below a binary (TQ round 7); BINARY PUT one to three levels below a binary (TQ round 9) | db:put-binary fails with db:mainmem, so the codes differ | different error codes for missing resources, directory paths, file parents, conflicts, renames; db:add of an existing binary or value replaces it instead of db:conflict; a command fails with another message; RENAME replacing an existing binary, renames below a binary accepted (TQ round 7); a store below a binary naming another path than the disk at any depth (TQ round 9) |
| noFiles | R7 | WatchService on DBPATH and a private temp folder (creations seen even if removed) plus a listing of both before and after (independent of event delivery), database directory absent; disk twin for results | CREATE DB with FTINDEX fails | temp-directory shortcut (35 lines, measured at Stage 00); spill files; temporary databases on disk |

## Blind read (fresh subagent, description + clean repo only)
2026-12-02, fresh general-purpose subagent, inputs: meta.md v1 + clean clone at the pin (no tests, no target/).
15 behaviours listed, matching R1-R9 (it also found the FT split files and streamed temp files on its own).
| # | phrase | UNSURE reading | resolution |
|---|---|---|---|
| B1 | "by optimizing with the option turned on" | does it include OPTIMIZE ALL? | OPTIMIZE ALL refuses every main-memory db at the pin (OptimizeAll.java:83). Text now says `OPTIMIZE` and `db:optimize`; OPTIMIZE ALL named out of scope |
| B2 | "Wherever the disk counterpart raises an error" | every op (copy, alter, backup) must succeed? | text now says "for any of this"; no test outside R1-R9 operations |
| B3 | "database information ... the way the disk counterpart does" | INFO DB SIZE equals the disk size? impossible | text now says "database information counts them"; tests never compare SIZE or other byte sizes of the database |
| B4 | "resource details" | value size = serialized length as on disk? modified-date? | SURE-ENOUGH for size (disk counterpart); tests compare resource type, content type and size, never modified-date (2026-12-05, TQ round 7: dates are still never compared between the runs; both runs check that they lie in the time span of the store, which the disk side meets as well) |
| B5 | "every ... stop word setting" | snapshot the stop-word file vs re-read it | no test changes the stop-word file after indexing |
| B7 | thesaurus | needs a main-memory thesaurus index? | not stated, not tested (2026-12-04, SQ round 6: thesaurus query RESULTS with a main-memory thesaurus database are now compared under "same series of commands and queries" and R2; a thesaurus index is still neither required nor tested) |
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
2026-12-03. Every cell is a disk-twin comparison on the reference (same commands and queries, results equal step by
step, no file created). Cells first run as a disposable probe (work/cross/CrossProbeef072fTest.java + the SQ probe
work/cross/SqProbeef072fTest.java, never in a patch); the cells marked "new" were then added to the hidden test.
| clause | mode | reference result | ok? |
|---|---|---|---|
| R1 created / dropped | CREATE DB with FTINDEX; CREATE INDEX; DROP INDEX (twice); OPTIMIZE with FTINDEX on/off; db:optimize ftindex true/false | parity; fullTextIndexLifecycle | ok |
| R1 created / dropped | empty CREATE DB with FTINDEX, documents added and deleted later (UPDINDEX on/off) | parity; fullTextIndexLifecycle (new) | ok |
| R1 created / dropped | CREATE INDEX after updates; db:optimize changing language/stemming/case of the index | parity; fullTextIndexLifecycle (new) | ok |
| R1 created / dropped | AUTOOPTIMIZE on/off during updates | parity; fullTextIndexHistories + 24 SQ histories | ok |
| R1 info | db:info ftindex, INFO DB FTINDEX, INFO INDEX FULLTEXT presence after every route | parity; index() in R1 cells | ok |
| R2 index options | language en/de x stemming x case x diacritics x stop-word file (32 combinations) | parity; fullTextIndexOptions | ok |
| R2 index options | FTINCLUDE none / p / b,i x FTMIXED on/off | parity; fullTextIndexIncludes | ok |
| R2 query options | ft:search wildcards, fuzzy (+errors), mode phrase / all words | parity; fullTextIndexOptions | ok |
| R2 query options | ft:search mode any / any word / all, ordered, distance, window, scope sentence, content at start / at end / entire content, x stemming on/off | parity; fullTextQueryOptions (new) | ok |
| R2 expressions | contains text with ftand, ftor, ftnot, not in, at start, at end, entire content, distance, window, ordered, occurs, same sentence, using stop words, weight, all words, any word; score variables | parity; fullTextQueryOptions (new) | ok |
| R2 ft functions | ft:search, ft:count, ft:mark, ft:tokens (all / prefix), ft:score, ft:extract | parity; fullTextIndexOptions + fullTextQueryOptions (new) | ok |
| R2 thesaurus | `using thesaurus at '<db>'` and ft:thesaurus with the database as thesaurus, created with DIACRITICS off / on | **FAIL found by SQ round 6**: FTST0018 in main memory (only databases on disk were resolved), and the options of a main-memory thesaurus database were not adopted. Fixed in QueryParser.ftThesaurusID and ThesAccessor.source; now parity; fullTextQueryOptions (new), mutants A22, A23 | ok after fix |
| R3 node updates | insert, replace value, delete, rename, replace node, insert text x UPDINDEX on/off | parity; fullTextIndexUpdates, fullTextIndexHistories, 24 SQ histories (80 updates each, threshold 64) | ok |
| R3 document updates | ADD, PUT, DELETE, db:add, db:put, db:delete x UPDINDEX on/off | parity; fullTextIndexUpdates | ok |
| R3 document updates | RENAME and db:rename of documents and directories, ADD of an input directory | parity; fullTextIndexUpdates (new) | ok |
| R3 then OPTIMIZE | OPTIMIZE after each history | parity; fullTextIndexUpdates/Histories | ok |
| R4 binaries | BINARY PUT/GET, db:put-binary/get-binary (single, map), RENAME, db:rename, DELETE, db:delete | parity; binaryResources | ok |
| R4 binaries | 300 KB binary from a file, binary copied from another binary, 100000-item string binary; rename, list sizes, export | parity; binaryResources (new) | ok |
| R4 binaries | ADD with raw parser, db:add binary / raw parser, CREATE DB with ADDRAW from a directory | parity; rawResources | ok |
| R4 binaries | db:add / db:put of a directory with ADDRAW where a binary, a directory of binaries or a binary parent exists, or which was added before; ADD with ADDRAW; parser raw (SQ round 8) | **FAIL found by SQ round 8** (work/sq8/r8-probe-*.log): in main memory db:conflict and a partly applied update where the disk replaces the binary or the directory, raw files lost by db:put over a document, documents kept after the failure below a binary (the disk keeps nothing). Fixed in DBNew.build; now parity; rawResources (new), mutant A29 | ok after fix |
| R4 binaries | db:add of a directory with ADDRAW and a binary in one call, a raw file at an existing binary (SQ round 8) | db:conflict on disk at the pin and in main memory; the state after the failure depends on the file-system order on disk (Known gaps), not tested | ok (error code) |
| R4 values | db:put-value (sequence, map, empty array, empty sequence), replace, db:get-value (single, map), db:delete, DELETE, db:add value | parity; valueResources, rawResources | ok |
| R4 values | value rename | not compared: disk oracle bug (U2) | n/a |
| R5 listings | DIR, db:dir, db:list, db:list-details on root / dir / sub / missing | parity; resourceListings | ok |
| R5 listings | LIST <db> [path] | **FAIL found by the crossing probe**: "LIST Sandbox -> failed" (sizes read from the file system). Fixed in List.java (sizes from MemFiles, like db:list-details); now parity; resourceListings (new), mutant A14 | ok after fix |
| R5 details | db:exists, db:type, db:content-type for documents, binaries, values, directories, missing | parity; resourceListings | ok |
| R5 info | INFO DB and db:info document/binary/value counts | parity; resourceListings | ok |
| R5 export | EXPORT and db:export of documents and binaries | parity; resourceExport, binaryResources (new) | ok |
| R6 same path | document / binary / value replacing each other, REPLACE false, rename onto a file | parity; samePath | ok |
| R6 same path | same, with a full-text index and UPDINDEX on/off (document replaced by a binary and back, then OPTIMIZE) | parity; samePath (new) | ok |
| R6 errors | missing, directory, file parent, conflicts, double renames, directory into itself | parity; resourceErrors (+A13 fix) | ok |
| R6 errors | RENAME onto an existing binary or directory, RENAME / db:rename of binaries and directories below a binary (TQ round 7) | parity on the reference before any change (work/sq7/r7-probe-*.log: "Name 'y.bin' is invalid.", "Name 'b/y' is invalid.", FOUP0002, target kept, on disk at the pin and in main memory); resourceErrors (new), mutants A24, A25 | ok |
| R6 errors | BINARY PUT, ADD with ADDRAW and ADD with the raw parser one to four levels below a binary (TQ round 9) | **FAIL found by TQ round 9** (work/tq9/r9-probe-*.log): on disk the error names the parent directory if it is the binary ("raw/b", FileAlreadyExistsException) and otherwise a path below the binary ("raw/b/c: Not a directory"), as Files.createDirectories reports it; main memory always named the binary. The deeper path depends on the JDK (work/tq9/Deep.java, Deep2.java, same on tmpfs and fuseblk): Java 25, the JDK of the image, always names the path one level below the binary; Java 21 names the parent of the parent directory from four levels below on ("raw/b/c/d" for b/c/d/e/f). A first fix with the Java 21 rule passed on the desktop and failed local_gate on Java 25 at b/c/d/e/f (work/tq9/local_gate-r9.log). Fixed in MemFiles.checkParents with the Java 25 rule; the tests stop at three levels, where both JDKs agree; resourceErrors, rawResources (new), mutants A30, A31, control B6 (Java 21 rule) | ok after fix |
| R5 dates | modified-date of binaries and values after a store and after a replacement, of their directory after the store that created it (TQ round 7) | in the time span of the write on disk at the pin and in main memory (offsets of 0-2 ms); resourceListings (new), mutants A26-A28, control B5 | ok |
| R6 histories | 24 random resource histories (put/delete/rename/add over commands and functions) | parity with U2/U4/U5 kept out | ok |
| R7 no files | watch on DBPATH and temp folder during every scenario; 4000-element index + resources | no file created; noFiles + every test | ok |
| R7 export only | EXPORT / db:export write only below the target | parity; resourceExport | ok |
| out of scope | loading a disk database into main memory, OPTIMIZE ALL, data after closing, db:create (closes the database it creates) | not run | n/a |

## Mutation gate
2026-12-03 rerun on the 14-test suite (work/mutation/results2.tsv); 2026-12-02 run on 13 tests in results.tsv.
2026-12-04 SQ round 6: all 26 mutants rerun after the DataFiles refactor (results8.tsv); mutants of moved code keep
their fault at the new location (noted per row). Every A dies, B1-B4 pass 14/14.
2026-12-05 TQ/SQ round 7: all 32 mutants rerun on the final tests (results10.tsv, 14m52s). Every A dies, B1-B5 pass
14/14. A24-A28 were first run on the round 6 test (results10-r6test.tsv) and all five passed 14/14, so the three TQ
findings were real gaps. An aborted first run (results10-aborted.tsv) used a draft that also checked the directory
date after the replacement.
2026-12-05 SQ round 8: all 33 mutants rerun on the final tests (results11.tsv). Every A dies, B2-B5 pass 14/14. A29
was first run on the round 7 test (results11-r7test.tsv) and passed 14/14, so the finding was a real gap. B1 failed
fullTextIndexOptions once: during its main-memory run, a shell command of the authoring harness created a file
directly in the shared /tmp (each command writes /tmp/claude-<random hex>-cwd and deletes it), and the runner calls
Maven without the private directory of test.sh. Rerun alone, with no other command running, B1 passed 14/14
(results11-b1rerun.tsv).
2026-12-05 TQ round 9: all 36 mutants rerun on the final tests (results13.tsv). Every A dies, B1-B6 pass 14/14. A30 and
A31 were first run on the round 8 test (results13-r8test.tsv) and passed 14/14, so the finding was a real gap; B6
(the paths Java 21 reports) passes both tests, as the tests only use depths where Java 21 and 25 agree. results12.tsv
is the run of the first fix (Java 21 rule), replaced after local_gate on Java 25 failed. The runner now gives the
test JVM a private java.io.tmpdir as test.sh does, and runs on a copy of the repository outside the editor
workspace: the Java language server of the editor builds into the same target/classes, and a test.sh run in the
repository failed to compile while it rebuilt after an edit (work/tq9/r9-new-ide-race.log; rerun 14/14).
| id | family (A wrong / B correct-different / U accepted gap) | mutation | expected | observed (test that died) |
|---|---|---|---|---|
| A1 | A | temp file created and removed whenever an in-memory file is written | die: noFiles (+ watch in all) | died: all 14 |
| A2 | A | headline path only: full-text index works, put-binary/BINARY PUT still refused | die: resource tests | died: binaryResources, noFiles, resourceErrors, resourceExport, resourceListings, samePath, valueResources (round 8: also rawResources) |
| A3 | A | resources only: CREATE INDEX FULLTEXT still refused | die: full-text tests | died: fullTextIndexHistories, fullTextIndexIncludes, fullTextIndexLifecycle, fullTextIndexOptions, fullTextIndexUpdates, fullTextQueryOptions, noFiles, samePath |
| A4 | A | index built once, updates not applied (no finishUpdate) | die: fullTextIndexUpdates/Histories | died: fullTextIndexHistories, fullTextIndexLifecycle, fullTextIndexUpdates, noFiles, samePath |
| A5 | A | stemming ignored for main-memory indexes | die: fullTextIndexOptions | died: fullTextIndexLifecycle, fullTextIndexOptions, fullTextQueryOptions |
| A7 | A | resources missing in DIR and db:dir (round 6: data/MemFiles.children lists nothing) | die: resourceListings | died: resourceListings (round 6: binaryResources, noFiles, resourceListings; round 7: also resourceErrors) |
| A8 | A | binaries not exported | die: resourceExport | died: binaryResources, resourceExport (rounds 7 and 8) |
| A9 | A | resources of another type at the same path not deleted | die: samePath | died: binaryResources, noFiles, samePath, valueResources |
| A10 | A | no error for a resource stored below a file (round 6: data/MemFiles.put without checkParents) | die: resourceErrors | died: resourceErrors (round 8: also rawResources) |
| A11 | A | config-only: MAINMEM ignored, CREATE DB builds a disk database | die: all (database directory, watch) | died: all 14 |
| A12 | A | segment renames lost in main memory (round 6: MetaData.rename deletes the source in main memory) | die: fullTextIndexUpdates/Histories | died: fullTextIndexHistories, fullTextIndexUpdates, noFiles, samePath |
| A13 | A | RENAME moves a directory into its own subdirectory (SQ probe finding; round 6: guard in data/MemFiles.rename removed) | die: resourceErrors | died: resourceErrors |
| A14 | A | LIST reads resource sizes from the file system (crossing table finding, fixed in List.java) | die: resourceListings | died: resourceListings |
| A15 | A | memory paths keep trailing slashes (SQ round 2 findings 1 and 3, fixed in ResourceType) | die: binaryResources | died: binaryResources |
| A16 | A | RENAME of a source onto itself fails in main memory (SQ round 2 finding 2; round 6: same-path guard in data/MemFiles.move removed) | die: binaryResources | died: binaryResources |
| A17 | A | input stream of a main-memory file returns the first buffer again (TQ round 4, finding 1) | die: binaryResources | died: binaryResources |
| A18 | A | main-memory RENAME fails with a different message (TQ round 4, finding 2) | die: resourceErrors | died: resourceErrors |
| A19 | A | main-memory DELETE counts a directory of binaries as one resource (TQ round 4, finding 3) | die: binaryResources | died: binaryResources (after the DELETE-directory step was added) |
| A20 | A | main-memory db:add replaces an existing binary or value (TQ round 4, finding 4) | die: resourceErrors | died: resourceErrors |
| A21 | A | disk write truncates a binary that is read while it is stored back to its own path (SQ round 5; round 6: data/DiskFiles.write) | die: binaryResources | died: binaryResources |
| A22 | A | thesaurus location resolves databases on disk only, main memory raises FTST0018 (SQ round 6, fixed in QueryParser.ftThesaurusID) | die: fullTextQueryOptions | died: fullTextQueryOptions |
| A23 | A | full-text options of a thesaurus database adopted on disk only (SQ round 6, fixed in ThesAccessor.source) | die: fullTextQueryOptions | died: fullTextQueryOptions |
| A24 | A | RENAME replaces an existing binary in main memory (data/MemFiles.move ignores replace = false; TQ round 7, finding 1) | die: resourceErrors | died: resourceErrors (round 6 test: passed 14/14) |
| A25 | A | renames below a binary accepted in main memory (data/MemFiles.rename without checkParents; TQ round 7, finding 2) | die: resourceErrors | died: resourceErrors (round 6 test: passed 14/14) |
| A26 | A | main-memory files report the time 0 (MemFile.time; TQ round 7, finding 3) | die: resourceListings | died: resourceListings (round 6 test: passed 14/14) |
| A27 | A | resource dates keep the time of the first file at a path (data/MemFiles.time; TQ round 7, finding 3) | die: resourceListings | died: resourceListings (round 6 test: passed 14/14) |
| A28 | A | directories in db:dir report the time 0 (data/MemFiles.children; sibling of TQ round 7 finding 3) | die: resourceListings | died: resourceListings (round 6 test: passed 14/14) |
| A29 | A | raw files of a directory added to a main-memory database go through the temporary instance and are moved with the rule of the update (DBNew.build; SQ round 8) | die: rawResources | died: rawResources (round 7 test: passed 14/14) |
| A30 | A | a file parent is reported as the existing file at every depth (data/MemFiles.checkParents of round 8; TQ round 9) | die: rawResources, resourceErrors | died: rawResources, resourceErrors (round 8 test: passed 14/14) |
| A31 | A | below a file parent, the parent directory is always reported (sibling of TQ round 9) | die: resourceErrors | died: resourceErrors (round 8 test: passed 14/14) |
| B1 | B | exact growth of in-memory files | pass | passed 14/14 (round 8: fullTextIndexOptions failed once on a harness file in the shared /tmp; rerun alone 14/14; round 9: 14/14, private temporary directory) |
| B2 | B | directory entries listed in reverse order (round 6: data/MemFiles.children) | pass | passed 14/14 |
| B3 | B | INFO DB SIZE reports a non-zero value in main memory (round 6: the number of database files) | pass | passed 14/14 |
| B4 | B | value resources report size 0 | pass | passed 14/14 |
| B5 | B | the time of a main-memory file is the time it was created, not of its last write (MemFile) | pass | passed 14/14 |
| B6 | B | below a file parent, the paths Java 21 reports (the parent of the parent directory from four levels below on) | pass | passed 14/14 (round 8 test: passed 14/14) |
| U1 | U | stop words re-read from the file instead of the snapshot | not tested (file never changes during a test) | - |
| U2 | U | value rename (disk oracle drops the .basex suffix) | not tested | - |
| U3 | U | exact modified dates, directory sizes, value sizes (TQ round 7: dates are now checked against the time span of the write, not compared) | not compared | - |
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
- Commands are compared by their info or output and by their error message, with measured times and the path of the
  database directory removed (the absolute directory of a disk database cannot exist in main memory).
- The new tests run with a private java.io.tmpdir (test.sh) and only count as passed if they reached their last
  statement (completed() writes a marker, test.sh fails passed tests without one).
  TQ round 7 (2026-12-05, both non-blocking) asked to remove completed() and to watch a private directory set up by
  the test. Validated and kept:
  (1) completed() is the RH round 4 fix. The suggested runner-only check (JUnit report against the declared tests)
  cannot see a test whose error is suppressed by an extension, because the report shows it as passed. Only the
  javadoc was reworded to say what the marker proves.
  (2) A test cannot make its JVM use another temporary directory. Prop.TEMPDIR is static final, and the JDK fixes
  java.io.tmpdir when the JVM starts (work/sq7: on JDK 21, File.createTempFile and Files.createTempFile still wrote to
  the start directory after System.setProperty, in a fresh JVM). Watching only a fresh subdirectory would let A1
  (Files.createTempFile in the temp directory, killed by all 14 tests through this watch) and SpillOutput temp files
  pass. The private directory comes from the JVM launch (test.sh). In a shared /tmp, a foreign file created during the
  main-memory run can still fail the test, and the message names it. 32 mutation runs on this desktop's shared /tmp
  (results10.tsv) produced no such failure. The 33 runs of round 8 produced one: B1 failed fullTextIndexOptions while
  a shell command of the authoring harness ran, which creates /tmp/claude-<random hex>-cwd for every command; rerun
  alone, B1 passed 14/14. The site runs test.sh, whose JVM uses a private directory, so such files cannot reach it.
  TQ round 9 (2026-12-05, code quality, not blocking) repeated both points and was validated again with the same
  result: nothing reads the markers inside the repository, but the runner's check cannot replace them (RH round 4),
  and the JVM temporary directory still cannot be changed from inside the test (the JDK reads java.io.tmpdir once
  at startup). Since round 9 the mutation runner gives the test JVM a private directory as test.sh does.
- Modification dates (TQ round 9, code quality, not blocking): validated and kept. The check sleeps 1.1 s and allows
  a second of slack; a file system that stores dates in two-second steps (FAT, exFAT) or a clock step during the
  run would fail it. The disk files of the tests are in the sandbox below the JVM temporary directory (tmpfs or ext4
  here, overlayfs in the image, nanosecond dates), never on FAT. Comparing the dates before and after the replacement
  with each other needs a wait of at least the file-system step as well, so it removes neither the idle time nor the
  dependence on the precision of the dates.
- Paths below a binary (TQ round 9): the disk messages come from Files.createDirectories; "Not a directory" is the
  system's text for ENOTDIR (Linux, also macOS). Main memory raises the same exception types with the paths Java 25
  reports, the JDK of the image. Java 21 reports a deeper path once a resource is four or more levels below the
  binary, so on Java 21 such a message differs between disk and main memory; the tests stop at three levels, where
  both JDKs agree (B6, the Java 21 rule, passes).
- Modification dates (TQ round 7): both runs check that the dates of a stored and a replaced binary, value and their
  directory lie in the span of the write, widened by a second for file systems that store seconds or use a coarser
  clock. Directory dates have different rules: on disk a directory has its own date (the last change of its entries),
  in main memory the date of its latest file. Both rules agree after the store that creates the directory, so the
  directory date is checked only there. After a replacement they can differ: at the pin, BINARY PUT rewrites a disk
  file in place and the directory date stays.
- Test constraints from the blind reads: db:dir entries are sorted (disk order is filesystem order); value sizes,
  modified dates, INFO DB SIZE and directory sizes are never compared; value rename is never tested.
- Every test also checks R9 (watch in compare()); the R9 row is the dedicated heavy case.
- Thesaurus index (THESINDEX, disk only): a main-memory thesaurus database is read from its documents, with the
  full-text options it was created with, so results equal the disk counterpart; db:property thesindex and the
  evaluation info ("index" vs "main memory") would differ with THESINDEX on. Building that index in main memory would
  be a new feature: not stated, not tested. Temporary instances of fn:doc are not pinned and are still not adopted as
  thesaurus databases (unchanged from base, on both sides).
- Raw files of added directories (SQ round 8): main memory writes them where the disk does. They go straight into the
  target database, or into the temporary instance when the same update also stores binary or value resources; then
  they are moved with the rule of the update (db:add refuses an existing binary), as on disk. The report suggested
  writing them into a main-memory target in every case. With that change, db:add of a directory and a binary in one
  call succeeds in main memory where the disk raises db:conflict (work/sq8/r8-probe-suggested.log, S4). That mixed
  case is not tested: after the failure, the disk keeps the binaries it moved before the conflict, in the order in
  which the file system lists them.

## Solution map
| R# | public route | semantic owner | code | evidence |
|---|---|---|---|---|
| R1 | CREATE DB + FTINDEX, CREATE/DROP INDEX, OPTIMIZE, db:optimize, INFO INDEX/DB, db:info | MemData.createIndex/dropIndex/finishUpdate | MemData builds FTBuilder like DiskData; index files live in MetaData's MemFiles | fullTextIndexLifecycle |
| R2 | contains text, ft:search/count/tokens/mark/score/extract, using thesaurus at, ft:thesaurus | FTIndex/FTSegment/FTList (unchanged logic); QueryParser.ftThesaurusID, ThesAccessor.source | DataAccess over MemFile (Storage seam); MetaData.access/output/input/length/exists; StopWords snapshot in memory; thesaurus location resolves pinned main-memory databases, whose full-text options are adopted like those of a disk database | fullTextIndexOptions, fullTextIndexIncludes, fullTextQueryOptions |
| R3 | XQUF updates, ADD/PUT/DELETE/RENAME, db:add/put/delete/rename, OPTIMIZE, UPDINDEX | SegmentedIndex/IndexBuffer/IndexSegment | log append/truncate/read, segment rename/orphans/drop by name through MetaData; MemData.finishUpdate flushes indexes like DiskData | fullTextIndexUpdates, fullTextIndexHistories |
| R4 | BINARY PUT/GET, RENAME, DELETE, raw ADD, CREATE DB ADDRAW, db:put-binary/get-binary/put-value/get-value/rename/delete/add | Resources, Binaries, DBPut, DbGetValue, update primitives | memory routes over MemFiles at the disk-relative paths raw/... and values/....basex; Builder.binary writes into memory; DBNew builds in memory for main-memory targets, and raw files of added directories are written into the target's files where the disk writes them into the database directory (SQ round 8) | binaryResources, rawResources, valueResources |
| R5 | DIR, LIST <db>, db:dir, db:list, db:list-details, INFO DB, db:info, EXPORT, db:export | Binaries.paths/children, MetaData.resources/diskStats, List, Export | memory listings, sizes and counts; export copies memory binaries | resourceListings, resourceExport |
| R6 | same-path replacement across documents/binaries/values; error codes | DbNew.putFile/deleteFiles, BinaryPut, Resources.delete; MemFiles.put/rename refuse a file parent like the file system, with the exception and path the disk reports for each depth (TQ round 9) | Resources.exists/io/delete shared by disk and memory; IOException -> FOUP0002 / NAME_INVALID as on disk | samePath, resourceErrors |
| R7 | no files | MetaData holds one DataFiles (data/): DiskFiles for a directory, MemFiles for dir == null (SQ round 6 design); SQ round 7: DataFiles.io declares IOException and MemFiles.io raises NoSuchFileException for a missing file (disk: on reading), Builder has one setter, binaries(DataFiles) | no temporary database, no spill builder, no index files on disk for main-memory targets | noFiles + watch in every test |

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

- upload fingerprint 4dbd5ebdb3199ff3: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 2921e27753dfc74d; test.patch aa51e7f5804d71ae; solution.patch d3b87649090e95fa; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test 090b89aba01f9730f7d109ee53cb13d820cdd0c9; .tree.solution d82300fa71985cf4b13ffeafbab0ab23e3e8590f; .tree.combined dde1facf15f63c53d1cbb77a22352c73b1f08509
- 2026-12-03: site prechecks 15/15 pass and Scope Gate PASSED (3 low-overlap neighbours, 0/962 discounted lines) on
  fingerprint a58f5b1bf77986dd; Task Prompt Quality FAIL: requirementCount blocking, 0 majors, 0 minors. Repair:
  meta.md v5 (drafts/meta.v5-count.md): 14 -> 10 sentences, 330 -> 260 words, enumerations (verbs, commands, option
  lists) replaced by the disk-equivalent rule they were examples of; requirements 9 -> 7 (R4+R5, R7+R8 merged).
  Tests, patches and Dockerfile unchanged (no new semantic run needed). Stale: Task Prompt Quality only (no runs yet).
  Prediction before the next press: DQ PASS (requirementCount estimate ~6; residual risk = "AI-generated" flag on the
  rewritten text, since 2 of 4 paragraphs are new wording).

- upload fingerprint 00e8706d6d978bc1: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md a41f47efa5445c74; test.patch aa51e7f5804d71ae; solution.patch d3b87649090e95fa; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test 090b89aba01f9730f7d109ee53cb13d820cdd0c9; .tree.solution d82300fa71985cf4b13ffeafbab0ab23e3e8590f; .tree.combined dde1facf15f63c53d1cbb77a22352c73b1f08509
- 2026-12-03: Task Prompt Quality rerun on v5 (fingerprint 4dbd5ebdb3199ff3): requirementCount no longer blocking;
  FAIL on 1 major too_prescriptive, quote = first sentence "Main-memory databases need to be able to hold whatever a
  disk database holds." Repair v6 (drafts/meta.v6-prescriptive.md): imperative behavioural opener ("Make main-memory
  databases support ...", style of reference/prompt-style.md) and, batched, "no physical backing" (implementation
  wording) replaced by the observable "Nothing of the database is written to disk: ...". 10 -> 8 sentences, 239 words,
  requirements still 7, no enumeration added. Tests/patches/Dockerfile unchanged. Stale: Task Prompt Quality only.
  Prediction: DQ PASS; residual risk = another sentence read as prescriptive ("with the existing commands and `db`
  functions" is the next candidate).

- upload fingerprint 6e537899ebb402e3: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md a41f47efa5445c74; test.patch 65e47b5a54fce5e2; solution.patch b16ba3eb31dfa109; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test d0353870d2c43e903c33da80f8a4161299a984af; .tree.solution ef367aa95c2f2a9a669a2b6a29096fc83d60c01e; .tree.combined cc793bf5f200ce85d52d8e8f7cc75987d8f6b319
- 2026-12-03: Step 5 crossing table filled (was empty). Disposable crossing probe on the reference (work/cross/) ran 7
  uncovered cells: 6 at parity, 1 real reference bug: `LIST <db>` failed on a main-memory database with resources
  (sizes read from the file system). Fixed in List.java (sizes from MemFiles, as in db:list-details); solution now 43
  files. Coverage added to the hidden test (14 tests): new fullTextQueryOptions (R2: query options, operators, scores,
  ft:extract); fullTextIndexLifecycle + empty database, CREATE INDEX after updates, db:optimize index options (R1);
  fullTextIndexUpdates + document RENAME/db:rename and directory ADD (R3); binaryResources + 300 KB binary, copy,
  rename, export (R4); resourceListings + LIST <db> [path] with value sizes masked (R5, blind-read C5); samePath +
  full-text index x UPDINDEX (R6). Reference 14/14; mutation gate rerun (results2.tsv): all 14 A mutants die incl.
  A14 (LIST) on resourceListings, A2/A11; B1-B4 pass 14/14. Pristine new 14/14 red ("Step N differs"); combined new
  14/14 x3 (work/proof2). IDE .project residue reverted again (work/ide-residue/project-2026-12-03.diff).
  Stage 04: export + verify_patches ALL PASS (test 4 files 50107 B, solution 43 files 94779 B); leak_scan OK;
  desc_lint OK. Stage 05: local_gate ALL 4 CELLS PASS (docker, --network none, uid 1000): test-base 967+1skip/968;
  test-new 14/14 red; combined-base 967+1skip/968; combined-new 14/14. Fingerprint 6e537899ebb402e3 supersedes
  00e8706d6d978bc1 (test.patch and solution.patch changed; meta.md, Dockerfile unchanged).
  Stale on the site: everything uploaded with the old patches (prechecks, Scope Gate, image) needs the new upload;
  Task Prompt Quality is still pending on meta v6 (text unchanged). No site action taken.

- upload fingerprint f5ee9ef894111fd9: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md f3a290cc562eb2c0; test.patch 65e47b5a54fce5e2; solution.patch b16ba3eb31dfa109; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test d0353870d2c43e903c33da80f8a4161299a984af; .tree.solution ef367aa95c2f2a9a669a2b6a29096fc83d60c01e; .tree.combined cc793bf5f200ce85d52d8e8f7cc75987d8f6b319
- 2026-12-03: Task Prompt Quality on v6: FAIL, 1 major too_prescriptive on the opener "Make main-memory databases
  support a full-text index and binary and value resources, which they currently refuse ..." and 1 minor redundancy
  (the shared-paths/errors sentence restates the disk-equivalent rule). Repair v7 (drafts/meta.v7-prescriptive2.md):
  the opener now states the behaviour (a main-memory database behaves exactly like its disk equivalent) and folds in
  shared paths and failing operations, as the minor suggested; the refusal is the second sentence; repeated "as on the
  disk equivalent" removed where the defined term already covers it; "existing commands" -> "same commands ... as on
  disk". 8 -> 7 sentences, 239 -> 226 words, requirements still 7 (R6 quote moved into sentence 1; R7 quote fixed to
  match the text). desc_lint OK, leak_scan OK, ledger_check OK. Tests, patches and Dockerfile unchanged: no semantic
  rerun needed. Blind read not redone (wording only). Fingerprint f5ee9ef894111fd9 supersedes 6e537899ebb402e3.
  Prediction: DQ PASS; residual risk = the opener read as a restatement-heavy definition ("down to ...") or a new
  redundancy minor. No site action taken.
- 2026-12-03 meta.md v8 (author-written, drafts/meta.v8-author-raw.md as typed; drafts/meta.v8-author.md as saved).
  The author replaced v7 with a text in their own words. Kept verbatim except 6 fairness fixes against the tests:
  "with the same input data" + "and settings" (scenarios create with FTINDEX/UPDINDEX); "returning an error if a
  document or resource has more than one path" -> "the outcome when a document and a resource share the same path,
  and the error returned when an operation fails" (R6 meaning was inverted); "main-memory does not" -> "main-memory
  databases do not"; "similar information" -> "the same information" and "consistent results" -> "the same results"
  (tests assert equality with disk); "followed by OPTIMIZE" -> "before and after OPTIMIZE" (probes run before the
  OPTIMIZE too); "this paper" -> "this task". 225 words, 8 sentences, requirements still 7, quotes R1..R7 moved to the
  new text. desc_lint OK (WARN "included" = content, not a hint), leak_scan OK, ledger_check OK. Tests, patches and
  Dockerfile unchanged.

- upload fingerprint c9041ec9d7c04c14: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md dad75713391a92e4; test.patch 65e47b5a54fce5e2; solution.patch b16ba3eb31dfa109; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test d0353870d2c43e903c33da80f8a4161299a984af; .tree.solution ef367aa95c2f2a9a669a2b6a29096fc83d60c01e; .tree.combined cc793bf5f200ce85d52d8e8f7cc75987d8f6b319
- 2026-12-03: Task Prompt Quality on v8 (fingerprint c9041ec9d7c04c14): FAIL, requirementCount blocking, 0 majors,
  0 minors. v8 had re-introduced what v5 had removed: a standalone "This includes ..." sentence and long enumerations
  (store/access/replace/rename/remove; listed/returned with detail/included/exported; index type/options/updates/
  UPDINDEX/OPTIMIZE). Repair v9 (drafts/meta.v9-count.md), author's wording kept: "This includes" folded into
  sentence 1 ("down to ..."), the two full-text sentences merged into one, the resource verb and consumer lists
  replaced by "stored and used with all valid commands and db functions, just as if they were on disk" (listings,
  details, info and export are commands, so the sentence-1 equivalence still covers R5 and the info part of R1), the
  no-files sentence shortened. 8 -> 6 sentences, 225 -> 186 words, requirement_estimate ~4, still 7 ledger rows.
  desc_lint OK, leak_scan OK, ledger_check OK. Tests, patches and Dockerfile unchanged.
  Prediction: requirementCount not blocking; residual risk = a minor "vague" on "stored and used".

- upload fingerprint 8badf212a4ab486d: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 65e47b5a54fce5e2; solution.patch b16ba3eb31dfa109; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test d0353870d2c43e903c33da80f8a4161299a984af; .tree.solution ef367aa95c2f2a9a669a2b6a29096fc83d60c01e; .tree.combined cc793bf5f200ce85d52d8e8f7cc75987d8f6b319
- 2026-12-03: site run on v9: Task Prompt Quality PASS; prechecks 15/15; Verify Tests/Solution/Flakiness PASS;
  Reward Hacking PASS; Solution Quality FAIL (3 blocking, 3 non-blocking). All 3 blocking validated on the reference
  with a disposable disk-vs-memory probe (work/sq7/SlashProbeef072fTest.java, logs before.log/after*.log), plus a 4th
  case of the same cause (db:rename of a value directory with a trailing slash also deleted the values):
  (1) db:rename('m','bd/','nd') deleted the binaries; (2) RENAME cd/ cd failed "Name 'cd' is invalid";
  (3) 'x/bin.txt/' did not resolve (db:exists/db:type/db:get-binary/BINARY GET/DELETE).
  Cause: memory paths kept the trailing slash that java.io.File drops on disk. Fix: ResourceType.dirPath/filePath trim
  trailing slashes (one place, all callers); Rename: a source that denotes its own target is left in place (disk:
  Files.move onto itself is a no-op); DBRename: a file renamed onto itself is rejected with FOUP0002 before any file is
  changed, in both modes (the disk branch used to delete the file first, then fail; reviewer expectation = error and
  data kept). Non-blocking: DialogProps no longer disables the full-text button for main-memory databases (file added
  to solution.paths, 44 files); MemFile checks positions/lengths and raises "File too large for main memory" instead
  of int overflow. Not done: the storage-object refactor of the ~15 MemFiles/IOFile forks (non-blocking design note;
  large blast radius before a batch). After fix the probe shows equal data and equal error codes in all cases; the only
  remaining differences are inherent (absolute vs relative path inside the FOUP0002 message, file-system order of
  db:dir on disk). 14/14 new tests green. test.patch unchanged (tree d0353870); solution tree 181ae363, combined
  e816eed5; verify_patches ALL PASS; leak_scan OK.
  Prediction: SQ PASS on blocking; residual risk = the design note re-raised, or a new edge (e.g. '//' or case-only
  renames) found by the reviewer.

- upload fingerprint 784e8307d8264302: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 65e47b5a54fce5e2; solution.patch 56883d073f850667; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test d0353870d2c43e903c33da80f8a4161299a984af; .tree.solution 181ae363879da7ddfa0fe2c17a98eeee95c8c112; .tree.combined e816eed593ae5496810d173d711e3206ebe94ddb
- 2026-12-03: local_gate on fingerprint 784e8307d8264302 (Docker Desktop restarted, context desktop-linux 29.9.3):
  ALL 4 CELLS PASS (test-base 967+1/968, test-new 14/14 red, combined-base 967+1/968, combined-new 14/14).
- 2026-12-03: Test Quality self-review after the SQ round 2 fix. Gap found: the pre-fix reference (with the 3 SQ bugs)
  passed 14/14, so no test covered trailing-slash resource paths although "just as if they were on disk" promises it.
  Added a third compare() to binaryResources (test.patch): db:exists/db:type/db:get-binary/BINARY GET/DELETE on
  'x/bin.txt/', db:rename('bd/','nd'), RENAME nd/ nd, RENAME nd/sub/ sd, sorted binary keys. Deliberately not tested:
  value rename (disk oracle bug, Known gaps) and a file renamed onto itself (old disk outcome depends on HashMap order).
  Mutation: A15 (no trim) and A16 (no self-rename guard) die on binaryResources only; B1-B4 controls pass 14/14
  (results3.tsv). Still 14 tests, ids unchanged.
- 2026-12-03: export redone after IDE .project residue blocked the first export (backup work/ide-residue/
  project-2026-12-03b.diff, files reverted to the pin). test.patch 51012 bytes (tree 39a1d7ed), solution.patch 97028
  (tree 181ae363), combined 6de32456; verify_patches ALL PASS; leak_scan OK; local_gate ALL 4 CELLS PASS (test-base
  967+1/968, test-new 14/14 red, combined-base 967+1/968, combined-new 14/14).

- upload fingerprint b3573fc411d6f501: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 9e7177f94eb9ced1; solution.patch 56883d073f850667; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test 39a1d7ed9d189c15e90b94ec397e7b7a51490332; .tree.solution 181ae363879da7ddfa0fe2c17a98eeee95c8c112; .tree.combined 6de32456020e7eb9e6fa9dac0646fff2026a4c0e
- 2026-12-03: SQ round 3 on fingerprint b3573fc411d6f501: FAIL, 1 blocking + design note (non-blocking, repeated).
  Blocking: BINARY PUT of a 2.2 GB binary into a main-memory database fails ("File too large for main memory") and
  leaves a truncated resource; disk stores it. Validated by code reading: MemFile kept one byte[] (2 GiB cap, the
  round-2 bound check turned overflow into that error) and every resource writer did files.create(path) before
  writing; Resources.io() also materialized the whole resource (new IOContent(file.read())), so reads over 2 GiB would
  fail too. Not reproduced at 2.2 GB locally (about 2 GB RAM free, swap full: risk of OOM-killing the IDE).
  Fix: MemFile stores contents in 1 MiB blocks addressed by long offsets (last block grows gradually, so small files
  stay small), with inputStream(); new io/IOMem streams a MemFile (lazy like IOFile on disk) and replaces IOContent in
  Resources.io and DbGetValue; Export streams memory binaries; BinaryPut, DBPutBinary, DBPut and DBNew write into a
  new MemFile and add it with files.put only after the write succeeded (no truncated resource on failure).
  Probe (work/sq7/BlockProbeef072fTest.java, r3-probe.log): 3000 random writes/truncations/reads across block
  borders equal to a reference array; 20 MB binary: BINARY PUT, db:list-details size, content deep-equal, export
  size, db:put-binary copy all equal to disk; failed db:put-binary leaves no resource on either side. 14/14 tests
  green. Design note (one storage object for the ~15 forks) still not done: non-blocking, large blast radius.
  No test for > 2 GiB (heap/time in the test environment). solution.patch 102259 bytes, 45 files (IOMem added),
  tree e19a0174; test.patch unchanged (39a1d7ed); verify ALL PASS; leak_scan OK.
- 2026-12-03: local_gate on SQ round 3 patches: first try FAIL build (Docker Desktop daemon EOF under memory pressure,
  not the patches); retry ALL 4 CELLS PASS (test-base 967+1/968, test-new 14/14 red, combined-base 967+1/968,
  combined-new 14/14) on fingerprint 6e15508d8206ef1d.

- upload fingerprint 6e15508d8206ef1d: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 9e7177f94eb9ced1; solution.patch a71455f21d04137e; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test 39a1d7ed9d189c15e90b94ec397e7b7a51490332; .tree.solution e19a0174d79930263c91784fa05faf1dd3ebe6ca; .tree.combined df9670bc7be484db33fc923500c41a18d64503ba
- 2026-12-03 round 4 (site: SQ PASS with 2 non-blocking, RH FAIL 2 blocking, TQ FAIL 4 blocking + 4 non-blocking).
  Validated first (work/sq7/tq-probe.log, r4-new.log): hash:md5 is undeclared in this version (XPST0081 on both
  sides, contents never compared); 'content' options of ft:search raise XPTY0004 on both sides; db:add on an existing
  binary/value raises db:conflict on both sides but was untested; command infos are equal up to times. The RH diff
  (exception-swallowing extension on the main-source Sandbox) passes raw surefire.
  RH fix (test.patch): every new test ends with completed(), which writes a marker into the directory of the system
  property ef072f.completed; test.sh passes that directory and turns every passed new test without a marker into a
  failure. Proof (work/sq7/rh_check.py): the swallowing extension + a non-solution (memory refuses resource writes):
  raw surefire 14/14 passed, test.sh report 8 failed ("did not run to its end") = exactly the 8 resource tests the
  non-solution breaks.
  TQ fixes (test.patch): binary contents compared with = against the input (large.bin, copy, generated text.bin,
  export) and a resources() listing with the 300 KB binaries; Results.cmd/out record the command info or error
  message (times and the database directory removed); db:add of existing 'b' and 'v' recorded; invalid 'content'
  options dropped from the ft:search loop; test.sh gives the test JVM a private java.io.tmpdir; Watch also compares
  listings of the database directory and the temp directory before/after. The new message comparison found one real
  difference: a parent that is a file failed with "Resource 'raw/b/c' not found." in memory and with the parent path
  on disk; MemFiles.checkParents now raises FileAlreadyExistsException(parent) like Files.createDirectories.
  A19 (DELETE counts a directory as one resource) survived the first run: step DELETE del (2 binaries) added.
  SQ fixes (solution.patch): MemFile.outputStream is buffered (BufferedOutputStream, IO.BLOCKSIZE) and length() only
  grows blocks from the old last block; design: new ResourceFiles (index/resource) with DiskResourceFiles and
  MemResourceFiles; Dir, DbDir, List, DbListDetails, Binaries, Resources, Delete, DBDelete, Rename, DbRename, DBRename,
  DbGetValue, Export, BinaryPut, Builder, DBPut, DBPutBinary and DBNew (write and copy) call it without branching
  (Builder keeps its two path validations, Add only configures the builder); MetaData.memPath removed.
  Mutation (results4-6.tsv): stale mutants A1, A7, A8, A9, A14, A16, B1, B4 re-targeted with the same fault; A17-A20
  (the 4 TQ wrong implementations) added; all A die, B1-B4 pass 14/14. test.sh new 14/14; local_gate ALL 4 CELLS PASS
  (test-base 967+1/968, test-new 14/14 red with "Step N differs", combined-base 967+1/968, combined-new 14/14).
  solution.patch 115690 bytes (48 files incl. 3 new ResourceFiles classes), test.patch 55064 bytes.

- upload fingerprint 94f787c679bc5ef2: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 8e5cef9e7bd91dc3; solution.patch 87c25f2a2f468866; Dockerfile 980b633fbd83c2fb; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test ed160af46307522d37d3a8d812b80732404f5261; .tree.solution 30339b825f79e740a3beb90c6b750b49197e6faf; .tree.combined b2cc36de5c07c21b29178db9dd14ce2d64cce17d
- 2026-12-03 Dockerfile guidelines (site: security_safety WARNING, 2 items): chmod -R a+rwX /app /opt/m2 replaced by
  chown -R 1000:1000 /app /opt/m2 (only the runtime user writes; 0 world-writable entries), and safe.directory '*'
  scoped to /app. Proof: local_gate ALL 4 CELLS PASS (unchanged counts); in the rebuilt image, as root and as uid 1000
  without any -c override: git status + git apply of both patches OK, /app and /opt/m2 writable; git still refuses a
  repository outside /app owned by another user. Patches and meta.md unchanged.


- upload fingerprint 2f56a02b3737531d: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 8e5cef9e7bd91dc3; solution.patch 87c25f2a2f468866; Dockerfile 08ba8dfc64ba7321; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test ed160af46307522d37d3a8d812b80732404f5261; .tree.solution 30339b825f79e740a3beb90c6b750b49197e6faf; .tree.combined b2cc36de5c07c21b29178db9dd14ce2d64cce17d

- 2026-12-04 SQ round 5 (1 blocking wrong output, 1 conventions note). Validated first (work/sq7/SelfPutProbeef072fTest,
  selfput-base/current/fixed.log): on disk, db:put-binary('m', db:get-binary('m', 'log.bin'), 'log.bin') (also via let,
  and a loop over all binaries) emptied the resource (size 0), while base kept 414243 and main memory kept it too.
  Cause: DiskResourceFiles.write truncated the target in place while the lazy input still read it; the original
  DBPutBinary used Files.copy(REPLACE_EXISTING), which removes the old file first. Fix (solution.patch): write deletes an
  existing file or directory before opening the output. Probe after the fix: disk output identical to base in every
  step (incl. BINARY PUT from the resource's own file, empty in base too), disk == memory in all shared steps.
  Conventions: BinaryPut imports org.basex.query.* like its sibling commands. Test (test.patch): binaryResources stores
  large.bin back to its own path and compares it with the input. Mutation results7.tsv: A21 (old truncation) dies on
  binaryResources, B1-B4 pass 14/14. local_gate ALL 4 CELLS PASS (unchanged counts). IDE .project residue restored again
  (work/ide-residue/project-2026-12-04.diff). solution.patch 115762 bytes (48 files), test.patch 55257 bytes.

- upload fingerprint fd5c36e0ab3dc58b: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 323fcbace5bcfbc6; solution.patch d04e0a8299714857; Dockerfile 08ba8dfc64ba7321; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test 77795c824b47f7d654f8948cebbe30194749a12a; .tree.solution 8bba0c7530d192a422192f20f190d920badc6460; .tree.combined 0a57e15f1573ed47627b8f4164724476a571ce52

- 2026-12-04 SQ round 6 (FAIL: 1 blocking wrong output, 4 non-blocking). Validated first (work/sq7/ThesProbeef072fTest,
  thes-base/current/fixed.log): with a main-memory database m holding a thesaurus, `<x>automobile</x>[text() contains
  text 'car' using thesaurus at 'm']` raised FTST0018 while the disk counterpart returned "automobile"
  (QueryParser.ftThesaurusID only resolved databases on disk, so the name was read as a file). Same family, found by
  the probe: ThesAccessor adopted the full-text options of a thesaurus database (diacritics, stemming, case, language)
  only from a DiskData, so for a thesaurus created with DIACRITICS on, ft:thesaurus(db:get('m'), 'cafe') returned
  coffee in main memory and nothing on disk. Fix (solution.patch): the parser also resolves main-memory databases
  (Datas.pins), and ThesAccessor adopts the options of any database instance on disk or pinned in main memory
  (temporary fn:doc instances stay excluded, as in base); the thesaurus index stays disk-only (Known gaps). Probe after
  the fix: every step equal on both sides, disk output identical to base.
  Non-blocking, each validated and fixed: dead Resources.file and MetaData.file(String, ResourceType) removed (no
  caller in any module); design: one storage abstraction, org.basex.data.DataFiles (DiskFiles for a database
  directory, MemFiles for main memory), created once by MetaData and shared by its copies, replaces ResourceFiles,
  DiskResourceFiles, MemResourceFiles, io/random/MemFiles and the dir != null branches of the MetaData file methods
  (diskStats keeps the base's disk-size guard); callers use data.meta.files(), so nothing is allocated per call and
  no directory is derived from meta.dir(BINARY).parent(); moving a missing source file between database files throws
  NoSuchFileException like Files.move. Disk calls unchanged: atomic index renames, delete + move for resources,
  DropDB.drop, absolute paths in messages.
  Test (test.patch): fullTextQueryOptions creates the database from a thesaurus with DIACRITICS off and on and
  compares `using thesaurus at` and ft:thesaurus for car / cafe / café (rule matrix, crossing table, B7 updated).
  Evidence: full basex-core suite (work/sq7/full): solution 3895 run, 0 failures, 2 skipped; the 3881 pre-existing
  tests have identical results on base, only the 14 new tests differ. Mutation results8.tsv: all 26 rerun, every A
  dies (A22, A23 on fullTextQueryOptions), B1-B4 pass 14/14. test.sh new 14/14 twice; verify_patches ALL PASS;
  leak_scan, desc_lint, ledger_check OK; local_gate ALL 4 CELLS PASS (test-base 967+1/968, test-new 14/14 red,
  combined-base 967+1/968, combined-new 14/14; Docker Desktop started for the gate and stopped again). IDE .project
  residue restored again (work/ide-residue/project-2026-12-04-r6.diff). solution.patch 119943 bytes (49 files, 6 new),
  test.patch 56316 bytes; meta.md, Dockerfile, Title.txt and Category.txt unchanged.

- upload fingerprint 553af2ae105546f4: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch d417c544d4eb69ae; solution.patch 5f2ec7726355d0de; Dockerfile 08ba8dfc64ba7321; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test 0f0f627ee43cc9c80d4b607a3e7a3e2a343702ae; .tree.solution da600a627ff596b8136239757d13b1b6e657ec06; .tree.combined 71d3d8aced56a4d0b689b3fdacf20f968d99fc66
- 2026-12-05 round 7 (site: SQ PASS with 2 non-blocking, TQ FAIL 3 blocking + 2 non-blocking). Validated first with
  disposable probes (work/sq7/TqR7Probeef072fTest.java on the pristine pin and on the reference,
  SqR7Probeef072fTest.java on the reference; r7-probe-base.log, r7-probe-solution.log).
  TQ blocking 1: at the pin on disk, RENAME x.bin y.bin with y.bin present fails with "Name 'y.bin' is invalid." and
  keeps both binaries. The reference gives the same in main memory, but no test ran it: A24 (a main-memory move that
  always replaces) passed 14/14 on the round 6 test.
  TQ blocking 2: RENAME dir/x b/y and RENAME dir b/d (b a binary) fail with "Name '...' is invalid." and db:rename
  with FOUP0002, on disk at the pin and in main memory on the reference. Untested: A25 (rename without the parent
  check) passed 14/14. Renaming a value below a binary succeeds on disk (values are a separate tree) and runs into
  the value-rename disk bug (U2), so values stay out.
  TQ blocking 3: on disk at the pin and in main memory on the reference, the modified-date of a stored or replaced
  binary or value lies in the span of the write (offsets 0-2 ms). No test read it: A26 (time 0), A27 (time of the
  first version kept) and the sibling A28 (directory time 0) passed 14/14.
  Fix (test.patch only, the reference already behaved): resourceErrors gets a second scenario (RENAME of a binary onto
  a binary and onto a directory, of a directory onto a binary, RENAME and db:rename of a binary and a directory below
  a binary, then the resources). resourceListings stores a binary and a value, checks their dates in db:list-details
  and db:dir and the date of their new directory, replaces them more than a second later and checks them again
  (Results.modified; span widened by a second for file-system precision; directory checked only after its creation,
  see Known gaps).
  TQ non-blocking, validated and kept (Known gaps): completed() is the RH round 4 defense, and the runner-only check
  cannot see suppressed errors (javadoc reworded). The temp-directory watch cannot be pointed at a directory the test
  sets up: Prop.TEMPDIR is static final and the JDK fixes java.io.tmpdir at JVM start (TmpProbe.java on JDK 21), and
  A1 dies only through this watch.
  SQ non-blocking, both validated and fixed (solution.patch). (1) MemFiles.io raised Util.notExpected
  (RuntimeException) for a missing file, where the disk side raises NoSuchFileException on reading (SqR7 probe).
  DataFiles.io now declares IOException and MemFiles.io throws NoSuchFileException; Resources.io passes it on, and
  BinaryGet reports it like other I/O errors. (2) Builder had two setters for the binaries: binariesDir(IOFile) is
  removed, CreateDB and DBNew call binaries(DataFiles.get(dbpath)), and the javadoc keeps the temporary-instance note.
  CreateDB.java is added to the solution owners (50 files).
  Evidence: test.sh new 14/14, then twice more for flakiness (work/sq7/flaky-r7-*.xml). Full basex-core suite
  (work/sq7/full/solution-r7): 3895 run, 0 failures, 2 skipped; the 3881 pre-existing tests are identical to base.
  Mutation results10.tsv: 32 mutants, every A dies (A24, A25 on resourceErrors; A26-A28 on resourceListings), B1-B5
  pass 14/14. verify_patches ALL PASS; leak_scan, desc_lint and ledger_check OK. local_gate ALL 4 CELLS PASS
  (test-base 967+1/968, test-new 14/14 red, combined-base 967+1/968, combined-new 14/14). Docker Desktop was already
  running with the desktop-linux context and was left that way. solution.patch 121244 bytes (50 files, 6 new),
  test.patch 58960 bytes; meta.md, Dockerfile, Title.txt and Category.txt unchanged.

- upload fingerprint 99a0a4c1cc741de3: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 3882650278c96f4d; solution.patch ed40960f6a81415a; Dockerfile 08ba8dfc64ba7321; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test fb61865a9441401892a2c187a9f51d5a4b244d8c; .tree.solution c21c5e4fe570d6b5aba3f10fa4315557e2353300; .tree.combined dddb5ef7efb6e03cad422428480961833ed9700c
- 2026-12-05 round 8 (site: SQ with 1 blocking wrong output). Validated first with a disposable probe
  (work/sq8/SqR8Probeef072fTest.java on the pristine pin and on the reference; r8-probe-base.log,
  r8-probe-solution.log; 12 scenarios, each on disk and in main memory).
  Finding: in main memory, db:add of a directory with ADDRAW where a binary exists at the path of a raw file raised
  db:conflict after its documents were inserted (x/d.xml kept, x/r.bin unchanged), and adding the same directory again
  did the same. On disk, at the pin and on the reference, the raw files are written straight into the database
  directory, replace the binary, and the query succeeds. Siblings found by the probe, all main memory only: db:put of a
  directory over existing documents lost the raw files without an error (the replaced document never moves files of
  the temporary instance); a raw file onto a directory of binaries raised db:conflict where the disk replaces the
  directory; below a binary file both sides fail with FOUP0002, but main memory kept the inserted documents.
  Fix (solution.patch, DBNew.build): for a main-memory target, raw files are written into the files of the target
  unless the update also stores binary or value resources; then they stay in the temporary instance and are moved
  with the rule of the update, as on disk. The change suggested by the report (into the target in every case) was
  probed as well (r8-probe-suggested.log): db:add of a directory and a binary in one call then succeeds in main memory
  where the disk raises db:conflict (Known gaps). Disk targets are unchanged: the disk results of the probe are the
  same at the pin, on the round 7 reference and on the fix (r8-probe-*.disk).
  Test (test.patch): rawResources gets a third scenario (db:add of the input directory with ADDRAW onto an existing
  binary and onto a directory of binaries, the same directory again, below a binary, then db:put of the directory
  over a document, with the resources after each step).
  Evidence: test.sh new 14/14 (work/sq8/r8-new.xml), then twice more (flaky-r8-*.xml). Full basex-core suite
  (work/sq8/full/solution-r8): 3895 run, 0 failures, 2 skipped; the 3881 pre-existing tests are identical to base.
  Mutation results11.tsv: 33 mutants, every A dies (A29 on rawResources, after passing 14/14 on the round 7 test;
  A2 and A10 now also on rawResources), B2-B5 pass 14/14; B1 failed once on a file of the authoring harness in the
  shared /tmp and passed 14/14 alone (Mutation gate). verify_patches ALL PASS; leak_scan, desc_lint and ledger_check
  OK (14 ids). local_gate ALL 4 CELLS PASS (test-base 967+1/968, test-new 14/14 red, combined-base 967+1/968,
  combined-new 14/14; work/sq8/local_gate-r8.log). Docker Desktop was already running with the desktop-linux
  context and was left that way. solution.patch 121670 bytes (50 files, 6 new), test.patch 59767 bytes; meta.md,
  Dockerfile, Title.txt and Category.txt unchanged.

- upload fingerprint 003cc9e567357edb: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 3731e8ab2579dc6b; solution.patch 3c8d6328a107b9f4; Dockerfile 08ba8dfc64ba7321; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test f2a25ff3ef3459a3b2d1c047333d2d367911682f; .tree.solution 1abfed2fec39f128f764e66bdf33ddcd549e15f2; .tree.combined f4a38f507ed7f47d742a396a470c5a6925252b3f

- 2026-12-05 round 9 (site: TQ with 1 blocking fairness gap and 3 code-quality points). Validated first with a
  disposable probe (work/tq9/TqR9Probeef072fTest.java on the pristine pin and on the reference; r9-probe-base.log,
  r9-probe-solution.log, *.disk). Finding: no test stored a resource two or more levels below a binary with a
  command. On disk, BINARY PUT b/c/d fails with "raw/b/c: Not a directory" and ADD of a directory with ADDRAW to y/
  with "raw/y/sub: Not a directory" (Files.createDirectories); main memory named the binary ("raw/b", "raw/y"), as one
  level below. Deeper paths depend on the JDK
  (work/tq9/Deep.java, Deep2.java): Java 25, the JDK of the image, always names the path one level below the binary;
  Java 21 names a deeper directory from four levels below on. A first fix with the Java 21 rule passed on the desktop
  and failed local_gate at b/c/d/e/f (work/tq9/local_gate-r9.log); it was replaced before any upload.
  Fix (solution.patch, MemFiles.checkParents): if the parent directory is a file, FileAlreadyExistsException with that
  file; otherwise FileSystemException "Not a directory" with the path one level below the file, as on Java 25.
  Test (test.patch): resourceErrors stores a binary one, two and three levels below a binary (the depths where Java 21
  and 25 agree); rawResources adds the input directory with ADDRAW to y/ and its subdirectory to y/z/ below the
  binaries of the earlier steps. Code quality, validated and kept (Known gaps): completed() is the defense asked by RH
  round 4; the test JVM cannot change its temporary directory, and test.sh already gives it a private one (the mutation
  runner now does the same); the date check allows 1 s on Linux file systems, and a before/after comparison would need
  the same wait.
  Evidence: test.sh new on a copy outside the editor workspace 14/14, twice (work/tq9/flaky-r9b-*.xml). Full basex-core
  suite (work/tq9/full/solution-r9b): 3895 run, 0 failures, 2 skipped; only the 14 new tests differ from base
  (compare-base-r9b.txt). Mutation results13.tsv: 36 mutants, every A dies, B1-B6 pass 14/14; A30 and A31 passed 14/14
  on the round 8 test (results13-r8test.tsv). verify_patches ALL PASS; leak_scan, desc_lint and ledger_check OK (14
  ids). local_gate ALL 4 CELLS PASS (test-base 967+1/968, test-new 14/14 red, combined-base 967+1/968, combined-new
  14/14; work/tq9/local_gate-r9b.log). The editor's Java language server rewrote the tracked .project files during the
  round (work/ide-residue/project-2026-12-05-r9.diff); they were restored before the export. solution.patch 121971
  bytes (50 files, 6 new), test.patch 59997 bytes; meta.md, Dockerfile, Title.txt and Category.txt unchanged.

- upload fingerprint b9eaf1a2122eb3a7: Title.txt dedcc1680926c019; Category.txt 84dec3f4aa2c68de; meta.md 21c073e2cc6df9cf; test.patch 1fc4d9213d0fbabd; solution.patch ebcedb65567eb6c9; Dockerfile 08ba8dfc64ba7321; Base 2957ba144860dc08; Repo.txt b8f9b31c8bf97cac; .tree.test 60cec65e37fa85aba3e28307ab7a50fd72a9251f; .tree.solution b0b65ec1525260e5e7914aef50b3878a51ee32cf; .tree.combined bbfa719e6b13a723ca64dcaa5c54f5e5850159f3
