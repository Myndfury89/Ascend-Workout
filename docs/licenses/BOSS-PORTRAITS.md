# Trial boss portraits

Matt supplied the Stoneborne boss art pack used by PR #35. The pack contains 48
transparent grayscale SVGs. This change bundles only the 20 trial portraits
mapped by `portrait-map.json` (`trial_1`..`trial_20`). Mythological mappings,
loot, unused SVGs, and the gallery's hash-named JPEG reference images are not
included. Editable SVGs stay out of the APK.

| Trial | Boss | Source SVG | Bundled drawable |
|---|---|---|---|
| trial_1 | The Dormant | `svg/Zombie.svg` | `boss_zombie` |
| trial_2 | The Hollow King | `svg/Shadow-King.svg` | `boss_shadow_king` |
| trial_3 | The Chainbearer | `svg/Headless-Reaper.svg` | `boss_headless_reaper` |
| trial_4 | The Weight of Yesterday | `svg/Golem.svg` | `boss_golem` |
| trial_5 | Varkos | `svg/Gargoyle.svg` | `boss_gargoyle` |
| trial_6 | The Iron Maw | `svg/Mimic.svg` | `boss_mimic` |
| trial_7 | The Breathless | `svg/Banshee.svg` | `boss_banshee` |
| trial_8 | The Shattered Knight | `svg/Cursed-Knight.svg` | `boss_cursed_knight` |
| trial_9 | The Endless March | `svg/Giant-Centipede.svg` | `boss_giant_centipede` |
| trial_10 | Malgrath | `svg/Dark-Mage.svg` | `boss_dark_mage` |
| trial_11 | The Pale Executioner | `svg/Death-Incarnate.svg` | `boss_death_incarnate` |
| trial_12 | The Thousand Hands | `svg/Many-Handed-God.svg` | `boss_many_handed_god` |
| trial_13 | The Devourer | `svg/Slime-King.svg` | `boss_slime_king` |
| trial_14 | The False Sovereign | `svg/Lich-King.svg` | `boss_lich_king` |
| trial_15 | The Nameless One | `svg/Oculus.svg` | `boss_oculus` |
| trial_16 | The Cathedral of Flesh | `svg/Living-Colossus.svg` | `boss_living_colossus` |
| trial_17 | The Eclipsed Sun | `svg/Cosmic-Horror.svg` | `boss_cosmic_horror` |
| trial_18 | The Architect | `svg/God-of-Time.svg` | `boss_god_of_time` |
| trial_19 | The First Stoneborne | `svg/Celestial-Judge.svg` | `boss_celestial_judge` |
| trial_20 | The Unbound | `svg/Fallen-Angel.svg` | `boss_fallen_angel` |
| fallback | Missing or unapproved ID | — | `boss_fallback` |

The mapping is proposed and lives in `BossPortraitCatalog`. Each portrait is a
300 dp hero export rendered from the source SVG at 300 / 450 / 600 / 900 /
1200 px into `drawable-mdpi` through `drawable-xxxhdpi`. Lossless WebP was chosen
over PNG after a size comparison, and over Android VectorDrawables because AAPT
replaced long path strings with `STRING_TOO_LARGE` on 17 of the 20 trial
portraits. The original grayscale layers are preserved (`#121212` silhouette,
`#646464` rim, `#eee` / `#eeeeee` light). The UI draws them with
`painterResource` and no tint, in front of a warm ember backlight so the
near-black art reads on dark realm backgrounds.

The traced `#eeeeee` portraits carried a speckled near-white halo on the outer
contour. `tools/export_boss_portraits.py` rebuilds the density WebPs from the
source SVGs. It drops rim/light fragments on or just inside the outer contour,
and tiny specks in that outer zone, while keeping interior highlights such as
eyes, teeth, and the Thousand Hands mark. The source SVGs are not edited. Re-run:

```
python3 tools/export_boss_portraits.py --svg-dir /path/to/svg --res-dir app/src/main/res
```

**Source and license for these SVGs is not yet recorded by Matt.** Do not treat
this note as a license grant.
