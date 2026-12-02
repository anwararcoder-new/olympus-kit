# Ideas Pool — FuelLabs/sway

Entry fields: name · eligibility (AVAILABLE / IDEA HOLD / DISQUALIFIED) · lifecycle (UNSELECTED / SELECTED / IN PROGRESS / APPROVED / RETIRED) · first seen · last reviewed · verified SHA · outcome · depth · families/requirements · length verdict · upstream clearance · probe result · rank reason · append-only status history

## 1. Available

(none)

## 2. Selected or in progress

## 3. Hold

## 4. Approved

## 5. Disqualified or retired

### typed-slices-end-to-end
- Eligibility: **DISQUALIFIED (prior implementation, merged)** · Lifecycle: RETIRED
- First seen: 2026-12-02 · Last reviewed: 2026-12-02 · Verified SHA: `2ce2b31118efa701fb21c1c2e2a4ad9f32ba5e9c`
- Outcome: typed `&[T]` slice syntax, `__slice` and `__slice_elem` intrinsics, and `str` slices (#5069–#5072).
- Upstream: merged in PR #6307 (syntax), #6282 (`__slice` and `__elem_at`, ticked as "`__slice_elem`" in #5110), and
  #4996/#6079/#6202 (`str`). The #5063 checkboxes are stale.
- Probe: not required (blocked before probing). The control `slice_intrinsics` passes at head, which confirms the
  feature is present.
- History:
  - 2026-12-02: entered and disqualified. Evidence in `Stage 00 Record.md` §6.1.

### const-slices-and-references
- Eligibility: **DISQUALIFIED (mechanical collapse, length SHORT)** · Lifecycle: RETIRED
- First seen: 2026-12-02 · Last reviewed: 2026-12-02 · Verified SHA: `2ce2b31118efa701fb21c1c2e2a4ad9f32ba5e9c`
- Outcome: `const` declarations whose types are or contain `str`, `&[T]` or `&T`.
- Depth: on paper, const_eval + IR verifier + data section + ASM. In practice, one layer suffices.
- Families / requirements: 8 / 10. Length verdict: SHORT (≈139K model).
- Upstream: #5110 item unticked; no implementing PR; none of 93 ahead forks has related commits.
- Probe: control `slice_intrinsics` PASS. Probes `probe_cstr`/`probe_cslice`/`probe_cref` fail with the const type
  gates or "Could not evaluate initializer".
- Removal reason: an inline-at-use shortcut of +25/−5 lines passes 12 of 13 probes in debug and release
  (`probe-const-inline-shortcut.diff`), and ~15 more lines cover the last one.
- History:
  - 2026-12-02: entered and disqualified. Evidence in `Stage 00 Record.md` §6.2.
