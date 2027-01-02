# Adaptive Weakness System v1

Status: draft implementation on PR #61. Forwarded owner direction from 1 Jan 2027, 5:29 PM PT. Not final canon.

This note separates measurement principles that can be checked against public sources from game-balancing numbers that are proposed only.

## Evidence-based measurement principles

These points are about measurement and safety. They are not the combat percentages.

1. Distance units must be converted with exact factors before comparison. NIST gives 1 km = 1,000 m and 1 international mile = 1,609.344 m. Display units can stay as logged.
   - NIST Handbook 44 (2024), Appendix C, General Tables of Units of Measurement: https://www.nist.gov/system/files/documents/2024/01/14/NIST%20HB%2044%202024%20Appendix%20C%20General%20Tables%20of%20Units%20of%20Measurement.pdf
2. Consumer GNSS sport watches do not measure distance perfectly. A 2020 validation of eight watches reported mean absolute percentage errors from 3.2% to 6.1% across urban, forest, and track conditions. Small distance changes can be measurement noise.
   - Gilgen-Ammann, R. and others, “Accuracy of Distance Recordings in Eight Positioning-Enabled Sport Watches,” JMIR / PMC7381051: https://pmc.ncbi.nlm.nih.gov/articles/PMC7381051/
3. Training progression should follow the person's training status, and useful load increases are modest. The ACSM 2009 position stand says recommendations depend on training status and suggests about a 2–10% load increase when the current workload is completed for extra repetitions.
   - American College of Sports Medicine, “Progression Models in Resistance Training for Healthy Adults,” Medicine & Science in Sports & Exercise, 2009: https://www.cepcometti.com/wp-content/uploads/2017/11/ACSM-2009.pdf
4. Public activity guidance supports starting from current capacity and increasing gradually. WHO 2020 says some activity is better than none, and adults who are not meeting the weekly target should start small and increase frequency, intensity, and duration over time.
   - WHO Guidelines on Physical Activity and Sedentary Behaviour, 2020: https://www.ncbi.nlm.nih.gov/books/NBK566046/

The forwarded design also quoted personal JEFIT totals. Those figures were not verified and are not used here.

## Proposed game-balancing numbers

All values below are PROPOSED constants in `AdaptiveWeaknessBalance`.

| Rule | Proposed value |
|---|---|
| Normal personalized workout | 100% |
| Maintain baseline | +0% |
| Small improvement | +3% |
| Meaningful improvement | +5% |
| Significant improvement | +10% |
| Verified PR | +15% |
| Weakness exploitation cap, including improvement | +15% |
| Class affinity | +5% |
| Hard combat cap | 120% |
| Standard hit damage | 1,000 |
| Cap hit damage | 1,200 |
| PR bonus cooldown | 7 days per exercise and metric |
| Provisional baseline | first 1–3 comparable sessions |
| Typical capacity | 28-day median |
| Trend | 90-day median |
| PR | lifetime best for that exercise and metric |
| Beginner / intermediate / veteran | 0–7 / 8–23 / 24+ comparable sessions for that activity |
| Noise margin | 5% beginner, 3% intermediate, 2% veteran, plus 3% for distance and pace |

A normal workout is always enough to win. PRs are optional. Missing data never blocks victory. Rest, deloads, and maintenance never remove progress. Velocity does not award a bonus for going faster. Critical damage stays small: a verified personal record is the maximum +15% weakness bonus, and class affinity can add up to +5%, for a hard cap of 120%.

## PROPOSED combat feedback hierarchy

Names are constants in `AdaptiveWeaknessBalance`. Only the highest qualifying improvement bonus applies per scoring event. The cap stays at 120%.

| Feedback | When it fires | Damage |
|---|---|---|
| HIT | Contributes, but no goal or baseline is met | 100% |
| CRITICAL HIT | Personalized goal or baseline met, or a small / meaningful improvement | 100%, or +3% / +5% |
| HEAVY CRITICAL | Significant improvement | +10% |
| BREAKTHROUGH | Verified personal record | +15% |
| CLASS RESONANCE | Class affinity, code name `ClassAffinity` | +5% |
| EXECUTION | Boss defeated | Presentation only |

Class affinity is labeled `ClassAffinity` in code. The display string is `CLASS RESONANCE` from `R.string.class_resonance`, because Resonance is already a cooperative-play term.

Velocity's PROPOSED combat effect is **Swift Strikes**, so it does not reuse the CRITICAL HIT phrase.

Weakness effects under the announcement:

| Weakness | Effect |
|---|---|
| Power | Armor Break |
| Endurance | Guard Break |
| Velocity | Swift Strikes |
| Precision | True Strike |
| Resilience | Unyielding |
| Discipline | Momentum |
| Evolution | Breakthrough |

Effects are drawn in Compose over the existing silhouette. Low-end devices keep them subtle. Reduced motion uses a static glyph or glow.

Combat feedback plays as its own overlay sequence above the card: one announcement, then EXECUTION, then the card returns to a clean defeated state. The recap shows the hit damage as a large number, with the applied bonus percentage under the tier name and beside that damage. Goal-met CRITICAL HIT shows +0%. Improvements show +3%, +5%, +10%, or +15% CRITICAL DAMAGE. Class affinity adds a separate +5% CLASS RESONANCE line and a TOTAL line. If the 120% cap trims a bonus, the overlay shows CAPPED AT 120%. The same lines are included in the accessibility label. 100% combat is 1,000. 120% combat is 1,200. One workout produces at most one feedback recap. Paused activity, missing metrics, and inferred metrics never create a CRITICAL HIT, HEAVY CRITICAL, or BREAKTHROUGH. The recap shows the metric, the goal, the actual value, and the percent over the goal when the goal is exceeded.

When hit damage exceeds remaining HP, EXECUTION shows the overkill amount. Higher overkill uses a stronger finisher treatment. Overkill never changes loot odds, XP, or physical requirements.

A BREAKTHROUGH moment darkens the background, flashes the silhouette white once, then shows PERSONAL RECORD, the exercise, before → after, BREAKTHROUGH, +15% CRITICAL DAMAGE, and RECORD MARK EARNED. Reduced motion skips the slow-down and flash. There is one flash and no strobing. Sound is a TODO hook only.

## PROPOSED personal-record rewards

These rewards do not change XP. Boss XP stays on hold for balancing.

- A per-boss **Record Mark**, earned the first time a player sets a verified PR during that boss's battle. Record Marks are lifetime collectibles. They never expire and are never required. They stay after rest, abandon, or victory.
- A lifetime count of PRs set in boss battles, shown in the recap.

PRs must beat lifetime history by the noise margin, compare like with like, and never come from inferred or missing data. Preferred PR metrics are reps, volume, distance, and duration. The app never prompts for max-effort or 1RM attempts, and never suggests reduced rest. Copy never says the player needs a PR. Optional flavor is limited to: "Beat your best to land a Personal Record Critical."

Each exercise and metric can earn at most one PR combat bonus inside the PROPOSED 7-day cooldown. A later verified PR in that window can still earn a Record Mark if the boss does not already have one, but it does not apply the +15% bonus again.

## Future hooks

Loot, items, titles, and cosmetics are out of scope for this draft. A later Record Mark unlock ladder could be:

| Lifetime Record Marks | Future hook |
|---|---|
| 1 | First Breakthrough |
| 5 | Profile frame |
| 10 | Weapon aura |
| 25 | Idle effect |
| 50 | Finishing animation |
| 100 | Ascended cosmetic |

These unlocks are future hooks only. This draft does not build cosmetics.

## Roster note

Grondur is a designed boss in Matt's broader catalog: Ogre, "The Bone Collector", weapon Bonecrusher, relic Ogre's Knuckle, art `Ogre.svg`. He is not a personal trial boss. The 20-trial roster and the mythological roster stay separate. An earlier forwarded example used Grondur as if he were a trial boss; that example is not used here.

## What current data can measure

Training Grounds and manual logs provide sets, reps, weight, distance, duration, and exercise identity.

They do not provide rounds, range of motion, technique scores, or assistance level. Session duration is never used to invent those metrics.

A basic workout with type and duration still receives full standard battle eligibility.

## Boss weaknesses

Each of the 20 trial bosses has two primary weaknesses, one secondary weakness, and an optional hidden weakness. These assignments are PROPOSED in `BossWeaknessCatalog`. No boss is bound to one exercise discipline. Grondur is not on this trial roster.

## Battle states

- Active and background workouts are eligible.
- A manually paused trial ignores activity whose timestamp falls inside a paused interval.
- Resume keeps prior credited progress.
- Abandon stops future contribution.
- Eligibility uses the workout's `performedAt` timestamp, not sync time.
