# Testing

Tests run on the **JVM** — fast, no emulator required. Pure logic uses plain
JUnit; database, repository, and Compose UI tests use **Robolectric**.

Run everything:

```bash
./gradlew testDebugUnitTest
```

## What's covered today (211 tests, all passing)

**Progression (pure):**
- `LevelCalculatorTest` — formula, monotonicity, cumulative XP, `resolve`, boundaries
- `XpCalculatorTest` — workout stacking, duration cap, quest partial/over‑completion caps
- `RankCalculatorTest` — thresholds, lifetime‑XP nudge, rank never decreases
- `AttributeProgressCalculatorTest` — volume + discipline, caps, difficulty, merge
- `StreakCalculatorTest` — first/consecutive/same‑day/missed‑day, history preserved
- `SetSuggestionEngineTest` — even sets, remainder folding, max respected, totals

**Database (Robolectric, in‑memory Room):**
- `AscendDatabaseDaoTest` — XP dedup, import dedup, uneven‑set accumulation
- `WorkoutDaoTest` — workout↔set relation join to the exercise, set ordering, per‑set delete
- `AscendMigrationTest` — v1→v2, v2→v3, and v3→v4 migrations validated against the exported schema; data survives, tags are backfilled, and the new tables (incl. the exactly‑once guards) are usable

**Repositories (Robolectric integration):**
- `ProgressionRepositoryTest` — award once → level up, reverse → recompute, attributes once, multi‑level award
- `QuestFlowIntegrationTest` — **the acceptance‑criteria proof**: create 200‑push‑up quest → log uneven sets → delete a set → finish → complete → XP once → level up → Strength + Discipline rise; re‑completion and imported duplicates don't double‑count
- `WorkoutFlowIntegrationTest` — seed catalog (idempotent) → log sets across two exercises → finish → XP once → level up → Strength + Discipline rise; re‑finish, empty, and unknown workouts award nothing

**Class system (pure + Robolectric):**
- `ClassProgressionCalculatorTest` — tag affinity, class‑XP interpolation, attribute reshaping (no invented attributes, zero stays zero), unique proficiency (favored vs zero)
- `ClassCatalogSevenClassTest` — the seven-class catalog: ids/order, approved titles, favored tags/styles frozen against the retired preview, each class's peak multiplier is a primary, the four new classes stay Locked, the three starters are unchanged, every definition maps to a BuildClass + signature, and the Assassin accent is `nightshade`
- `OptionBMultiplierTest` — the four promoted classes carry the exact Option B multipliers across all twenty attributes; Option A values are rejected
- `ClassProgressionPreferenceSevenClassTest` — every seeded class has a preference row with the approved favored dimensions; only Guardian discourages reduce-rest
- `ClassRecommendationEngineTest` — plain‑language goals → explainable, non‑locking recommendation; score ties break by the starter flag, then name, then id; seven-class goldens (Endurance → Ranger, Speed & agility / Sport performance → Assassin, Maintenance ties to Mage over Guardian)
- `EvaluateClassAwakeningUseCaseTest` — a defined dominant-eligible class awakens permanently (several at once, idempotent, never revoked); below-gate, defining-trait, undefined, disabled, and already-awake classes do not; no XP, proficiency, or selection writes; evidence stores coverage, the coverage gate, and the defining trait
- `ClassAwakeningObserverTest` — a new Build snapshot is evaluated once per `computedAt`; upstream and evaluator failures are swallowed; `start` seeds missing definitions once and is idempotent
- `OnboardingClassSelectabilityTest` — starters and the current recommendation are selectable; a locked non-recommended class is not; an id with no definition is not
- `OnboardingViewModelTest` — picking the recommended non-starter records `ONBOARDING_RECOMMENDATION` and saves it; picking a starter does not awaken an unpicked recommendation; a non-selectable id is not saved; changing answers resets a stale locked pick
- `ClassRepositoryTest` — DB seed loads + round‑trips, class switch records history and **preserves earned Class XP**, class progress derivation
- `ClassSeedInsertMissingTest` — an existing install keeps edited and custom class rows, gains only missing catalog classes, leaves selection and Class XP / proficiency untouched, and treats a repeat seed as a no‑op
- `ExerciseSeedInsertMissingTest` — missing catalog exercises are inserted; edited built‑ins and user‑created exercises stay as stored; a repeat seed does not duplicate rows
- `ClassRewardFlowTest` — Monk vs Berserker vs Magician on real workouts: **class‑neutral Player XP**, class‑shaped attributes/Class XP/unique proficiency, secondary 50% allocation, non‑favored nonzero Class XP, idempotency, and event enqueue
- `NewClassRewardFlowTest` — Assassin / Fighter / Ranger / Guardian on a real push‑up workout: Option B attribute scaling (Strength/Discipline goldens), **class‑neutral Player XP** matching a starter, and a Class XP line per class
- `ClassSheetViewModelTest` (PR 7) — the sheet lists all seven classes with awake/locked state and each class's own sigil; equipping an awake class writes primary via **`setClasses` with MANUAL / `class_sheet`**; a Locked class is refused and writes nothing; **switching preserves every class's Class XP and proficiency ledgers**; current‑class is a no‑op; a secondary equal to the new primary is cleared; a class awakened while the sheet is open becomes selectable; history records the switch
- `LockedProgressFormatterTest` (PR 7, pure) — Locked copy (D1): no‑snapshot message; coverage "X% of 50% needed" vs "met" at the gate; defining‑trait stage established / building (2 qualifying days) / no qualifying training; rounding matches Build Analysis
- `SevenClassMatrixTest` (PR 12) — one run per catalog class through the production class sheet and workout completion: Locked refuses to equip, awakening neither equips nor grants XP, and Class XP survives switching away and back
- `AwakeningOverrideReleaseGuardTest` / `AwakeningOverrideRequestTest` (PR 11) — the debug awakening override is absent from release-bound sources and only ever selects real Locked classes
- `DebugYourAscendedLauncherTest` (PR 7) — **release safety**: the release‑bound source sets (`main` + `release`) and the main manifest never reference `YourAscendedDebugActivity`; the debug source set declares it (D‑PR7‑2, Option A)

**Daily Quests — customizable targets + interval scheduling (pure + Robolectric):**
- `QuestTargetValidatorTest` / `CreateQuestFromTemplateFlowTest` — range validation, high‑target confirmation, create‑from‑template, recurring, save‑custom, reduce/increase target after progress, seed loads
- `IntervalGenerationTest` — distribution strategies (equal/preferred/front/back), suggested tiling, fixed custom times, overlap/window/unassigned validation
- `IntervalProgressTest` — interval status, daily‑met‑before‑expiry, redistribution (even/heavier‑final/lighter‑next/preserve/max‑cap), reminder suppression
- `CheckpointAndStepTest` — cumulative checkpoints (met/overdue), step→interval resolution, duplicate‑import guard, epoch/timezone/DST‑safe boundaries
- `AdaptiveIntervalRedistributionTest` — even / lighter‑next / heavier‑final redistribution, preserve‑and‑leave‑flexible, add‑new‑interval, convert‑to‑flexible, reduce‑interval‑sizes, reduce‑daily‑total (time considered), quiet hours respected, max set size + max interval target respected, **high fatigue blocks aggressive redistribution**, **automatic adaptation is opt‑in and never increases the daily total**, and **completing the daily total overrides a missed interval**
- `AdaptiveIntervalRedistributionUseCaseTest` — reads the persisted plan, auto‑applies a safe redistribution and writes it back, and treats a met daily total as authoritative
- `QuestIntervalDaoTest` / `AscendMigrationTest` — multi‑set interval sums, import dedup, v6→v7 and v7→v8 migrations

**Adaptive Training & Progressive Overload (pure + Robolectric):**
- `RecentBaselineCalculatorTest` — median target (outlier‑proof), consistency, sample handling
- `TrainingReadinessCalculatorTest` — load vs. rep readiness, one‑strong‑set / failed‑rep / high‑RPE / low‑data gating, pain/injury/serious‑symptom safety
- `ProgressionEnginesTest` — bench double progression (Slice A: smallest load increase after all sets top) and Daily Quest baseline (Slice C: capped increase / maintain / floored reduce)
- `ProgressionLifecycleTest` — recommendation persists + applies once + supersedes, reject changes nothing, reward‑once (duplicate milestone no double‑award, incl. a cardio milestone), Player XP class‑neutral
- `ExerciseVariationGraphTest` — the bodyweight variation graph + engine: valid/nonexistent/multiple‑path/regression/disabled edges, insufficient exposures, unmet rep threshold, RPE too high, RIR too low, assistance threshold, safety flag blocks, and **class unlock alone never creates readiness**; push‑up and pull‑up graph paths
- `BodyweightProgressionCalculatorsTest` — rep (raise/hold/reduce), set (added only after several strong sessions, never after one), rest (reduce only when stable, never on decline, heavy strength keeps rest), assistance (reduce/restore), external load (only after mastery), tempo/ROM (offered when controlled, blocked otherwise), and composition (one variable at a time; tempo yields to a variation advance)
- `CardioProgressionTest` — duration / distance / pace / resistance / incline progression, add‑interval and rest‑trim as **separate** options, maintain when borderline, deload on repeated struggle, a recommendation is made **without heart‑rate data**, and duration and intensity are never escalated together
- `ProgressionOptionRankerTest` — Berserker ranks load first, Monk rep/variation first, Magician cardio first; secondary class has **lower** influence than primary; a class **cannot promote an unsafe option**; off‑class options remain available; **no class yields a neutral ranking**
- `AscendMigrationTest` — v8→v9 (`milestoneKey` guard), v9→v10 (variation‑edge uniqueness), v10→v11 (`cardio_prescription`)

**Status motion system (pure + Robolectric):**
- `MotionSpecTest` — full motion preserves durations/stagger; reduced motion collapses them to zero
- `ProgressionEventFactoryTest` — ordered chain (XP → attributes → level → rank), change‑only emission, dense sequence
- `ProgressionEventQueueTest` — persistence, exactly‑once enqueue on `(batchId, sequence)`, drain in play order, consume removes
- `FakeStatusDataTest` — a simulated completion advances the domain **and** enqueues the full event chain; light vs. heavy vs. reset

**UI (Robolectric + Compose test):**
- `ActiveQuestScreenTest` — renders progress, quick‑add fires with the tapped amount, complete button invokes completion, deleting a set invokes delete
- `ClassSheetRenderTest` (PR 7) — a Locked row is announced as locked with its progress; tapping a Locked row does not equip; tapping an awake row asks to confirm then equips; the equipped class is marked "Equipped"
- `YourAscendedContentRenderTest` (PR 7 additions) — "Change class" opens the class sheet; a new‑class primary shows its name, not "Unbound"
- `YourAscendedArchitectureTest` (PR 7 addition) — the class‑sheet package is scanned, and the only write on the Your Ascended surface is `setClasses`, confined to `ClassSheetViewModel`

## Seven-class device checklist

Use a debug build on an emulator or a disposable profile. Awakening is permanent, so never run this on
an install whose data matters.

1. Note the equipped class and its Class XP. In the class sheet, confirm Assassin, Fighter, Ranger and
   Guardian are Locked and that tapping one does nothing.
2. Awaken them: open **Ascend · Awaken classes (debug)**, or run
   `adb shell am start -n com.ascend.debug/com.ascend.debug.AwakeningOverrideActivity --es awaken all`.
3. For each of the seven classes: start to equip it and cancel (nothing changes), then equip it. Check
   the figure, title, sigil and proficiency name on Status and Your Ascended.
4. Log and finish one workout. Only the equipped class gains Class XP.
5. Force-stop and reopen. The class is still equipped. Switch back to the first class and confirm its
   Class XP is unchanged.

## Strategy

- **Pure domain logic** is tested directly (no mocks needed).
- **Idempotency** is verified at both the DAO (unique index) and repository levels.
- **External integrations** (Health Connect, cloud) will be tested against **fakes**
  implementing the same domain interfaces.
- **Instrumented tests** (androidTest) exist for on‑device verification but require
  an emulator/device; the Robolectric suite covers the same logic on the JVM in CI.

## Not yet

Room `MigrationTestHelper` tests (added when the first migration lands), and
broader UI/interaction coverage as more screens are built.

## Screenshot baselines (Roborazzi)

Golden PNGs for the production `OrnateSigil` (4 class variants × INITIATE/GOLD/MYTHIC, settled) live in
`app/src/test/screenshots/` and are produced by `OrnateSigilBaselineScreenshotTest` (Robolectric, native
graphics, paused compose clock, fixed animation inputs).

- Verify (what CI runs): `./gradlew verifyRoborazziDebug --tests '*ScreenshotTest*'`
- Re-record after an intentional visual change: `./gradlew recordRoborazziDebug --tests '*ScreenshotTest*'`,
  review the PNG diffs, and commit them in the same PR as the change.
- On a CI failure, download the `roborazzi-diffs` artifact to see the `_compare.png` images.
