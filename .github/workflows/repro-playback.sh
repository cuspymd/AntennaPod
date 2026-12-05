#!/bin/bash

mkdir -p repro-out
results=""
for i in 1 2 3; do
    adb logcat -c
    ./gradlew connectedPlayDebugAndroidTest -PtestBuildType=debug \
        -Pandroid.testInstrumentationRunnerArguments.class=de.test.antennapod.playback.PlaybackStartTest
    rc=$?
    adb logcat -d > "repro-out/logcat-$i.txt"
    cp -r app/build/reports/androidTests "repro-out/report-$i" 2>/dev/null
    if [ $rc -eq 0 ]; then
        results="$results run$i=PASS"
    else
        results="$results run$i=FAIL"
    fi
    echo "=== REPRO lines run $i ==="
    grep -E "REPRO|Media3PlaybackService|ForegroundService|MediaSessionService|FATAL" "repro-out/logcat-$i.txt"
done
echo "RESULTS:$results"
echo "RESULTS:$results" > repro-out/results.txt
exit 0
