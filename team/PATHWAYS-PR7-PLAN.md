# Pathways PR 7: equip awakened classes (Your Ascended class sheet) and the Locked progress UI. Implementation plan

**Status: PLAN ONLY.** Matt authorized **implementation planning** in his own words (t94u, 9:06 AM PT 11/22): "PR 7 (class equipping and locked-progress UI) … Begin actual implementation only when dependencies and acceptance criteria are satisfied." In the same message, item 6 says: "After PR 7, arrange an Android emulator pass and provide instructions for a physical-device test. Report actual gameplay results, not just passing automated tests." No branch, commit or PR exists. Merge is a separate own-words approval.

- **Written:** 2026-11-22, about 9:16 AM PT, by GUNGNIR (executor pass).
- **Base:** `main` @ `bbcdf371d323a32c3004342c1b8c5aa5722650c0`. Main CI succeeded (run 45047221625).
- **Read method:** read-only clone in `/tmp/ascend-plan`; no remote writes.
- **Inputs:** master plan PR 7 + D1/D2; Matt 7:47 AM PT: "Class equipping goes on the Your Ascended class sheet" (D2 decided); `PATHWAYS-PR6-PLAN.md`, `PATHWAYS-PR5-PLAN.md`.
- **Labels:** **[FACT]** · **[EST]** · **[HYP]** hypothesis, unconfirmed · **PROPOSAL**.
- **Paths:** relative to `app/src/main/java/com/ascend/` unless they start with `app/`.

---

## 1. Goal

1. A **class sheet on Your Ascended** that lists all 7 classes. Awake classes can be equipped as primary; Locked classes show progress toward awakening and can't be equipped.
2. Equipping calls `ClassRepository.setClasses(…, MANUAL)`, which preserves every Class XP and proficiency ledger (existing contract).
3. Fix the Your Ascended title for a new-class primary (today it reads "Unbound").

Without PR 7, a class that awakens from training can never be used (G6) [FACT: `setClasses` has one caller, `feature/onboarding/OnboardingViewModel.kt:201`].

## 2. Dependencies and entry criteria

| Item | Needed |
|---|---|
| PR 2 (#26), PR 6, PR 5 | **All merged**, main CI green |
| D2 placement | **Decided**: Your Ascended class sheet (Matt 7:47 AM PT) |
| **D1** Locked wording + figure treatment | **Open → blocking** (§12) |
| **D-PR7-2** how the sheet is reached on a device before X5 routes Your Ascended | **Open → blocking for the post-PR 7 device pass** (§12) |
| X3 / PR 8 | **Not required.** The sheet works with Neutral figures; see §8 known items |

## 3. Current behavior on main @ bbcdf37 [FACT]

| What | Where |
|---|---|
| **Your Ascended has no production route.** `YourAscendedScreen` is referenced only inside `feature/ascended/`. `AscendDestinations.kt:14-67` has no Ascended route. The only device entry is the **debug** `YourAscendedPrototypeActivity`, which hosts the *prototype* screen with fake data | `navigation/AscendDestinations.kt`; `app/src/debug/java/com/ascend/prototype/YourAscendedPrototypeActivity.kt`; `app/src/debug/AndroidManifest.xml` |
| Screen: title `figureClass?.displayName ?: "Unbound"` (`:94`); "Change base form" button (`:105-107`); `AscendedContent` `:83-109` | `feature/ascended/YourAscendedScreen.kt` |
| VM is presentation-only: `combine(observeSelection, observeAvatarBodyBase)`; `productionAvatarClassOf` maps only the 3 starters, else `null` | `feature/ascended/YourAscendedViewModel.kt:33-78` |
| Architecture guard scans `model/`, `presentation/`, `YourAscendedViewModel.kt`, `YourAscendedScreen.kt`. It forbids prototype imports and progression mutators (`ProgressionRepository`, `awardXp`, …). It does **not** forbid `ClassRepository` | `app/src/test/java/com/ascend/feature/ascended/YourAscendedArchitectureTest.kt:16-70` |
| `setClasses(userId, primary, secondary, reason, changeSource = MANUAL)`: transaction; history rows; **ledgers untouched**; `cooldownUntil` carried but **not enforced** | `core/domain/repository/ClassRepository.kt:43-50`; `core/data/repository/ClassRepositoryImpl.kt:64-101` (`:79`, `:96`) |
| `ClassChangeSource.MANUAL` exists | `core/model/ClassModels.kt:144-150` |
| Awake set: `ClassAwakeningRepository.observe/ids/isAwake` | `core/domain/classes/ClassAwakeningRepository.kt:34-42` |
| Snapshot: `BuildProfileRepository.observe(userId)` → `affinities.ranked[ClassAffinity(coverage, dominantEligible, …)]`, `profile.scores[c].state` | `core/domain/build/BuildProfileRepository.kt:17`; `BuildAffinityCalculator.kt:8-20`; `BuildCharacteristics.kt:33-45, 66-81` |
| **The snapshot stores per-characteristic `state` (OK / INSUFFICIENT / ZERO / UNAVAILABLE), not qualifying-day counts.** The persisted DTO is `CharacteristicDto(characteristic, score, state, trend, confidence)` | `core/data/repository/BuildProfileRepositoryImpl.kt:100-121` |
| Gate values: coverage 0.5 (`BuildTuning.kt:44`); 2 qualifying days for sparse signals, Strength also 3 sets (`:17-21`); defining axis = `ClassBuildSignature.topCharacteristic` (`ClassBuildSignatures.kt:54`, `of()` `:154`) | as cited |
| Sigils: `ClassKey` already has all 7 (`core/designsystem/sigil/ClassSigilSpec.kt:9-17`), and `ClassSigilCatalog` has specs for Assassin `:128`, Fighter `:188`, Ranger `:205`, Guardian `:224`. Production composable `ClassSigil(classKey, state, rank, …)` (`feature/dashboard/sigil/ClassSigil.kt:87`). `SigilState.Locked` = alpha 0.5, saturation 0 (`core/designsystem/sigil/SigilState.kt:29, 48-50, 60`) | as cited |

## 4. Design

### 4.1 New package `feature/ascended/classsheet/`
- **`ClassSheetViewModel`** (`@HiltViewModel`): injects `ClassRepository`, `ClassAwakeningRepository`, `BuildProfileRepository`.
  - `uiState = combine(observeDefinitions(), awakening.observe(userId), observeSelection(userId), buildProfile.observe(userId))` → `ClassSheetUiState(entries: List<ClassSheetEntry>, equippedId, message?)`.
  - `ClassSheetEntry(id, name, title, awake, equipped, classKey, progress: LockedProgress?)`.
  - Order: equipped first, then awake (starters first, then by name), then Locked by coverage desc, then name. PROPOSAL.
  - `equip(classId)`: re-check at write time: definition exists and is enabled, **`awakening.isAwake(userId, classId)`**, and not already equipped. Then `setClasses(userId, classId, current.secondaryClassId.takeUnless { it == classId }, selectionReason = "class_sheet", changeSource = MANUAL)`. A Locked id → no write; `message = "<Name> hasn't awakened yet."`.
  - No cooldown in the beta (PROPOSAL; `cooldownUntil` stays unenforced as today).
- **`LockedProgressFormatter`** (pure `object`): `(ClassAffinity?, ClassBuildSignature, BuildProfile?) → LockedProgress(coverageLine, traitLine)`.
  - No snapshot: "No training data yet. Log workouts to start awakening."
  - Coverage: "Coverage 62% of 50% needed". It reads "met" once ≥ 50%. Rounding matches Build Analysis (`BuildIdentityScreen.kt:183`).
  - Defining trait (`topCharacteristic`) by state: OK → "Speed: established"; INSUFFICIENT → "Speed: building (2 qualifying days needed)"; ZERO/UNAVAILABLE → "Speed: no qualifying training yet".
  - **Deviation from the master plan's "n of 2 qualifying days" (PROPOSAL, part of D1):** day counts aren't in the snapshot [FACT §3]. Showing them would mean an additive field in the Build engine output and `CharacteristicDto` (still **no Room bump**: `payloadJson` + `ignoreUnknownKeys`, `BuildProfileRepositoryImpl.kt:34`). That's a follow-up, not PR 7.
- **`ClassSheet`** composable: `ModalBottomSheet` with rows of `ClassSigil(classKey, if (awake) Idle else Locked, rank = current tier)`, the name and title, and a status chip ("Equipped" / "Awake" / "Locked"). Locked rows show the two progress lines and are not clickable (`Modifier.semantics { contentDescription = "<Name>, locked. <progress>" }`). Tapping an awake row opens a confirm dialog: "Equip <Name>? Class XP you've earned stays with each class." (PROPOSAL).
- `classKey` mapping is data-driven: `ClassKey.entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: ClassKey.NEUTRAL`. It never branches on ids. **[HYP]** Whether Fighter/Ranger/Guardian sigils with steel/jade/gold accents may be shown is a D1/D4 visual call. The catalog comment calls their geometry "approved 'A'" (`ClassSigilCatalog.kt` ~`:182`), but master-plan D4 lists the accents as not approved. Fallback: render `ClassKey.NEUTRAL` for those 3 until confirmed.

### 4.2 Your Ascended host (`YourAscendedScreen.kt`, `YourAscendedViewModel.kt`)
- `AscendedContent` `:83-109`: add an **"Change class"** `OutlinedButton` beside "Change base form" (`:105-107`) that opens `ClassSheet`. The sheet has its own `hiltViewModel<ClassSheetViewModel>()`, so `YourAscendedViewModel` stays presentation-only.
- `YourAscendedUiState` `:19-25` + VM `:42-55`: add `className: String?` from `classRepository.definition(selection.primaryClassId)?.name`. The screen title `:94` becomes `state.className ?: "Unbound"`. The figure mapping `productionAvatarClassOf` `:72-78` is **unchanged** (PR 8 / X3 own the art), so a new class shows its **name** over the neutral figure.

### 4.3 Device reachability before X5 (**D-PR7-2**, PROPOSAL A)
Add a **debug-only** launcher `app/src/debug/java/com/ascend/debug/YourAscendedDebugActivity.kt` (`@AndroidEntryPoint`, hosts the **production** `YourAscendedScreen()`), registered only in `app/src/debug/AndroidManifest.xml` with label "Ascend · Your Ascended (debug)". The main source set never references it, and release navigation is unchanged. X5 later routes Your Ascended in production, and the sheet comes with it.

## 5. Files to change (exact)

| File | Change |
|---|---|
| `feature/ascended/classsheet/ClassSheetViewModel.kt` | **New.** §4.1 |
| `feature/ascended/classsheet/ClassSheet.kt` | **New.** Composable §4.1 |
| `feature/ascended/classsheet/LockedProgressFormatter.kt` | **New.** Pure formatter |
| `feature/ascended/YourAscendedScreen.kt` | `:83-109` button + sheet host; `:94` title |
| `feature/ascended/YourAscendedViewModel.kt` | `:19-25`, `:42-55` `className` (`definition()` read only) |
| `app/src/main/res/values/strings.xml` | Sheet strings (button, chips, progress templates, confirm, refusal) |
| `app/src/test/java/com/ascend/feature/ascended/YourAscendedArchitectureTest.kt` | `:16-22` add `classsheet/`; add a test that the only write in `feature/ascended/**` is `setClasses`, from `ClassSheetViewModel` |
| `app/src/debug/java/com/ascend/debug/YourAscendedDebugActivity.kt` + `app/src/debug/AndroidManifest.xml` | **Only if D-PR7-2 = A** |
| New tests | §7 |
| `CLASS_SYSTEM.md` (`:89` "Multiclass, history & switching"), `TESTING.md` | Document the sheet + guard |

**Not touched:** Room/migrations (v18), Build engine, `StatusComposition.kt`, `productionAvatarClassOf`, drawables (X3), navigation graph/`AscendDestinations.kt` (X5), onboarding, Supabase, CI.

## 6. Data / migration impact

**None.** No Room bump. Writes go only through the existing `setClasses` (`player_class` upsert + `class_history` rows). No ledger writes, no Supabase.

## 7. Test plan (counts [EST]: +22 to +28)

1. **`app/src/test/java/com/ascend/feature/ascended/classsheet/ClassSheetViewModelTest.kt`** (Robolectric, in-memory Room, real repos)
   - `lists all seven classes with awake and locked state`
   - `equipping an awake class sets it as primary with MANUAL source`
   - `equipping a locked class is refused and writes nothing`
   - `switching classes keeps class xp and proficiency ledgers` (award XP to Berserker, equip awakened Ranger, totals for both unchanged)
   - `equipping the current class is a no-op`
   - `a secondary equal to the new primary is cleared`
   - `a class awakened while the sheet is open becomes selectable`
   - `class history records the switch from the class sheet`
2. **`LockedProgressFormatterTest.kt`** (pure)
   - `no snapshot shows no training data yet`
   - `coverage below the gate shows percent of fifty`
   - `coverage at the gate reads met`
   - `defining trait ok reads established`
   - `defining trait insufficient reads building with two days needed`
   - `defining trait zero or unavailable reads no qualifying training`
   - `rounding matches build analysis`
3. **`ClassSheetRenderTest.kt`** (Compose, Robolectric `sdk = [34]`)
   - `a locked class is announced as locked with its progress`
   - `tapping a locked class does not equip`
   - `tapping an awake class asks to confirm then equips`
   - `the equipped class is marked equipped`
4. `YourAscendedContentRenderTest.kt` (+2): `change class opens the class sheet`; `a new class primary shows its name not unbound`.
5. `YourAscendedArchitectureTest.kt` (+1): `only the class sheet writes and only through setClasses`.
6. If D-PR7-2 = A: `DebugYourAscendedLauncherTest`: `main manifest and main sources never reference the debug launcher`.

No new Roborazzi baselines (a sheet golden is optional and would need a separate record step). Existing `YourAscendedMappingTest` stays as is.

## 8. Acceptance criteria

**Code/CI:** §7 green; Four gates green on push + pull_request; DB v18; existing screenshot baselines unchanged.

**Gameplay: emulator pass + physical-device instructions (t94u item 6).** Debug build, opened from the "Ascend · Your Ascended (debug)" launcher if D-PR7-2 = A.
1. Fresh install, onboarding with goal **Strength** → Berserker. Open Your Ascended → title "Berserker" → **Change class**: 7 rows. Berserker shows **Equipped**; Monk and Mage show **Awake**; Assassin, Fighter, Ranger and Guardian show **Locked** with "No training data yet…".
2. Tap **Monk** → confirm → title becomes "Monk". Status shows the Monk sigil. Tap **Ranger** (Locked) → nothing equips. The row reads as locked to TalkBack.
3. Log and complete workouts until a new class is `dominantEligible` (fixture script from BETA-TEST-PLAN/PR 12; **[HYP]** Guardian is quickest, see PR 5 plan §8.5). Reopen the sheet: Guardian shows **Awake**, with no app restart needed. Equip it → title "Guardian".
4. Earn Class XP as Berserker, switch to Monk, switch back → Berserker's Class XP and Force proficiency are unchanged.
5. Fresh install with goal **Endurance** → Ranger recommended and equipped at onboarding (PR 6 + PR 5). The sheet shows Ranger **Equipped**.
6. Locked progress lines change as training accumulates: Coverage % rises; the trait line moves "no qualifying training" → "building" → "established".
7. **Known and expected until PR 8 / X3** (not PR 7 failures): a new-class primary shows the **neutral figure** on Your Ascended and the **Neutral** sigil on Status (`StatusComposition.kt:61-67`).
8. Kill and relaunch: the equipped class persists. No crash on rotation with the sheet open.

**Physical device:** same steps on Android 8.0+ (`minSdk 26`). Install via `adb install -r app-debug.apk` (package `com.ascend.debug`, `app/build.gradle.kts:72-73`). Report pass/fail per step with screenshots.

## 9. Risks and regression risks

| Risk | Likelihood | Mitigation |
|---|---|---|
| Locked class equipped via a race (awakening state stale in UI) | Low | Re-check `isAwake` at write time; test 7.1#3 |
| Ledger loss on switch | Very low | Existing contract (`ClassRepositoryImpl.kt:79`); test 7.1#4 |
| Your Ascended's "read-only" contract eroded | Medium | Write isolated in `ClassSheetViewModel`; arch test 7.5 |
| Not reachable in release until X5 | **Certain** [FACT §3] | D-PR7-2; debug launcher |
| Locked sigil contrast ≈ 1.3:1 (Visuals) | Known | Text chip + semantics carry the state, not colour alone; D1 |
| Overlap with PR 8 on `YourAscendedViewModel.kt` | Medium | PR 7 adds `className` only; PR 8 edits `productionAvatarClassOf` |
| Frequent switching games Class XP | Low | Switching never moves XP; Player XP is class-neutral (`CLASS_SYSTEM.md:7`) |
| detekt `LongMethod` in the sheet composable | Medium | Split row/sheet/confirm composables |

## 10. Out of scope
Production navigation for Your Ascended (X5); new-class figure art (X3/PR 8); Status sigil mapping (PR 8); secondary-class equipping; respec/cooldown rules; qualifying-day counts in the snapshot (follow-up); debug awaken override (PR 11).

## 11. Size
**M**: ≈ 3 dev-days [EST] (master plan: M, 3), **+0.5** if D-PR7-2 = A.

## 12. Questions for Matt (blocking only)

- **D1 (blocks copy and look):** Approve the Locked treatment: `SigilState.Locked` (desaturated, 50% alpha), a "Locked" chip, and two progress lines, **"Coverage 62% of 50% needed"** + **"Speed: building (2 qualifying days needed)"**. This replaces the master plan's "Speed 1 of 2 days", because the cached snapshot has no day counts. Also: show Fighter/Ranger/Guardian's catalog sigils (steel/jade/gold), or Neutral until D4?
- **D-PR7-2 (blocks the post-PR 7 device pass):** Your Ascended isn't in production navigation, and X5 comes after X3 and PR 8. How should testers reach the class sheet after PR 7?
  - **A (recommended):** a debug-only "Your Ascended (debug)" launcher. Release is unchanged.
  - **B:** a temporary "Change class" entry on Status (pulls part of X5 forward into release).
  - **C:** defer equip testing until X5.

Not blocking (defaults unless Matt objects): primary-slot only; no cooldown; confirm dialog; the sort order in §4.1.

---

## 13. Locked Decisions (Matt, 2026-12-01, 9:52 PM PT)

- **D1 (LOCKED):** Approved the Locked row treatment (`SigilState.Locked` desaturated at 50% alpha, `"Locked"` chip, `"Coverage X% of 50% needed"` + trait stage line) and **show each class's own catalog sigil** (Assassin, Fighter, Ranger, Guardian — already merged in PR #19/#20).
- **D-PR7-2 (LOCKED):** Option A — add a **debug-only `"Your Ascended (debug)"` launcher** so testers can reach the class sheet after PR 7 without altering release navigation prior to X5.
