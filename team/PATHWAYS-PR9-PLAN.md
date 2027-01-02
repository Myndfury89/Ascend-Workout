# Pathways PR 9: K10, record time on distance sets. Implementation plan

**Status: PLAN ONLY. Planning authorized by Matt (t94u, 9:06 AM PT 11/22). Not approved for implementation.** No branch, commit or PR exists. Code starts only after Matt approves this plan in his own words. Merge is a separate approval. Do not start this work in a way that interrupts the critical sequence PR 2 → 6 → 5 → 7.

- **Written:** 2026-11-22, about 9:20 AM PT, by GUNGNIR.
- **Base:** `Myndfury89/Ascend-Workout` `main` @ `bbcdf371d323a32c3004342c1b8c5aa5722650c0` (squash of GitHub PR #25 / X8, 9:03 AM PT). Re-checked `main` HEAD = `bbcdf37` at writing.
- **Read method:** read-only. A `git archive` of a clean `main` checkout extracted under `/tmp/ascend-pr489-x5-ro` (no remote writes). No Supabase access.
- **Inputs:** `../CLASS-PATHWAYS-IMPLEMENTATION-PLAN-2026-11-21.md` (PR 9 / G8 / D6 / D8), `../CLASS-MAPPINGS-COMPARISON-2026-11-21.md` §4.1 (K10; Assassin Speed), `PATHWAYS-PR2-STARTER-TIEBREAK-PLAN.md` (format).
- **Labels:** **[FACT]** read in code at the cited SHA · **[EST]** GUNGNIR estimate · **[HYP]** unverified hypothesis · **PROPOSAL** awaits Matt.
- **Paths:** relative to `app/src/main/java/com/ascend/` unless they start with `app/` or are repo-root docs.

---

## 0. Locked inputs (Matt, 7:47 AM PT 11/22, 11/21 card answers, and t94u)

- K10 planning was approved 11/21: record time on distance sets so Assassin's defining trait (Speed) can have data. This is an evidence-capture fix, not an affinity-rule change (comparison §4.1).
- Sprint Intervals stay **out** (D8). Assassin Speed data comes from timed **Running or Rowing** (existing `ex-run` / `ex-row`) after K10, not from a new sprint exercise and not from the PR 4 COMBAT duration rows.
- Do **not** retune workout duration for single-set cardio in this PR (D6, optional and not approved). Per-set time is for pace evidence only.
- Seven classes and Class XP 1.30×/0.75× stay. `set.volume` stays the distance, so XP and attribute math are unchanged.
- Order is PR 2 → 6 → 5 → 7. PRs 4, 8 and 9 come later and must not interrupt that sequence.
- Community, external integrations, Supabase production, Rive and Health Connect stay off the critical path.
- Mission Control states: implementation complete / PR merged / tests passed / device-verified.

## 1. Goal

Close G8: when a player logs a `ObjectiveType.DISTANCE` set, they can optionally enter a time. If they do, store it as `durationSeconds` beside `distance` so `AscendBuildEvidenceProvider` can emit `PaceEvidence` and Speed can leave ZERO. If they don't, today's behavior is unchanged. Assassin can then become `dominantEligible` from training (two timed run/row days), instead of only via onboarding or a debug override.

## 2. Dependencies

| Dependency | Status | Notes |
|---|---|---|
| Schema / `NewSetSpec` / evidence reader | **Already on main.** | `durationSeconds` and `distance` already exist. Pace is already computed when both are > 0. This PR is logger UI + ViewModel wiring only. |
| Pathways PRs 2, 6, 5, 7, 4, 8, X3, X5 | **Not required to implement or merge.** | 11/21 graph marks PR 9 independent. Do not jump the 2 → 6 → 5 → 7 queue. |
| Pathways PR 5 / 6 | Needed for the **device** story "Assassin awakens from training," not for storing time or emitting pace. | `BuildClass.ASSASSIN` and its Speed-weighted signature already exist (`ClassBuildSignatures.kt:108-118`), scored even while `active = false`. The unit test `AssassinSpeedReachableTest` can assert `dominantEligible` against `BuildAffinityCalculator` without PR 5. Actual awakening writes wait on PR 6 + PR 5. |

## 3. Current behavior on main @ bbcdf37 [FACT]

| What | Where |
|---|---|
| `NewSetSpec` already has `durationSeconds` and `distance`. `WorkoutSet` and `WorkoutSetEntity` already persist both. | `core/domain/repository/WorkoutRepository.kt:11-19`; `core/model/WorkoutModels.kt:25-38`; `WorkoutRepositoryImpl.kt:80-98` |
| Log Workout has a single numeric field (`valueText`, digits only) labelled with `exercise.defaultUnit`. For Running/Rowing that is `metres`. There is no time field. `onAddSet: (Exercise, Int, Double?) -> Unit` is (exercise, value, weight). | `feature/workouts/LogWorkoutScreen.kt:187-258` (value/weight row `:225-244`; add `:247-257`) |
| ViewModel writes `durationSeconds` only for `ObjectiveType.DURATION`, and `distance` only for `DISTANCE`. A distance set therefore always stores `durationSeconds = null`. | `feature/workouts/LogWorkoutViewModel.kt:110-131` (`:128-129`) |
| Evidence: if `distance > 0` and `durationSeconds > 0`, a `PaceEvidence` is added (`meters / seconds`). Otherwise distance is recorded without pace. | `core/data/repository/AscendBuildEvidenceProvider.kt:74-81` |
| Speed is modality-normalized pace, sparse-guarded: `BuildTuning.sparseGuardMinSessions = 2` distinct days to reach OK. | `BuildCharacteristicEngine.kt:158-180`; `BuildTuning.kt:16-17, 36, 48` |
| Without pace, Assassin's Speed stays ZERO, so `dominantEligible` fails on the defining trait even when coverage is high (comparison Assassin-focused row). | comparison §4.1; 11/21 G8 |
| Workout-level duration used for XP is `workout.durationSeconds` or `derivedDurationSeconds`: span from first to last set, **0 when there is only one set**. | `WorkoutRepositoryImpl.kt:120-121, 229-234` |
| Existing distance catalog rows: `ex-run` Running, `ex-row` Rowing (`SeedExerciseCatalogUseCase.kt:139-148`). No LogWorkout unit tests exist today. | |

The 11/21 plan's citation `LogWorkoutScreen.kt:226-257` as "the DISTANCE UI" is stale in meaning: those lines are the shared amount/weight controls for every exercise.

## 4. Proposed UI and write path (PROPOSAL, matches the 11/21 plan)

When the selected exercise has `measurementType == ObjectiveType.DISTANCE`, show an optional **Time (mm:ss)** field beside the metres field. Leave it blank to log distance-only, as today.

- Parser (new small `TimeInputParser`, production code, unit-tested):
  - Accept `m:ss` or `mm:ss` (examples: `1:30`, `0:45`, `12:00`).
  - Blank or whitespace → null.
  - `0`, `0:00`, or a parsed value of 0 seconds → store **null** (do not write 0; evidence already ignores `seconds <= 0`, and a zero would be a foot-gun).
  - Reject anything else (letters, `1.5`, a bare `90` meaning 90 seconds, negative values). The Add button stays disabled while the field is non-blank and invalid. **[PROPOSAL]** Bare integer seconds are rejected so "90" cannot be mistaken for 90 minutes or 1:30.
- `addSet` gains an optional `durationSeconds: Long? = null`. For `DISTANCE`, pass the parsed time; for other types, pass null and keep today's mapping (`DURATION` still uses the main value field as seconds).
- `set.volume` remains the distance (`value.toDouble()`). XP and attribute math stay unchanged.
- `LoggedSetRow` (`LogWorkoutScreen.kt:261-282`) should show the time when present, e.g. `Set 1: Running — 5000 metres in 25:00`, so the player can see that pace was captured.
- Strings in `app/src/main/res/values/strings.xml` (new `workout_time_label`, optional helper "Optional. Used for pace."). Follow existing `workout_*` names (`:39-52`).

`LogWorkoutContent` / `AddSetSection` signatures must be updated to carry the optional time; default-null keeps other call sites simple. There are no existing LogWorkout unit tests to break, but any preview or call site that implements `onAddSet` must still compile.

## 5. Files to change (exact)

- `feature/workouts/LogWorkoutScreen.kt` — optional time field in `AddSetSection` when the selected exercise is DISTANCE; show time on `LoggedSetRow`; extend `onAddSet`.
- `feature/workouts/LogWorkoutViewModel.kt:110-131` — `addSet(..., durationSeconds: Long? = null)`; for DISTANCE, store provided time (null if absent); do not put distance into `durationSeconds`.
- New `feature/workouts/TimeInputParser.kt` (or `core/...` if you prefer a pure function with no Compose).
- `app/src/main/res/values/strings.xml` — time label / helper.
- Tests in §7. One or two sentences in `WORKOUT_SYSTEM.md` that distance sets may include optional time for pace, and that workout-level duration is still the first-to-last-set span (D6 unchanged).

Do not change `NewSetSpec`, entities, migrations, `AscendBuildEvidenceProvider`, `BuildTuning`, or `derivedDurationSeconds`.

## 6. Room migration / data impact

**None.** Columns already exist. Existing distance sets keep `durationSeconds = null` and remain valid. Room stays at v18. No Supabase change. Historical workouts do not gain pace retroactively (no data to backfill).

## 7. Test plan (counts are [EST])

- **`TimeInputParserTest`:** `1:30` → 90; `0:45` → 45; `12:00` → 720; `""` / whitespace → null; `0` / `0:00` → null; `90`, `1.5`, `-1:00`, `1:60`, `abc` → invalid (parser result distinct from null-blank, so the UI can disable Add).
- **`LogWorkoutDistanceTimeTest`:** add a distance set with time → persisted `distance` and `durationSeconds`, `volume == distance`; add a distance set with blank/0 time → `durationSeconds == null`, distance stored as today; a DURATION exercise (e.g. Plank) is unchanged (main value still goes to `durationSeconds`, no extra field required); `value <= 0` still does not insert a set.
- **`PaceEvidenceFromLoggedSetTest`:** a stored run set with metres + seconds yields `PaceEvidence` at `meters/seconds` through `AscendBuildEvidenceProvider` (`:74-81`). A distance-only set yields distance evidence and no pace.
- **`AssassinSpeedReachableTest`:** two timed **Running** (or Rowing) sessions on **two distinct days**, using existing `ex-run` / `ex-row`, produce Speed state OK and Assassin `dominantEligible` via `BuildAffinityCalculator` + `ClassBuildSignatures` (comparison §4.1 "about 2 timed sprint/run sessions on 2 days", substituted to approved run/row rows per D8). A control with the same distances and **no** times leaves Speed ZERO and Assassin not eligible on the defining trait. Do **not** seed Sprint Intervals.

No Roborazzi goldens should change (Log Workout has no screenshot test today).

Verify with the four CI gates plus Roborazzi verify. Expected unit-test count: baseline plus about 12–18 methods **[EST]**.

## 8. Acceptance criteria (including device-observable behavior)

1. In Log Workout, picking Running or Rowing shows metres plus an optional Time (mm:ss) field. Picking Push-ups or Plank does not show that field.
2. Logging 5000 metres with `25:00` stores both; the logged-set row shows the time; finishing the workout awards XP as if only the distance volume had been entered (no XP change from adding time).
3. Logging 5000 metres with the time field left blank works exactly as today and does not create pace evidence.
4. After two such timed run (or row) sessions on two different days, Build Analysis shows Speed as OK (not ZERO), and Assassin is `dominantEligible`. If PR 5+6 are already merged, Assassin can awaken from that training. If they are not, the evidence and affinity still compute correctly and awakening waits on those PRs.
5. Single-set workout duration used for Endurance / XP remains 0 minutes (D6 unchanged). Testers who care about Endurance from a run should still log 2+ sets, as already documented.
6. CI four gates green. No Room migration. No new exercises.
7. Merge only after Matt's separate own-words approval.

## 9. Risks

- **Low** for storage (columns exist; evidence already handles the pair).
- **UI parse mistakes** (entering `25` thinking 25 minutes). Mitigated by mm:ss-only parsing and a disabled Add button on invalid input.
- **[HYP, already flagged as D6]** Per-set time does not change `derivedDurationSeconds`. A single-set timed 25:00 run is still a 0-minute workout for Endurance and duration-based XP. Out of scope; say so in the PR body so it is not filed as a K10 bug.
- Testers may still try to use COMBAT duration sets for Speed. Those are not distance sets and will not show the time field; they already store duration for the main value. They do not create pace. Point testers at Running / Rowing.

## 10. Out of scope

- D6 (use per-set time as workout duration).
- Sprint Intervals or any new exercise (PR 4 is the COMBAT set only).
- Affinity / Speed formula retune, Strength volume retune, Class XP, PR 5–8, X3, X5, Community, Health Connect, Rive, Supabase.

## 11. Interaction with PRs 2 / 4 / 5 / 6 / 7

- No expected file overlap with 2, 5, 6, 7, 8 or 4. PR 4's new rows are DURATION, so they never show the K10 field.
- PR 5+6 turn the affinity result into a permanent awakening. This PR only makes the Speed evidence reachable.
- PR 2's tie-break is unrelated.

## 12. Mission Control tracking (4 states)

| State | PR 9 criterion |
|---|---|
| Implementation complete | PR open, head SHA recorded, 4 gates green on push + pull_request |
| PR merged | Squash SHA on `main` after Matt's own-words merge approval |
| Tests passed | Post-merge `main` CI green on the merge SHA |
| Device-verified | On a device: log two timed runs on two days; confirm time is stored, Speed leaves ZERO, and (once PR 5+6 are in) Assassin can awaken. Part of the post-PR 7 Test 1 pass if this PR has merged by then; otherwise a short follow-up |

## 13. Size

**S–M**: ≈ 1–1.5 dev-days **[EST]**, including parser, UI, ViewModel and tests. (11/21 plan: S–M / 1.5.)

## 14. Cloud-agent brief (ready to paste; use **only after** Matt approves this plan in his own words, with D-PR9-1 answered if it is still open)

```
Pathways PR 9: optional time on distance sets (K10), branched from current main. Planning-only until this brief is used. Do not merge. Do not interrupt PR 2 → 6 → 5 → 7. No Room migration, no new exercises, no D6 workout-duration change, no Sprint Intervals.

- LogWorkoutScreen: when the selected exercise is ObjectiveType.DISTANCE, show an optional Time (mm:ss) field beside the distance value. Blank = today's behavior. LoggedSetRow shows the time when present.
- LogWorkoutViewModel.addSet: add durationSeconds: Long? = null; for DISTANCE store it when provided; volume stays the distance. Other measurement types unchanged.
- TimeInputParser: m:ss / mm:ss; blank or 0 / 0:00 → null; reject bare integers, decimals, and invalid mm:ss. Disable Add while the field is non-blank and invalid.
- Strings in values/strings.xml. One or two sentences in WORKOUT_SYSTEM.md. Do not change derivedDurationSeconds or AscendBuildEvidenceProvider.

Tests: TimeInputParserTest, LogWorkoutDistanceTimeTest, PaceEvidenceFromLoggedSetTest, AssassinSpeedReachableTest (2 timed ex-run or ex-row days → Speed OK → Assassin dominantEligible; distance-only control stays Speed ZERO). No Sprint Intervals.

Verify: ./gradlew --no-daemon testDebugUnitTest assembleDebug ktlintCheck detekt and verifyRoborazziDebug --tests '*ScreenshotTest*'. No golden changes. Report PR URL, head SHA, files changed, test count, CI ids/results. Do not merge.
```

## 15. Questions for Matt

1. **D-PR9-1:** Confirm the recommended UI: optional Time field as **mm:ss only** (blank or 0 stores null; bare `90` is rejected, not treated as 90 seconds). Alternative, if you prefer: also accept a bare integer as seconds.
2. Approve the PR 9 plan for implementation (branch + PR, CI, no merge)? D6 stays out unless you separately approve it later.


## Decision recorded 2026-11-22 9:17 AM PT (Matt, widget t95s665)
D-PR9-1: Time on distance sets: mm:ss only (bare integers rejected).
