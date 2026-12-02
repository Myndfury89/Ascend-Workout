# Pathways PR 5: promote Assassin, Fighter, Ranger and Guardian to real classes (Option B). Implementation plan

**Status: PLAN ONLY.** Matt authorized **implementation planning** in his own words (t94u, 9:06 AM PT 11/22): "PR 5 (four-class promotion using Option B) … Follow the dependency order PR 2 → PR 6 → PR 5 → PR 7. Begin actual implementation only when dependencies and acceptance criteria are satisfied." No branch, commit or PR exists. Merge is a separate own-words approval.

- **Written:** 2026-11-22, about 9:14 AM PT, by GUNGNIR (executor pass).
- **Base:** `main` @ `bbcdf371d323a32c3004342c1b8c5aa5722650c0` (includes #23, #24 Room v18 and #25). Main CI on `bbcdf37` succeeded (run 45047221625).
- **Read method:** read-only clone in `/tmp/ascend-plan`. No remote writes, no Supabase.
- **Inputs:** master plan `../CLASS-PATHWAYS-IMPLEMENTATION-PLAN-2026-11-21.md` §0, §1 G1/G5/G9, PR 5; `../CLASS-MAPPINGS-COMPARISON-2026-11-21.md` §6 (Option B); `../CLASS-MAPPINGS-PROPOSAL-2026-11-20.md` §2.1–2.4; `BETA-TEST-PLAN.md` §2.2; `PATHWAYS-PR6-PLAN.md`; `PATHWAYS-PR2-STARTER-TIEBREAK-PLAN.md`.
- **Labels:** **[FACT]** · **[EST]** · **[HYP]** hypothesis, unconfirmed · **PROPOSAL**.
- **Paths:** relative to `app/src/main/java/com/ascend/` unless they start with `app/` or are repo-root docs.

---

## 0. What "Option B" means (quoted)

"Option B" here is the **class attribute-multiplier** option. It is unrelated to X8's "Option B: gate behind a compile-time flag" (`AUTO-X8-…PLAN.md:172`) and to the Visuals "Option B: Approve with changes" (`INVENTORY-VISUALS.md:14`).

From `CLASS-MAPPINGS-COMPARISON-2026-11-21.md` §6 (lines 238–245), verbatim:

> **Option B (PROPOSAL)** widens the secondaries and trims the off-attributes, staying inside 0.70–1.50. Each class keeps its primary as its highest multiplier:
>
> | Option B | STR | END | AGI | DIS | REC | Sum |
> |---|---|---|---|---|---|---|
> | Assassin | 0.85 | 0.85 | **1.50** | 1.30 | 0.70 | 5.20 |
> | Fighter | **1.35** | **1.30** | 1.20 | 0.85 | 0.75 | 5.45 |
> | Ranger | 0.75 | **1.45** | 1.30 | 0.95 | 0.80 | 5.25 |
> | Guardian | **1.40** | 1.25 | 0.70 | 1.15 | 1.35 | 5.85 |

Approval record, master plan §0 line 21, verbatim: "| Multipliers | **Option B** for the new 4 (STR/END/AGI/DIS/REC):<br>Assassin 0.85/0.85/1.50/1.30/0.70<br>Fighter 1.35/1.30/1.20/0.85/0.75<br>Ranger 0.75/1.45/1.30/0.95/0.80<br>Guardian 1.40/1.25/0.70/1.15/1.35 | `CLASS-MAPPINGS-COMPARISON-2026-11-21.md` §6 |" (Matt's card answers, about 6:56–6:57 PM PT 11/21). Comparison §6 also notes: "Tags, signatures and Class XP are unchanged in both options, so **awakening behaves identically under A and B**."

## 1. Goal

Make the four classes **real, seeded `ClassDefinition`s** (7 total) with Option B multipliers and the approved titles, keys and categories. They start **Locked** (`startsAwake = false`) and become usable only by permanent awakening (PR 6) or onboarding recommendation. Retire the preview catalog and the hard-coded "Yet to Awaken" flag. **This is the PR where the classes go live.**

## 2. Dependencies and entry criteria

| Item | State at writing | Needed |
|---|---|---|
| PR 1 (#24) awakening model, v18 | Merged [FACT] | ✓ |
| PR 3 (#23) seed insert-missing | Merged [FACT] (`ClassRepositoryImpl.kt:40-45`) | ✓ Existing installs gain the 4 rows without overwriting edits |
| PR 2 (#26) K9 | Open, CI green, not merged [FACT] | **Must merge first** |
| PR 6 | Plan only | **Must merge first.** Without its guard, onboarding makes all 7 selectable (G5, `OnboardingViewModel.kt:196-200`) |
| PR 4 COMBAT exercises | Not started; Matt: "PRs 4, 8 and 9 come later" (7:47 AM) | **Not required** (no code dependency). See §9 and conflict C1 |
| **D7**: progression preferences and presentation keys for the new 4 | **Unconfirmed.** Dashboard log marks "O-PREFS" decided at 7:47 AM PT (`DASHBOARD-MAINTENANCE.md:89`), but the content isn't recorded there | **Blocking.** `ClassCatalogCompletenessTest` requires a preference row per selectable class (`app/src/test/.../classes/ClassCatalogCompletenessTest.kt:59-61`) |

**Entry criteria:** #26 and PR 6 merged with main CI green; D7 confirmed (§12); this plan's line refs re-read on the new `main`.

## 3. Current behavior on main @ bbcdf37 [FACT]

| What | Where |
|---|---|
| `ClassCatalog`: BERSERKER `:18`, MONK `:53`, MAGE `:88-129` (`startsAwake = true` at `:128`); `ALL = listOf(BERSERKER, MONK, MAGE)` `:131`; `byId` `:133` | `core/domain/classes/ClassCatalog.kt` |
| `ClassDefinition` fields incl. `presentation`, `enabled = true`, `startsAwake = false` | `core/model/ClassModels.kt:52-80` |
| Preview catalog (tags `:33, :41-47, :63, :79`; styles `:34, :48-56, :64-72, :80-88`; `PREVIEW_IDS` `:96`). Only consumer: onboarding | `core/domain/classes/PreviewClassCatalog.kt` (97 lines); `feature/onboarding/OnboardingClassSelection.kt:39-40, 70, 86-99, 204-231 (PreviewClassCard), 324-339 (PreviewDetailsDialog)` |
| Preview test | `app/src/test/java/com/ascend/core/domain/classes/PreviewClassCatalogTest.kt` |
| `BuildClass(id, displayName, active)`: new 4 `active = false` | `core/domain/build/ClassBuildSignatures.kt:4-21` (`:12-15`) |
| `ClassAffinity.active` delegates to `buildClass.active` | `core/domain/build/BuildAffinityCalculator.kt:19` |
| Build Analysis prints "Potential · Yet to Awaken" when `!affinity.active` | `feature/build/BuildIdentityScreen.kt:165-167`; VM `feature/build/BuildIdentityViewModel.kt:38-67` (no awakening input) |
| Tests pinning the flag/preview | `ClassBuildSignaturesTest.kt:33-37` ("only berserker, monk and mage are active"); `BuildIdentityContentRenderTest.kt:64`; `OnboardingClassCardRenderTest.kt:107-113` ("the preview section is shown…") |
| Progression preferences: 3 rows; `ALL` `:70`; resolver `byId` | `core/domain/training/ranking/ClassProgressionPreferenceCatalog.kt:13-72`; `ClassProgressionPreferenceResolver.kt:13` |
| Completeness test runs over "selectable" classes and checks preference rows | `ClassCatalogCompletenessTest.kt:15-61` |
| **Seed timing:** `seedDefinitions()` runs only from onboarding (`OnboardingViewModel.kt:60`) and Quests (`feature/quests/QuestsViewModel.kt:52`). `definitions()` returns DB rows if any exist (`ClassRepositoryImpl.kt:47-48`), so an **existing install sees 3 classes until Quests is opened** | as cited |
| Id-branching presentation that maps new ids to Neutral/null (PR 8 scope, **unchanged here**) | `feature/dashboard/StatusComposition.kt:61-67`; `feature/ascended/YourAscendedViewModel.kt:72-78` |
| Recommendation keywords include `favoredWorkoutCategories` | `core/domain/classes/ClassRecommendationEngine.kt:31-54` |

## 4. Design

### 4.1 Four `ClassDefinition`s (append after MAGE, `ClassCatalog.kt:129`; `ALL` `:131` → 7)

All values are from the approved columns of `BETA-TEST-PLAN.md` §2.2 / proposal §2. Option B multipliers are quoted in §0.

| Field | Assassin | Fighter | Ranger | Guardian |
|---|---|---|---|---|
| id / name | `assassin` / Assassin | `fighter` / Fighter | `ranger` / Ranger | `guardian` / Guardian |
| classTitle | Blade of the Instant | Champion of the Round | Walker of the Long Road | Bulwark of the Line |
| description (approved) | Speed and precision — explosive bursts, sharp footwork, and striking at the decisive moment. | The complete athlete — strength, conditioning, and combat rhythm trained together. | Distance and terrain — steady endurance carried over long roads and uneven ground. | Strength that holds — loaded, controlled, and built to last through recovery and stability. |
| fitnessIdentity (flagged in master §0) | Fast, explosive, and precise | Balanced strength and conditioning | Durable distance endurance | Strong, stable, and resilient |
| favoredWorkoutCategories | preview styles `:34` verbatim | `:48-56` verbatim | `:64-72` verbatim | `:80-88` verbatim |
| favoredTags | `:33` | `:41-47` | `:63` | `:79` |
| primary / secondary | AGI / DIS | STR, END / AGI | END / AGI | STR / REC, END |
| STR/END/AGI/DIS/REC | 0.85/0.85/1.50/1.30/0.70 | 1.35/1.30/1.20/0.85/0.75 | 0.75/1.45/1.30/0.95/0.80 | 1.40/1.25/0.70/1.15/1.35 |
| proficiency key / name | PRECISION / Precision | COMBAT_RHYTHM / Combat Rhythm | PURSUIT / Pursuit | FORTITUDE / Fortitude |
| Class XP favored / neutral | 1.30 / 0.75 | 1.30 / 0.75 | 1.30 / 0.75 | 1.30 / 0.75 |
| startsAwake | false | false | false | false |
| presentation (**D7**) | `assassin` / `sharp` / **`nightshade`** / `precision` / `flicker_edge` / `snap_fast` | `fighter` / `versatile` / `steel` / `combat_rhythm` / `rhythmic_beat` / `combo_sequence` | `ranger` / `trail` / `jade` / `pursuit` / `drifting_trail` / `long_continuous` | `guardian` / `fortified` / `gold` / `fortitude` / `grounded_hold` / `stacked_steady` |

**[FACT]** Nothing reads `presentation` keys today (comparison doc line 54), so steel/jade/gold have no visual effect in PR 5. Rendering stays Neutral until PR 8 / PR 10b (D4).

**Starter rows stay byte-for-byte unchanged.**

### 4.2 Progression preferences (`ClassProgressionPreferenceCatalog.kt`: 4 rows after `:68`; `ALL` `:70` → 7). **D7.**

| Class | favoredDimensions | discouraged | favoredTags | rewardModifier |
|---|---|---|---|---|
| Assassin | CARDIO_INTERVAL, CARDIO_PACE, REPS, VARIATION, TEMPO, REST | — | EXPLOSIVE, HIGH_INTENSITY_CARDIO, COMBAT | 1.0 |
| Fighter | LOAD, REPS, SETS, CARDIO_INTERVAL, VARIATION, REST | — | its 4 favored tags | 1.0 |
| Ranger | CARDIO_DISTANCE, CARDIO_DURATION, CARDIO_INCLINE, CARDIO_PACE, REPS | — | its 3 favored tags | 1.0 |
| Guardian | LOAD, EXTERNAL_LOAD, SETS, TEMPO, REST | REDUCE_REST | its 4 favored tags | 1.0 |

[FACT] Every dimension exists in `ProgressionDimension` (`core/model/ProgressionCandidateModels.kt`).

### 4.3 `BuildClass.active` → awakening state
- `ClassBuildSignatures.kt:4-21`: **remove** the `active` property. `BuildAffinityCalculator.kt:19`: remove `ClassAffinity.active`. The Build layer stays pure; awakening isn't a Build concept.
- `BuildIdentityViewModel.kt:38-67`: inject `ClassAwakeningRepository`; `combine(…, awakening.observe(userId))`; add `awakeClassIds: Set<String>` to `BuildIdentityUiState` (`:22-30`).
- `BuildIdentityScreen.kt:154-167`: `ClassAffinityRow(affinity, isDominant, awake)`. Show "Potential · Yet to Awaken" when `!awake`. Copy is unchanged; the final Locked wording is D1/PR 7.
- [FACT] `BuildArchitectureTest` forbids `ClassRepository` in `core/domain/build/**`. This design adds nothing there.

### 4.4 Onboarding (`OnboardingClassSelection.kt`)
- Delete the preview section `:86-96`, `previewFor` `:70`, `:99`, `PreviewClassCard` `:204-231`, `PreviewDetailsDialog` `:324-339` and the imports `:39-40`.
- Render all 7 definitions through `ClassCard`. Non-selectable ones (PR 6's `selectable` set) are dimmed, not clickable, with a "Locked" badge reusing `Badge` (`:233`). Content description: "<Name> class, locked". Details stay viewable.
- Interim copy until D1: "Locked — awaken through training." (PROPOSAL; PR 7 finalizes the wording).
- Hint text `:60-64` currently says "Any class is available regardless of the suggestion". **That becomes false.** Proposed replacement: "Your class shapes training priorities, Class XP, and a unique proficiency — it never locks exercises, attributes, Skills, or rank. Starter classes and your recommended class are available now; others awaken through training." (PROPOSAL, part of D1.)
- File header comment `:44-51`: update.

### 4.5 Seed at app start (fixes the seed-timing gap in §3)
- `core/data/repository/ClassAwakeningObserver.kt` (from PR 6): call `classRepository.seedDefinitions()` once inside `start()` before collecting. It's idempotent insert-missing (`ClassRepositoryImpl.kt:40-45`). [FACT] The observer is outside `BuildArchitectureTest`'s scan list.
- Without this, an existing install has no Assassin/Fighter/Ranger/Guardian rows until Quests is opened. The PR 6 evaluator (which filters to defined classes) and the PR 7 sheet would then miss them.

### 4.6 Delete preview
- Delete `core/domain/classes/PreviewClassCatalog.kt` and `app/src/test/java/com/ascend/core/domain/classes/PreviewClassCatalogTest.kt`. **First** copy its tag/style values into a frozen fixture in `ClassCatalogSevenClassTest` so the "favoredTags equal former preview tags" assertion survives.

## 5. Files to change (exact)

| File | Change |
|---|---|
| `core/domain/classes/ClassCatalog.kt` | `:129-131`: +4 definitions; `ALL` → 7; KDoc. |
| `core/domain/training/ranking/ClassProgressionPreferenceCatalog.kt` | `:68-70`: +4 rows; `ALL` → 7. |
| `core/domain/build/ClassBuildSignatures.kt` | `:3-21`: drop `active`; update the KDoc line `:3` ("Only the first three are currently playable"). |
| `core/domain/build/BuildAffinityCalculator.kt` | `:18-20`: drop `active`. |
| `feature/build/BuildIdentityViewModel.kt` | `:22-30`, `:41-67`: awakening input. |
| `feature/build/BuildIdentityScreen.kt` | `:154-167` and call site: awake flag. |
| `feature/onboarding/OnboardingClassSelection.kt` | §4.4. |
| `core/data/repository/ClassAwakeningObserver.kt` | §4.5 (file created in PR 6). |
| `core/domain/classes/PreviewClassCatalog.kt` | **Delete.** |
| `app/src/test/java/com/ascend/core/domain/classes/PreviewClassCatalogTest.kt` | **Delete.** |
| `app/src/test/java/com/ascend/core/domain/classes/ClassCatalogCompletenessTest.kt` | `:15-61`: 7 classes; starter test `:53-57` unchanged; tighten Class XP to exact 1.30/0.75 (T1-CAT-08). |
| `app/src/test/java/com/ascend/core/domain/build/ClassBuildSignaturesTest.kt` | `:33-37`: replace "only … active" with "every definition has a BuildClass and a signature". |
| `app/src/test/java/com/ascend/feature/build/BuildIdentityContentRenderTest.kt` | `:64`: drive "Yet to Awaken" from `awakeClassIds`. |
| `app/src/test/java/com/ascend/feature/onboarding/OnboardingClassCardRenderTest.kt` | `:107-113`: replace the preview test with locked-card tests (§7). |
| `app/src/test/java/com/ascend/core/domain/classes/ClassAffinityVocabularyTest.kt` | +1 test: the 4 new tag sets summarize (COMBAT → "combat technique", `ClassAffinityVocabulary.kt:31`). |
| New tests | §7. |
| `CLASS_SYSTEM.md` | Document the 7 classes and awakening; add Option B values. |
| `TESTING.md` | New test classes. |

**Not touched:** Room schema, migrations, `AscendDatabase.kt` (v18), `ClassRecommendationEngine.kt`, `StatusComposition.kt`, `YourAscendedViewModel.kt`, `AscendedModels.kt`, sigil code, drawables (X3/PR 8), `SeedExerciseCatalogUseCase.kt` (PR 4), logging UI (PR 9), CI, Supabase.

## 6. Data / migration impact

**No Room bump** (stays v18). [FACT] All class fields are strings/numbers on `class_definition` (`core/database/entity/ClassEntities.kt`), and `startsAwake` exists since v18. New rows arrive through the PR 3 insert-missing seed at runtime, not SQL. Existing rows are never overwritten. **Rollback** is data-safe: rows remain, nothing deletes them. A rolled-back build would see 7 rows from `definitions()`, and [HYP] the pre-PR 6 onboarding guard would then make all 7 selectable, so roll back PR 5 **and** keep PR 6. No Supabase change.

## 7. Test plan (counts [EST]: +28 to +36)

1. `ClassCatalogCompletenessTest` (updated, 6 → 7 tests): 7 ids exactly; unique proficiency keys; exact 1.30/0.75; every class has a preference row.
2. **New** `app/src/test/java/com/ascend/core/domain/classes/ClassCatalogSevenClassTest.kt`:
   - `seven unique ids in catalog order`
   - `titles match the approved strings`
   - `favored categories match the former preview styles verbatim`
   - `favored tags equal the former preview tags` (frozen fixture)
   - `multipliers are within 0_70 to 1_50 on 0_05 steps and the primary is the peak`
   - `new classes do not start awake`
   - `starter definitions are byte-equal to the pre-PR-5 snapshot`
   - `every definition maps to a BuildClass and a signature`
   - `assassin accent token is nightshade, never violet`
3. **New** `OptionBMultiplierTest.kt`: `option B values are exact for all twenty attributes`; `option A values fail` (Assassin STR 0.90 ≠ 0.85).
4. **New** `app/src/test/java/com/ascend/core/data/repository/NewClassRewardFlowTest.kt` (Robolectric, pattern of `ClassRewardFlowTest.kt`). Four classes × {Player XP unchanged by class; Class XP lerp at affinity 0 / 0.5 / 1; proficiency 0 on non-favored; attribute scaling}. Comparison goldens under Option B: **Guardian STR 8, DIS 43, Class XP 153, Fortitude 34; Ranger END 290, DIS 10** (master plan PR 5; BETA-TEST-PLAN T1-XP-06).
5. **New** `ClassRecommendationSevenClassTest.kt`: the 9-goal table from comparison §5 with PR 2 active. Includes **Maintenance → Mage** (tie vs Guardian), **Endurance → Ranger**, **Speed & agility → Assassin**, **Sport performance → Assassin**, **Strength + boxing → Berserker** (tie with Fighter), **Endurance + running → Mage** (tie with Ranger).
6. **New** `ClassProgressionPreferenceSevenClassTest.kt`: `each new class has the approved dimensions`; `guardian discourages reduce rest`.
7. `ClassBuildSignaturesTest` (replaced test) + `BuildIdentityContentRenderTest`: `a non-awakened class shows yet to awaken`; `an awakened new class does not`.
8. `OnboardingClassCardRenderTest`: `all seven classes render`; `a locked class is announced as locked and is not selectable`; `the recommended new class is selectable`.
9. `OnboardingViewModelTest`: `an existing three-row install gains the four rows without overwriting edits` (pairs with `ClassSeedInsertMissingTest`); `a recommended ranger is awakened and saved on completion`.
10. **New** `ClassAwakeningObserverSeedTest`: `start seeds missing definitions once`.
11. `ClassAffinityVocabularyTest`: +1.

Must stay green: all existing reward/affinity suites, `BuildArchitectureTest`, the 4 `*ScreenshotTest*` (no baseline change expected: [HYP] none render onboarding or Build Analysis).

## 8. Acceptance criteria

**Code/CI:** §7 green; Four gates green on push + pull_request; DB v18; starter snapshot test green; only §5 files.

**Gameplay on a device (debug build; observed in the post-PR 7 pass, but PR 5 alone is testable on these points):**
1. **Fresh install**, goal **Endurance** → onboarding recommends **Ranger** (Strong match), preselected. Starters selectable, Assassin/Fighter/Guardian show **Locked** and can't be tapped. Complete → selection saved as Ranger.
2. Fresh install, goal **Maintenance** → **Mage** recommended (K9 tie win over Guardian); all 4 new classes Locked.
3. Fresh install, goal **Speed & agility** → **Assassin** recommended and selectable.
4. **Existing install** (upgrade from a pre-PR 5 debug build with Berserker selected) → launch, no crash. Berserker still selected; Class XP and proficiency totals unchanged; Build Analysis lists all 7 with "Yet to Awaken" on the 4 new.
5. Log completed workouts that make a new class `dominantEligible` → Build Analysis: that class's "Yet to Awaken" disappears within one refresh. Equipping it needs PR 7. **[HYP] recipe, unconfirmed:** Guardian is likely the quickest. Its signature totals 3.2 (STRENGTH 1.0, RECOVERY 0.8, VERSATILITY/ENDURANCE 0.5, SPEED/DISTANCE 0.2; `ClassBuildSignatures.kt:141-151`), so Strength OK (≥ 2 days, ≥ 3 qualifying sets, `BuildTuning.kt:19-21`) plus Recovery evidenced (OK or ZERO) reaches coverage 1.8/3.2 ≥ 0.5. The exact workout script should come from the BETA-TEST-PLAN / PR 12 fixtures, not this note.
6. **Known, expected until PR 8** [FACT]: a new class as primary shows the **Neutral** sigil on Status (`StatusComposition.kt:61-67`) and the neutral figure on Your Ascended (`YourAscendedViewModel.kt:72-78`). Not a PR 5 defect.

## 9. Risks and regression risks

| Risk | Likelihood | Mitigation |
|---|---|---|
| Starter balance drift | Low | Byte-equal starter snapshot test |
| All 7 selectable if PR 6 isn't in | High if mis-ordered | Entry criterion; `OnboardingClassCardRenderTest` locked test |
| Existing installs miss new rows until Quests opens | **Certain without §4.5** [FACT] | App-start seed (§4.5) |
| New class equipped → Neutral sigil/figure; Your Ascended may title it via `figureClass` → "Unbound" (`YourAscendedScreen.kt:94`) | Certain until PR 8 / PR 7 label fix | Documented in §8.6; PR 7 fixes the label |
| Assassin/Fighter can't earn COMBAT evidence (no COMBAT exercises until PR 4) [FACT: no COMBAT seed rows] | Certain until PR 4 | Awakening still possible via onboarding; Assassin Speed also needs PR 9 (K10). Matt deferred PR 4/9 |
| Progression ranking changes for players with a new primary | Low | Preference rows only affect players with that class; tests |
| Rollback leaves 7 rows | Low | Keep PR 6 if PR 5 is reverted (§6) |
| Large diff (≈ 15 files) hurts review | Medium | Commit order: catalog → prefs → build flag → onboarding → deletes |

## 10. Out of scope
COMBAT exercises (PR 4), presentation mapping/sigils/art (PR 8, PR 10, X3), K10 (PR 9), equip sheet and final Locked UI (PR 7), debug override (PR 11), Supabase/Community/HC/Rive.

## 11. Size
**L**: ≈ 3.5 dev-days [EST] (master plan: L, 3.5), +0.25 for §4.5.

## 12. Questions for Matt (only if blocking)

- **D7 (blocking; GUNGNIR verifies first):** Approve the **progression preferences** (§4.2) and the **presentation keys** (§4.1 last row: Assassin `nightshade`; Fighter/Ranger/Guardian `steel`/`jade`/`gold` as inert strings, Neutral render until D4) as proposed? **[HYP] This may already be covered by the "O-PREFS decided 7:47 AM PT" entry (`DASHBOARD-MAINTENANCE.md:89`). Unconfirmed.** GUNGNIR should check the 7:47 AM wording before asking Matt again.
- **D1 interim copy (not blocking for PR 5):** Use the interim "Locked — awaken through training." and the revised onboarding hint (§4.4) until PR 7 finalizes D1.

---

## 13. Locked Decisions (Matt, 2026-12-01, 9:52 PM PT)

- **D7 (LOCKED):** Approved the proposed PR 5 progression preferences (§4.2) and presentation keys (§4.1: Assassin `nightshade`, Fighter `steel`, Ranger `jade`, Guardian `gold`). Note: D4 (class accents and sigils) was already approved on 2026-11-21 and merged in PR #19/#20.
