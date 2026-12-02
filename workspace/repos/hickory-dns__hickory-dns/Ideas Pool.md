# Ideas Pool — hickory-dns/hickory-dns

Entry fields: name · eligibility (AVAILABLE / IDEA HOLD / DISQUALIFIED) · lifecycle (UNSELECTED / SELECTED / IN PROGRESS / APPROVED / RETIRED) · first seen · last reviewed · verified SHA · outcome · depth · families/requirements · length verdict · upstream clearance · probe result · rank reason · append-only status history

## 1. Available

## 2. Selected or in progress

## 3. Hold

### dns-cookies
- Eligibility: IDEA HOLD · Lifecycle: UNSELECTED · First seen: 2026-12-02 · Last reviewed: 2026-12-02
- Outcome: client and server DNS Cookies (RFC 7873, RFC 9018 server cookies, BADCOOKIE retry).
- Length verdict: EDGE leaning SHORT (≈ 500 lines, model ≈ 150–175K). Forks not searched. No probe.
- History:
  - 2026-12-02: held; see `SHORTLIST-2026-12-02.md`. Do not start Stage 01 on it.

## 4. Approved

## 5. Disqualified or retired

### ixfr-journal
- Eligibility: **DISQUALIFIED** · Lifecycle: RETIRED · First seen: 2026-12-02 · Last reviewed: 2026-12-02
- Verified SHA: `3e70b5a1424e0924f03d0714dbf9b8c633b97b0a`
- Outcome: real IXFR (RFC 1995) from the journaled sqlite store, surviving restarts, AXFR-style fallback.
- Reasons: public fork `Guilt92/OutisCloud-hickory-dns` implements incremental deltas, large-transfer streaming and
  stale-history refusal inside hickory's own code (2026-11-20/25); length SHORT (shortcut A 4 lines, B 51 lines,
  B++ ≈ 120–150 lines; model ≈ 139–162K).
- Probe: control AXFR PASS; IXFR deltas FAIL at base (no SOA in the answer).
- History:
  - 2026-12-02: disqualified (public fork implementation + SHORT). Evidence in `Stage 00 Record.md` §6.1.
