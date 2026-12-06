#!/bin/sh
# Publishes a GitHub release with the signed APK and icon.png (both are always attached).
# Commit and push first; the release is tagged on the current commit.
#   sh scripts/release.sh               → uses versionCode from app/build.gradle.kts
#   sh scripts/release.sh 2026120602    → sets versionCode first (commit that change before)
set -e
cd "$(dirname "$0")/.."
REPO=rolfwalker71-commits/AndroidCalWidget

sh scripts/build-apk.sh "$@"
NAME=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
CODE=$(sed -n 's/.*versionCode = \([0-9]*\).*/\1/p' app/build.gradle.kts)
APK="apk/CalWidget-$NAME-$CODE.apk"
# icon.png is the launcher icon; it is a release asset only, not part of the repository.
cp scripts/icon-source.png apk/icon.png

[ -z "$(git status --porcelain)" ] || { echo "Es gibt nicht committete Änderungen."; exit 1; }
git fetch -q origin main
HEAD=$(git rev-parse HEAD)
[ "$HEAD" = "$(git rev-parse origin/main)" ] || { echo "Zuerst pushen: HEAD ist nicht origin/main."; exit 1; }

gh release create "v$NAME-$CODE" "$APK" apk/icon.png -R "$REPO" --target "$HEAD" \
  --title "CalWidget $NAME ($CODE)" --notes "Android-App $NAME, Build $CODE." --latest
