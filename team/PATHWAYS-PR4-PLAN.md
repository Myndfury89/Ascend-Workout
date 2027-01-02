# Pathways PR 4: COMBAT exercises (3 rows). Implementation plan

**Status: PLAN ONLY. Planning authorized by Matt (t94u, 9:06 AM PT 11/22). Not approved for implementation.** No branch, commit or PR exists. Code starts only after Matt approves this plan in his own words. Merge is a separate approval. Do not start this work in a way that interrupts the critical sequence PR 2 → 6 → 5 → 7.

- **Written:** 2026-11-22, about 9:20 AM PT, by GUNGNIR.
- **Base:** `Myndfury89/Ascend-Workout` `main` @ `bbcdf371d323a32c3004342c1b8c5aa5722650c0` (squash of GitHub PR #25 / X8, 9:03 AM PT). Re-checked `main` HEAD = `bbcdf37` at writing.
- **Read method:** read-only. A `git archive` of a clean `main` checkout extracted under `/tmp/ascend-pr489-x5-ro` (no remote writes). No Supabase access.
- **Inputs:** `../CLASS-PATHWAYS-IMPLEMENTATION-PLAN-2026-11-21.md` (PR 4 scope, §2 graph), `../CLASS-MAPPINGS-PROPOSAL-2026-11-20.md` §5 (row values), `../CLASS-MAPPINGS-COMPARISON-2026-11-21.md` §4.1 and worked examples, `PATHWAYS-PR2-STARTER-TIEBREAK-PLAN.md` (format).
- **Labels:** **[FACT]** read in code at the cited SHA · **[EST]** GUNGNIR estimate · **[HYP]** unverified hypothesis · **PROPOSAL** awaits Matt.
- **Paths:** relative to `app/src/main/java/com/ascend/` unless they start with `app/` or are repo-root docs.

---

## 0. Locked inputs (Matt, 7:47 AM PT 11/22, 11/21 card answers, and t94u)

- COMBAT exercises approved 11/21: Shadowboxing, Heavy Bag Rounds, Footwork Drills. **Not** Sprint Intervals (comparison decision 5 / master-plan D8).
- Seven classes are kept, along with Class XP 1.30×/0.75×. PR 4 changes neither.
- Order is PR 2 → 6 → 5 → 7. PRs 4, 8 and 9 come later and must not interrupt that sequence. Equipping lives on the Your Ascended class sheet (PR 7).
- Community, external integrations, Supabase production, Rive and Health Connect stay off the critical path. PR 4 touches none of them.
- `preferredSetSize` stays **null** on these three rows (11/20 proposal §5; 11/21 plan).
- Mission Control states: implementation complete / PR merged / tests passed / device-verified.

## 1. Goal

Seed three built-in COMBAT exercises so existing and fresh installs receive them, and so later class work (Fighter / Assassin favored tags, the COMBAT activity family) has real loggable rows. This closes gap G3 in the 11/21 plan. It does not promote the four new classes, change XP, or add Sprint Intervals, Walking, or Farmer's Carry.

## 2. Dependencies

| Dependency | Status on `main` @ `bbcdf37` | Notes |
|---|---|---|
| Pathways PR 3 (seed insert-missing for classes and exercises) | **Satisfied.** Merged as GitHub PR #23 (8:09 AM PT 11/22). | `SeedExerciseCatalogUseCase.kt:20-26` already loads `exerciseDao.ids()`, inserts only missing catalog ids, and never overwrites existing or user-created rows. **[FACT]** |
| Pathways PRs 2, 6, 5, 7 | Not required | PR 4 can be reviewed in parallel (11/21 graph), but implementation must not jump the 2 → 6 → 5 → 7 queue. |
| Pathways PR 5 / 9, X3, X5 | Not required | Combat rows help later Fighter/Assassin evidence. Speed for Assassin still needs K10 (PR 9) plus timed runs/rows, not these DURATION rows. |
| Room / Supabase | None | No schema change. |

**Numbering caution.** GitHub PR #14 was titled "PR 4: SigilState + ClassSigil component" (a different, already-merged sigil slice). This plan is **Pathways PR 4** (COMBAT exercises).

## 3. Current behavior on main @ bbcdf37 [FACT]

| What | Where |
|---|---|
| Built-in catalog is 16 `Seed(...)` rows. None carries the `COMBAT`, `BREATH_CONTROL` or `AQUATIC` tags. Categories in use: Bodyweight, Core, Conditioning, Cardio, Weights, Agility, Recovery. There is no "Combat" category string yet. | `core/domain/usecase/SeedExerciseCatalogUseCase.kt:57-191` |
| Seed is insert-missing and idempotent (PR 3). Re-running once every catalog id is present is a no-op. | `SeedExerciseCatalogUseCase.kt:9-26`; `core/database/dao/ExerciseDao.kt:31` `ids()` |
| Callers seed on launch paths: onboarding, workouts list, log-workout. Unchanged by this PR. | `feature/onboarding/OnboardingViewModel.kt`; `feature/workouts/WorkoutsViewModel.kt`; `feature/workouts/LogWorkoutViewModel.kt:92` |
| `ActivityTag.COMBAT` already exists and is in the vocabulary. | `core/model/ClassModels.kt:21, 27-28` |
| A set whose exercise tags contain `COMBAT` maps to `ActivityFamily.COMBAT` (first match, before aquatic / row / mobility / strength). | `core/data/repository/AscendBuildEvidenceProvider.kt:116-119` |
| Distance/time logging is unchanged here. These three rows are `ObjectiveType.DURATION` / seconds, so `LogWorkoutViewModel.addSet` already stores `durationSeconds` (`:128`). | `LogWorkoutViewModel.kt:110-131` |
| Preview class favored tags already include COMBAT for Assassin and Fighter (`PreviewClassCatalog`). Those classes are not live until PR 5. | 11/21 plan G1; `ClassCatalog.kt:131` `ALL = listOf(BERSERKER, MONK, MAGE)` |

## 4. Files to change (exact)

Add three `Seed(...)` entries at the end of `CATALOG` in `core/domain/usecase/SeedExerciseCatalogUseCase.kt` (after Stretching, currently `:181-190`). `preferredSetSize` stays null. `isWeighted` stays false (default).

| id | name | category | primary | measurement | tags |
|---|---|---|---|---|---|
| `ex-shadowbox` | Shadowboxing | Combat | `AttributeType.AGILITY` | `ObjectiveType.DURATION` / `seconds` | `COMBAT,HIGH_INTENSITY_CARDIO,EXPLOSIVE` |
| `ex-heavybag` | Heavy Bag Rounds | Combat | `AttributeType.ENDURANCE` | `ObjectiveType.DURATION` / `seconds` | `COMBAT,HIGH_INTENSITY_CARDIO,MUSCULAR_ENDURANCE` |
| `ex-footwork` | Footwork Drills | Agility | `AttributeType.AGILITY` | `ObjectiveType.DURATION` / `seconds` | `COMBAT,EXPLOSIVE,BALANCE` |

These are the 11/20 §5 / 11/21 plan values, already approved as the COMBAT set. Category `"Combat"` is a free-form string like `"Cardio"` or `"Agility"`; it is not an enum. `"Agility"` already exists on Jump Rope (`:163-169`). Tag strings must stay comma-separated with no spaces, matching the existing catalog style (`:66`).

Optional one-line mention in `WORKOUT_SYSTEM.md` (catalog size 16 → 19) and/or `TESTING.md`, if those docs currently hard-count the 16 built-ins. Do not change other wording. Do not add optional coverage rows (`ex-sprint`, `ex-walk`, `ex-farmercarry`).

No other production files. Callers, DAOs, XP, Class XP, Health Connect, Community and Rive stay untouched.

## 5. Room migration / data impact

**None.** Exercise rows already have `tags`, `category`, `primaryAttribute`, `measurementType`, `defaultUnit`, `preferredSetSize`. Room stays at v18. Existing installs pick up the three ids on the next `SeedExerciseCatalogUseCase()` call because of PR 3's insert-missing path. Already-edited built-in rows and user-created exercises are never overwritten. **There is no Supabase change.**

## 6. Test plan (counts are [EST])

Reuse the in-memory Room harness in `app/src/test/java/com/ascend/core/domain/usecase/ExerciseSeedInsertMissingTest.kt`.

- **`CombatExerciseSeedTest`** (new, same package or beside the seed test):
  - Fresh DB: after `SeedExerciseCatalogUseCase()`, ids `ex-shadowbox`, `ex-heavybag`, `ex-footwork` are present; names, categories, primary attributes, `DURATION` / `seconds`, tags (split/trim) and `isBuiltIn=true` match the table; `preferredSetSize` is null; `isWeighted` is false.
  - Existing 16-row DB: the three ids are inserted; the previous 16 rows are byte-equal; user-created exercises (see `userExercise()` in the seed test, `:169-183`) stay untouched.
  - Re-run is a no-op (including a second run after the 16-row backfill).
- **`CombatFamilyEvidenceTest`** (new, beside `app/src/test/.../core/data/repository/AscendBuildEvidenceProviderTest.kt`):
  - A completed workout whose sets are only these three exercises resolves `dominantFamily` / evidence families to `ActivityFamily.COMBAT`.
  - A workout of only `ex-run` still resolves to `ActivityFamily.RUN_WALK` (no regression).
- **Update** `ExerciseSeedInsertMissingTest` only if a hard-coded catalog size or `REQUIRED_CATALOG_IDS` must mention the new ids. Prefer not to broaden that test's required-id set beyond what it already checks (`:198`); the new test owns the three ids.
- Do not change existing test expectations otherwise. No Roborazzi goldens should change.

Verify locally: `./gradlew --no-daemon testDebugUnitTest assembleDebug ktlintCheck detekt` and `verifyRoborazziDebug --tests '*ScreenshotTest*'`. Expected unit-test count: baseline on this SHA plus about 6–10 methods **[EST]**.

## 7. Acceptance criteria (including device-observable behavior)

1. Fresh install and an existing install that already had the 16-row catalog both show Shadowboxing, Heavy Bag Rounds and Footwork Drills in the Log Workout exercise picker, under categories Combat / Combat / Agility.
2. Logging a duration set on each of the three stores `durationSeconds` and leaves `distance` null. Player XP / Class XP formulas are unchanged (volume is still the duration value, as for Plank).
3. A workout composed of these exercises contributes `ActivityFamily.COMBAT` evidence. This is the device-visible hook for later Fighter-focused awakening (comparison worked example); PR 4 does not itself awaken any class.
4. Sprint Intervals, Walking and Farmer's Carry are **not** in the catalog.
5. CI four gates green. No Room migration. No screenshot golden change.
6. Merge only after Matt's separate own-words approval.

## 8. Risks

- **Low.** Additive seed rows only. Mitigated by insert-missing (already on main) and the two new tests.
- **[HYP]** Testers may expect these duration sets to also create Speed / pace evidence. They will not; Speed needs distance + time (PR 9) on run/row sets. Document that in the PR description so it is not treated as a PR 4 bug.
- Category string `"Combat"` is new. The picker already displays `exercise.category` (`LogWorkoutScreen.kt:212`). No category enum to update.

## 9. Out of scope

- Sprint Intervals, Walking, Farmer's Carry (11/20 optional list; Sprint Intervals stays out per D8).
- K10 time-on-distance (PR 9), 7-class presentation (PR 8), class promotion (PR 5), awakening (PR 6), equipping (PR 7), X3, X5.
- Preferred set sizes, workout-duration derivation (D6), Class XP / multipliers, Community, Health Connect, Rive, Supabase, signing.

## 10. Interaction with PRs 2 / 5 / 6 / 7 / 9

- No file overlap with the planned PR 2 / 6 / 5 / 7 slices.
- After PR 5, Assassin and Fighter `favoredTags` already include `COMBAT`, so these rows start earning Class XP / proficiency on favored work. That is intended and needs no PR 4 code.
- These rows do **not** make Assassin `dominantEligible` on Speed (comparison Assassin-focused row: SPD stays ZERO without pace data). PR 9 covers that.

## 11. Mission Control tracking (4 states)

| State | PR 4 criterion |
|---|---|
| Implementation complete | PR open, head SHA recorded, 4 gates green on push + pull_request |
| PR merged | Squash SHA on `main` after Matt's own-words merge approval |
| Tests passed | Post-merge `main` CI green on the merge SHA |
| Device-verified | Deferred to the post-PR 7 Test 1 emulator + physical pass; confirm the three exercises appear in Log Workout on an existing install as well as a fresh one |

## 12. Size

**S**: ≈ 0.5 dev-day **[EST]**, including tests and any one-line doc count update.

## 13. Cloud-agent brief (ready to paste; use **only after** Matt approves this plan in his own words)

```
Pathways PR 4: add three COMBAT catalog exercises on a branch from current main. Planning-only until this brief is used. Do not merge. Do not interrupt PR 2 → 6 → 5 → 7 if those are in flight; rebase onto latest main.

Add these Seed rows at the end of CATALOG in app/src/main/java/com/ascend/core/domain/usecase/SeedExerciseCatalogUseCase.kt. preferredSetSize = null, isWeighted = false, tags with no spaces:

- ex-shadowbox, Shadowboxing, Combat, AGILITY, DURATION, seconds, COMBAT,HIGH_INTENSITY_CARDIO,EXPLOSIVE
- ex-heavybag, Heavy Bag Rounds, Combat, ENDURANCE, DURATION, seconds, COMBAT,HIGH_INTENSITY_CARDIO,MUSCULAR_ENDURANCE
- ex-footwork, Footwork Drills, Agility, AGILITY, DURATION, seconds, COMBAT,EXPLOSIVE,BALANCE

Do not add Sprint Intervals or any other exercises. Do not change the insert-missing seed logic. No Room migration, no Supabase, no XP or UI changes.

Tests: CombatExerciseSeedTest (fresh + existing 16-row DB, tag parse, no overwrite, idempotent) and CombatFamilyEvidenceTest (these three → ActivityFamily.COMBAT; ex-run still RUN_WALK).

Verify: ./gradlew --no-daemon testDebugUnitTest assembleDebug ktlintCheck detekt and verifyRoborazziDebug --tests '*ScreenshotTest*'. No golden changes. Report PR URL, head SHA, files changed, test count, both CI run ids/results. Do not merge.
```

## 14. Questions for Matt

None that block the plan. The three row values, the exclusion of Sprint Intervals, and `preferredSetSize = null` are already decided. Approving this plan for implementation (branch + PR, CI, no merge) is the remaining gate.
