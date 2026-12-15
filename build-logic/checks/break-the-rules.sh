#!/bin/bash
# Breaks every rule of docs/IMPLEMENTATION.md, part 2, one at a time, and checks that the build stops. Leaves the files as they were.
set -uo pipefail
cd "$(dirname "$0")/../.." && [ -f settings.gradle.kts ] || exit 2
missed=0; keep=$(mktemp)
try() { # name file sed-expression task
  cp "$2" "$keep"; python3 - "$2" "$3" <<'P'
import sys
p,add=sys.argv[1:];s=open(p).read();open(p,'w').write(s+"\n"+add+"\n")
P
  out=$(./gradlew -q $4 2>&1) && ok=1 || ok=0; cp "$keep" "$2"
  why=$(grep -m1 -E 'must not depend|^    ? ?- ' <<<"$out" | cut -c1-200)
  # Stopping for any other reason proves nothing, so the rule's own words must be there.
  if [ $ok = 1 ] || [ -z "$why" ]; then echo "NOT STOPPED  $1"; missed=1; else printf 'stopped      %s\n             %s\n' "$1" "$why"; fi; }
dep() { echo "dependencies { \"$1\"(project(\"$2\")) }"; }
S=feature/settings/impl/build.gradle.kts; A=feature/settings/api/build.gradle.kts; U=common/ui/build.gradle.kts
try "impl -> another impl" $S "$(dep implementation :feature:appearance:impl)" ":feature:settings:impl:help"
try "common -> feature api" $U "$(dep implementation :feature:settings:api)" ":common:ui:help"
try "api -> common:ui" $A "$(dep api :common:ui)" ":feature:settings:api:help"
try "api -> Room" $A 'dependencies { "implementation"(libs.androidx.room.runtime) }' ":feature:settings:api:compileKotlin"
try "test helpers in the app" $S "$(dep implementation :common:testing)" ":feature:settings:impl:help"
try "anything -> the old app" $S "$(dep implementation :legacy)" ":feature:settings:impl:help"
D=feature/settings/impl/src/main/kotlin/com/nmp90/mysimplediary/settings/impl
E=$D/domain/SettingsList.kt; cp $E "$keep.2"; python3 -c "import sys;p=sys.argv[1];s=open(p).read();open(p,'w').write(s.replace('import dev.zacsweers.metro.Inject','import android.content.Context\nimport dev.zacsweers.metro.Inject'))" $E
try "Android in domain" $E '' ":feature:settings:impl:checkSources"; cp "$keep.2" $E
try "a text in a screen" $D/ui/SettingsScreen.kt '@Composable private fun T() = Text("Hello")' ":feature:settings:impl:checkSources"
try "a color in a screen" $D/ui/SettingsScreen.kt 'private val c = Color(0xFF112233)' ":feature:settings:impl:checkSources"
try "a screen without tests" $D/ui/SettingsScreen.kt '@Composable internal fun LostScreen() {}' ":feature:settings:impl:checkSources"
try "an address without a screen" feature/settings/api/src/main/kotlin/com/nmp90/mysimplediary/settings/api/ui/SettingsKey.kt '@Serializable public data object LostKey : NavKey' ":app:checkScreens"
exit $missed
