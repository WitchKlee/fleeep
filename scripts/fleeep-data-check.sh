#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
: "${JAVA_HOME:?Existing JDK 17}"
: "${KOTLIN_CACHE:?Existing Gradle modules-2/files-2.1 containing Kotlin 2.3.21}"
: "${ANDROID_SDK_ROOT:?Existing Android SDK with platform 36}"
: "${FLEEEP_TEST_JSON_JAR:?Official org.json:json:20250517 JAR, host-only}"
printf '%s  %s\n' 3ea61b2a06e31edf1c91134fe9106b0ebb16628be169f3db75bc7a2b06b45796 "$FLEEEP_TEST_JSON_JAR" | sha256sum --check --strict
grep -Fxq AndroidVersion.ApiLevel=36 "$ANDROID_SDK_ROOT/platforms/android-36/source.properties"
OUT="$(mktemp -d)"
trap 'rm -rf -- "$OUT"' EXIT
RUN=(env -i "HOME=$OUT" "PATH=/usr/bin:/bin" "LANG=C.UTF-8" "TMPDIR=$OUT")
jar() {
    local matches=("$KOTLIN_CACHE/$1/$2/$3/"*/"$2-$3.jar")
    test "${#matches[@]}" -eq 1 && test -f "${matches[0]}"
    printf '%s' "${matches[0]}"
}
one_aar() {
    local matches=("$KOTLIN_CACHE/$1/$2/$3/"*/*.aar)
    test "${#matches[@]}" -eq 1 && test -f "${matches[0]}"
    unzip -p "${matches[0]}" classes.jar
}
STD="$(jar org.jetbrains.kotlin kotlin-stdlib 2.3.21)"
K2="$(jar org.jetbrains.kotlin kotlin-compiler-embeddable 2.3.21):$STD"
K2+=":$(jar org.jetbrains.kotlin kotlin-script-runtime 2.3.21):$(jar org.jetbrains.kotlin kotlin-daemon-embeddable 2.3.21)"
K2+=":$(jar org.jetbrains.kotlin kotlin-reflect 1.6.10):$(jar org.jetbrains.kotlinx kotlinx-coroutines-core-jvm 1.8.0):$(jar org.jetbrains annotations 13.0)"
JAVA="$JAVA_HOME/bin/java"
COMP=("$JAVA" -XX:-UsePerfData -cp "$K2" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17)
DATA=app/src/main/java/app/fleeep/android/data
MODELS=app/src/main/java/app/fleeep/android/model/Models.kt

"${RUN[@]}" python3 scripts/fleeep-sqlite-integrity.py
host_sources=("$MODELS" "$DATA/PrivateMediaFiles.kt" "$DATA/BackupCodec.kt"
    app/src/test/java/app/fleeep/android/data/BackupDataHostTest.kt)
"${RUN[@]}" "${COMP[@]}" -classpath "$STD:$FLEEEP_TEST_JSON_JAR" -d "$OUT/jvm" "${host_sources[@]}"
"${RUN[@]}" "$JAVA" -XX:-UsePerfData -Xmx256m "-Djava.io.tmpdir=$OUT" -cp "$OUT/jvm:$STD:$FLEEEP_TEST_JSON_JAR" app.fleeep.android.data.BackupDataHostTestKt

one_aar androidx.core core 1.15.0 > "$OUT/androidx-core.jar"
one_aar androidx.compose.ui ui-graphics-android 1.9.4 > "$OUT/compose-graphics.jar"
ANDROID="$ANDROID_SDK_ROOT/platforms/android-36/android.jar:$STD:$OUT/androidx-core.jar:$OUT/compose-graphics.jar"
ANDROID+=":$(jar org.jetbrains.kotlinx kotlinx-coroutines-core-jvm 1.10.2)"
android_sources=("$MODELS" "$DATA/"*.kt app/src/main/java/app/fleeep/android/util/ColorUtils.kt)
"${RUN[@]}" "${COMP[@]}" -classpath "$ANDROID" -d "$OUT/android" "${android_sources[@]}"
echo 'Fleeep data SDK36: Android data sources compiled; no device/SAF/SQLiteOpenHelper execution'
