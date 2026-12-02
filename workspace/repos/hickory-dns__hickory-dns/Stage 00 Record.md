# Stage 00 Record — hickory-dns/hickory-dns

## 1. Repository decision

**ELIGIBLE (licence to confirm at prechecks)** — Rust, 5,516 stars, commit 2026-12-01, no AI-tool markers.
GitHub reports the licence as `NOASSERTION` because the repo is dual-licensed (LICENSE-APACHE + LICENSE-MIT,
"MIT OR Apache-2.0"); both are allowed, and rhai (accepted) has the same dual licence.

## 2. Repository facts (observed 2026-12-02T00:59Z)

| Fact | Value | Source |
|---|---|---|
| URL | https://github.com/hickory-dns/hickory-dns | repo_gate |
| Stars / forks | 5,516 / 691 | GitHub API |
| Last commit | 2026-12-01T12:20:55Z, Luna Yao, "bin: serve DNS over HTTP/3" | `git log -1` |
| Language / toolchain | Rust, workspace, `rust-version = "1.88"`; built with rustc 1.100.1 | Cargo.toml, local build |
| Licence | MIT OR Apache-2.0 (LICENSE-MIT, LICENSE-APACHE); GitHub SPDX `NOASSERTION` | LICENSE files |
| AI-tool markers | none at root | `ls -a` |
| Build | `cargo test -p hickory-integration --features sqlite --test integration --no-run -j 3` green (1m51s) | local |

## 3. Analysis head

`main` @ `3e70b5a1424e0924f03d0714dbf9b8c633b97b0a`, observed 2026-12-02T00:59:38Z, re-verified with `git ls-remote`
at 2026-12-02T01:09:44Z (unchanged).

## 4. Project map (zone transfer seams)

- `crates/server/src/zone_handler/catalog.rs` (1,285): routes only `AXFR` to `zone_transfer()`; IXFR goes to the
  ordinary lookup path. Single response message ("TODO(issue #351): Send more than one message").
- `zone_handler/auth_lookup.rs` (371): `ZoneTransfer { start_soa, records: AxfrRecords, end_soa }` — AXFR shape only.
- `store/in_memory/mod.rs` (849) / `inner.rs` (1,113): `zone_transfer()` builds the full zone.
- `store/sqlite/mod.rs` (1,360) + `persistence.rs` (363): dynamic updates (RFC 2136) written to a journal table
  `records(client_id, soa_serial, timestamp, record)` as a write-ahead log; recovery replays it. The full dump at
  journal creation and the first update's records share the old serial with no marker between them.
- Client side: `crates/net/src/client/mod.rs` already parses IXFR answer streams (`ClientStreamXfr::Ixfr`).
- No secondary role: PR #4119 (merged 2026-10-28, djc) merged `ZoneType::Primary` and `Secondary` into
  `Authoritative`; #1501 (bluejekyll): primary/secondary is "an area of unfinished work".

## 5. Repository opportunities

- Server answers IXFR without any transfer at all (base: empty answer, no SOA).
- Transfers larger than one message (#351, open since 2017).
- DNS Cookies (RFC 7873/9018): see the 2026-12-02 shortlist; EDGE leaning SHORT, not pursued.

## 6. Idea analyses

### 6.1 Real IXFR (RFC 1995) from the journaled sqlite store — **DISQUALIFIED**

**Outcome.** A primary answers IXFR with the differences since the client's serial, from history that survives a
restart, falling back to a full transfer when the history cannot reach the client's serial.

**Oracle.** Applying the IXFR differences to the client's old AXFR gives the new AXFR (both from the repo).

**Public implementation found (step 2.1 — disqualifies):** public fork `Guilt92/OutisCloud-hickory-dns`
(fork of hickory-dns/hickory-dns, pushed 2026-11-27), default branch `main`:
- `5e023abd68` 2026-11-20 "feat(dns): implement incremental transfer deltas" — +233/−30 in
  `store/sqlite/mod.rs` (+22), `store/sqlite/persistence.rs` (+60), `zone_handler/catalog.rs` (+123),
  `zone_handler/mod.rs` (+6), `catalog_tests.rs`;
- `a06fe3c9a7` 2026-11-20 "feat(dns): stream large AXFR responses" — +149/−25 (`catalog.rs`);
- `5b85126d53` 2026-11-25 "fix(dns): verify chained TSIG AXFR responses";
- `ff25bcc1d5` 2026-11-25 "fix(dns): refuse unframed stale IXFR history" — +135/−23;
- the fork also carries `task.md` / `TASK_STATUS.md`: likely another author's task on the same repo (duplicate and
  Scope Gate risk on top of solution leakage).
Independent projects with IXFR (not descendants, recorded as context only): `daygle/daygle-dns` (uses
hickory-proto/hickory-server as libraries, own journal-based IXFR, Apache-2.0, 1 star), BoronDNS, bindizr, runes,
hopf, ironbind, donna, stria (no hickory dependency), NLnetLabs `domain`.

**Upstream:** no PR implements IXFR; #16 (open, 2016, bluejekyll: Raft log replication "utilizing ... IXFR") is a
design wish, not a ruling; #4241 / #3962 mention IXFR only in passing.

**Collapse probes (run for real, disposable tree, removed afterwards)**

Probe test `ixfr_probe_tests.rs` in `tests/integration-tests` (catalog over TCP, `SqliteZoneHandler` with a journal
file, three dynamic updates: add `new.example.com A`, delete `www.example.com AAAA` RRset, add apex TXT; serial
2015082403 → 2015082406):

| tree | changed lines | control: AXFR after updates | weak: IXFR answer valid per RFC 1995 (full or incremental) and applies to the new zone | deltas: incremental answer starting at the client serial | deltas after restart from the journal |
|---|---|---|---|---|---|
| pristine head | — | PASS | (not run on base) | FAIL: no SOA in the answer | FAIL: same |
| **A: full-transfer fallback** (route IXFR like AXFR) | **+2 −2 = 4 lines, 2 files** | PASS | **PASS** | FAIL: "IXFR answered with a full zone although the history is available" | FAIL: same |
| **B: per-serial snapshot diff** (snapshot after every update, condensed diff on IXFR) | **+49 −2 = 51 lines, 4 files** | PASS | PASS | **PASS** | FAIL: snapshots are memory-only |

Command: `cargo test -p hickory-integration --features sqlite --test integration -- ixfr_probe_tests --test-threads=1`.

Next shortcut B++ (estimated, not built): persist the per-serial snapshots (or the computed diffs) in a new sqlite
table with a schema step in `persistence.rs` and load them at recovery: ≈ +70–100 on top of B → **≈ 120–150 lines,
one layer (sqlite store) plus the catalog route**. Replaying the existing journal cannot rebuild the oldest snapshot
because the initial dump and the first update share a serial with no marker. The public fork's real implementation is
the same order of size (+233 for deltas; +149 for multi-message streaming; +135 for stale-history refusal).

**Length forecast (long-horizon §3)**

| item | result |
|---|---|
| 1. Layers reworked | 1–2 (sqlite store/journal, catalog route); multi-message streaming (#351) would add the response path, but it is a separate long-standing AXFR issue |
| 2. Reading load | necessary files ≈ 10K lines (catalog 1.3K, auth_lookup 0.4K, message_response 0.7K, zone_handler/mod 0.6K, sqlite 1.7K, in_memory 2.0K, server/mod 1.3K, client xfr 0.8K, tsig 0.55K, update_message 0.6K), of which ≈ 6–8K genuinely needed ≈ 60–80K tokens |
| model | 69K + 1.16 × (60–80K) ≈ **139–162K** |
| 3. Modes | sqlite with journal vs restart; condensed vs per-version answers (both legal); DNSSEC-signed zones; TSIG |
| 4. Shortcut test | A = 4 lines (passes the RFC-validity oracle); B = 51 lines (passes deltas); B++ ≈ 120–150 lines (passes restart) |
| 5. Language weight | Rust |
| 6. **Verdict** | **SHORT** |

**Disposition: DISQUALIFIED** — (1) complete public implementation of the core in a public fork (PLAYBOOK step 2.1);
(2) length verdict SHORT. No requirement table kept.

### 6.2 DNS Cookies (RFC 7873 + RFC 9018) — IDEA HOLD (not re-analysed today)

Carried from `SHORTLIST-2026-12-02.md`: EDGE leaning SHORT (≈ 500 lines, "one path per layer", model ≈ 150–175K).
Not probed; not available. Forks were not searched for this idea.

## 7. Ranking of AVAILABLE ideas

None.

## 8. Open facts

- Fork scan for DNS Cookies not done.
- Fork scan finished (246 forks pushed since 2025-06; branch names + default-branch commit messages). Other
  transfer-related forks: `zachsmith1/hickory-dns` (12 `zach/replication-*` branches: deltas, incremental-catchup,
  snapshots, redb, object-store — a separate replication system, adds to the public-implementation risk),
  `cpu/hickory-dns` (`cpu-axfr-auth*`), `Cyberax/hickory-dns` (`feat/fix-rrsig-in-axfr`), `jmestwa-coder`
  (`axfr-tcp-only`, already upstream). None changes the disposition.

## 9. Run changes

- 2026-12-02: first Stage 00 record for hickory-dns. IXFR analysed, both shortcuts built and run, disqualified.
