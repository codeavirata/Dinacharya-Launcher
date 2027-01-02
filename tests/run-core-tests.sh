#!/bin/bash
# Compiles the app's pure-Java core (the parts that use no Android classes: schedule engine, alarm timeline, reports,
# backup, home-screen rules, pause challenges, locked groups, snooze cost) and runs the tests. Needs only a JDK (17 or newer).
# Usage: ./tests/run-core-tests.sh
set -e
cd "$(dirname "$0")"
SRC=../app/src/main/java/app/dinacharya/wallpaper
OUT="$(mktemp -d)"
CORE="FluidRules TelemetryRules Routine DayPath TypeStats Tokens DeviceAuth CloudDrive BackupArchive BackupPolicy CloudBackup SlotOps SwipeTracker TabSwipe DragReorder \
Overrides Plan AlarmState AlarmPlanner Ev UsageDetail DayReport ReportAssembler Analyzer WeekStats ReportsStats WaveMath Suggestions HistoryStore \
Http MiniJson SubColors Allotment SlotGaps SlotPlay Todos PosterExtras WakeQuotes PauseChallenge SnoozeCost LauncherConfig AppKey AppEntry AppSearch FocusRules LockRules Limits DayPass PassLedger FirstRun PassReset HomeWatch GuardRules FrontTracker AlarmSurface FeaturePlan GuardLoop AdLayers Translator Tr DayOff LibraryMode LivePlan EarlyFinish ShakeCounter LockMode SlotUse SlotReport OneOpen SlotTodo VideoProgress GoalSlots PlanTable AlarmWatch WallpaperWatch QuietRules NoResponse StaleTimers SlotAdjust FinishChoices MissedSlots ReplaceFromNow NoticeButtons RatePrompt InviteClient DeviceKey InviteDays InviteActive InviteCheck RoutineTemplates RoutineShare DayCardLayout RoutineLock RoutineDiff FirstDay ReferrerCode SleepReport DaySky WalkSteps GestureMotion GuidePlace FluidDefaultRules SunRules FocusMode MonkPlan CandleWax TrustedClock Sntp UpdateRules AppMode CalmCatalog CalmInk CalmClock ZenRules ZenNoise Looks SunTimes SkyNow SkyTones LiveTimer CircleClient CircleRules StudyData"
FILES=""
for f in $CORE; do FILES="$FILES $SRC/$f.java"; done
javac -encoding UTF-8 -nowarn -d "$OUT" $FILES
javac -encoding UTF-8 -nowarn -cp "$OUT" -d "$OUT" app/dinacharya/wallpaper/*.java
FAILED=0
for t in TranslatorTest FluidRulesTest LangFilesTest LauncherTest PassLedgerTest PassResetTest GuardTest AdLayersTest AlarmPlanTest CloudTest GestureTest PlanTest ReportTest SlotOpsTest TypeStatsTest WeekTest TempRoutineTest AlertModeTest TodoGoalTest LockTypeTest TodoRepeatTest LiveDayTest WakeLockTest LockModeTest SlotUseTest SlotReportTest HabitsTest SlotGoalTest PlanScreenTest AlarmWatchTest AlarmChainTest EarlySkipTest AnySlotTest StrictCapTest WakeLineTest WaitChoicesTest QuietRulesTest NoResponseTest StaleTimerTest SlotCascadeTest ChangePlanTest SlotRedesignTest MissedSlotsTest AlarmSurfaceTest FeaturePlanTest ReplaceFromNowTest SwapFromNowTest BreakEndTest NoticeButtonsTest CardAtOnceTest ChangedSlotCardTest PartsTest RateTest InviteTest DeviceKeyTest ShareTest RoutineLockTest RoutineDiffTest FirstDayTest ReferrerCodeTest SleepReportTest DaySkyTest BareRoutineTest VocabularyTest WalkStepsTest NewTemplatesTest EmptyDayTest DayPathTest SettingsSafetyTest SleepRunTest RestoreLockTest BackupStyleTest DefaultLookTest ProCheckTest TelemetryRulesTest GestureMotionTest GuidePlaceTest FluidDefaultTest SunRulesTest PaintAlphaTest ReportsStatsTest WaveMathTest ZenTest MonkPlanTest TrustedClockTest MonkCapTest CandleWaxTest ZenPaintTest AlarmFutureTest UpdateRulesTest AppModeTest HomeNamesTest CalmCatalogTest CalmInkTest LooksTest SkyTest CircleTest CircleRulesTest StudyDataTest EveryLockTest; do
  echo "== $t"
  R="$(java -Dfile.encoding=UTF-8 -cp "$OUT" app.dinacharya.wallpaper.$t 2>&1 || true)"
  echo "$R" | grep -E "FAIL|ALL PASS|Exception in" || true
  # a test counts only when it says that everything passed, and nothing in it failed
  if ! echo "$R" | grep -q "ALL PASS" || echo "$R" | grep -qE "^FAIL|FAILS|Exception in"; then FAILED=1; fi
done
# Screen code with a test of its own: moving a view between pages (against small stand-ins for Android's views in tests/stubs)
VOUT="$(mktemp -d)"
javac -encoding UTF-8 -nowarn -d "$VOUT" $(find stubs -name '*.java') $SRC/Reparent.java views/app/dinacharya/wallpaper/ReparentTest.java
echo "== ReparentTest"
if ! java -cp "$VOUT" app.dinacharya.wallpaper.ReparentTest | grep -E "FAIL|ALL PASS|FAILS|Exception"; then FAILED=1; fi
rm -rf "$OUT" "$VOUT"
exit $FAILED
