# Pathways PR 8: 7-class presentation mapping (Status + Your Ascended). Implementation plan

**Status: PLAN ONLY. Planning authorized by Matt (t94u, 9:06 AM PT 11/22). Not approved for implementation.** No branch, commit or PR exists. Code starts only after Matt approves this plan in his own words. Merge is a separate approval. Do not start this work in a way that interrupts the critical sequence PR 2 → 6 → 5 → 7.

- **Written:** 2026-11-22, about 9:20 AM PT, by GUNGNIR.
- **Base:** `Myndfury89/Ascend-Workout` `main` @ `bbcdf371d323a32c3004342c1b8c5aa5722650c0` (squash of GitHub PR #25 / X8, 9:03 AM PT). Re-checked `main` HEAD = `bbcdf37` at writing.
- **Read method:** read-only. A `git archive` of a clean `main` checkout extracted under `/tmp/ascend-pr489-x5-ro` (no remote writes). No Supabase access.
- **Inputs:** `../CLASS-PATHWAYS-IMPLEMENTATION-PLAN-2026-11-21.md` (PR 8 / G10), `../CLASS-MAPPINGS-PROPOSAL-2026-11-20.md` §2.1–2.4 (titles and proficiency names), `team/VISUALS-PLAN.md` (accent approvals), `team/INVENTORY-VISUALS.md` (V-KEY), `PATHWAYS-PR2-STARTER-TIEBREAK-PLAN.md` (format).
- **Labels:** **[FACT]** read in code at the cited SHA · **[EST]** GUNGNIR estimate · **[HYP]** unverified hypothesis · **PROPOSAL** awaits Matt.
- **Paths:** relative to `app/src/main/java/com/ascend/` unless they start with `app/` or are repo-root docs.

---

## 0. Locked inputs (Matt, 7:47 AM PT 11/22, 11/21 card answers, and t94u)

- Seven classes are kept, along with Class XP 1.30×/0.75×. PR 8 changes neither.
- Titles and proficiency names for the new four, as approved: Blade of the Instant / Precision; Champion of the Round / Combat Rhythm; Walker of the Long Road / Pursuit; Bulwark of the Line / Fortitude.
- Accents, later than the 11/21 plan's still-open D4: Matt (widget t72s495, 7:09 PM PT 11/21, recorded in `VISUALS-PLAN.md`) approved Assassin Nightshade `#D10D8B`, Fighter steel `#B7C5D8`, Ranger jade `#5ECF9A`, Guardian gold `#E0C36A`, plus Fighter/Ranger/Guardian geometry A. Those geometries and palettes are **already on `main`** (GitHub PRs #19 and #20). PR 8 does not redesign them.
- Art release clearance for the 16 character PNGs was granted 9:38 PM PT 11/21 and reconfirmed 7:48 AM PT 11/22. **Promoting the eight new-class PNGs is X3, a dedicated later PR**, not this one. Preserve those exact files; no replacements or redesigns.
- Equipping lives on the Your Ascended class sheet (PR 7). PR 8 does not add a picker or a nav route (X5).
- Community, external integrations, Supabase production, Rive and Health Connect stay off the critical path.
- Mission Control states: implementation complete / PR merged / tests passed / device-verified.

## 1. Goal

Close G10: when the player's primary (or secondary) class is Assassin, Fighter, Ranger or Guardian, Status and Your Ascended present **that** class — title, proficiency name, sigil identity, panel accent — instead of falling through to Neutral / Unbound / the base-body mapping. The four become first-class `StatusClassVariant`s, wired 1:1 to the `ClassKey`s that already exist.

PR 8 does not move PNGs (X3), does not route Your Ascended (X5), does not implement the class sheet (PR 7), and does not add or restyle sigil geometry.

## 2. Dependencies

| Dependency | Status | Notes |
|---|---|---|
| Pathways PR 5 (promote the four classes) | **Required before this PR is playable.** | `ClassCatalog.ALL` is still `listOf(BERSERKER, MONK, MAGE)` (`ClassCatalog.kt:131`) **[FACT]**. Mapping can be written against string ids, but a player cannot equip the new ids until PR 5 (and PR 7 for post-onboarding equip). Implement PR 8 only after PR 5 is merged, or on top of it, without jumping 2 → 6 → 5 → 7. |
| Pathways PR 7 (class sheet) | Not a code dependency | PR 8 may land before or after PR 7; no shared file must conflict if PR 7 only adds a sheet on `YourAscendedScreen`. Prefer after PR 7 so Test 1 presentation and equipping land in order (11/21 graph: PR 7 → PR 8). |
| Pathways PRs 2 and 6 | Indirect, via PR 5 | No file overlap expected. |
| X3 (eight PNGs → `app/src/main/res/drawable/`) | **Not required to merge PR 8.** | After PR 8 and before X3, a release build that maps a new class will show the class **title** and fall back to `ascended_base_*` for the figure (`AscendedFigure.kt:55-56`). Debug builds already have the eight PNGs under `app/src/debug/res/drawable/`. X5 is planned after both X3 and PR 8 so the first production route shows real class art. |
| GitHub PRs #19, #20, #21, #22 (sigils, move-out-of-prototype, medallion glyphs) | **Already on main.** | Do not re-add `ClassKey`s, Chevron/Shield, or glyphs. |

**Conflict with the 11/21 master plan (do not follow those stale bits):**

- Plan D4 said steel/jade/gold and the FRG sigils were unapproved, and that PR 8 should render Neutral geometry until later PRs. **Superseded.** Accents and geometries were approved 7:09 PM PT 11/21 and merged.
- Cited paths `feature/dashboard/prototype/StatusSigil.kt`, `StatusPrototypeModels.kt:10-19`, `ClassSigilSpecMapping.kt` are stale. After GitHub PR #21 (PR 5b), these live under `core/designsystem/sigil/`. `StatusClassVariant` is its own file, not the models file.
- `ClassSigilSpec.kt` already has all eight `ClassKey`s (`:9-18`). PR 8 must **not** add keys or Neutral-geometry fallbacks for classes that already have specs in `ClassSigilCatalog.kt`.

## 3. Current behavior on main @ bbcdf37 [FACT]

| What | Where |
|---|---|
| Status maps only three ids; anything else is Neutral. | `feature/dashboard/StatusComposition.kt:61-67` `variantOf` |
| `StatusClassVariant` has four values (Neutral + starters) with titles and proficiency names. | `core/designsystem/sigil/StatusClassVariant.kt:4-13` |
| `StatusSigilVariant` cores exist only for those four; `classAccent(...)` is exhaustive on them (warm ember applies only to Berserker). | `core/designsystem/sigil/StatusSigil.kt:11-37` |
| `StatusClassVariant.classKey()` is exhaustive on the four. `ClassKey.prototypeVariantOrNull()` returns **null** for Assassin/Fighter/Ranger/Guardian; `statusVariant()` therefore rides on `NEUTRAL`. The renderer still uses `OrnateSigilState.classKey` for geometry, so existing ClassKey goldens already show the approved marks. | `core/designsystem/sigil/ClassSigilSpecMapping.kt:4-32` |
| `SigilClassStyleCatalog.styleFor(StatusClassVariant)` is exhaustive on the four. `styleFor(ClassKey)` for the new four uses `SharedStyle` plus the approved proficiency glyphs (Assassin B, Fighter B, Ranger A, Guardian A). | `core/designsystem/sigil/OrnateSigilModels.kt:129-173` |
| Catalog palettes already use Nightshade / steel / jade / gold. | `ClassSigilCatalog.kt:18, 46-49, 126-234` |
| Your Ascended production mapping returns null for the new ids → unbound title + base body. The four `AscendedClass` entries have `production = false`. | `feature/ascended/YourAscendedViewModel.kt:68-78`; `feature/ascended/model/AscendedModels.kt:27-39` |
| Figure resolution: staged class art → class base art → `ascended_base_*` → placeholder. New-class PNGs exist only under `app/src/debug/res/drawable/` (eight files, ~4.3 MB). Main already has base + Berserker/Monk/Mage. | `feature/ascended/presentation/AscendedArt.kt`; `AscendedFigure.kt:55-56` |
| `FakeStatusPrototype` has several exhaustive `when (variant)` branches (attributes, secondary, recommendations). These will fail to compile once the enum grows unless updated. | `feature/dashboard/prototype/FakeStatusPrototype.kt:13-22, 42-47, 87-100` |
| Status screenshot tests iterate `ClassKey.entries`, not `StatusClassVariant`. Existing assassin/fighter/ranger/guardian goldens should stay identical if style-for-key behavior is preserved. | `feature/dashboard/sigil/StatusClassSigilScreenshotTest.kt:84-86` |
| Mapping test currently **requires** assassin/fighter/ranger/guardian → null. | `app/src/test/.../ascended/YourAscendedMappingTest.kt:22-29` |
| `AscendedFigureRenderTest` `:40-48` does **not** assert that guardian art is absent (the 11/21 plan is stale here). It asserts the Guardian figure content description exists and the placeholder string `ascended_guardian_male.png` does not, because the **base body** resolves. | `app/src/test/.../ascended/prototype/AscendedFigureRenderTest.kt:40-48` |

## 4. Proposed mapping (deterministic)

| class id | `StatusClassVariant` / `AscendedClass` | `classTitle` | `proficiencyName` | Status core / accent |
|---|---|---|---|---|
| `assassin` | ASSASSIN | Blade of the Instant | Precision | `#D10D8B` |
| `fighter` | FIGHTER | Champion of the Round | Combat Rhythm | `#B7C5D8` |
| `ranger` | RANGER | Walker of the Long Road | Pursuit | `#5ECF9A` |
| `guardian` | GUARDIAN | Bulwark of the Line | Fortitude | `#E0C36A` |

`variantOf` keeps today's Neutral fallback for null, unknown, and retired `magician`. Starter ids stay byte-equal.

`productionAvatarClassOf` returns the four `AscendedClass` values; `production` flips to `true` for those four. Unbound / unknown / `magician` still return null.

**Line style for the new `StatusClassVariant`s (PROPOSAL, recommended):** use the same `SharedStyle` + approved proficiency glyph that `styleFor(ClassKey)` already applies. That keeps ClassKey goldens and the already-shipped marks unchanged. Do not invent new line weights in this PR. **[HYP]:** once `prototypeVariantOrNull()` is non-null, `styleFor(key)` will start delegating to `styleFor(variant)`, so the new variant branches **must** match current SharedStyle+glyph or goldens will drift.

## 5. Files to change (exact)

- `core/designsystem/sigil/StatusClassVariant.kt:4-13` — add the four entries; comment "four sigil identities" → Neutral + seven classes.
- `feature/dashboard/StatusComposition.kt:61-67` — four `variantOf` cases.
- `core/designsystem/sigil/StatusSigil.kt:11-25` — four `StatusSigilVariant` cores (hex above). `classAccent` stays Berserker-only for the warm treatment; the new variants use `.core` whether `warm` is on or off (Status already calls `classAccent(..., warm = true)` at `StatusScreen.kt:107`).
- `core/designsystem/sigil/ClassSigilSpecMapping.kt:4-32` — both directions; `prototypeVariantOrNull()` no longer returns null for the four; drop the "no Status prototype variant yet" comment.
- `core/designsystem/sigil/OrnateSigilModels.kt:129-157` — add four `styleFor(variant)` branches identical to current `styleFor(ClassKey)` SharedStyle+glyph. Leave the ClassKey fallback in place as defense in depth.
- `feature/ascended/YourAscendedViewModel.kt:68-78` — map the four ids; update the KDoc (they are no longer "never exposed as production art").
- `feature/ascended/model/AscendedModels.kt:27-39` — `production = true` for the four; update the KDoc.
- `feature/dashboard/prototype/FakeStatusPrototype.kt` — add exhaustive branches for the four. Use simple, obviously-fake attribute lines and coaching copy (debug prototype only). Do not hook real repositories.
- Tests listed in §7. Optional one-sentence `CLASS_SYSTEM.md` / `TESTING.md` note that Status and Your Ascended map all seven ids. Do not change unrelated "Magician" wording (X1).

Do not move PNGs. Do not edit `ClassSigilCatalog`, `ClassSigilSpec`, geometry, or medallion glyph files. Do not add a nav route.

## 6. Room migration / data impact

**None.** Presentation-only. Room stays at v18. No Supabase change. No ledger or selection writes. `YourAscendedArchitectureTest` must still pass: production Ascended files stay free of prototype imports and of the listed progression-mutation paths. PR 8 does not call `setClasses` (that is PR 7).

## 7. Test plan (counts are [EST])

- **`StatusCompositionTest`**: extend ``class ids resolve to sigil variants, unknown is neutral`` (`:60-66`) so the four new ids map to their variants; `null`, `"mystery"` and `"magician"` stay Neutral; starter ids unchanged.
- **New `StatusCompositionSevenClassTest`** (or the same class): all seven live ids map to their own variant; none of those seven falls through to Neutral; titles / proficiency names on the enum match the table in §4.
- **`YourAscendedMappingTest`**: rewrite ``not-yet-shipped...`` so assassin/fighter/ranger/guardian map to their `AscendedClass`; keep unbound → null and `magician` / unknown → null. Rename the test accordingly.
- **`ProductionAvatarClassTest`** if a separate file is cleaner; otherwise the mapping test is enough.
- **`ClassSigilSpecMapping` / style tests:** assert `ClassKey.ASSASSIN.classKey` round-trip and `styleFor(StatusClassVariant.ASSASSIN) == styleFor(ClassKey.ASSASSIN)` (same for the other three), so goldens stay put.
- **`AscendedFigureRenderTest`:** keep `:40-48` as-is unless a compile/resource change breaks it. Do not invert it to require `debug/res` art in unit tests.
- **`FakeStatusPrototype`** compile is the test; no new goldens required for the debug selector unless an existing prototype screenshot enumerates `StatusClassVariant.entries` (none found on this SHA **[FACT]** for the Status ClassKey goldens).
- `verifyRoborazziDebug --tests '*ScreenshotTest*'`: **existing goldens must not change.** If a golden does change, stop and report; do not silently retake.

Verify locally with the four CI gates plus Roborazzi verify. Expected unit-test count: baseline plus about 6–12 methods **[EST]**.

## 8. Acceptance criteria (including device-observable behavior)

After PR 5 (class rows live) and with a player whose primary class is each of the four, on debug or after X3:

1. Status shows that class's title and proficiency name, the approved sigil (already on main), and the approved panel accent. It does not say "The Unawakened" / "Potential" and does not use the Neutral core `#8AA0B8`.
2. Your Ascended title is the class display name (Assassin / Fighter / Ranger / Guardian), not "Unbound". Body-base M/F still works. In **debug**, the matching `ascended_<class>_<base>` PNG renders. In **release before X3**, the figure falls back to `ascended_base_*` (documented, not a bug). In **release after X3**, the class PNG renders.
3. Berserker, Monk and Mage Status / Your Ascended presentation is unchanged (titles, accents, goldens).
4. Unknown ids and `magician` remain Neutral / unbound.
5. CI four gates green; no Room migration; no PNG moves; no nav route.
6. Merge only after Matt's separate own-words approval.

Device-observable checks for this PR itself can be done on a debug build (art present) once PR 5+7 allow equipping; the formal device pass stays the post-PR 7 Test 1 pass, re-checked after X3/X5 for release art and routing.

## 9. Risks

- **Low–medium.** Exhaustive `when`s will not compile until `FakeStatusPrototype` and `styleFor(variant)` are updated. Missing a branch is a compile failure, not a silent Neutral fallback.
- **Golden drift [HYP]** if the new `styleFor(variant)` branches differ from current `styleFor(ClassKey)`. Mitigate by equality tests and by copying SharedStyle+glyph exactly.
- **Release figure fallback before X3** can look like a bug ("I equipped Assassin but I see the base body"). Mitigate by stating it in the PR body and by not routing the screen in production until X5 (after X3).
- `YourAscendedArchitectureTest` remains a tripwire if anyone "helps" by importing prototype Status models into the production screen.

## 10. Out of scope

- X3 PNG promotion; X5 production route; PR 7 class sheet; PR 10/10b geometry (already merged); Rive; evolution stages; scene halos (already decided: no extra halo).
- Community, Health Connect, Supabase, Class XP / multipliers, COMBAT exercises, K10.

## 11. Interaction with PRs 2 / 5 / 6 / 7, X3 and X5

- PR 5 is the playability gate. PR 8 mappings are inert until those ids can be selected.
- PR 7 owns `setClasses` and the sheet on `YourAscendedScreen.kt`. PR 8 only changes the ViewModel mapping and `AscendedClass.production` flags. Coordinate if both touch the ViewModel.
- X3 makes release figures resolve class art. X5, after X3 and PR 8, is the first time a release user can open this surface from Status.

## 12. Mission Control tracking (4 states)

| State | PR 8 criterion |
|---|---|
| Implementation complete | PR open, head SHA recorded, 4 gates green on push + pull_request |
| PR merged | Squash SHA on `main` after Matt's own-words merge approval |
| Tests passed | Post-merge `main` CI green on the merge SHA |
| Device-verified | Debug: each of the seven classes shows its own Status title/sigil/accent and Your Ascended figure. Release figure check waits on X3; route check waits on X5. Formal pass is the post-PR 7 Test 1 device run, re-checked after X3/X5 |

## 13. Size

**M**: ≈ 1.5–2.5 dev-days **[EST]**, including exhaustive-when updates, tests and golden verification. (11/21 plan: M.)

## 14. Cloud-agent brief (ready to paste; use **only after** Matt approves this plan in his own words)

```
Pathways PR 8: 7-class Status + Your Ascended presentation mapping, branched from current main (rebase onto PR 5 if not yet in main). Planning-only until this brief is used. Do not merge. Do not interrupt PR 2 → 6 → 5 → 7. Do not move PNGs, add navigation, or change sigil geometry.

Wire Assassin/Fighter/Ranger/Guardian as first-class StatusClassVariant and production AscendedClass:

- StatusClassVariant.kt: titles Blade of the Instant / Champion of the Round / Walker of the Long Road / Bulwark of the Line; proficiency Precision / Combat Rhythm / Pursuit / Fortitude.
- StatusComposition.variantOf: map assassin, fighter, ranger, guardian; keep Neutral for null/unknown/magician; do not change starter ids.
- StatusSigilVariant cores: #D10D8B, #B7C5D8, #5ECF9A, #E0C36A. Warm accent stays Berserker-only.
- ClassSigilSpecMapping: 1:1 with existing ClassKeys.
- SigilClassStyleCatalog.styleFor(variant): copy current styleFor(ClassKey) SharedStyle + approved glyphs. Add equality tests so Roborazzi goldens do not change.
- productionAvatarClassOf + AscendedClass.production = true for the four.
- Update FakeStatusPrototype exhaustive whens with simple fake copy.

Tests: extend StatusCompositionTest; YourAscendedMappingTest must now map the four ids and still reject magician/unknown. No PNG moves. No golden retakes unless you must stop and report a drift.

Verify: ./gradlew --no-daemon testDebugUnitTest assembleDebug ktlintCheck detekt and verifyRoborazziDebug --tests '*ScreenshotTest*'. Report PR URL, head SHA, files changed, test count, CI ids/results. Do not merge.
```

## 15. Questions for Matt

1. **D-PR8-1 (only if you disagree with the recommended default):** Flip `production` / `productionAvatarClassOf` in this PR (recommended: yes, with release figures falling back to the base body until X3), or wait to flip the Your Ascended mapping until X3 lands so release never shows a base-body figure under a new-class title?
2. Approve the PR 8 plan for implementation (branch + PR, CI, no merge)?


## Decision recorded 2026-11-22 9:17 AM PT (Matt, widget t95s665)
D-PR8-1: Switch the new-class figures in PR 8; X3 will supply the art.
