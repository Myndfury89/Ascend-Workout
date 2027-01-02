#!/usr/bin/env bash
# Fails if a release merged manifest or release BuildConfig still exposes debug-only
# launchers, prototype activities, or a debuggable process. Run from the repo root
# after :app:processReleaseManifest and :app:generateReleaseBuildConfig.
set -euo pipefail

manifest="app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml"
build_config="app/build/generated/source/buildConfig/release/com/ascend/BuildConfig.java"

if [[ ! -f "$manifest" ]]; then
  echo "Release merged manifest missing: $manifest" >&2
  echo "Run ./gradlew :app:processReleaseManifest first." >&2
  exit 1
fi

if [[ ! -f "$build_config" ]]; then
  echo "Release BuildConfig missing: $build_config" >&2
  echo "Run ./gradlew :app:generateReleaseBuildConfig first." >&2
  exit 1
fi

fail=0

forbid() {
  local needle="$1"
  local file="$2"
  if grep -F -q -- "$needle" "$file"; then
    echo "Release safety check failed: '$needle' found in $file" >&2
    fail=1
  fi
}

debug_needles=(
  "com.ascend.prototype.AscendMotionPrototypeActivity"
  "com.ascend.prototype.StatusPrototypeActivity"
  "com.ascend.prototype.YourAscendedPrototypeActivity"
  "com.ascend.prototype.AscendedStatusFieldPrototypeActivity"
  "com.ascend.prototype.DailyResourcePrototypeActivity"
  "com.ascend.prototype.DungeonPrototypeActivity"
  "com.ascend.debug.YourAscendedDebugActivity"
  "com.ascend.debug.AwakeningOverrideActivity"
  "Ascend Motion Prototype"
  "Ascend Status Prototype"
  "Ascend Your Ascended"
  "Ascend Ascended Field"
  "Ascend Daily Resources"
  "Ascend Dungeon Prototype"
  "Ascend · Your Ascended (debug)"
  "Ascend · Awaken classes (debug)"
  "androidx.compose.ui.tooling.PreviewActivity"
  "androidx.activity.ComponentActivity"
)

for needle in "${debug_needles[@]}"; do
  forbid "$needle" "$manifest"
done

if grep -E -q 'android:debuggable="true"' "$manifest"; then
  echo "Release safety check failed: merged release manifest is debuggable." >&2
  fail=1
fi

launcher_count="$(grep -c 'android.intent.category.LAUNCHER' "$manifest" || true)"
if [[ "$launcher_count" != "1" ]]; then
  echo "Release safety check failed: expected exactly one LAUNCHER activity, found $launcher_count." >&2
  fail=1
fi

if ! grep -F -q 'android:name="com.ascend.MainActivity"' "$manifest"; then
  echo "Release safety check failed: com.ascend.MainActivity is missing from the release manifest." >&2
  fail=1
fi

if ! grep -E -q 'public static final boolean DEBUG = false;' "$build_config"; then
  echo "Release safety check failed: release BuildConfig.DEBUG is not false." >&2
  fail=1
fi

if ! grep -E -q 'public static final String BUILD_TYPE = "release";' "$build_config"; then
  echo "Release safety check failed: release BuildConfig.BUILD_TYPE is not release." >&2
  fail=1
fi

if [[ "$fail" -ne 0 ]]; then
  exit 1
fi

echo "Release safety check passed: debug launchers and prototype activities are absent from release."
