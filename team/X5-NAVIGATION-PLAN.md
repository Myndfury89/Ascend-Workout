# X5: route Your Ascended into production navigation (class-sheet approach). Implementation plan

**Status: PLAN ONLY. Planning authorized by Matt (t94u, 9:06 AM PT 11/22). Not approved for implementation.** No branch, commit or PR exists. Code starts only after Matt approves this plan in his own words. Merge is a separate approval. Do not start this work in a way that interrupts the critical sequence PR 2 → 6 → 5 → 7. t94u places X5 **after X3 and after Pathways PR 8**.

- **Written:** 2026-11-22, about 9:20 AM PT, by GUNGNIR.
- **Base:** `Myndfury89/Ascend-Workout` `main` @ `bbcdf371d323a32c3004342c1b8c5aa5722650c0` (squash of GitHub PR #25 / X8, 9:03 AM PT). Re-checked `main` HEAD = `bbcdf37` at writing.
- **Read method:** read-only. A `git archive` of a clean `main` checkout extracted under `/tmp/ascend-pr489-x5-ro` (no remote writes). No Supabase access.
- **Inputs:** `../ASCEND-UNIFIED-BETA-ROADMAP-2026-11-20.md` (X5 / decision 11), `team/INVENTORY-VISUALS.md` (V-ROUTE), `../CLASS-PATHWAYS-IMPLEMENTATION-PLAN-2026-11-21.md` (D2, PR 7 class sheet), `team/VISUALS-PLAN.md`, `team/DASHBOARD-MAINTENANCE.md` (X5, O-D2), Matt's 7:47 AM PT 11/22 lock and t94u item 5, `PATHWAYS-PR2-STARTER-TIEBREAK-PLAN.md` (format).
- **Labels:** **[FACT]** read in code at the cited SHA · **[EST]** GUNGNIR estimate · **[HYP]** unverified hypothesis · **PROPOSAL** awaits Matt.
- **Paths:** relative to `app/src/main/java/com/ascend/` unless they start with `app/` or are repo-root docs.

---

## 0. Locked inputs (Matt, 7:47 AM PT 11/22, and t94u)

- Seven classes are kept, along with Class XP 1.30×/0.75×. X5 changes neither.
- **Approved class-sheet approach (this is the placement X5 must route):**
  - Matt, 7:47 AM PT 11/22 (roadmap lock): "Class equipping goes on the Your Ascended class sheet."
  - t94u item 5 (9:06 AM PT 11/22): "Authorize X5 navigation planning after X3 and PR 8. Route Your Ascended into production using the approved class-sheet approach."
  - 11/21 plan D2 (GUNGNIR recommendation: "A class sheet on Your Ascended"), marked decided as **O-D2** at 7:47 AM PT in `DASHBOARD-MAINTENANCE.md`.
  - 11/21 plan PR 7 (the sheet itself): a class picker sheet on `feature/ascended/YourAscendedScreen.kt` that lists all 7; awake classes are selectable; Locked classes show progress; picking calls `ClassRepository.setClasses(..., changeSource = MANUAL)` and refuses locked ids.
- X5 **depends on X3 and PR 8** (t94u). It should also land **after PR 7**, because the approved approach is that the routed production screen *is* the class-sheet host. X5 does not reimplement the sheet.
- Order is PR 2 → 6 → 5 → 7, then later PR 8, X3, X5. Do not interrupt the critical sequence.
- Community, external integrations, Supabase production, Rive and Health Connect stay off the critical path. X5 must not enable Community, add Health Connect, or change Account/Friends routes.
- Mission Control states: implementation complete / PR merged / tests passed / device-verified.

## 1. Goal

Make the production `YourAscendedScreen` reachable in a **release** build, from Status, without a debug launcher. The screen the player opens is the Your Ascended surface that already shows the equipped class figure (PR 8 + X3) and hosts the PR 7 class sheet for equipping. This is roadmap X5 / inventory V-ROUTE.

X5 is a navigation PR, not a presentation PR and not an art PR.

## 2. Dependencies

| Dependency | Why | Status at writing |
|---|---|---|
| Pathways PR 7 (class sheet + `setClasses`) | The approved approach is that equipping lives on this screen. Routing before the sheet would expose a figure-only page with no way to equip an awakened class (G6). | Not started. On the critical path before PR 8. |
| Pathways PR 8 (7-class presentation) | t94u: X5 after PR 8. Without it, a new class would still title as Unbound / map to Neutral on this screen even if art existed. | Plan only (`PATHWAYS-PR8-PLAN.md`). |
| X3 (move the eight approved new-class PNGs into `app/src/main/res/drawable/`, exact files, no redesign) | t94u: X5 after X3. Without it, release would fall back to `ascended_base_*` for the new four (`AscendedFigure.kt:55-56`). Debug already has the PNGs. X3 still needs its own plan + PR approval (clearance is granted; promotion is not). | Not started. |
| Pathways PRs 2, 6, 5 | Indirect, via PR 7 (classes must be live and awakening must work or the sheet has nothing new to equip). | PR 2 is GitHub PR #26 (open, not merged) at writing. |
| Production screen itself | Already in `main`. | `YourAscendedScreen.kt`, `YourAscendedViewModel.kt` **[FACT]** |

Roadmap X5 also listed V-KEY and decision 11. V-KEY is the seven-class mapping, now scoped to PR 8. Decision 11 is "all 7 in selection; Locked dim; routed Your Ascended" — selection/Locked are PR 7; routing is X5.

## 3. Current behavior on main @ bbcdf37 [FACT]

| What | Where |
|---|---|
| Production destinations: Status, Quests, Workout, Calendar, Progress, plus pushes ActiveQuest, LogWorkout, BuildAnalysis, Account, Friends, FriendProfile, ShareSettings. **No YourAscended route.** | `navigation/AscendDestinations.kt:15-54`; `TopLevelDestination` five tabs `:56-67` |
| `AscendApp` NavHost has no `YourAscended` composable. Status is wired with `onViewBuild` → `BuildAnalysis` and `onAccount` → `Account` only. | `navigation/AscendApp.kt:72-116` |
| `StatusScreen` has two full-width outlined buttons under the panel: "View your build", "Account". No Your Ascended entry. Signatures: `onViewBuild`, `onAccount`. | `feature/dashboard/StatusScreen.kt:80-83, 165-171` |
| `YourAscendedScreen` / `YourAscendedContent` exist in the main source set but take **no `onBack`**. First-open body-base chooser is already production. The screen is presentation-only today (no class sheet yet; that is PR 7). | `feature/ascended/YourAscendedScreen.kt:51-80` |
| The only launchers are debug activities: `YourAscendedPrototypeActivity`, `AscendedStatusFieldPrototypeActivity`. `AscendRoot` comments that debug prototype launchers are separate activities and are unaffected. | `app/src/debug/java/com/ascend/prototype/`; `navigation/AscendRoot.kt:27-31` |
| `YourAscendedArchitectureTest` forbids prototype imports and a listed set of progression-mutation paths in production Ascended files. It does not currently mention navigation. PR 7 will have to relax or narrow the mutation guard if `setClasses` is referenced from the production screen; **X5 must not be the PR that adds that mutation.** | `app/src/test/.../ascended/YourAscendedArchitectureTest.kt:8-70` |
| Community surfaces remain behind Account. X7 (Community flag) is a separate open PR (#17) and is not this work. | `AscendApp.kt:95-116` |

Inventory V-ROUTE acceptance, for reference (`INVENTORY-VISUALS.md` row V-ROUTE): "A release build can open Your Ascended without a debug launcher. The player's official-roster class shows the correct M/F figure (or Locked treatment if not yet awakened). Unbound still uses `ascended_base_*`."

Roadmap X5 acceptance: "Reachable from Status in release; M/F per body base."

## 4. Proposed navigation (PROPOSAL, following existing Status-push patterns)

1. Add `@Serializable data object YourAscended` in `AscendDestinations.kt`, next to `BuildAnalysis` / `Account`. **Do not** add a sixth bottom-bar tab. Calendar and Progress stay as they are.
2. In `AscendApp` NavHost, `composable<YourAscended>` shows `YourAscendedScreen(onBack = { navController.popBackStack() })`, pushed from the Status tab the same way as `BuildAnalysis` (`:92-94`). The bottom bar remains visible (existing `Scaffold` + `NavHost` behavior).
3. Extend `StatusScreen` with `onYourAscended: () -> Unit = {}`. Add a full-width `OutlinedButton` labelled **Your Ascended** immediately under "View your build" and above "Account" (`StatusScreen.kt:165-171`). `AscendApp`'s Status composable passes `onYourAscended = { navController.navigate(YourAscended) }`.
4. Add an `onBack` parameter to `YourAscendedScreen` / `YourAscendedContent` and a back control consistent with other pushed screens (arrow + content description `R.string.cd_back`, already used on `LogWorkoutScreen.kt:104`). The body-base chooser and (after PR 7) the class sheet stay on this screen.
5. Leave debug prototype activities in place and unhooked from production nav. Do not import `feature.ascended.prototype` into `AscendApp` or `StatusScreen`.
6. Do not change Community / Account routes, feature flags, Health Connect, or Rive.

This is the V-ROUTE "from Status is the natural entry" plus the D2/PR 7 class-sheet host. Alternative placements (a sixth tab, or an entry only from Build Analysis) are out of scope unless Matt picks one in §15.

## 5. Files to change (exact)

- `navigation/AscendDestinations.kt` — add `YourAscended`.
- `navigation/AscendApp.kt:72-76` and the NavHost — wire the destination and the Status callback. Import `feature.ascended.YourAscendedScreen` only (production package).
- `feature/dashboard/StatusScreen.kt:80-83, 165-171` — `onYourAscended` + button.
- `feature/ascended/YourAscendedScreen.kt` — `onBack` affordance; do not add the class sheet here if PR 7 has not (and if PR 7 already has, do not restyle it).
- Optional string `dest_your_ascended` / `status_your_ascended` in `app/src/main/res/values/strings.xml`. Status's existing two buttons are currently hardcoded; matching that hardcoded "Your Ascended" is acceptable.
- Tests in §7. A one-line note in `TESTING.md` or `CLASS_SYSTEM.md` that Your Ascended is reached from Status and hosts the class sheet (PR 7).

Do not move PNGs. Do not change `productionAvatarClassOf` (PR 8). Do not add `setClasses` (PR 7).

## 6. Room migration / data impact

**None.** Navigation and a back callback only. Room stays at v18. No Supabase change. Body-base preference persistence already exists and is unchanged.

## 7. Test plan (counts are [EST])

- **`YourAscendedRouteTest`** (or `ReleaseNavigationHasYourAscendedTest`) as a source/architecture test: `AscendDestinations.kt` and `AscendApp.kt` reference `YourAscended`; `StatusScreen` exposes `onYourAscended`; production nav does **not** reference `feature.ascended.prototype` or the debug activity class names. Complementary to any later PR 11 override-absence test; this PR does not add an override route.
- **`YourAscendedScreenBackTest`** (Compose, Robolectric): content with `onBack` shows a back control; clicking it invokes the callback. Existing `YourAscendedContentRenderTest` must still pass; update its signatures if `onBack` is required (default `{}` is fine).
- **`YourAscendedArchitectureTest`:** still no prototype imports. X5 should not add forbidden mutation paths. If PR 7 already added `setClasses` and adjusted this test, do not revert that adjustment.
- No Roborazzi golden is required for the new button unless an existing Status screenshot includes the button column and would regress — **[HYP]** current Status sigil goldens are cropped to the sigil (`StatusClassSigilScreenshotTest`) and should be unchanged. If a full-screen Status golden exists and breaks, update only that golden and report it.

Verify with the four CI gates plus Roborazzi verify, including `assembleRelease` (or a release resource/nav listing) so the route is not debug-only.

## 8. Acceptance criteria (including device-observable behavior)

On a **release** build, after PR 7, PR 8 and X3:

1. From Status, the player can open Your Ascended without any debug launcher. Back returns to Status. The five-tab bar is unchanged (no sixth tab).
2. The screen shows the equipped class's correct M/F figure (unbound → `ascended_base_*`). After PR 7, the class sheet is on this screen: all seven classes listed; awake classes can be equipped; Locked classes show progress and cannot be selected; ledgers are preserved (`setClasses` / `MANUAL`).
3. Debug prototype activities still launch for Visuals review and are not in the production graph.
4. Community, Account, Friends, Health Connect and Rive behavior is unchanged.
5. CI four gates green, including a release assemble that contains the route and (via X3) the eight PNGs.
6. Merge only after Matt's separate own-words approval.

Device-observable script (for the post-PR 7 Test 1 pass, once this PR is merged): open Status → Your Ascended → confirm figure and body base → open the class sheet → equip an awake class → confirm Status and Your Ascended both follow the new class → confirm a Locked class cannot be equipped.

## 9. Risks

- **Medium** only in the integration sense: shipping the route before PR 7/8/X3 creates a visible but incomplete surface. Mitigated by the hard dependency order in t94u and §2.
- Adding `onBack` / a top row on `YourAscendedScreen` could crowd the PR 7 sheet or the body-base chooser. Keep the back control small and do not restyle the figure block.
- `YourAscendedArchitectureTest` may need a coordinated edit if anyone accidentally puts `setClasses` in the X5 diff. Keep X5 nav-only.
- Community flag PR #17 also touches `AscendApp`. If it is still open, rebase carefully and do not expand or shrink Community gates in this PR.

## 10. Out of scope

- Implementing the class sheet, Locked progress copy, or `setClasses` (PR 7).
- Presentation mapping (PR 8) or PNG promotion (X3).
- A sixth tab, Status-page figure, scene halos, Rive, evolution stages.
- Community flag, Health Connect, Supabase, signing, debug override (PR 11).

## 11. Interaction with PR 7, PR 8 and X3

- **PR 7** lands first (critical path) and adds the sheet to `YourAscendedScreen`. X5 then routes that same composable. If both PRs must edit `YourAscendedScreen`, X5 only adds `onBack`.
- **PR 8** makes titles and `productionAvatarClassOf` cover all seven. X5 should not repeat those diffs.
- **X3** copies the eight PNGs to main res unchanged. X5 should not touch `res/`. After both, release figures resolve.
- Recommended merge order once each plan is approved: … PR 7 → PR 8 → X3 → X5. PR 4 and PR 9 remain independent of this chain.

## 12. Mission Control tracking (4 states)

| State | X5 criterion |
|---|---|
| Implementation complete | PR open, head SHA recorded, 4 gates green on push + pull_request, `assembleRelease` contains the route |
| PR merged | Squash SHA on `main` after Matt's own-words merge approval |
| Tests passed | Post-merge `main` CI green on the merge SHA |
| Device-verified | Release (or release-equivalent) build: Status → Your Ascended works; figure + class sheet verified on emulator and in the physical-device script from the post-PR 7 Test 1 pass |

## 13. Size

**M**: ≈ 1–2 dev-days **[EST]**, including back-affordance, tests and a release-nav check. Roadmap/inventory sized X5 as M (dashboard weight 2.25, which also bundled some V-KEY work now in PR 8).

## 14. Cloud-agent brief (ready to paste; use **only after** Matt approves this plan in his own words, and only after PR 7, PR 8 and X3 are merged or included)

```
X5: route production YourAscendedScreen from Status, branched from current main (must already include PR 7 class sheet, PR 8 presentation mapping, and X3 PNG promotion). Planning-only until this brief is used. Do not merge. Do not interrupt any remaining 2 → 6 → 5 → 7 work. Do not move PNGs, do not add setClasses, do not change Community/Health Connect/Rive.

- AscendDestinations: add @Serializable data object YourAscended. Not a bottom-bar tab.
- AscendApp: composable<YourAscended> { YourAscendedScreen(onBack = popBackStack) }; StatusScreen(onYourAscended = navigate(YourAscended)). Import production YourAscendedScreen only.
- StatusScreen: onYourAscended callback; OutlinedButton "Your Ascended" between "View your build" and "Account".
- YourAscendedScreen: add onBack affordance (cd_back). Leave the PR 7 class sheet and body-base chooser in place.
- Leave debug prototype activities as-is.

Tests: architecture/source test that production nav includes YourAscended and does not reference prototype/debug activities; Compose back-button test; YourAscendedArchitectureTest still forbids prototype imports. assembleRelease must include the route. No unrelated golden changes.

Verify: ./gradlew --no-daemon testDebugUnitTest assembleDebug assembleRelease ktlintCheck detekt and verifyRoborazziDebug --tests '*ScreenshotTest*'. Report PR URL, head SHA, files changed, test count, CI ids/results. Do not merge.
```

## 15. Questions for Matt

None that block the recommended design: Status push (not a sixth tab), button under "View your build", class sheet provided by PR 7, order after X3 and PR 8. Approving this plan for implementation (branch + PR, CI, no merge) — after those dependencies have landed — is the remaining gate.

If you want a different entry (sixth tab, or from Build Analysis only), say so here before implementation.
