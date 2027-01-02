# Privacy policy: evidence and owner checklist

Supports `PRIVACY.md` (G1). Recheck this table whenever a listed file changes.

| Policy statement | Where it is true in the code |
|---|---|
| No Community connection in the beta | `COMMUNITY_ENABLED` defaults to `false` for every build type in `app/build.gradle.kts`; `CommunityAccess.shouldCreateBackendClient` returns false when it is off, even if Supabase keys are present |
| Internet is the only permission requested by the app's own manifest | `app/src/main/AndroidManifest.xml` |
| No Health Connect reads | No Health Connect dependency or permission; its onboarding suggestion flag defaults to `false` |
| No analytics, ads or crash reporting | No such dependency in `app/build.gradle.kts` or `gradle/libs.versions.toml` |
| Excluded from backup and transfer | `allowBackup="false"` and `res/xml/data_extraction_rules.xml` |
| Only an age category is saved | `AgeSafetyPolicy.categoryFor`; `ageSafetyCategory` in `UserProfileEntity` and `InitialAssessmentEntity` |
| Under 13 cannot continue | `AgeSafetyPolicy.canOnboard` |
| Stored information | Entities in `core/database/entity`, plus the `motion_preferences` and `realm_preferences` DataStores |

"Favorite exercises" becomes true when #40 merges.

## Needed from the owner before publishing

- [ ] Legal name, contact email and effective date
- [ ] How long tester feedback is kept
- [ ] Legal review, including the minimum age of 13
- [ ] Public hosting URL
- [ ] Play Console Data safety answers that match this policy
- [ ] Recheck the **merged release manifest** for permissions added by libraries

## The policy must change before

- a build ships with `COMMUNITY_ENABLED=true` (account email, profile, friends, shared cards, a named processor, account deletion)
- a build reads Health Connect
- an analytics or crash reporting tool is added
