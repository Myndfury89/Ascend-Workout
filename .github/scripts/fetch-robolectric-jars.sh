#!/usr/bin/env bash
# Downloads the Android jars Robolectric needs into the local Maven repository, so the
# tests never download them. One failed download inside the tests fails hundreds of them.
#
# When Robolectric is upgraded, update ROBOLECTRIC_VERSION and the jar list below.
# The names come from ~/.m2/repository/org/robolectric/android-all-instrumented after a local
# test run, and each checksum from the matching .jar.sha512 file there.
set -euo pipefail

ROBOLECTRIC_VERSION="4.14.1"
JARS=(
  "14-robolectric-10818077-i7 7cdc0b1306e7865f1acd25a363073149654caee5b8e278c5ae37ff4724185724eff39f0b0111800b521e640bb28698d9d2e655134a801569a0f07470e7b5f455"
  "15-robolectric-12650502-i7 87bdd0341838f5f630e1ff412ab29cb2f06e0f8cb7751f14679d11b4ee6084873001f8f6a8581ae6e139fa7c9a654b632412827430f984ebecc3c2588674f7e7"
)
ARTIFACT="android-all-instrumented"
BASE_URL="https://repo1.maven.org/maven2/org/robolectric/$ARTIFACT"
DEST="$HOME/.m2/repository/org/robolectric/$ARTIFACT"

if ! grep -q "^robolectric = \"$ROBOLECTRIC_VERSION\"" gradle/libs.versions.toml; then
  echo "::warning file=.github/scripts/fetch-robolectric-jars.sh::Robolectric is no longer $ROBOLECTRIC_VERSION. Update this script, or tests may download jars themselves again."
fi

for entry in "${JARS[@]}"; do
  read -r version sha512 <<<"$entry"
  jar="$DEST/$version/$ARTIFACT-$version.jar"
  if [[ -f "$jar" ]] && echo "$sha512  $jar" | sha512sum --check --status; then
    echo "$version: already present"
    continue
  fi
  mkdir -p "$(dirname "$jar")"
  # Waits 1, 2, 4 ... seconds between attempts, or as long as the server asks.
  curl --fail --silent --show-error --location --retry 8 --retry-all-errors --connect-timeout 20 \
    --output "$jar.part" "$BASE_URL/$version/$ARTIFACT-$version.jar"
  echo "$sha512  $jar.part" | sha512sum --check --quiet
  mv "$jar.part" "$jar"
  echo "$version: downloaded and verified"
done
