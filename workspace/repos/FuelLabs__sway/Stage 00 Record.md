# Stage 00 Record — FuelLabs/sway

Run date: 2026-12-02 · PLAYBOOK step 2 on the supplied idea "typed slices end to end" (References RFC #5063).

## 1. Repository decision

**ELIGIBLE (with an activity warning).** Every hard gate passes. Commit activity fell sharply after August 2026, and that
lowers the value of any idea here.

## 2. Repository (observed 2026-12-02T01:00–01:58Z)

| Fact | Value | Source |
|---|---|---|
| URL | https://github.com/FuelLabs/sway (canonical, not a fork) | `gh api repos/FuelLabs/sway` |
| Stars / forks | 61,312 / 5,415 reported (6,053 direct forks listed by the API) | API |
| Licence | Apache-2.0 | API, `LICENSE` |
| Language | Rust | API |
| Archived | false; README has no deprecation, sunset or maintenance-mode notice | API, README |
| Gate script | `scripts/repo_gate.py FuelLabs/sway` → ELIGIBLE, length_rank=2, no AI-tool folders | run 2026-12-02 |
| Releases | v0.72.1 2026-08-28, v0.72.0 2026-07-27, v0.71.2 2026-05-26 | API |
| Commits/month | 2025: 38 41 45 50 44 34 27 27 39 30 19 11 · 2026: 10 14 8 14 11 17 20 11 **2 3 1** (Jan–Nov) | `git log` |
| Active authors since 2026-09 | Igor Rončević, Daniel Frederico Lins Leite (both maintainers) | `git log` |
| Discontinuation | none found. Web searches for 2026 Fuel Labs news, layoffs, sunset or roadmap returned no announcement; 2026 sources are low quality (token unlock schedules, a token all-time low in June 2026, a chain migration in April 2026). The Fuel blog was not fetched directly | web search 2026-12-02 |

Maturity: production compiler toolchain (forc, sway-core, sway-ir, LSP, formatter, std, e2e VM harness). Build and test
path: `cargo build --release --bin test`, then `target/release/test --kind e2e [-r] -- <regex>` (in-process FuelVM,
no fuel-core needed for `run` tests). Measured locally: one e2e test ≈ 1–2 s; the full filter pass over 977 tests
takes ≈ 1–4 min. Release build time was not measured.

## 3. Analysis head

`master` @ `2ce2b31118efa701fb21c1c2e2a4ad9f32ba5e9c` (2026-11-24 "Implement `DeclEngineReserve`…", #7756).
First observed 2026-12-02T01:00Z and re-verified with `git ls-remote` at 2026-12-02T01:57:44Z (unchanged). The clean
checkout `checkout/` matches it.

## 4. Project map (seams relevant to slices and constants)

- Parser and AST: `sway-parse`, `sway-ast` (`intrinsics.rs` lists `__slice` and `__elem_at`).
- Type system: `sway-core/src/type_system/info.rs` (`TypeInfo::Slice`, `StringSlice`, `Ref`).
- Program checks: `sway-core/src/language/ty/program.rs:451-485`. This is the gate that rejects `str` and slices in
  `const` (`StringSliceInConst`, `SliceInConst`) and in configurables.
- IR generation: `sway-core/src/ir_generation/function.rs` (6,367 lines; `compile_const_expr` at 4471,
  `compile_const_decl` at 4645), `const_eval.rs` (2,305 lines; already folds `__slice` and `__elem_at` and
  `*__elem_at`, but rejects `Ref`), `compile.rs` (`compile_constants`).
- IR: `sway-ir/src/irtype.rs` (`Slice`, `TypedSlice`, `StringSlice`), `constant.rs` (`ConstantValue::Slice`,
  `Reference`).
- ASM: `sway-core/src/asm_generation/fuel/data_section.rs:155-158`, where `todo!()` is hit for constant references and
  slices.
- Oracle harness: `test/src/e2e_vm_tests` (`should_pass/language/slice/*`, `string_slice/*`, `const_eval`).

## 5. Repository opportunities

- The References RFC tracking issue (#5063) still has many unchecked boxes. Several are stale: the slice items were
  implemented in 2024 and the boxes were never ticked.
- Real open gaps: references inside aggregates and recursive types; dereferencing on the left-hand side of an
  assignment; references in `match`/`let` patterns; `&mut T` parameters replacing `ref mut`; reference equality;
  `__addr_of` for references; heap allocation through escape analysis; forbidding references in storage, ABI and main.
- From #5110 (slices, by maintainer xunilrj, still OPEN): `str`/slices in constants, configurables and storage;
  slicing `str`; `AbiEncode`/`AbiDecode` for `&[T]`; an `Index` trait (maintainer PR #6356 open since 2024 → blocked);
  deprecating the `__slice[T]` syntax.

## 6. Idea analyses

### 6.1 typed-slices-end-to-end (supplied) — DISQUALIFIED (prior implementation, merged)

Supplied scope: the #5063 unchecked items #5069 (new typed slice syntax), #5070 (`__slice`), #5071 (`__slice_elem`) and
#5072 (`str` slices), without #5073 (remove `raw_slice`).

All four are already in master. The issue checkboxes were never updated:

| Item | Implemented by | Evidence |
|---|---|---|
| #5069 `&[T]` / `&mut [T]` syntax | PR #6307 "Support for slice new syntax &[T]" (xunilrj, merged 2024-08-05) | parsed and type-checked at head |
| #5070 `__slice` | PR #6282 "Slice/Array intrinsics: `__slice` and `__elem_at`" (merged 2024-07-19) | `sway-ast/src/intrinsics.rs:50` |
| #5071 `__slice_elem` | same PR #6282. The intrinsic is named `__elem_at`; issue #5110 ticks "`__slice` and `__slice_elem` intrinsic https://github.com/FuelLabs/sway/pull/6282" | `intrinsics.rs:51` |
| #5072 `str` slices | PR #4996 "String slices" (2023-08-22), #6079 (boundaries, 2024-05-31), #6202 (`match`, 2024-07-01) | `TypeInfo::StringSlice` |

Runtime confirmation: the control `should_pass/language/slice/slice_intrinsics` (slicing arrays, slicing slices,
`&mut [T]`, `__elem_at` read/write, a Vec built on `&mut [T]`) **passes** at head. The supplied evidence is accurate
but does not show absence: `__slice_elem` is missing only as a name, and the `data_section.rs` `todo!` concerns
*constants* (see 6.2). Because the core was merged upstream, no probe was required.

Long-horizon §3: not applicable (blocked before length).

### 6.2 const-slices-and-references (residual narrowing) — DISQUALIFIED (collapse, SHORT)

**Outcome.** `const` declarations (module, local, associated, library) can have types that are or contain `str`,
`&[T]` and `&T`, and behave like any other constant.

**Upstream.** #5110 (maintainer-filed, OPEN): "allow string slices in constants" is unticked. No PR implements it. Open
PR #7743 (pederbe) only explains configurable references in diagnostics, and #7733 rejects references in storage; both
are adjacent, not overlapping. No maintainer rejection found.

**Forks.** 6,053 direct forks were listed. 1,056 were pushed after they were created. Of those, 922 could be compared
with `compare/master...<fork>:<branch>`; the other 134 return 404 (deleted or disabled). 93 are ahead of upstream, and
**none** has a commit mentioning slice, `__slice`, `__elem_at`, 5063/5069–5072, or constant references/strings
(`grep -iE`). Forks of forks were not scanned.

**Probe and control (head 2ce2b311, disposable worktree, now removed).**
- Control: `target/release/test --kind e2e -- slice_intrinsics` → ✅ 1 passed.
- Probe `probe_cstr` (`const GREETING: str = "hello world";`) → compile error "`str` or a type containing `str` on
  `const` is not allowed."
- Probe `probe_cslice` (`const PRIMES: &[u64] = __slice(&[2,3,5,7,25],0,5);`) → "slices or types containing slices on
  `const` are not allowed." and "Could not evaluate initializer to a const declaration."
- Probe `probe_cref` (`const ANSWER: &u64 = &42;`) → "Could not evaluate initializer to a const declaration."

All three fail because the feature is missing; nothing failed for environment reasons.

**Collapse probe — built and run for real.** The shortcut skips const evaluation for any const whose type contains
`str`/slice/ref, inlines the initializer at each use, and drops the two const type gates. Size: **+25 / −5 lines in 3
files** (`const_eval.rs` +15, `function.rs` +10/−2, `program.rs` −3). Saved diff:
`workspace/repos/FuelLabs__sway/probe-const-inline-shortcut.diff`.

| Probe | What it exercises | Shortcut result (debug and release) |
|---|---|---|
| cstr / cslice / cref | top-level str, `&[u64]`, `&u64` | ✅ |
| k1 | `(u64, str)` tuple const | ✅ (ICE with top-level-only check; fixed by making the check recursive) |
| k2 | const built from another str const | ✅ |
| k3 | `match` on a const `str` pattern | ✅ |
| k4 | `[str; 2]` | ✅ |
| k5 | `&[u64]` sliced from a const array | ✅ |
| k6 | associated `const NAME: str` | ✅ |
| k7 | struct with `str` and `&[u64]` fields | ✅ |
| k8 | `& &u64` from a const ref | ✅ |
| k9 | local const `&[u64]` | ✅ |
| k10 | value const derived from a slice const (`const LAST: u64 = *__elem_at(PRIMES, 4)`) | ❌ "Could not evaluate initializer" |

k10 is the only distinction that survives, and the obvious next step ("inline transitively when a const depends on an
inline const", about 15 more lines) removes it. The configurable and storage variants are a different promise (SDK
offsets, ABI JSON, storage layout), so they cannot be added to make this idea longer.

**Idea card (recorded for completeness; DISQUALIFIED).**
- G1 answer key: the same expression written as a `let` in the function body (twin path), run in the e2e VM.
- G2 surfaces × modes: {module, local, associated, library const} × {debug, release} × {script, contract}.
- G3 layers that would be reworked by a real solution: const_eval (`Ref` of literals and of consts), IR verifier and
  global initializer shapes for `str`-in-aggregate, data section pointer entries plus address materialization in Fuel
  ASM. A real solution needs them; **a passing solution does not** (see shortcut).
- G4 wrong solutions: inline-at-use (passes 12/13); a top-level-only type check (ICE on k1/k4/k7); dropping the gate
  without inlining (`todo!` panic in `data_section.rs`).
- G5 families (8 / 10 requirements): R1 str const · R2 typed slice const · R3 reference const · R4 nested in
  tuple/array/struct · R5 const-from-const and value consts derived from them · R6 `match` on const str · R7
  associated/local/library consts · R8 debug+release · R9 `&mut` in const still rejected · R10 configurables keep their
  current errors.
- G6: repo box OK; upstream clear; overlap risk low.

**Length forecast (long-horizon §3).**
1. Layers that must be reworked to pass: **one**, IR generation of const uses (`function.rs`/`const_eval.rs`). The
   type check change is a deletion.
2. Reading load for a confident solver: `const_eval.rs` (2,305 lines) plus the const parts of `function.rs` (~600)
   plus `program.rs` checks (~100) plus slice tests (~400) ≈ 3.4K lines ≈ 35K tokens. Even with `data_section.rs` (632)
   and Fuel ASM constant loading (~1,500), it is ≈ 60K tokens. 69K + 1.16 × 60K ≈ 139K, far below 256K.
3. Modes: debug and release only (no backend or reopen modes).
4. Shortcut test: **failed**. 25 lines reach 12 of 13 probes, and ~15 more reach all 13.
5. Language weight: Rust (good, but it cannot save a one-layer change).
6. **Verdict: SHORT → DISQUALIFIED.**

## 7. Ranking

No AVAILABLE idea for FuelLabs/sway at this head.

## 8. Open facts

- Other #5063 reference items (references in aggregates and recursive types, LHS deref, references in `match`/`let`
  patterns, `&mut T` parameters replacing `ref mut`) were **not analysed** in this run. They are unexamined leads, not
  pool entries. Given the activity drop (6 commits Sep–Nov 2026), these are a lower priority than the BaseX fallback.

## 9. Run changes

- New repository record. Added two pool entries, both DISQUALIFIED (6.1 prior implementation, 6.2 collapse).
- Disposable worktree `probe-tree` and its build removed. Only the shortcut diff is kept as evidence.
- Fallback unchanged: BaseXdb/basex `main-memory-parity`, AVAILABLE (EDGE, one Orion quick check first). Its head
  `15d4e61884affecc68d60de0f88e4f627c9cb99d` was re-verified as current at 2026-12-02T01:58Z.
