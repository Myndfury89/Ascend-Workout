# Pathways PR 6: awakening evaluator, observer and onboarding wiring. Implementation plan

**Status: PLAN ONLY.** Matt authorized **implementation planning** for PR 6 in his own words (t94u, 9:06 AM PT 11/22): "Authorize implementation planning for PR 6 … Follow the dependency order PR 2 → PR 6 → PR 5 → PR 7. Begin actual implementation only when dependencies and acceptance criteria are satisfied." No branch, commit or PR exists. Code starts only once the entry criteria in §2 are met. Merge is a separate own-words approval.

- **Written:** 2026-11-22, about 9:13 AM PT, by GUNGNIR (executor pass).
- **Base:** `Myndfury89/Ascend-Workout` `main` @ `bbcdf371d323a32c3004342c1b8c5aa5722650c0` (#25 squash; includes #24 Room v18 and #23 seed insert-missing). Main CI on `bbcdf37`: run 45047221625 **success** (created 9:03 AM PT).
- **Read method:** read-only `gh repo clone` into `/tmp/ascend-plan`. No branches, commits, PRs, issues or remote writes. No Supabase access.
- **Inputs:** `../CLASS-PATHWAYS-IMPLEMENTATION-PLAN-2026-11-21.md` (PR 6 scope), `../CLASS-MAPPINGS-PROPOSAL-2026-11-20.md` §6.1, §6.4, `PATHWAYS-PR2-STARTER-TIEBREAK-PLAN.md` (format; PR 2 rule), open PR #26 (PR 2, head `53cda80`, CI green, **not merged**).
- **Labels:** **[FACT]** read in code at the base SHA · **[EST]** estimate · **[HYP]** hypothesis, unconfirmed · **PROPOSAL** design choice awaiting Matt.
- **Paths:** relative to `app/src/main/java/com/ascend/` unless they start with `app/` or are repo-root docs.

---

## 0. Locked inputs

- Awakening gate **as coded**: `dominantEligible` = coverage ≥ 0.5 **and** defining trait OK (`core/domain/build/BuildAffinityCalculator.kt:74-80`; `BuildTuning.kt:44`). No affinity ≥ 50% rule (11/21 card answers).
- New 4 awaken **permanently**; several may awaken together; the onboarding-recommended class starts awake (11/20, 11/21).
- PR 2 (#26) lands first: ranking = score desc → static `ClassDefinition.startsAwake` desc → name A→Z → id (Matt t92s620, 8:48 AM; confirmed t94u §1).
- 7 classes and Class XP 1.30×/0.75× unchanged. Community, integrations, Supabase production, Rive and Health Connect off the path (X8 flag default OFF).

## 1. Goal

1. Persist a permanent `BUILD_AFFINITY` awakening whenever a cached Build snapshot shows a **defined** class as `dominantEligible`.
2. Persist an `ONBOARDING_RECOMMENDATION` awakening for the recommended class on onboarding completion, before the class is saved.
3. Replace the onboarding selection guard ("any definition") with "definition **and** (awake **or** the current recommendation)".

With today's 3 starter definitions this is a **behavioral no-op** for players (§4.1 explains the filter that makes that true). It is plumbing so PR 5 can go live safely.

## 2. Dependencies and entry criteria

| Item | State at writing | Needed |
|---|---|---|
| PR 1 awakening model (#24) | **Merged** (`7a45046`) [FACT] | ✓ |
| PR 3 seed insert-missing (#23) | **Merged** (`4376061`) [FACT] | ✓ (not strictly needed by PR 6) |
| PR 2 K9 tie-break (#26) | **Open**, head `53cda80`, both Four-gates runs SUCCESS, not merged [FACT] | **Must be merged first.** Without it a tie could permanently awaken an arbitrary class once PR 5 lands. |
| X8 (#25) | **Merged** (`bbcdf37`) | ✓ (touches `OnboardingViewModelTest.kt`; PR 6 must rebase on it, already the base) |

**Entry criteria to start implementation:** #26 merged to `main` with main CI green on the merge SHA; this plan unchanged or re-based; GUNGNIR re-reads the line refs below on the new `main` (PR 2 does not touch any PR 6 file [FACT: #26 files = `ClassRecommendationEngine.kt`, its test, `ClassAffinityAssessorTest.kt`, `CLASS_SYSTEM.md`, `TESTING.md`]).

## 3. Current behavior on main @ bbcdf37 [FACT]

| What | Where |
|---|---|
| `ClassAwakeningRepository`: `awaken(userId, classId, source, evidenceJson?, awakenedAt)` insert-or-ignore → `Boolean`; `observe`, `ids`, `isAwake` | `core/domain/classes/ClassAwakeningRepository.kt:21-43`; enum `AwakeningSource` `:9-14` |
| Impl: `DEBUG_OVERRIDE` refused unless `buildFlags.isDebug` (`:73-75`); starters from DB `startsAwake` once rows exist, else catalog (`:71-83`) | `core/data/repository/ClassAwakeningRepositoryImpl.kt` |
| `class_awakening` has an **FK to `user_profile.id`** (CASCADE) and **no FK on `classId`** | `core/database/entity/ClassAwakeningEntity.kt` (`foreignKeys`, PK `userId,classId`) |
| `BuildAffinityCalculator.calculate` scores **all 7** `ClassBuildSignatures.ALL`, including Assassin/Fighter/Ranger/Guardian | `core/domain/build/BuildAffinityCalculator.kt:44-53`; `BuildClass` enum `core/domain/build/ClassBuildSignatures.kt:4-21` |
| `ClassAffinity(buildClass, affinity, coverage, confidence, dominantEligible)`; `topCharacteristic` lives on the signature, not the affinity | `BuildAffinityCalculator.kt:8-20`; `ClassBuildSignatures.kt:47-55`, `of(buildClass)` `:154` |
| Snapshot cache: `BuildProfileRepository.observe(userId): Flow<BuildProfileSnapshot?>`; snapshot = `computedAt, profile, affinities` | `core/domain/build/BuildProfileRepository.kt:6-21` |
| Refresher pattern to copy: `@Singleton`, `AtomicBoolean started`, `scope.launch { flow…catch { }.collectLatest { runCatching { … } } }`, `@ApplicationScope` | `core/data/repository/BuildProfileRefresher.kt:29-55` |
| App start: `buildProfileRefresher.start()` guarded by `isInitialized` | `AscendApplication.kt:11-23` |
| Build layer is read-only; `BuildArchitectureTest` forbids `ClassRepository`, `awardXp`, etc. in `core/domain/build/**`, `BuildProfileRepositoryImpl`, `AscendBuildEvidenceProvider`, `BuildProfileRefresher` | `app/src/test/java/com/ascend/core/domain/build/BuildArchitectureTest.kt:14-43` |
| Onboarding seeds then loads definitions into `classDefinitions` | `feature/onboarding/OnboardingViewModel.kt:57-75` (`:60-61`, `:72`) |
| `computeAffinity()` sets `affinity` and `selectedClassId = selectedClassId ?: recommended` (a stale earlier pick is kept) | `OnboardingViewModel.kt:158-167` (`:164`) |
| `complete()`: `ensureLocalPlayer` (`:191`) … guard `takeIf { id in classDefinitions }` (`:196-200`) → `setClasses(…, ONBOARDING)` (`:201-207`) | `OnboardingViewModel.kt:183-226` |
| `OnboardingUiState.classDefinitions`, `.affinity` | `feature/onboarding/OnboardingContracts.kt:131-140` |
| Class step renders cards from `definitions`; "Paths Yet to Awaken" from `PreviewClassCatalog` | `feature/onboarding/OnboardingClassSelection.kt:53-100`; `OnboardingScreen.kt:98-99` |
| VM test harness: Robolectric, in-memory Room, real `ClassRepositoryImpl`; `newViewModel(...)` | `app/src/test/java/com/ascend/feature/onboarding/OnboardingViewModelTest.kt:65-117`; preview-guard test `:259-271` |
| Snapshot JSON uses `kotlinx.serialization` `Json { ignoreUnknownKeys = true }` | `core/data/repository/BuildProfileRepositoryImpl.kt:19, 34` |

## 4. Design

### 4.1 Evaluator: `EvaluateClassAwakeningUseCase` (new, `core/domain/classes/`)

```
suspend fun evaluate(userId: String, snapshot: BuildProfileSnapshot): List<String>  // newly awakened ids
```
1. `defined = classRepository.definitions().filter { it.enabled }.map { it.id }.toSet()`
2. `awake = awakeningRepository.ids(userId)`
3. For each `a in snapshot.affinities.ranked` where `a.dominantEligible && a.buildClass.id in defined && a.buildClass.id !in awake`:
   `awaken(userId, id, BUILD_AFFINITY, evidenceJson = {coverage, gate=0.5, topCharacteristic, computedAt}, awakenedAt = snapshot.computedAt)`.
4. Return the ids whose `awaken` returned `true`. No XP, ledger, selection or proficiency writes.

**The `defined` filter is a deliberate deviation from the master plan (PROPOSAL).** The master plan says PR 6 is "a no-op with 3 classes". **[FACT]** That is only true with the filter: the calculator already scores the 4 new signatures (`BuildAffinityCalculator.kt:49`), and `class_awakening` has no FK on `classId`, so an unfiltered evaluator would write Assassin/Fighter/Ranger/Guardian rows **before** PR 5 exists. With the filter, the first emission after PR 5 seeds the new rows catches up from the cached snapshot (28-day window), so nobody loses an earned awakening. **[HYP]** Players see no difference between the two versions, but the filter keeps "PR 6 changes nothing visible" literally true and keeps permanent rows tied to real definitions.

### 4.2 Observer: `ClassAwakeningObserver` (new, `core/data/repository/`)

Copy of the refresher pattern (`BuildProfileRefresher.kt:37-54`):
`buildProfileRepository.observe(userId).filterNotNull().distinctUntilChangedBy { it.computedAt }.catch { }.collectLatest { runCatching { evaluate(userId, it) } }`.
- `start(userId = LOCAL_USER_ID)` idempotent via `AtomicBoolean`.
- Started in `AscendApplication.onCreate` after `buildProfileRefresher.start()` (`AscendApplication.kt:21-23`), with the same `isInitialized` guard and a new `@Inject lateinit var classAwakeningObserver`.
- `runCatching` also covers the **FK on `user_profile`**: a snapshot for a user with no profile row cannot crash the scope. **[HYP]** Unreachable in practice (a snapshot needs completed workouts, which need a profile).
- It lives outside the files `BuildArchitectureTest` scans, so the Build layer stays read-only.

### 4.3 Onboarding wiring (`feature/onboarding/OnboardingViewModel.kt`)

- **Constructor:** add `private val awakeningRepository: ClassAwakeningRepository`.
- **Init (`:57-75`):** after `definitions()`, load `awakeIds = awakeningRepository.ids(userId)` into new `OnboardingUiState.awakeClassIds: Set<String>` (`OnboardingContracts.kt:131-140`). `ids()` works before a profile exists (starters come from the DB flag or catalog, `ClassAwakeningRepositoryImpl.kt:71-83`).
- **New pure helper** `internal fun selectableClassIds(definitions, awakeIds, recommendedId): Set<String>` = `definitions.ids ∩ (awakeIds ∪ setOfNotNull(recommendedId))`. File: new `feature/onboarding/OnboardingClassSelectability.kt`.
- **`computeAffinity()` (`:158-167`):** after the recommendation, if the current `selectedClassId` is not selectable, **reset it to the new recommendation**. Today `:164` keeps a stale pick. After PR 5 that matters: a player who goes back and changes their goal would keep a no-longer-recommended locked class, the guard would refuse it at `complete()`, and they would finish onboarding with **no class** (silent). With 3 starters, every id is selectable, so there's no change today.
- **`complete()` (`:196-207`):** compute `selectable` from state. If `selectedClassId ∈ selectable`:
  1. If `selectedClassId == affinity.recommendedClassId` and it's not already awake → `awakeningRepository.awaken(userId, id, ONBOARDING_RECOMMENDATION, evidenceJson = {score, evidenceKeys})`. This must come **after** `ensureLocalPlayer` (`:191`, FK) and **before** `setClasses` (`:201`).
  2. `setClasses(…, ONBOARDING)` unchanged.
  
  Otherwise skip both (same as today's guard outcome).
  - **Rule choice (PROPOSAL):** awaken the recommendation **only if the player selects it**. The 11/20 rule reads "the onboarding-recommended class also starts awake" and does not say "if picked". Alternative: always awaken the recommendation, even when the player picks a starter. See D-PR6-1. Neither option changes anything until PR 5.
- **UI (`OnboardingClassSelection.kt`)**: PR 6 passes `selectable` to `ClassAffinityStep` and makes non-selectable cards non-clickable. **No visual/copy change** (all 3 are selectable today). The Locked card look and copy belong to PR 5/PR 7 (open D1).
- **Assessor main (`core/domain/onboarding/ClassAffinityAssessor.kt`) is NOT changed.** The master plan put the awake flag on the assessor output; putting it in `OnboardingUiState` keeps the assessor pure and avoids touching PR 2's area (minor deviation, PROPOSAL).

### 4.4 Hilt
- `EvaluateClassAwakeningUseCase` and `ClassAwakeningObserver`: `@Inject constructor`; no module change (`ClassAwakeningRepository` is already bound, `core/data/di/DataModule.kt:5, 19`).

## 5. Files to change (exact)

| File | Change |
|---|---|
| `core/domain/classes/EvaluateClassAwakeningUseCase.kt` | **New.** §4.1. Evidence via `kotlinx.serialization` (`@Serializable private data class AwakeningEvidence(coverage, gate, topCharacteristic, computedAt)`). |
| `core/data/repository/ClassAwakeningObserver.kt` | **New.** §4.2. |
| `AscendApplication.kt` | `:11-23`: inject and `start()` the observer beside `buildProfileRefresher.start()`. |
| `feature/onboarding/OnboardingViewModel.kt` | Constructor `:40-50`; init `:60-73`; `computeAffinity` `:158-167`; `complete` `:196-208`. Update the comment at `:196-197`. |
| `feature/onboarding/OnboardingContracts.kt` | `OnboardingUiState` `:131-140`: add `awakeClassIds: Set<String> = emptySet()`. |
| `feature/onboarding/OnboardingClassSelectability.kt` | **New.** Pure `selectableClassIds(...)`. |
| `feature/onboarding/OnboardingClassSelection.kt` | `ClassAffinityStep` `:53-58`, `:72-84`: accept `selectable: Set<String>`; `onSelect` only for selectable ids. No copy change. |
| `feature/onboarding/OnboardingScreen.kt` | `:98-99`: pass `selectableClassIds(state.classDefinitions, state.awakeClassIds, state.affinity?.recommendedClassId)`. |
| `app/src/test/java/com/ascend/feature/onboarding/OnboardingViewModelTest.kt` | `newViewModel` `:102-117`: pass a real `ClassAwakeningRepositoryImpl(db.classAwakeningDao(), db.classDao(), BuildFlags(isDebug = false))` [FACT: `core/common/BuildFlags.kt` is `data class BuildFlags(val isDebug: Boolean)`]. Add tests §7.3. |
| New test files | §7. |
| `CLASS_SYSTEM.md` | New short "Awakening" paragraph after "Multiclass, history & switching" (`:89`). |
| `TESTING.md` | One line per new test class. |

**Not touched:** Room entities/DAOs/migrations/schema JSON, `AscendDatabase.kt` (stays **v18**), `ClassCatalog.kt`, `PreviewClassCatalog.kt`, `ClassRecommendationEngine.kt`, `ClassAffinityAssessor.kt` (main), `core/domain/build/**`, `BuildProfileRefresher.kt`, `build.gradle.kts`, CI, Supabase, Community, Health Connect.

## 6. Data / migration impact

**None.** No Room version bump (stays 18), no new column or table: `class_awakening` and `AwakeningSource` already exist (PR #24). Writes are local inserts into `class_awakening` only. No Supabase change.

## 7. Test plan (counts [EST])

Baseline: 736 `@Test` annotations in `app/src/test` at `bbcdf37` [FACT, `rg -c`]. CI-reported runtime count was 813 on #24/#25 (parameterized expansion, [REPORTED]). Expected after PR 2 (+8–10) and PR 6 (**+16 to +20**).

### 7.1 `app/src/test/java/com/ascend/core/domain/classes/EvaluateClassAwakeningUseCaseTest.kt` (JVM, fakes)
1. `awakens a defined class when dominantEligible`
2. `does not awaken below the coverage gate`
3. `does not awaken when the defining trait is not OK` (coverage ≥ 0.5, `dominantEligible=false`)
4. `awakens several classes in one pass`
5. `never revokes on a later ineligible snapshot`
6. `is idempotent across repeated snapshots`
7. `skips classes that are already awake, including starters`
8. `ignores eligible classes with no definition` (snapshot has Ranger eligible; definitions = 3 starters → no write) **← the no-op guarantee**
9. `ignores disabled definitions`
10. `writes no XP, proficiency, or selection` (fake `ClassRepository` records zero calls to `setClasses`/`awardClassXp`/`awardProficiency`)
11. `stores BUILD_AFFINITY with coverage, gate and top characteristic evidence`

### 7.2 `app/src/test/java/com/ascend/core/data/repository/ClassAwakeningObserverTest.kt`
1. `a new snapshot triggers evaluation`
2. `the same computedAt is evaluated once`
3. `an upstream error is swallowed and does not crash the scope`
4. `an evaluator exception does not stop later snapshots`
5. `start is idempotent`

### 7.3 `OnboardingViewModelTest.kt` additions (Robolectric, real Room)
1. `completing with the recommended class records an onboarding awakening before saving it` (with 3 starters the recommended class is already awake → **no new row**; assert the selection is saved and `class_awakening` row count is 0)
2. `a non-selectable class id is never saved` (synthetic definition row `startsAwake=0`, not recommended → selection null, no awakening row). Supersedes the intent of `:259-271`, which stays green.
3. `a recommended non-starter is awakened with ONBOARDING_RECOMMENDATION and saved` (insert a synthetic enabled definition that wins the score; uses PR 2's rule)
4. `changing answers resets a stale non-selectable pick to the new recommendation`
5. `a starter pick does not awaken the recommendation` (only under D-PR6-1 option A)

### 7.4 `app/src/test/java/com/ascend/feature/onboarding/OnboardingClassSelectabilityTest.kt` (pure)
1. `starters and the recommendation are selectable`
2. `a locked non-recommended class is not selectable`
3. `ids without a definition are never selectable`

### 7.5 Must stay green [FACT names]
`BuildArchitectureTest`, `BuildProfileRefresherTest`, `ClassAwakeningRepositoryTest`, `ClassAwakeningDebugGuardTest`, `OnboardingViewModelTest` (existing 9), `OnboardingClassCardRenderTest`, `OnboardingRenderTest`, `ClassRecommendationEngineTest`, `ClassAffinityAssessorTest`, the 4 `*ScreenshotTest*` (no baseline change).

### 7.6 Gates
`./gradlew --no-daemon testDebugUnitTest assembleDebug ktlintCheck detekt` and `verifyRoborazziDebug --tests '*ScreenshotTest*'` (`.github/workflows/ci.yml`), on push + pull_request.

## 8. Acceptance criteria

**Code/CI**
- All §7 tests pass; both Four-gates runs green on the PR head; no screenshot baseline change; DB version stays 18; diff limited to §5 files.
- `EvaluateClassAwakeningUseCase` writes only through `ClassAwakeningRepository.awaken`. Observer started once from `AscendApplication`.

**Gameplay on a device (debug build, post-PR 7 Test 1 pass; PR 6 alone has nothing new to see)**
- Fresh install → onboarding → recommended starter preselected → complete → Status shows that class (unchanged from today).
- Go back from the class step, change the primary goal, return: the preselection follows the new recommendation (no visible change with 3 classes; becomes visible after PR 5).
- Log and complete 2+ workouts → Build Analysis (Status → Build) still renders; no crash and no ANR on app start or after completing a workout (the observer runs).
- **[HYP]** DB check, debug build only: `adb shell run-as com.ascend.debug ls databases/` shows `ascend.db` (`AscendDatabase.kt:140`; `applicationIdSuffix ".debug"` `app/build.gradle.kts:72-73`). Before PR 5, `class_awakening` holds only the migration's `LEGACY_SELECTION` rows. Whether `sqlite3` exists on the device image is unconfirmed.

## 9. Risks and regression risks

| Risk | Likelihood | Mitigation |
|---|---|---|
| Unfiltered evaluator writes rows for undefined classes before PR 5 | Removed by design | §4.1 filter + test 7.1#8 |
| Observer crash on app start (DB closed, FK on `user_profile`) | Low | `catch {}` + `runCatching` (refresher pattern); test 7.2#3–4 |
| Stale selection leaves a player classless after PR 5 | Medium after PR 5 if not fixed | §4.3 reset; test 7.3#4 |
| Arbitrary tie permanently awakens a class | Removed if PR 2 merges first | Entry criterion |
| Merge conflict with open **#17** (Community flag) on `AscendApplication.kt` [FACT: #17 touches it] | Medium | Small, separate lines; whichever merges second rebases |
| Double evaluation (observer + snapshot written twice) | Harmless | Insert-or-ignore; `distinctUntilChangedBy(computedAt)` |
| `OnboardingViewModel` constructor change breaks other test call sites | Low | [FACT] only `OnboardingViewModelTest.kt:103` constructs it |
| detekt `LongMethod` on `complete()` | Low–medium | Extract `saveClassSelection(state)` |

## 10. Out of scope
New class rows, Option B, progression preferences, presentation keys, deleting `PreviewClassCatalog`, `BuildClass.active` (all PR 5). Equip sheet and Locked UI (PR 7). K10 (PR 9). Debug override UI (PR 11). Room/Supabase changes.

## 11. Size
**M**: ≈ 2.5 dev-days [EST] including tests and docs (master plan: M, 2.5).

## 12. Mission Control tracking

| State | PR 6 criterion |
|---|---|
| Development authorized | Planning: t94u 9:06 AM PT. Implementation starts when §2 entry criteria are met (t94u §2: "Begin actual implementation only when dependencies and acceptance criteria are satisfied"). [HYP] t94u counts as the development authorization once #26 merges; GUNGNIR should confirm that reading. |
| Implementation complete | PR open, head SHA recorded |
| CI verification | Four gates green on push + pull_request for that head |
| Merge approval | Matt's own-words approval for PR 6 |
| Device validation | Post-PR 7 emulator + physical pass (§8) |

## 13. Questions for Matt (only if blocking)

- **D-PR6-1 (blocks starting the code):** Does the recommended class awaken **only if the player picks it** (A, recommended: no surprise awakenings; matches "starts awake" for the chosen path), or **always on completion**, even when the player picks a starter (B: literal 11/20 reading; the player can equip it later from the PR 7 sheet)?

Not blocking (defaults applied unless Matt objects): the evaluator filters to defined classes (§4.1), and the onboarding stale-pick reset (§4.3).

---

## 14. Locked Decisions (Matt, 2026-12-01, 9:52 PM PT)

- **D-PR6-1 (LOCKED):** Awaken the onboarding-recommended class **only if the player picks it** (Option A). Selecting a starter does not awaken an unpicked recommended class.
- **Base update:** `main` is now at `385cb2aa` (PR #17 `[X7]` Community flag and PR #28 `[OPS] AGENTS.md` merged). The earlier `AscendApplication.kt` merge-conflict note with PR #17 is resolved; branch directly from `main`.
