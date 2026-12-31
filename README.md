# Dinacharya Minimalist Launcher, a minimal home screen for your daily routine

A home-screen app (a launcher) with **no apps on it**: just your day. Alarms, goals, daily reports
and a Google Drive backup come with it.

- **Home screen (launcher):** no icons and no app list. The whole screen is your day: the time on the
  left, today's date on the right, phone use today and every slot of the day with the current one
  highlighted, in four colour themes (light and night). It is shown by the **Dinacharya Minimalist Launcher live wallpaper**,
  which comes with the launcher: Dinacharya asks Android to put it in place and you confirm once (Android
  never lets an app do that silently). Being the real wallpaper, it also shows on the lock screen and in the
  recent-apps screen. A small one-line "© 2026 | Developed by Code Avirata" credit sits at the bottom (it can be hidden). Tap
  your day to open the dashboard, swipe up for every app (a plain list with search and an A to Z strip, over a
  blurred view of your day; Dinacharya is in it too and opens the dashboard), swipe down for notifications, left for the camera
  and right for the phone (both can be any app), press and hold for settings. Apps that pull you away can wait a
  few seconds before they open, or (Pro) ask a quick sum, a sentence, slow breaths or why you are opening them;
  you can always open them anyway. **Locked groups** keep a set of apps shut for hours you choose. The first time the
  app opens, a **welcome**, a **setup** that first asks which features you want (and asks the phone for a permission only when a
  feature you chose needs it) and a **tour** lead into the dashboard (the setup and the tour can be replayed from Settings).
- **Routines for each day:** a weekday routine, a weekend routine, an exam-day routine… each used
  on the days you pick, and a **routine for one day** (today, tomorrow or any date). Alarms, the home screen and
  reports follow the right one every day.
- **Editing:** drag to reorder, swipe to delete or add, notes and activity types (Study, Revision…)
  per slot, and Undo. The day always keeps its length.
- **Alarms:** an alarm at the start of each slot; at bedtime it asks when you go to sleep. A test
  alarm and a phone checklist show whether alarms will really ring on your phone.
- **Goals and insights:** daily goals per type (e.g. Study 6 h) with streaks, a score for each day,
  phone use by hour and app, and suggestions. Any day can be saved as a PDF.
- **Google sign-in and backup:** like WhatsApp: sign in with your Google account, back up daily,
  weekly or monthly to a private space in your Drive, and restore on a new phone.
- **Free, with an optional Pro:** the app is free with a small ad on Home and Insights. Free keeps the useful
  core: the home screen, alarms, a to-do list for every slot, **today's report** (with a PDF), one pause rule for one app and one lock on one app.
  **Dinacharya Pro**, Rs 49 a month or Rs 499 once for life (both set in Play Console), removes the ads and unlocks **goals** (a goal for a slot of your
  routine, with its own to-dos), every saved day, the weekly view and the deeper analysis, any number of pauses and locks, locked groups, strict locks,
  extra routines and colour themes. Anyone can open one feature for a day, free, by watching **two short videos** (three times a week); study groups come only with Pro.
  The **Free and Pro** screen (the last page of the tour, and a button on the Pro screen) shows the two side by side. See "Dinacharya Pro and ads" and "Earn from the app".

The **dashboard** has five tabs at the bottom: **Home** (now and next, today's goals, a preview of the home screen),
**Routine**, **Insights**, **Backup** and **Settings** (Dinacharya Pro, home screen, home screen look, alarms,
permissions, help, about). Tap a tab, or swipe left or right on the page to move to the next or the previous tab (the pages follow your finger and slide back if you let go early; a slider, a switch or a card you swipe to delete keeps its own swipe). You open it from the home screen (tap your day, or pick the dashboard for a swipe in the home settings)
(Dinacharya is also in the list of all apps: opening it there shows the dashboard). The app's one icon opens a welcome the first time and the dashboard after that. The home screen itself has no icon (it is what Android shows when you press Home) and is kept out of the list of recent apps, so Dinacharya shows there once.

## Get the APK

Pick one way. Each gives you `app-debug.apk`, which you can install on your phone.

### A. Build it online with GitHub (nothing to install)

1. Create a free GitHub account and a new empty repository.
2. Upload every file and folder from this project, including the hidden `.github` folder.
   If the upload skips `.github`, open **Add file > Create new file**, type
   `.github/workflows/build-apk.yml` as the name, and paste in the contents of that file.
3. Open the **Actions** tab, choose **Build APK**, then **Run workflow**.
4. When it turns green, open the run and download **Dinacharya-Launcher-apk** at the bottom.
   Unzip it to get `app-debug.apk`.

### B. Build it in Android Studio (on a PC or Mac)

1. Open this folder in Android Studio and wait for Gradle to finish syncing.
2. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
3. The file is at `app/build/outputs/apk/debug/app-debug.apk`.

### C. Command line

With JDK 17 and the Android SDK installed (`ANDROID_HOME` set), run `./gradlew assembleDebug`.

## Install on the phone

1. Copy `app-debug.apk` to the phone and tap it.
2. If asked, allow installing from this source ("Install unknown apps").
3. **Updating from version 1:** uninstall the old Dinacharya first. Version 2 is signed with a
   new, fixed key (needed for Google sign-in), and Android will not install it over an app signed
   with a different key.

## Use it

1. Open **Dinacharya**. The first time, a **welcome** screen ("Get started") leads into a **setup** that starts by asking what you want
   Dinacharya to do, so nothing is asked for that you did not choose. Five **features** are offered, each with a small animated
   picture of what it does (still pictures when the phone has animations turned off): **Day alarms**, **Phone use and app limits**,
   **Pause and lock apps**, **Home screen and wallpaper** and **Quiet phone**. Under each one it lists, in plain words, what the
   phone will be asked to allow. You tick the ones you want and tap **Set up N features**; the setup then goes through only what
   those need, one page each, with a picture of what the step is for, why it is needed and what happens without it, and checks
   it as you go (`FeaturePlan` says which things a feature needs and in what order; `Features` holds the words). The things are:
   **notifications**, **exact alarms**, the **lock-screen alarm**, **battery** use without limits, your phone maker's own
   background lists, **usage access**, **display over other apps** (for locks that hold in front of other apps), **Do Not
   Disturb** access, your **home app** and the **wallpaper**. Each page opens the right Android screen and ticks itself when it
   is done; any page can be skipped with **Not now**. A feature you chose and did not finish stays on the dashboard's Home tab
   ("N features still to finish") and in **Settings > Features**, where you can also add more features at any time. Android makes
   you confirm each of these yourself on its own screen: an app cannot switch them on silently. Then a **tour** walks through
   the app, and it ends in the dashboard with a "You're all set" message (a button to go to your home screen, or to
   make Dinacharya your home app if that is still to do). Until the wallpaper is in place the launcher paints the same day itself, so the home screen is never
   empty, but your recent-apps screen and lock screen keep showing the old wallpaper. People who set the app up before this
   setup existed keep what they have: only alarms count as chosen for them, if alarms are on. **If the setup is cut short** (Android
   opens the home screen when its home app page closes, or the phone is switched off) the app picks it up again with the features
   already chosen and goes on from the next thing still to allow (`FirstRun.SETUP`, the `setup_begun` note), instead of showing the
   welcome again. Any one feature can be used on its own: nothing else is asked for. Pause and lock apps also asks for the home app,
   because an ordinary pause or lock holds when an app is opened from Dinacharya's home screen (a strict one holds everywhere).
2. Tap your day to open the dashboard. On **Routine**, pick
   **Wake-up time** or **First task time**, set the time, and edit the slots
   (a new person sees **Exam Specific** first: UPSC, SSC / Banking, Board exams, JEE / NEET as tiles with the shape of each day. The round buttons at the top of the tab are **Templates** (all the ready-made days, thirteen in two groups, and the sample day) and **Share** (send your routine, share your day as a picture, paste a routine a friend shared or one made in the web planner)).
3. Optional: turn on alarms (**Settings > Alarms**), set goals (**Insights**) and sign in to back
   up (**Backup**).
4. Optional: **Settings > General > Guided walkthrough** shows the app on your own screens in fourteen steps, with a finger that shows each gesture (see "The guided walkthrough").

### The guided walkthrough

**Settings > General > Guided walkthrough** (next to **Take the tour**: the tour is pictures, the walkthrough is your real screens; the first run's "You're all set" message also has **Show me around**). It is drawn over the real screen in three layers:

1. **The spotlight.** The screen is dimmed 65% black (`#A6000000`) and a rounded hole (8dp of room, 18dp corners) is cleared out round the place the step is about, with a 2dp ring in teal (`#2DD4BF` on night, `#0F766E` by day) and a soft halo outside it. The hole glides from one place to the next.
2. **The finger** (`GestureCoachView`, the numbers are in `GestureMotion`). A 42dp white-outlined pointing hand with a soft dark shadow shows how the place is used, in a 1.8 second loop with a 0.4 second rest: a **tap** (the finger dips 4dp and two teal rings spread to 28dp and fade), a **swipe right** (it touches on the left and glides 64dp along a dotted, curved trail that ends in an arrow), a **drag up and down** (it holds on the place with a pulsing ring and slides 28dp each way between faint arrows) and a **press and drag** (it presses for 400 ms while a ring fills round its tip, lifts a little and moves along). With animations switched off in the phone's settings the loop is not played: one frame from the middle of the motion is held instead.
3. **The card.** A frosted glass card (`#E6141E24` with a 1dp `#26FFFFFF` edge by night, `#F5FFFFFF` with `#E5E7EB` by day; 20dp corners) goes above or below the lit place, whichever has more room, with an 8dp caret aimed at it (beside it, narrower, for the tall A to Z strip). It has the step's number (**STEP 3 OF 14**), a title, a few words and **Skip**, **Back** (from the second step) and **Next →** (**Done** on the last).

Tapping the lit place goes on, as does **Next**. The screen under it cannot be touched while it is up, so nothing is changed by accident; the phone's Back closes it. The fourteen steps:

1. **Home tab: Your day, right now.** The Now card (tap).
2. **Home tab: Change today only.** The Change plan chip (tap).
3. **Routine: One time sets the day.** The wake-up time (tap).
4. **Routine: A routine for each kind of day.** New routine (tap).
5. **Routine: Swipe right to add a slot.** The first slot (swipe right; swipe left deletes it).
6. **Routine: Hold and drag to reorder.** The grip of the first slot (press and drag).
7. **Routine: Alarms that ask.** The alarm switch of the first slot (tap).
8. **Insights: See how the day went.** The score, time by type, goals (tap).
9. **Backup: Keep it safe.** Google Drive backup (tap).
10. **Settings: Make it your home screen.** The home app (tap).
11. **Settings: Replay it any time.** This row (tap). Next the walkthrough goes to the home screen.
12. **Home screen: Swipe right on your slot.** The slot going on (swipe right) opens its quick card.
13. **All apps: Slide along the A to Z wave.** The wave strip (drag up and down).
14. **All apps: Search at your thumb.** The search bar (tap). **Done** closes the list again.

The first eleven are on the dashboard and the last three on the home screen (`LauncherActivity`), and the two hand the walkthrough over to each other, so **Back** from step 12 returns to step 11. A step whose place is not on the screen that day (the slot going on, at a moment with no slot) is shown without the spotlight and finger, so the walkthrough never gets stuck. It changes nothing, saves nothing (only that it was finished) and needs no permission. In the code: `WalkSteps` (the steps and the way through them), `GestureMotion` and `GuidePlace` (the finger's timing and the card's place; no Android classes; `WalkStepsTest`, `GestureMotionTest`, `GuidePlaceTest`), `GuideOverlay` (the three layers) and `GestureCoachView` (the finger), and `MainActivity.mark` (each screen says where its places are).

## Simple style and calm wallpapers

The first screen after the welcome is **Choose your style**, with nothing chosen for you:

- **Simple**: a calm wallpaper and a quiet home screen. No schedule, no alarms, no slot notices, no day reports. The dashboard shows **Home**, **Backup** and **Settings**; the Routine and Insights tabs are not there.
- **Routine**: the app as it always was (the setup, the slots, the alarms that ask, the reports). Every alarm still starts **off**: nothing rings until you switch it on.

People who already use the app are not asked: with no choice saved the app stays in Routine and nothing about their alarms changes (`AppMode`, pref `app_mode`; unset means Routine).

- **Switching** is **Settings > Style** (the first row). Nothing is deleted when you switch: the routine, the alarms' settings and the reports are set aside and come back as they were. Switching to Simple is refused while a strict slot (Disciple mode) or Monk mode is on, and the toast says so; it works when that ends.
- **What Simple turns off** (`Modes.schedules`): `SlotNow.read` returns an empty reading (so no slot locks or quiet rules), `AlarmScheduler` cancels its alarm and arms nothing, `AlarmReceiver` ignores a real alarm, and the day closing and the missed-day note do nothing. `SlotNow.readRaw` still gives the true reading, for the switch check.
- **The wallpaper.** Six wallpapers are drawn by the app (Soft dawn, Still lake, Warm dunes, Misty hills, Quiet sage, Still night) and work with no connection. The live wallpaper, the preview and the home screen's own backdrop all use the same painter (`CalmPainter`): the picture, the time and the date, in a light or dark ink to suit the picture. The time follows the phone's 12 or 24 hour setting.
- **Extra pictures from the website.** The wallpaper screen (`CalmGalleryActivity`) asks the Worker's static site for `/calm/manifest.tsv` and downloads a picture only when it is tapped. Every fetch (`CalmSync`) is pinned: https, the `calm/` folder of the invite server only, no redirects, a size cap of 3,000,000 bytes, a SHA-256 that must match the list, and a check that the picture decodes. A bad file is dropped and the old wallpaper stays. Nothing is sent but the request itself.
- **Adding a wallpaper.** Put a 1080x2400 JPEG in `server/public/calm/`, add a line to `tools/calm/list.tsv` (id, name, file, `light` or `dark` ink), run `python3 tools/calm/manifest.py` (it writes `manifest.tsv` with the sizes and hashes), run `bash tests/run-core-tests.sh` (`CalmCatalogTest` checks every picture against the list), then run the **Deploy invite server** workflow on `main`. The pictures here were made by `tools/calm/make_wallpapers.py` and can be replaced by any picture you like.
- **First run in Simple.** After the style, the wallpaper screen opens in setup mode; **Use this wallpaper** saves it, marks the setup and the tour as done, and opens the dashboard with the home-app page of the setup on top, so the phone is asked to make Dinacharya the home app and nothing else.
- **Tests.** `AppModeTest` (tabs, landing tab, swipe skipping) and `CalmCatalogTest` (the list's rules, picking, colours, the clock, and the real site files). The screens and the live wallpaper need a phone and are not covered by the core tests.

## A calmer layout: parts that open and close

To keep each screen short, details sit behind a header that opens and closes. A header is at least 48 dp tall, shows a short line of
what is inside while it is closed ("3 slots · 4 h", "2 apps have a pause", "Still to allow: Notifications"), has an arrow that turns,
and is read out by a screen reader as "expanded" or "collapsed". The app remembers what you left open, screen by screen.

- **Home:** the home-screen preview is closed to begin with. The Now card keeps the break and to-do buttons, and **Your to-do list** opens under it.
- **Routine:** a slot card shows one line (type · length · alarm); the arrow opens its type, kind, length buttons, alarm and ⋮ menu.
  **Time by type**, **How to edit slots** and **Activity types** are closed to begin with.
- **Insights:** a goal row shows its name and streak, and opens to its plan, its apps and its buttons. **Slots so far**, **Phone use today**,
  **Time by type today**, **All your goals** and **Habits** are closed to begin with, each with a one-line summary. **Habits** (Pro) is a short list of cards
  (one thing noticed on each, with a colour stripe, a title and a badge: **Good**, **Watch** or **Set up**); a card opens to **What I noticed** and
  **Try this**, and opening one closes the one that was open.
- **Backup:** **Settings**, **Restore**, **Other ways to sign in** and the long note about the backup are closed to begin with.
- **Settings:** in **Home screen**, **Strong lock**, **Hidden apps**, **Swipes** and **Look** each
  show a summary and open on tap, with the long explanations under **How it works**. **Focus and locks** is an overview of four tiles (**App pauses**, **Locked groups**, **Library and Quiet mode**, **Phone use in slots**), each with its state at a glance (for example "None set", "0 groups", "Off"), then **Today** and **Add a locked group**; a tile opens its section on a page of its own and Back returns to the overview. A line in Settings opens its section directly, and Back leaves the page. Alarms has **Slots without a sound**,
  **Wake-up alarm** and **Is the phone ready?**; Help has one fold-out per topic.
- At an alarm, the choices open under their button, one at a time.

Nothing was removed: every setting is where it was, one tap further.

## The home screen

**Making it your home screen.** Tap **Make this your home app** (on the home screen, on the
dashboard's Home tab, or in the tour). Android shows its own question; say yes. On older phones it opens
the **Home app** setting instead, where you pick Dinacharya. To go back to your old launcher at any
time: **Settings > Home screen > Change home app**, or Android's own **Settings > Apps > Default apps
> Home app**. Nothing is removed from your phone.

**What it shows.** No apps at all: your day. The Dinacharya day poster is the phone's wallpaper (a live
wallpaper that redraws every minute while the screen is on). It shows the time, the date, phone use today and
every slot, with the one you are in highlighted. **Putting it in place:** the first-start setup asks Android to
switch to the Dinacharya Minimalist Launcher wallpaper. The wallpaper is part of the launcher, not an extra, so the launcher **looks at it every
time the home screen comes up** (and when the dashboard opens, after a restart or an update, and every few hours in the background)
instead of trusting an old note. If it is not in place, the launcher **paints your day itself at once**, so the home screen is never
plain, and shows a small chip, **Bring back your day wallpaper**; the dashboard's Home tab shows an amber card ("Your day wallpaper
is gone", "Only the lock screen has your day" or "Your day wallpaper is not set") with a **Bring it back** button. A wallpaper that
was in place and then lost is asked for again **at once**, and again after 10 minutes if you turned the preview down; one that was
never set is asked for once a day. It can also be done from the dashboard's Home tab, the tour and the home settings.
Android shows its own preview with a **Set wallpaper** button; tap it (on Android 14 and later it may ask where:
choose **Home screen** or **Home and lock screen**; "Lock screen" alone leaves the home screen on the old picture, and
the app says so). Some phones do not report a live wallpaper back to apps, so the app also counts its own wallpaper engine as proof
while it is running and the preview you just confirmed for two minutes; an old note is never proof. **Closing the app from App info
(Force stop) makes Android remove a live wallpaper and cancel every alarm of the app, and Android tells the app nothing about it.**
The app cannot prevent that; it finds out the next time it starts and puts both back (see "If Android closes the app" under Alarms).
This is why the recent-apps screen shows your day instead of another picture. **At midnight** the old schedule scrolls up and out while the next day rises from below, and it has
fully taken its place by your wake-up time, so the day on the screen is never stale. Its colours, clock, phone use and
spacing are in **Settings > Home screen look** in the dashboard (also reached from **Settings > Home screen >
Look > Change what the home screen shows**). **Auto, Dark, Light** in the home settings colour the list of all
apps and the pause screen, not the day.

**Gestures.**

| Gesture | What it does |
| --- | --- |
| Swipe up | All apps, as a plain list of names (no icons; Dinacharya is in the list and opens the dashboard), over a blurred and dimmed view of your day: **the keyboard opens at once with the cursor in the search box** (turn it off in Settings > Home screen > "Open the keyboard in the list of all apps"), type to search (a single match opens at once after two letters, if you keep that on), slide along the A to Z strip to jump, press and hold an app to add a pause, hide it or open its info |
| Swipe down | Notifications (needs a permission the app asks for with its install; if a phone refuses, swipe down from the top edge as usual) |
| Swipe right | The phone (dialer) by default; you can pick any app, the dashboard, or nothing |
| Swipe left | The camera by default; you can pick any app, the dashboard, or nothing |
| Press and hold | The home screen's settings |
| Tap your day | The dashboard |

**Pause before distractions.** In **Settings > Home screen > Focus** (or press and hold an app in the
all-apps list) give an app a pause. When you open it during the kinds of slot you chose (Task by default),
a screen counts down a few seconds with **Go back** and **Open anyway**. It is friction, not a lock: you can
always open the app after the wait. Free: a short pause for **1 app**. **Pro:** strict (longer) pauses,
a daily limit in minutes per app (uses Usage access), any number of apps, and **playful pauses**: pick how the
pause goes for each app (**Settings > Home screen > Focus**, or press and hold the app): a **quick sum** (addition,
subtraction or multiplication; three of them for a strict pause or a used-up limit), a **sentence to type**,
**slow breaths** with a moving circle (two, or four when strict) or **say why** you are opening it (a real need opens
it at once; the other reasons get a kind sentence and a short wait). Go back is always there, and a longer wait
(30 seconds, 60 when strict) brings **Skip the challenge**. Each pause is counted; the day report and the suggestions
use it ("went back 4 times", "opened anyway 6 times").

*Pauses apply when you open an app from this home screen (its all-apps list or a shortcut).* On their own they
cannot stop an app that is opened from the recent-apps screen, a notification or another app: Android does not let a
launcher do that. The **Strong lock** (below) can; it needs two permissions, which the app asks for when you save a lock or a pause.

**Locked groups.** In **Settings > Home screen > Locked groups** make a group (for example *Social*), choose its
apps and how it locks: by **time** (hours and days), by **activity** (while a kind of slot is going on) or both (see
"The group editor" below), or lock it **now** for 30 minutes to 8 hours. While a group is locked, its apps
are greyed with "locked" in the all-apps list, and opening one shows a screen with the group, the time it ends and
the time left, with **Go back**. You can break a lock yourself: tap **Break the lock**, wait 30 seconds, and type a
sentence. When the lock runs out while the screen is showing, the app opens. Free: **one lock on one app** (the first app in it holds; if an older lock has more, its row says "only 1 held, needs Pro"). **Pro:** locked **groups**, with a name for each, any
number of groups (up to 8, with up to 40 apps each) and **strict locks**, which cannot be broken and cannot be
changed or deleted while they hold. A lock that was set up while Pro was on and is left after Pro ends keeps its
group but stops holding, apart from the first group. Opening a locked app and going back counts as a pause in the
day report; a lock is checked before a pause rule, so a locked app is never also paused.

**The group editor: choose how it locks.** Tap **Add a locked group** (or **Edit** on a group). The screen is short on purpose: the
apps, then **Lock by** with a choice of three, and under it only the settings for the choice you made.

- **Time**: locked at the hours you set. Pick the from and to times (a window can run past midnight, and the same hour for both means the
  whole day) and the days (**Every day**, **Weekdays**, **Weekends**, or tap single days). This is the choice a new group starts with.
- **Activity**: locked whenever a slot of the types you pick is going on, at any hour, for example *Social* while a *Study* slot runs. Tap
  **Choose activity types** and tick any of "Any task", "Any rest"… or single types such as Study or Exercise (Other is there too). There are
  no hours to set. Back-to-back slots of the same type are one stretch. A break, a skipped slot, and the gap between slots do not lock, and
  the lock screen says "While you are on: Study".
- **Time + activity**: locked only when **both** hold, for example *Social* on weekdays 09:00 to 17:00 **but only while a Study slot is going
  on in those hours**. You set the hours and days and pick the types.

A line under the settings says in plain words what the choice comes to ("Locked while a Study slot is going on."). Save asks for what is
missing (an activity type for the last two, a day for **Time + activity**). The older way of mixing them, locked in the hours **and also**
whenever the types are going on, is not offered for new locks; a group that was made that way shows a fourth choice, **Time or activity**, so
it keeps working as it did and can be changed.

**More options** is closed unless one of its settings is already on (a tap opens it):

- **Lock now for** 30 min to 8 h, and **Unlock now**: a lock by hand, on top of the choice above. It always holds.
- **Also lock in library mode**: while library mode is on (see "Library mode") the group is locked as well, whatever the choice above says; the
  lock screen says "Locked until library mode is switched off" when it is an open-ended session.
- **Hide the apps while they are locked** and **Strict** (Pro), explained below.

The choice uses the same limits as other groups (free: one lock on one app; groups of apps and strict locks are Pro), and it also holds through the
Strong lock. Groups saved by an earlier build keep their meaning: with no activity types they are a lock by time; with types and no days,
by activity; with types, days and the "only when both hold" switch, **Time + activity**.

**Hide locked apps.** Turn on **Hide the apps while they are locked** in a group and its apps are left out of the list of all apps
and out of search while the lock holds, and come back when it ends. (Locks still hold on any other way of opening an app, such as recents
or notifications, with the Strong lock.)

*Locks hold wherever an app is opened from.* On the home screen itself a lock is checked when you open an app; for an app
already open, or opened from the recent-apps screen, **App info**, a notification, another app or another home app, the
**Strong lock** (below) holds it. It is on from the start and needs two permissions that you give once (you are asked right after saving
a lock); until then a lock holds on the home screen only, and the app says so. A strict lock is
self-control, not a security wall: while it holds, the home settings cannot be reset and a backup restore leaves
the groups alone, but you could still switch the home app, open the app from its Android app info, or uninstall
Dinacharya. Calls still arrive and the emergency call on the lock screen is unaffected.

**Strong lock (on from the start; part of a lock).** Without it, a lock or a pause only works when you open an app from
Dinacharya's home screen, so an app can still be opened from the recent-apps screen, App info, a notification, a widget, another
home app, or kept open when a lock starts, and nothing is held at all while another launcher is the home app. It runs by itself as
soon as something is locked or paused, and does nothing (no notification either) while nothing is. It needs two things that Android makes you
allow yourself: saving a lock or a pause asks for them (a plain message first, then Android's page, and the second after the first is given),
the home screen shows the chip **Make your locks hold everywhere** and the dashboard a card until both are given, and each has a button in
**Settings > Home screen > Strong lock**, which can also switch it off by hand: **Usage access** (the same permission the daily limits use, so it can see
which app is in front) and **Display over other apps** (so the lock or pause screen can appear in front of an app).
How it works: a small foreground service (`GuardService`, with a quiet notification "Strong lock is on") looks at the app in
front about three times a second while the screen is on (`FrontTracker` reads Android's usage events; nothing while the
screen is off or the phone is locked). When that app is in a locked group, or has a pause rule, the same decision the home
screen makes (`GuardRules`, which reuses `LockRules` and `FocusRules`, so free, Pro and video-pass limits apply exactly as
they do there) says what to do: Dinacharya first puts a plain cover over the app, then brings up the real lock or pause
screen (`GuardActivity`, which shows the very same `LockScreen` and `PauseScreen`). **Go back** goes home; a pause is
waited out or answered as usual; a lock can be broken with the 30-second wait and the sentence (not a strict lock). An app
you were let into is not stopped again while you use it (nor for 30 seconds after you leave it), a lock that starts while an
app is open holds it at once, and a pause comes only when an app is opened, not while you use it. If the lock screen cannot
come up (some phones restrict starting screens from the background), the cover keeps holding the app by itself with a
Go back button (and, for a pause, **Open anyway** after the wait). `GuardLoop` holds this one-look logic and is tested.
**Never covered:** Dinacharya itself, the phone and dialer, emergency calls, Settings, the permission screens, the package
installer, system screens, Google Play services, the keyboard and any home app, so you can always call, undo the setting or
uninstall. It stops itself when you switch it off, when nothing is locked or paused any more, or when you take a permission away, starts again after a restart, an update, every time the home screen or dashboard comes up, on the three-hourly job and when its task is swiped away (`StrongMode`, with a beat written at every look so the problem report can say whether it runs), and only the
name of the app in front is compared with your own list (nothing is saved or sent). The settings card, the Pro prompts and the
text next to locks and pauses say whether it is on.

### Disciple mode and Monk mode (free from version 139)

A slot can be in **Disciple mode**: it has no break, no early finish, no change of plan, no swap, skip or day off, its app locks and
pauses cannot be broken (no "Break the lock", no "Open anyway", the strong lock cannot be switched off), and neither the slot nor the
day can be edited until it ends. Set it per activity type (a strict lock group puts its activity slots in Disciple mode) or per slot
(the **Disciple and Monk mode** row of a slot: *Follow the activity type*, *Normal*, *Disciple mode*, *Monk mode*); a slot's own choice
overrides its type.

**Monk mode** lives inside Disciple mode. It holds the whole phone, **3 hours at most**, on one calm screen with a **Timer**,
**Hourglass** or **Candle** (all drawn live: the sand falls; the candle burns down, wax drips run down its side and set there, a puddle of wax spreads on the ground, and now and then a drop falls into it) and an optional sound (Soft Rain, Forest Night,
Warm Fire, made in the app). There is **no exit** until the time ends; phone calls and an emergency call always work. It can mute
notifications (Do Not Disturb, alarms only) and ends with a "Monk mode complete" screen (time focused, distractions, focus %, slot
to-dos done).

*Two ways to start, one 3-hour rule.*
- **A slot asks.** A slot in Monk mode asks every time it begins ("Enter Monk mode" or "Not now"). Answer late and the run still ends
  with the slot; a slot longer than 3 hours is cut at 3 hours and does not start again.
- **You start it from the Home tab** ("Start Monk mode"): choose 15 minutes, 30 minutes, 1, 2 or 3 hours, "until the next slot
  starts" when that is within 3 hours, or **Custom**: type or slide any whole number of minutes from 1 to 180.
- Only **one run at a time**, never longer than 3 hours from when it really began, and a **new run can begin only 10 minutes after the
  last one ended** (the Home row then says when). If a slot's Monk mode begins in the middle of a run, it does not ask and does not
  extend the run; when the run ends and the slot still has time (at least 5 minutes after the 10-minute rest), it asks once for the
  rest, as a fresh run with its own 3 hours.

*The clock Monk mode goes by.* Not the phone's clock, which can be set. Monk mode uses the **network's time** (asked of
`time.android.com`, `time.google.com` or `pool.ntp.org` over a small UDP request, on its own thread, about every 30 minutes
and never waiting for it), kept moving by the phone's **stopwatch** (time since the phone started, which a person cannot
change). So setting the phone's clock forward or back changes nothing: a run is not ended early, a finished run does not come back,
and the phone is not held past the end. Without a network it goes on from the last reading, or from the phone's clock at the
moment the phone started; when the network answers later and finds that guess wrong, a run that is going is moved by the same
amount and keeps the time it had left. A run, once over, is marked over for good, and three more ways out never depend on a clock being right: the phone's stopwatch (a run ends when its
length has passed on it), a run that began in the future by the trusted time (written by a wrong clock) is let go, and what was used of a run is written down every 15 seconds,
so a restart of the phone gives back at most 15 seconds (the run goes on from what was used, with no clock needed; the phone being off is not
counted). `MonkCapTest` tries thousands of simulated phones, each with a run of a random length from 1 to 180 minutes, a clock set forward and
back by up to 3 days, a network that comes and goes and finds the guess wrong, and restarts, and checks that the time the phone is held is never
more than the run's length (within a look of 60 seconds and 15 seconds per restart) and that a run that has let go never comes back. One run
is at most 3 hours; a new one can begin 10 minutes after it ends. A person can still end a run *early* by putting the clock forward
after a restart with no network (the cap is on how long, not on ending early). Also: the 10-minute rest
after a run counts from when it really ended. That moment is written down once when the run is over (so "Available again at" stays put
and does not move with the clock), moves with the clock when the network corrects it, and is never later than now.

*The notification bar.* While Monk mode runs the screen is **pinned** (`startLockTask`): Android then switches off the status bar, the
notification shade, quick settings and the home and recents keys. Android asks the person to confirm ("Start") each time a run begins, and the
phone's own way out (hold Back and Overview, or switch off) stays. If pinning is declined or the phone does not allow it, the shade is shut
again as soon as it opens (the screen losing focus, repeated every 150 ms until focus is back, and the watcher seeing the system's own screen in
front, both close it: `StatusBar`). Android gives an ordinary app no way to
switch the shade off, so it may flash open for a moment on some phones; it uses the `EXPAND_STATUS_BAR` permission the app already has and a
call that not every phone allows (then it falls back to the system's close broadcast). After a restart with no network, a run is never
held longer than its own length from then. The part of the code that decides this is `TrustedClock` and `Sntp` (pure Java,
`TrustedClockTest`); `ZenClock` supplies the readings. The rest of the app (slots, alarms, Insights) still goes by the phone's clock;
a slot's times are brought into Monk mode's clock when Monk mode compares them.

*Limits.* Without Usage access and Display over other apps, it holds the home screen and Back only; another app can be opened
from Recents. Power-off and Settings from outside cannot be prevented. Not yet run on a real phone.

*Honest limits.* It cannot be a security wall (a person can switch it off, use Android's app info or uninstall); a strict lock
is still self-control. It has **never run on a real phone**: phone makers differ in how they treat background services and
screens started from them, so try it on your phone and expect fixes; if the phone kills background apps, allow Dinacharya
to run in the background (the setup's battery step). It needs a notification (Android requires one for a foreground
service). It is a permission Google Play looks at closely: see `store/data-safety-and-declarations.md` for what to declare
and how to remove it if Google asks.

**Hidden apps.** Press and hold an app in the all-apps list and choose Hide. It disappears from the list
and from search; **Settings > Home screen > Hidden apps** brings it back. Uninstalling is done in Android's
own app info (the menu has an App info button); the app does not delete apps itself.

**If something goes wrong.** The home screen has a plain fallback with **Try again**, **Change home
app** and **Open Dinacharya**, so a problem here can never leave the phone without a way out.

**Not in the app, on purpose:** double-tap to lock the screen (it needs an accessibility service, which
Google Play reviews very strictly), an accessibility service of any kind, app icons in the list, and a request for the
"see all apps" permission. The app list comes from Android's launcher interface, which needs no special permission. A lock
that also works from outside this home screen is the Strong lock above.

If a big clock or the status bar covers the top of your day, raise **Space at top** in
**Settings > Home screen look**. Changes made from an alarm are for today only.

## Take a break, and to-do lists

Under the slot that is going on, the **Now** card on **Home** has two buttons.

- **Take a break** opens a small box with **−** and **+** (5 minutes at a time, 10 to begin with) and a switch, **Until this slot ends**.
  The box says when you will be back ("Back at 15:40"). A break never goes past the end of the slot, so it cannot touch the next one;
  when the slot is almost over the switch is on and cannot be turned off. While a break lasts the card says "On a break until…",
  the time is not counted as worked, and **Back to work** ends it early. When it is over a notification asks if you want more time
  (the same − and +, again only up to the end of the slot) or to go on. A break is not available in Sleep, in a slot that was taken
  off, or when the slot is almost over. Pause rules that depend on the slot and locks by activity type (see "Locked groups") are
  lifted during a break.
- **To-do** opens the small tasks of this slot: tick, add and remove them. Under the card, **Your to-do
  list** shows every item with a tick box ("3 of 5 done" when it is closed), so nothing is hidden in the app. The list of a slot has two kinds of
  line: the things you added to the slot, and the **goals of that slot** (see "Goals and streaks"): a goal with no to-dos of its own is one more thing to do (tick it,
  or time ticks it when the target is reached); a goal with to-dos is a heading with its own to-dos under it, struck only when all of them are done. The goal's
  to-dos can be ticked here, on Home, in the to-do box or in Insights, and it is one tick everywhere. To-dos are free; goals are Pro.

**A to-do can repeat.** Next to the box where you type a new item is a **↻** button: **Does not repeat** (the default),
**Every day**, **Every other day** or **On chosen days** (day buttons appear). It goes back to "does not repeat" after each item you add.
A repeating item shows "↻ every day · tap to stop repeating"; tapping it asks if it should stop. Each day gets a fresh, unticked copy.
An item added to a slot's list comes back in the first slot of that day with the same name and kind (so it follows a renamed
or moved slot, but not a slot that was skipped). Stopping a repeat keeps the
copies that already exist. Up to 20 things can repeat. A to-do that does not repeat is for that day only.

**On the live wallpaper** the lists are drawn under the slot while it runs, in the colours of your theme, and the rest of the home
screen is not moved. Up to 8 lines are shown. When there are more, the finished items scroll up out of sight first; if none are
finished, the list pages down through the rest every 8 seconds (a small "7–14 of 14" tells where you are). A short list stays still,
and nothing moves while the screen is off.

## When the day does not go as planned

The schedule on **Home** and on the live wallpaper is a picture of **your day as it really goes**, not only as it was planned. The
saved routine is never changed by any of this (alarms, reports and locks go on using it); only what you see is adjusted, and the
next day starts clean.

**What Home and the wallpaper show.** A slot you **start later** shows "STARTING LATER" with the time it will start, and the slot
before it carries on until then ("Carried on, so it ends at … instead of …"). A slot that begins late shows "STARTED LATE" with the
real time ("Started late, at 9:10 instead of 9:00"), and the same for a slot that **ran longer** because you continued the previous
one, or one that began early or ended early. A **break** shows as its own row, "Break until 4:30 · 12 min left", and then "Back
to <slot>, which ends at …". The row, the time left and the note under the slot's name all follow the clock on their own, so you do not
have to do anything.

**Finish early.** Under the slot that is going on, next to **Take a break** and **To-do**, is **Finish early**. It asks what comes next:

- **Start "next slot" now**: the slot you are in ends now and the next one starts at once. It still ends at its planned time, so it gets
  the time that was left.
- **Take a break first**: a break of 5 minutes at a time (− and +), then the next slot goes on. A break never reaches past the time the next
  slot was to begin.
- **Start "next slot" after a while**: the same − and +; the next slot starts at that time.
- **Take the rest of today off**: see "Taking a day off" below.

The break and "after a while" buttons are not shown when there is no room for at least 5 minutes. There is no "finish early" in a slot
that was skipped, one that was carried on or cut, or when fewer than 3 minutes are left. A slot after the next that was skipped is passed over: the
next slot that is on begins. **Every slot can be finished early**, sleep and the slot before it too, and the button says what it does:

- **Finish early** in an ordinary slot, as above.
- **Early sleep** in the slot just before sleep: "Go to sleep early?" opens the bedtime question ("Early sleep", "Going to sleep early?"), and when you set the wake-up
  alarm sleep begins at that moment instead of at the planned time, the slot before it ends there, and the bedtime question that was to ring at the planned time stays
  quiet. You wake at the normal time (more sleep, nothing else changes). "Not yet" closes it and nothing changes.
- **Early wake** in sleep (all night, from when sleep begins): "Wake up early?" with **Start my day now**. The next day begins now: its first slot keeps its planned end and gets
  the time, the night ends now, the alarm of the first slot is not rung, and every other slot stays where it was. "Changed for today only" on the dashboard lists it ("Tomorrow starts at
  4:00 instead of 5:30 (you woke early)") and **Undo today's changes** takes it back. Reports show the planned sleep and the real bedtime as before.

**Skip a slot when it starts.** On the slot-start question (see "Alarms") **Skip this slot, start "next slot" now** takes the slot off for today and starts the next one at
once; the next slot ends when it was planned to, so it gets the skipped slot's time. The report shows the skipped slot as skipped and counts the next from the moment it began;
Home shows "Started early". A skip is not offered on the bedtime question (sleep has **Early wake** instead).

### Taking a day off

There are two ways in: the **Take the rest of today off** button of **Finish early**, and, on the **wake-up alarm**, the button
**Take the day off** (it is there when **Offer "Take the day off"** is on in **Settings > Alarms > Wake-up alarm**, which it is by
default). Either way the app first asks you to confirm. After that:

- The slot going on ends now, and **every alarm of today is silent**: no slot alarm, no bedtime question, no break timer and no
  reminders. Home says "Enjoy your day off", and the wallpaper shows the rest of the day as a day off.
- The app asks: **Plan your day now, later, or leave it?**
  - **Plan now** opens the Routine tab so you can make the schedule for what is left of today. The app knows you have planned the
    day again when the day's slots or its start time are different from what they were when you took the day off (a slot added, removed,
    renamed or resized, or a new start time). Then the alarms come back and the new plan is used for the rest of today. A small
    change for today only (for example a skipped slot) does not count; use **Back to my schedule** for that.
  - **Later** asks when to ask again: in 1 hour, 2 hours, 4 hours, or this evening at 18:00 (that last one only when it is at least 3 hours away).
    At that time a notification brings the question back.
  - **Leave it** keeps the day off. Nothing rings until tomorrow, or until you plan the day yourself.
- On Home, a day off shows **Plan the day** and **Back to my schedule**. The second one ends the day off at once and turns your own schedule and
  alarms back on.
- The day off ends by itself when that schedule day is over (at the next start of day), so tomorrow is never affected. A day off also
  silences the bedtime question that evening; if you want it, tap **Back to my schedule** first.

## Weekday, weekend and other routines

*(Making a second routine is part of Dinacharya Pro; the first routine is free and a routine
that already exists is never taken away.)*

At the top of the **Routine** tab you see your routines as chips, and one **＋ New routine** button. It opens one sheet:

- **Schedule:** **Recurring** (a routine for the days you tick) or **One-time** (a routine for one date).
- **Recurring:** a **Name**, and **Repeat on** with a chip for each day, Mon to Sun. The days you tick follow the new routine; the days you do not tick keep the routine they had. When the first extra routine is made, Saturday and Sunday are ticked and it is called "Weekend". If the name says "Weekend" and no day is ticked, Saturday and Sunday are used.
- **One-time:** the **Date** (**Today**, **Tomorrow** or **Choose date…**). There is no name: the routine is listed under the chips by its date, and it is removed automatically once the date has passed (**Delete** removes it earlier). A date can have only one; making another for the same date replaces it (with an Undo). Alarms, the home screen, the wallpaper, reports and goals all follow it on that date.
- **Based on** (both): **Empty day** (a new routine starts with your **wake-up alarm** (30 minutes), a hidden **Free time** and **Sleep** (8 hours). The day begins when the first routine's does. Free time is not shown in the Routine list, on Home, on the wallpaper, in the share picture or in the report; a slot you add takes its time from Free time first, then from Sleep. When Free time falls under 10 minutes it is used up, its last minutes go to Sleep, and it does not come back; after that a slot you add takes its time from Sleep as in any routine), **Template: …** (any ready-made day) or **Copy of** any existing routine. A recurring routine starts on the first choice; a one-time routine starts as a copy of the routine that date would follow, so a single day that is almost like the usual one needs only a few changes.

Making a second routine, or a one-time one, is the same Pro item (**Routines**). Under the chips, the days in colour use
the selected routine: tap a day to give it to this routine. Long-press a chip (or tap **Rename**)
to rename it; **Delete** sends its days back to the first routine.

Each routine has its own start time and slots; the look, activity types and goals are shared.
Under **Start of day**, **Time by type** shows how the day is shared out: one bar with a slice for each type in its colour, then
the hours and the share of the day for each kind, and the hours for each type inside it (Study 6 h, Exercise 1 h…). It follows the
routine you are editing and changes as you change the slots.

When tomorrow follows a different routine, tonight's sleep stretches or shortens so it ends
exactly when tomorrow starts (for example Friday night runs on to Saturday's later wake-up).

## Editing slots

Every slot in the **Routine** list is a card. The day always stays the same length (24 hours for
a full day): minutes only ever move from one slot to another, they are never lost or made up.

- **Move:** hold the **≡** handle on the left of a card and drag it up or down. The list scrolls
  by itself near the top and bottom of the screen. Let go to drop it.
- **Delete:** swipe a card to the **left** (or **⋮ > Delete**). The app asks where its minutes should
  go: to the slot above, to the slot below, or shared out over all the other slots. The last
  remaining slot cannot be deleted.
- **Add below:** swipe a card to the **right** (or **⋮ > Add a slot below**). Give it a name, a kind and a
  length, and choose where its minutes come from: the slot you swiped, the next slot, or all the
  other slots (Sleep is never touched when other slots can lend). No slot is ever made shorter
  than 5 minutes this way, and the app tells you how many minutes can be taken.
- **Add slot** at the top adds one just before Sleep. **Add rests** puts a short Rest between
  back-to-back tasks and takes its minutes from the task before it, so the day stays 24 hours.
- The **−** and **+** buttons change a slot by 5 minutes (hold for 30); tap the length to type
  it. This changes the length of the day, and the note under **Start of day** tells you if you
  are over or under 24 hours.

After deleting, moving or adding, an **Undo** bar appears for a few seconds.

- **Notes:** **⋮ > Add a note** on any slot, for example the chapters to cover. The note shows
  under the slot, on Home while the slot runs, and on its alarm.
- **Duplicate:** **⋮ > Duplicate** splits a slot into two equal halves.

If you delete, add or move slots, today's temporary changes (a rename or a later start chosen at
an alarm) are cleared, because they were tied to the old list. Changing colours or types does not
clear them.

### Activity types

A type is a kind of activity inside a main kind, for example **Study** inside **Task**. Every slot has a
type: there is no "no type" any more. Each of the five kinds has an **Other** type, used when you pick nothing; a slot
that had no type now shows as Other, and **Other** cannot be removed. Start types are Study, Revision, Practice and Work
(Task), Nap (Rest), Exercise, Reading, Family time and Personal (Personal), Meal (Meal), Sleep (Sleep), and Other under
every kind. Routines saved by an earlier version get the new types added; nothing already there is changed. Add your own
from **Activity types** at the bottom of the Routine tab (tap **＋ Add** in a kind's row), or choose **＋ New type…** in a
slot's type list. Tap a type chip to remove it; its slots become **Other** and no slot is deleted.

Every type gets **its own colour automatically**, the same everywhere: the dots in lists, the slices of the ring chart
in Insights and the bar on the Routine tab. The colour follows the type's place in your list of types, so it stays the
same while the list only grows. The Other type of each kind has a muted tint of its own, so the five can be told apart.

The home screen shows the type under the slot name (instead of the kind). Alarms, reports, the score
and suggestions treat the slot as its main kind, so a Study slot counts as a Task.

## Goals and streaks

*(Goals are part of Dinacharya Pro. Goals that already exist keep working in Free, and what a free-day pass added goes back when the day is over.)*

A goal belongs to **one slot of your routine**: "2 hours of Morning study", not "2 hours of Study". On **Insights**, tap **Add a goal**, pick the
**slot** (the list shows the slots of your routine, by name; with no slot yet it asks you to add one in the Routine tab first), a daily amount
(such as 2 h), how it repeats, and, if you like, a **to-do list** for the goal. Through the day the goal fills up with the kept time of that
slot. A 🔥 streak counts the days in a row you reached it. Tap a goal to change or remove it. Today's goals also show on **Home**, and the goal appears under its slot
and on the live wallpaper.

- **A goal without to-dos is a to-do of its slot.** It shows in the slot's to-do list as one line: you can tick it, or it ticks itself when the time
  target is reached (the goal bar, the streak and the reports stay time-based). A goal that time has ticked cannot be unticked.
- **A goal with to-dos is a heading over them.** The to-dos of the goal (up to 12, the same on every day the goal counts, ticked fresh each day) are
  listed under the goal in the slot's list, on Home, in the Insights goal card and on the live wallpaper. The goal itself is struck only when **every one of
  its to-dos is done**; the heading cannot be ticked by hand. A goal's to-dos are not copied anywhere: a tick made on Home, in the to-do box, in Insights or in the
  list under the slot is the same tick everywhere (and the live wallpaper shows it).
- **Two kinds of to-do, one list.** A to-do added to a slot with the **To-do** button belongs to that slot only; a to-do inside a goal belongs to the goal and shows in the slot too.
- **Repeat.** A goal can be for **today only**, **every day**, **every other day** or **on chosen days**, and can be limited to days that also have
  another activity (**Only on days with…**). It counts on a day only when that day's schedule has the slot; on other days it neither counts nor breaks the streak. **All your goals** lists each goal with its rule and whether it counts today.
  A today-only goal is cleared by itself once the day has passed.
- **If a slot is renamed** (in the Routine tab) its goals follow it. A goal's slot cannot be changed in the goal editor: to move a goal to another slot, remove
  it and add it again. If the slot is deleted or its activity type is changed, the goal stays in the list but counts on no day until a slot of that kind and
  name exists again (remove the goal if it is not needed).
- **Older goals** that were made for a whole activity type (such as Study 6 h) keep working as before and are not deleted; new goals always take a slot.
- The time of a goal is measured against its first matching slot of the day.

## Insights: Today so far

**Insights > Today so far** shows the score and the parts it is made of, then:

- **Time by type so far:** a ring chart of the time you have spent, by activity type, in the type colours, with a legend.
  Time counts as the slots of your plan pass; breaks and put-off time are left out.
- **Slots so far:** one row for each slot with the time worked, how much of it had an app in use (**On apps**) and how much
  had none (**Without apps**). Tap a slot to see each app, its breaks, the time its start was put off and time given to or taken
  from the slots next to it.
- **Daily goals:** each goal with its bar, the apps used while it was going on and the time without any app.
- **Phone use today:** the hours with an app in use and the top apps.

App times need Usage access (see "Clock and phone use"). Without it the app lists are empty and the slot times still show.

## Colours

*(Teal is free; the other three colour themes are part of Dinacharya Pro, and one already chosen is
kept.)*

In **Settings > Home screen look**, tap **Teal**, **Sunset**, **Ocean** or **Graphite**. With
**Light / Night / Auto** this gives eight looks, used on the home screen, the previews and the
slot colour bars. **Show "Developed by" mark** turns the small mark on the home screen on or off.

### The Home screen look page

**Settings > Home screen look** has a switch at the top with three parts, none of them folded away:

- **Look:** a live preview, then **Theme** (Light, Night or Auto), **Colours** and **Background** (Simple, Day sky and Scenic, each drawn as your own day looks now, with a **PRO** mark on the ones that need Pro).
- **Display:** **24-hour clock**, **Show the time**, **Show phone use today** (with the way to allow usage access), **Show "Developed by" mark**, and **Spacing** (**Space at top** and **Space at bottom**).
- **Sleep screen:** what the wallpaper shows from bedtime to your wake-up alarm, with four large previews, two to a row: **Starry sky**, **Dusk hills** (Pro), **Aurora** (Pro) and **Off**.

The part you were on is remembered while the app is open. Every switch and choice does what it did before; only the layout changed.

### Background behind the schedule

*(Simple is free and is the one every install has. **Day sky** and **Scenic** are part of Dinacharya Pro. A choice already made is kept if a pass ends: Simple is shown meanwhile.)*

In **Settings > Home screen look > Background**, three tiles, each drawn as your own day looks now: **Simple** (the plain, flat look), **Day sky** (a quiet, professional sky band with the sun and two hills, the schedule on a white sheet below) and **Scenic** (a landscape of mountains, forest and a lake, the schedule on frosted cards over it).

- The sun crosses the sky from about 5:30 AM to 9:30 PM and the sky changes colour with the time (dawn, morning, noon, afternoon, dusk), with stars late in the evening. It is redrawn once a minute, like the rest of the wallpaper.
- **Teal, Sunset, Ocean and Graphite** colour the sky, the sheet and the accents. Graphite has a calm slate sky.
- **Light / Night / Auto** changes only the schedule panel (to a dark one). The sky, sun, hills and the header stay as they are by day, and the text on the panel is kept readable (the contrast is checked in the tests for every look).
- **Space at top / bottom**, the clock, 24-hour, the mark, phone use, to-do lists and the day change all work as on Simple.
- The choice is kept with the phone's other settings, not in the routine (like the Sleep screen), so a routine backup is unchanged.
- In the code: `DaySky` (the rules, colours, sizes; no Android classes; `DaySkyTest`, 110 checks), `DayBackground` (the saved choice and the Pro check), `SkyScene` (the sky, sun, hills and landscape), `PosterRenderer.drawSky` (the schedule on top), `BackgroundPicker` (the choice in Settings). Not done: moving clouds, mist and water shimmer, and real frosted blur (the cards are translucent instead). The words are the same as on Simple.

## Clock and phone use

Both are on by default and can be switched off in **Settings > Home screen look**.

- **Time:** a large clock on the left, in 12-hour or 24-hour form. It needs no permission.
  If you switch the clock off, the date moves back to the left.
- **Phone use today:** the time the screen has been on with an app in front of you, with a bar for
  each hour. Android only shares this with apps you allow, so tap **Allow usage access** in the
  app, find **Dinacharya** in the list and switch it on. Until then there is no phone panel. It is optional.
  **If the switch is greyed out and says "Restricted setting":** Android 13 and later lock some switches for an app
  that was installed from a file instead of Google Play (Android 15 and later include Usage access). Unlock it once:
  open **Settings > Apps > Dinacharya**, tap **⋮** at the top right, choose **Allow restricted settings** and
  confirm with your PIN or fingerprint, then switch Usage access on. (If ⋮ does not show that choice yet, try to
  switch Usage access on once first; Android then shows it.) The setup's **Greyed out?** button and the dialog's
  **Greyed out?** button explain this and open the app info page. An app installed from Google Play is not restricted.

How it is counted: time inside apps. The home screen, the lock screen and the system bar are
not counted, and time with two apps open at once is counted once. Android's Digital Wellbeing
may differ by a few minutes, because each phone maker measures slightly differently.

## Sleep screen

From the moment the **Sleep** slot starts until it ends (your wake-up time), the live wallpaper shows how your day went instead of the day poster. A day with no Sleep slot never shows it.

- **What it shows:** the clock (it follows **Show the time** and **24-hour clock**), the day's score, plan kept, focus and sleep, a ribbon of the day's slots (kept, changed, skipped, no answer), the three apps used most with their share of the phone use, **Social media** and **Calls**, one tip for tomorrow, the wake-up time with the time left to sleep, and "Tap for the full report".
- **Social media** adds up the apps Android lists as social, a few well-known ones (WhatsApp, Instagram, Facebook, Snapchat, Telegram, X, TikTok and others) and every app in your own home-screen group named **Social** or **Social media**. **Calls** is the time the Phone app (and the in-call screen) was on screen: the call log is not read (Google Play restricts that permission). These need Usage access; without it a short note takes their place and focus shows "no data".
- **Choosing the screen:** **Settings > Home screen look > Sleep screen**, each shown as it will look (from a made-up day). **Starry sky** (Teal colours) is free and is the one a new install has. **Dusk hills** (Sunset colours) and **Aurora** (Ocean colours) are part of Pro, or of the pass for that colour look; if a pass ends, the free Starry sky is shown and the choice is kept. **Off** keeps the day poster at night. The choice is kept with the phone's other settings, not in the routine, so a routine backup is unchanged.
- **Always dark:** the sleep screen uses the night colours of its look, whatever **Light / Night / Auto** says for the poster.
- **A tap on the home screen** while it shows opens **Insights > Today** (the full report) instead of the dashboard. The dashboard is still in the app list.
- **Moving parts:** the stars twinkle and a shooting star crosses the sky now and then, about ten frames a second, only while the wallpaper is on screen and the Sleep slot is running. With Android's animations off, or battery saver on, the sky stands still. The pictures are rebuilt once a minute; the day's figures are read in the background and kept for ten minutes.
- It shows wherever the live wallpaper is set, so also on the lock screen (Android's own clock is drawn over it there).
- Not translated yet: the words on it are English in every language.
- In the code: `SleepReport` (the rules and figures, no Android classes, tested by `SleepReportTest`), `SleepScreen` (the choice, the window, reading the day), `SleepArt` (the drawing), `SleepPicker` (the choice in Settings), and hooks in `PosterWallpaperService` and `LauncherActivity`.

## Alarms

Alarms are **off until you switch them on**. On **Home** the **Alarms** card says "Alarms are off";
tap **Turn on alarms**. (The same switch is **Settings > Alarms > Remind me with an alarm**.) The app
then walks you through what Android needs: first **notifications**, then the **exact alarms** setting,
where Android opens its own screen: switch Dinacharya on and come back. Each slot has an alarm switch (🔔) on
the Routine tab; tap it to choose what the slot does when it starts (see "What a slot does when it starts"). A slot's note is
shown on its alarm.

**Check that it works.** Open **Settings > Alarms** and tap **Ring a test alarm in 10 seconds**, then
lock the phone and wait. You should hear the alarm and see "Alarms are working on this phone."
Under the button is a **phone checklist**: Alarms switched on, Notifications, Exact alarms, Alarm
screen over the lock screen, No battery limits (Android's general battery list hides Dinacharya until its filter is
switched to **All apps**, so the app sends you to its own **App info > Battery > Unrestricted** instead) and (on phones whose maker has its own list) Allow
background activity. Each line shows a tick or a button that opens the right setting. On **Home**
the Alarms card shows the next alarm, and turns into **Alarms need your attention** with a
**Fix now** button when something is missing, or when an alarm that was due never reached the app.

When a slot starts, the alarm rings (it uses your default alarm sound) and asks:

- **Continue as planned**, or
- **Change**: type a new name for this slot, or **Take it off**. This is for today only. A slot
  that is skipped keeps its time and is shown struck through, so the other slots stay put.

The question is asked one thing at a time. The screen shows the slot, a short line, and one big button, **Start "slot" now**.
Under it are two quiet choices that open when tapped (one open at a time, so the screen never fills up): **Start later** and
**Other options**. The text is the normal size everywhere. In full, when a slot starts you can choose:

- **Start "slot" now**, which is the same as continuing as planned;
- **Start later** > **Start "slot" after** 5, 10, 15… minutes (the − and + buttons move it by 5; the default is 10). The slot's first minutes are
  not counted as worked, and the app asks again when the time is up;
- **Start later** > **Continue "previous slot" until** a time (the current time plus 10 minutes to begin with, moved with − and +). The
  slot before keeps going and this one starts later. The later start is cut so it never reaches into the slot after this one;
- **Skip this slot, start "next slot" now** (under the two quiet choices, and on the wake-up screen for the first slot of the day): the slot is skipped for
  today and the next slot begins at once. It keeps its planned end, so it gets the time of the skipped slot, and the rest of the day stays where it was. Its own alarm at the
  planned time stays quiet. When the next slot is sleep the button reads **Skip this slot and go to sleep** and opens the bedtime question. On the wake-up screen, if
  you chose a way to turn that alarm off (sums, a pause, a shake, a sentence), skipping asks for it too;
- **Other options** > **Other plan**, which is the old **Change** (a new name for today);
- **Other options** > **Take it off for today**.

Everything is limited to the slot that is starting: putting a start off, carrying the last slot on, resting or extending can
use the time of this slot but never moves the slot after it. The buttons that do not fit (for example when the slot is only 5
minutes long) are not shown.

If you do not answer, the alarm stops by itself after 5 minutes, is logged as "no answer" and
leaves a notification. Your schedule is not changed.

### If Android closes the app

**Closing the app from App info (Force stop) makes Android cancel every alarm the app had set and remove its live wallpaper, and Android does not tell
the app.** Nothing can ring or draw until the app runs again; that is Android's rule and the app cannot get round it. A crash does **not** clear the alarms, and
the wallpaper is guarded so that one error cannot make it crash over and over (Android drops a wallpaper that does).

What the app does about it: every time it starts (the home screen coming up, the dashboard, a restart or update of the phone, the wallpaper starting, and a background check
every three hours) it **sets the next alarm again, checks that Android still holds it, and checks the wallpaper**. It also asks Android why it was last closed (Android 11
and later). When an alarm that was set never reached the app, you get a **Missed alarm** notification ("This alarm did not ring because Android had closed the app. It is set
again now."), the Alarms card on Home says "Android closed the app and cleared the alarm set for …", and **Settings > Alarms** (the diagnosis) shows when and how Android last
ended the app. Changing the routine, the alarm switch of a slot or the day's schedule saves and sets the alarms at once. The one thing to do yourself: after a Force stop, open the app
once. If you are never sure, **Settings > Alarms > Ring a test alarm in 10 seconds** shows whether alarms work.

### What a slot does when it starts

Tap the alarm switch on a slot to choose one of four things, one for each slot:

1. **Notification with ring** (the alarm, as before),
2. **Notification with vibration** (no sound, the phone vibrates and the question opens),
3. **Silent notification** (no sound and no vibration: the question is on screen with **Start now** and **In 10 min** buttons),
4. **No notification** (nothing at all).

**Slots without a sound.** In **Settings > Alarms** the switch **Ask me about slots set to a silent notification** is on by default.
When it is on, a slot with a silent notification still asks what you are doing, so the app knows your answer; switch it off
and those slots show nothing. A slot you left out before (alarm off) is a silent notification now, so what you had keeps working
and the question is there, as you asked for.

### The wake-up alarm

In a new routine the **first slot is the wake-up alarm already**. On a phone that had the app before, the first slot is made the wake-up alarm once, the first time this version opens, if none was chosen (the alarm switch on that slot takes it off again). To choose another slot, open its bell: **Make this the wake-up alarm**. There can be only one, it has to
ring or vibrate, and it has to be the first alarm of the day, so the slots before it must be set to **No notification** first (the app tells
you if it cannot). It then works like this:

- It **keeps ringing until you start the day or put it off**, not for 5 minutes: up to half an hour, then it stops and leaves a
  notification (your schedule is not changed). The other alarms behave as before.
- **Start the day** begins the first slot. **Start with a delay of** 5 minutes (− and + change it by 5) puts the start off and asks again.
- **Before it can be put off, a line is shown**: a line that comes with the app, in your language (a different one each day), or
  your own line from **Settings > Alarms > Your own line to read**.
- **Challenge before putting it off** (Settings > Alarms): none, three quick sums, or a sentence to type. The challenge only
  guards the delay; starting the day is always one tap. (This one is for people who tend to press delay in their sleep.)
- **To turn the alarm off** (Settings > Alarms > Wake-up alarm): you choose how the alarm is switched off. **Just tap Start my
  day** (the default), **three quick sums**, **Take a short pause (four slow breaths)**, **Shake the phone**, or **type a short
  sentence**. The alarm keeps ringing until the task is done, and the screen tells you what to do:
  - *Sums*: three small sums, each answered right before the next.
  - *Pause*: a circle that grows and shrinks; you breathe in and out four times. It is timed by the clock, and if you leave the screen the
    breaths start again.
  - *Shake*: shake the phone firmly (the count is on screen). A phone that has no motion sensor, or does not report shakes, asks for the
    sums instead, so the alarm can never be stuck.
  - *Type*: a short sentence in your language, for example "Today I do what I planned" (capitals, spaces and the full stop do not matter).
- **A motivating quote** is shown on the alarm screen, under the time (switch it off with **Show a motivating quote**). There are 49
  lines: 15 sayings and 34 well-known lines by named people. A different one comes each day, **Another quote** shows the next, and your own
  line from **Your own line to read** is used instead when you wrote one. The lines are translated into the six languages; the names stay as
  they are.
- **Take the day off** is a button on this alarm (see "Taking a day off").

**Bedtime.** When the Sleep slot starts it asks **Going to sleep** or **More time**.
More time asks after how many minutes to ask again (10, 15, 30, 60 or your own number; the one
you use most is offered first) and then repeats. When you choose Going to sleep and it is later
than planned, you get up to three ways to wake up, with a preview of each:

1. **Normal schedule**: nothing changes.
2. **Shift everything later**: you wake after your planned sleep length, and bedtime stays
   fixed. The lost time comes out of Rest slots first, then Personal slots (never below half,
   at least 5 minutes), then the last Rest and Personal slots are dropped. Tasks, meals and
   sleep are never touched.
3. **Skip overlapped slots**: same wake-up time; slots covered by the extra sleep are dropped
   and a partly covered one starts at the alarm. Later slots keep their normal times.

If you are not late, only option 1 is offered. An option that does not fit is greyed out with
the reason. These changes are always worked out from your saved routine for that one date, so
they never pile up, and tomorrow starts clean. **Changed for today only** (on Home) lists them
with an **Undo** button. Editing the saved routine in the app clears them.

**If an alarm is late, silent or missing.**

1. Do the checklist above until every line has a tick, then ring the test alarm again.
2. **Exact alarms.** Since Android 14 a freshly installed app is not allowed to ring on the exact
   minute until you allow it. Without it alarms can be several minutes late.
3. **Alarm screen over the lock screen.** On Android 14 and newer this can also be switched off
   by default; the checklist has a button for it. Without it the alarm still rings and shows a
   notification, but the question does not open by itself. **One window, not two.** When an alarm rings, the app decides
   once, from the state of the phone at that moment (`AlarmSurface`), where the question appears: with the phone locked or the
   screen off, the **full screen** (and the notification is the loud one that carries it); with the phone in use, a **drop-down
   banner** only (with *Start now* and *In 10 min* buttons; build 78: it carries the full-screen setting so Android keeps it up until it is answered, and still opens no window on top of it); and when Dinacharya itself is in
   front, the question simply opens **in the app** and the notification goes quiet, so nothing appears twice. The checklist's
   **Alarm pop-up allowed** line catches the case where the alarm notification was turned down to a quiet one in Android's
   settings, and the moment you come back to the home screen or the dashboard while an alarm still rings, the question is brought up.
4. **Phone makers.** Xiaomi, Oppo, Realme, Vivo, OnePlus, Huawei, Samsung and others stop apps in
   the background with their own settings (often called Auto-start, App launch, Battery saver or
   Protected apps). The **Allow background activity** button opens the right page on the common
   ones, or the app's settings if it cannot. Allow auto-start and "no restrictions" for
   Dinacharya there. Android itself cannot make an app ring when the maker's software has
   force-stopped it.
   The one-tap "allow background" pop-up is deliberately not used: Google Play only accepts it for a few kinds
   of app (chat, safety, automation), not alarms.
5. **Sound.** An alarm tries the phone's alarm tone, then its notification tone, then its ringtone, then a built-in beep, so a missing or unreadable tone can never leave it silent; the vibration is tagged as an alarm so the phone does not mute it. If Android refuses to run the ringing service, the backup notification repeats its sound and vibration until you answer it, or until 5 minutes have passed (30 for the wake-up alarm), and then stops by itself. The checklist's **Alarm volume** line catches the alarm volume being turned right down and opens the phone's Sound settings.
6. If the phone never delivered an alarm, the Home card says so, and **Settings > Help > Copy problem
   report** includes when the last alarm was set, fired and rang, which tells us where it stopped.

### Library mode

For the library, a class or an exam. While **library mode** is on, **every alarm of the app only vibrates, with no sound**: the
wake-up alarm, the slot alarms, the bedtime question and the break and later-start timers. The questions are still asked (on
the screen and in the notification), and a slot set to a silent notification or to no notification stays that way. It is looked at at
the moment an alarm rings, so switching library mode on or off between an alarm being set and ringing is always right.

- **On Home** there is a **Library mode** card with a **Library mode** switch (on until you switch it off, no dialog), and **Settings**. While it is on the card says "On until 16:30" (or "On until you switch it off").
- **Focus and locks > Library and Quiet mode > Library mode** has the same, plus:
  - **Turn it on by itself at fixed hours**: choose the days, and **From** and **Until** (an end at or before the start runs into the next
    morning, and the settings say so).
  library mode lasts, and a library lock never ends before library mode does.
- A restart of the phone or an update of the app puts the ringer and the timers back in order.

## Phone use in slots

Optional (part of Pro), and **off** until you switch it on. It shows, on the live wallpaper and in the reports, when you picked up the phone during a slot
and how much of the slot you really gave to the activity.

**Switch it on:** Settings > **Phone use in slots** > **Show phone use during slots**. It needs **Usage access** (the same permission as the
phone use on Home); the card shows whether it is allowed and takes you to the place to allow it. With the switch off the wallpaper shows nothing
about phone use and nothing in the app behaves differently from before.

**Choose the apps that belong to an activity.** Under **Apps that are part of an activity** every activity type of your routine is listed
(Task, Rest, Meal, Personal), each with a **Choose** button: up to 40 apps for one activity type, and up to 40 activity types. The choice is
per activity type, not per slot: a notes app chosen for Study is part of every Study slot. **Dinacharya Minimalist Launcher itself is always part of
every slot** while the switch is on (looking at your day is not a distraction).

- **Other phone use** is time in any app that is not chosen for that slot's activity, while the slot is going on. Breaks and a put-off start are
  not part of the slot. Use less than 15 seconds apart (switching from one app to another) is one stretch. At most the newest 40 stretches
  are kept for a slot.
- **Focus** is the share of the slot's time with no other phone use. **Time devoted** is the slot's time without other phone use.
  **Longest focus** is the longest run inside the slot with none.
- **On the live wallpaper**, the card of the slot going on gets red marks on its bar at the times other phone use happened, and lines under the
  name: **NO PHONE USE · focused 25 min** while there has been none; otherwise **PHONE IN USE NOW · 4 min so far** (or **PHONE USE · 6 min**),
  then the latest two stretches with their exact times and the app used longest in each (**10:12 – 10:16  Instagram**, or **10:40 →** while it goes
  on), and **Focused for 12 min since** once the phone is put down. A slot that is over shows **· phone 6 min** after its activity when the
  phone was used for a minute or more. Nothing shows in a slot's first minute, and a crowded routine gets fewer lines.
- **In the reports** (see "Slot analysis" below) every stretch is saved with the day, so an older day can show the exact times too. Days saved
  before build 23 have no exact times; their analysis says so.
- **The Focus part of the score** and the suggestions use the same other phone use. With the switch off, or with no apps chosen, they count all
  phone use in a slot, as before.
- **Reset these settings** (at the end of Settings) also clears these choices. Your routine and reports are never touched.

## Insights, reports and PDF

Open **Insights > Reports > Open reports**.

- **Today:** the report so far. This is the only report in Free (with its PDF).
- **Week** (Pro): score trend, phone use per day, best and weakest slots and suggestions.
- **Days** (Pro): every saved day. Tap one to read the full report.

In Free, **Days** and **Week** show a short note and a "Pro" button (or the free-day offer) instead of the list; the **How each slot went** analysis, the habit cards
in Insights and the **Phone use in slots** choices show as locked lines the same way. Anything already chosen under Phone use in slots is kept and works again with Pro.

When a schedule day ends (from one wake-up to the next), its report is saved on the phone. It
shows each slot as kept, changed, skipped, no answer or not tracked; phone use by hour laid
over your plan; the top 5 apps; phone use inside task slots and in the hour before bed; sleep
planned against actual; planned against kept time; and suggestions.

**Score (0 to 100)** = Plan kept 40% + Focus 35% + Sleep 25%.

- Plan kept: kept counts 1, changed counts half, skipped or no answer count 0.
- Focus: how little of your task time went on the phone (35% of task time on the phone scores 0).
  Needs at least 10 minutes of task time. When **Phone use in slots** is on, time in the apps chosen for
  the activity does not count against it.
- Sleep: half for going to bed near the planned time, half for how much you slept.

A part that cannot be measured (alarms off, no usage access, bedtime not answered) is left out
and the other weights are scaled up, so it is never counted as a zero.

**Slot analysis.** On the report of today and of every saved day, between the sleep part and the slots table, **How each slot went** shows
four tiles (**Focus**, **Time devoted**, **Other phone use**, **Longest focus**) and a switch between **By slot** and **By activity**.
It is always shown; the apps you chose for an activity (see "Phone use in slots") only count when that switch is on.

- **By slot:** one line for every slot that ran, with its time, name, a short line ("Devoted 45 min · Other phone use 6 min") and a
  badge with its focus (75% and over is teal, 50 to 74 amber, below 50 red). A line opens to: the figures, a **Timeline** bar with red
  marks where other phone use happened, **Other phone use, with the exact times** (time range, app, length; the latest 40), and the apps used
  in the slot. Taken-off and not-yet-started slots are not listed; a footer says how many.
- **By activity:** the same for each activity type, adding the number of slots and the interruptions, and the apps used across its slots.
- Only one line is open at a time: opening another closes the one before.
- Without Usage access it says so instead of showing zeros. The PDF has the same analysis as **Focus, slot by slot** and a **By activity**
  list with bars (the dropdowns are for the screen; the PDF shows the figures).

**Suggestions and habits** come from plain rules on your own days (for example: a slot you
take off 3 times, a task slot where the phone eats a quarter of the time, late nights, phone in
the hour before bed). There is no AI service and no internet involved. A real language model
could be added later as an option.

**PDF.** Open a day, then **Save PDF** or **Share PDF** (mail, chat, Drive...). It is an A4 file
with the charts included.

## Google sign-in and Drive backup

**What it does (like WhatsApp's chat backup).** On the **Backup** tab you see the last backup
and its size, a **Back up** button, your Google account, **Back up to Google Drive**
(Never, Daily, Weekly, Monthly, or Only when I tap Back up) and **Back up using** (Wi-Fi only,
or Wi-Fi or mobile data). The backup holds everything: all routines and their days, activity
types, goals, notes, settings, today's changes, alarm answers and every day report. It is one
file in your Drive's private app space: it does not appear among your Drive files and only this
app can read it; each backup replaces the previous one. When you sign in on a new phone (or after
reinstalling) and a backup exists, the app offers to restore it. You can also tap **Restore from
Google Drive** at any time. Before restoring, what was on the phone is kept aside inside the app.
Automatic backups run in the background when the phone is online and the battery is not low.

**One-time setup in Google Cloud (about 10 minutes).** Google only lets an app sign you in
after its developer registers it. Do this once with your own Google account:

1. Open **console.cloud.google.com** and create a project (any name, e.g. "Dinacharya").
2. **APIs & Services > Library:** search **Google Drive API** and press **Enable**.
3. **Google Auth Platform** (older screens: **OAuth consent screen**):
   - **Branding:** app name "Dinacharya Minimalist Launcher", your email as support and developer contact.
   - **Audience:** user type **External**. Then press **Publish app** (to "In production").
     If you leave it in "Testing", add your Gmail under **Test users**, and Google ends the
     sign-in every 7 days. The app asks only for non-sensitive permissions, so publishing does
     not need a Google review.
   - **Data access:** add the scopes `.../auth/drive.appdata`, `.../auth/userinfo.email` and
     `.../auth/userinfo.profile`.
4. **Clients** (or **Credentials > Create credentials > OAuth client ID**): choose **Android**.
   - Package name: `app.dinacharya.launcher`
   - SHA-1 certificate fingerprint: `48:94:D3:1F:BE:2F:4A:60:ED:4A:B2:1F:E9:00:61:FE:3D:8C:E8:B8`

   That fingerprint belongs to the signing key included in this project
   (`app/signing/dinacharya.jks`), which every build uses, so it never changes. Nothing needs
   to be pasted into the app. Keep your copy of this project private, because anyone with that
   key file can sign apps as you.
5. In the app open **Backup > Sign in with Google**, pick your account and allow access.

**Sign in with a code (fallback).** If the account list does not open on a phone (for example a
phone without Google Play services), use **Backup > Sign in with a code**. It needs one more
client in the same project: **Create OAuth client ID > TVs and Limited Input devices**. Copy its
Client ID and secret into **Backup > Code sign-in setup (client ID)** (or into
`app/src/main/res/values/google.xml` before building). The app then shows a short code; type
it at google.com/device on any phone or computer.

**If sign-in fails** ("developer error 10", "UNREGISTERED_ON_API_CONSOLE" (code 8), or "the
sign-in screen closed without an account"), Google does not accept the app yet. The first two
mean the Android client from step 4 is missing, has a different package name or SHA-1, or was
created in a different project than the one where the Drive API is enabled. Open **Backup > Check sign-in setup**: it shows the package
name and the SHA-1 of the app actually installed, says whether that SHA-1 matches the one above,
and lists what Google Cloud must contain. The usual causes are: the Android client is missing, in
another project, or has a typo in the SHA-1; the consent screen is in "Testing" without your
Gmail under Test users; or the change was saved less than 5 to 10 minutes ago. The error code
Google gives is shown in the message and kept in **Settings > Help > Copy problem report**.

**Other copies.** Any day can still be saved or shared as a PDF from its report. Android's own
device backup also covers the app's data if it is on for your phone (the Google sign-in keys are
left out of it on purpose).

## Languages

**Settings > Language** (or the line on the welcome screen) lets the person pick **English, हिन्दी, मराठी, ગુજરાતી, বাংলা, தமிழ், తెలుగు, Français, Italiano, Русский, Deutsch, Español, Bahasa Indonesia, Português or العربية**;
Arabic (Modern Standard) lays the screens out right to left (the layout direction follows the language, `supportsRtl` is on);
the default, **Automatic**, follows the phone's language when the app has it and is English otherwise. The change shows at once.
Numbers, times and dates stay in 0-9 so a schedule reads the same everywhere. Names (Dinacharya, Pro, Google, Drive), the app names
on the phone and anything the person typed (slot titles, notes, group names) are never translated. "© 2026 | Developed by Code Avirata" stays in English.

How it works (so it can be corrected): the program's text is English. `Translator` (plain Java, tested) looks each text up in a
word list, `app/src/main/assets/lang/<code>.tsv` (`English TAB translation`; `{1}`, `{2}` mark a changing part such as a number or a
time and may move in the translation; `\n` is a new line). A long text with no entry is cut at line ends, sentence ends, colons,
bullets, commas and brackets and each piece is looked up. A pattern like `{1} apps` applies only to a number ("3 apps"), never to
somebody's words ("Social apps"). `Lang` (Android) applies it to every screen, dialog, toast and notification as they appear.
Sentences are written whole in the program (never glued from pieces) because word order differs between languages.

**The translations were written by Claude, not by native speakers (the eight European, Indonesian and Arabic files are in `tools/i18n`: `new_en.tsv` is the English source, `work2/<code>.tsv` the translations, `glossary2.md` the shared terms, `python3 tools/i18n/build2.py --check` validates and `python3 tools/i18n/build2.py` writes `assets/lang/<code>.tsv`; Portuguese is Brazilian, Spanish uses the informal tú, French the formal vous). Expect some awkward or wrong wording and have a native speaker
read them before a Play release.** To correct a word, edit the `.tsv` (or the matching `tools/i18n/work/<code>.txt` line and run
`python3 tools/i18n/build.py`, which rebuilds the six files; building replaces hand edits in the `.tsv`). `python3 tools/i18n/extract.py
app/src/main/java/app/dinacharya/wallpaper units.json` followed by `python3 tools/i18n/build.py --check units.json` lists English text in
the program that has no entry (identifiers and the Google sign-in error details are expected in that list). `LangFilesTest` loads the
six files and checks that marks match, digits are 0-9, the picker offers exactly the languages that have a file, and that about fifty
real put-together sentences (the video buttons, reports, the Pro page) come out with no English left. A new language is a new
`.tsv` plus a line in `Lang.LANGS`.

## Dinacharya Pro and ads

**Free:** the home screen, the tour, one routine with every slot feature, alarms, bedtime flow, a **to-do list for every slot** (also repeating
to-dos), **today's report** (score, phone use by hour and app, suggestions, and a PDF of it), backup and restore, the default Teal colours,
a short pause for **one app** and one lock on **one app**. The free version shows one ad at a time on the
**Home**, **Insights** and **Groups** tabs and on the report screen (see "Where the ads are"), and one short full-screen ad between "Well done" and the result after a run of Monk mode or a
study session of 45 minutes or more (only after a tap on "See my result", never when none is ready, at most one in 45 minutes after study; the rule is
`AdLayers.afterStudy`, tested). There are never ads on the home screen, the all-apps list,
an alarm, the pause and lock screens or in a PDF.

**Pro (through Google Play: Rs 49 a month, or Rs 499 once for life, as set in Play Console):** removes the ads, and adds

- **Goals:** a goal for a slot of your routine, with its own to-do list (see "Goals and streaks"). Goals that already exist keep working in Free.
- **Reports:** every saved day (with its PDF), the **Week** view and its suggestions, and the **deeper analysis**: the slot-by-slot analysis
  (**How each slot went**), the habit cards and phone use in slots. Free keeps today's report only; past days, the week and the analysis show a
  "Pro" mark and a short note, never an empty screen.
- **Pauses and locks:** pauses for any number of apps, strict pauses, daily limits and playful pauses; any number of locks, locked **groups** of apps and strict locks.
- **Routines and looks:** weekday, weekend and one-day routines, and the Sunset, Ocean and Graphite colour looks.

If someone had a second routine, goals, several paused or locked apps or a colour before, they keep them: nothing already made is taken away or
deleted. What Free cannot use is kept and works again with Pro (the pause and lock rows say "needs Pro").

**Open one Pro feature for a day, for two short videos.** Anyone who has not bought Pro can choose to watch **2 rewarded videos** (Google AdMob).
The second opens **the one feature that was asked for, for 24 hours**, and nothing else. **One feature is open at a time, and three can be opened in any
seven days** (`DayPass.VIDEOS`, `DayPass.WEEK`). **Study groups and an app without ads come only with Pro**, never with videos (`DayPass.BY_VIDEO`).
Each video watched to the end counts at once and stays counted for the rest of that day; a video that cannot be found never costs the ones already
counted. The offer is made in the "Part of Pro" message wherever a Pro feature is tapped, under the locked parts of Insights and the pause and lock
settings, and on the **Pro screen** and **Compare Free and Pro** ("Try one feature free for a day", which opens a list to pick from). When something is
open already, or the three of the week are used, the same places say until when. At most 12 videos a day (`AdLayers.DAILY_CAP`). The rule classes take
a mask with one bit per item (`DayPass.has(mask, item)`), so each feature is gated on its own; Pro (the purchase) opens all of them. Someone who had
opened everything with the older three-video offer keeps it until that day is over. The offer disappears when Pro is bought or ads are off in the build
(`ads_enabled`). Counting is in `VideoProgress.java` and the passes are kept in `PassLedger.java` (both tested).

**Where the ads are** (`AdSlot.java`, `NativeAdCard.java`; free version only, one on a screen at a time). Home: a banner after "what comes next".
Insights: a native ad between the day and its slots, and one at the end of the Analytics and Reports tabs. Groups: one between "This week" and "Your
preparation", never while study time runs. The full report: a low banner at the foot. An ad in the flow of a page is asked for only when its place comes
near the view, is as wide as the page with a height Google picks, rests while it is out of sight, and closes without a word when there is none. Native ads
have units of their own (`admob_native_insights_id`, `admob_native_groups_id`, format **Native advanced** in AdMob); when one is empty, or has no ad to give, the
page shows a banner.
There are no ads on the launcher itself, the study timer, alarms, pause and lock screens, and no app open ad: a launcher comes to the front all day.

**Ad layers (more earnings from the same video, without more videos).** `VideoPass` asks for the video from up to three AdMob
**Rewarded** ad units in turn, **the best paying first** (`admob_rewarded_id`, then `_2`, then `_3`; set a high eCPM floor on
the first, a lower one on the second and none on the third in AdMob, see "Earn from the app"). When nobody pays the first
price, the next layer is asked, so each video earns as much as it can and one is still found when the best price is not on
offer. A layer that had nothing is left alone for a while (90 seconds after "no fill", longer if it keeps failing, up to 8
minutes; 30 minutes for a wrong id; the last layer is always tried) so the next video does not wait for it again, and a layer
that does not answer in 10 seconds is skipped. **One video is loaded ahead of time** (while an offer is on screen, and the next
one while a video plays) and used for up to 50 minutes, so the video usually starts at once. Nothing plays by itself and there
are no ads on the home screen, the all-apps list, alarms, pause or lock screens. The rules are in `AdLayers.java` (tested);
the asking is in `VideoPass.java`. Layers with the test id or a repeated id are skipped, so the shipped build with the test
ids has one layer.

**When the day is up, what the pass opened closes and what was set up with it goes back to the free version.** The pass is a trial, so what was made
with it does not stay. When a pass starts, the phone takes a note of what existed for each feature (`PassReset.capture`);
when the pass has ended, whatever was added or switched on with it is removed or set back, and everything that was there
before stays as it was. Each item puts back only its own part: *more paused apps*: rules beyond the free one app are
removed; *strict pauses*: a pause that was made strict goes back to the short pause; *daily limits*: a limit set goes back
to none (or to the older limit); *playful pauses*: the kind goes back to the plain wait; *more locks*: extra locks are
removed; *more apps in a lock*: a lock holds one app again (or the number it held before); *strict locks*: a lock that
was made strict stops being strict; *Routines*: the weekday, weekend and other routines made are removed (those days use
the main routine again); *Goals*: the goals added (with their own to-dos) are removed; *a colour look*: that look goes back to the earlier one;
*saved days, week view, deeper analysis*: nothing is stored, so nothing needs to go back. Choices the free version allows are never touched, the main
routine is never touched, and having Pro (bought before the day ends, too) keeps everything. A message on the dashboard
says what went back ("Your video pass has ended ..."), and the Pro prompt, the Pro screen, the tour and the home settings say
beforehand that this will happen. The reset runs at the moment the day ends (a system alarm, `PassSettle`), after a restart,
and whenever the dashboard, the home screen, its settings or the wallpaper starts, so it does not depend on the app being
open; restoring a backup during a pass makes the restored settings the "before", so a restore is never undone by a pass. The
rules are in `PassReset.java` and `DayPass.java` (tested); the record and the note are kept on the phone next to the Pro
record, outside any backup, and a pass that is longer than a day or has not started yet counts for nothing, so setting
the clock back does not give a longer pass. (Passes kept by an earlier build, which could be one item for a day or three, are still understood.) The video needs a network connection and the consent form answered (a "No video right now"
message says so otherwise, and **Settings > Copy problem report** shows the last video result). Change
`DayPass.LENGTH_MS` (a day) for a different length.

- **See Pro** (Settings > Dinacharya Pro, and every "See Pro" button in the app: the pause and lock screens in
  the home settings, the report's older days and Week tab, the Pro prompts) opens one screen of its own with the offer of a free day, a **Compare Free and Pro** button, the two plans (**Subscribe monthly** and **Get lifetime Pro**, each with its price) and **Restore my purchase** (for a new phone, a reinstall, or a
  purchase made on another phone with the same Google account). The prices shown are whatever Google Play reports
  for `pro_monthly` and `pro_unlock`; the app does not hard-code them, so set them to **50** and **499** in Play Console (see "Pro purchase: monthly and lifetime").
- **The Free and Pro screen** (`CompareActivity`; the last page of the tour, and **Compare Free and Pro** on the Pro screen) puts everything the
  app does on one page, **Free** on the left and **Pro** on the right, in groups that open one at a time (Home screen and alarms, To-dos,
  Reports, Goals, Pauses, Locks, Routines and looks). A group shows what Free gives and what Pro adds, with a tick or a "Pro" mark on each line. The lines come
  from one table (`PlanTable.java`, tested), the same limits the app enforces, so the screen cannot say something the app does not do. Anyone who
  has Pro sees "You have Pro"; anyone else sees the free-day offer and **See Pro plans**.
- Ads: when there is no ad, its place closes without a word and is tried again after a minute, then after longer waits, only while it
  is near the view. **Settings > Copy problem report** includes the ad and consent
  status. A banner also sits at the bottom of the report screen (free only). Ads need a network connection and, where
  the law asks, the consent form answered; with the test IDs in `monetization.xml` Google serves test ads.
- The app checks Google Play for the purchase each time it starts. If Google Play cannot be reached,
  the last known answer is kept, so a bad connection never takes Pro away. A refund removes it.
- In Europe, the UK and some other places a Google consent form appears first, and **Settings > Ad
  privacy choices** lets the person change their answer.
- A **debug** build installed straight from GitHub (not from Google Play) has a **Pretend I have Pro**
  switch in the Pro page so the unlocked screens can be tried. The Play build does not have it.
- The money settings are in `app/src/main/res/values/monetization.xml`. `ads_enabled` = `false`
  builds a version with no ads at all.

## Firebase Analytics

The app can count three anonymous events (setup finished, Pro page opened, Pro bought with the plan) through Firebase Analytics. It is on from the
start, with a switch in **Settings > Support > Share anonymous usage numbers**. It stays dormant until the project has its Firebase file, so the app builds
and runs as before without it.

To turn it on:
1. In the [Firebase console](https://console.firebase.google.com) create a project (or use the Google Cloud project of the Play app) and add an **Android app** with the package name `app.dinacharya.launcher`.
2. Download **google-services.json** and put it in the `app/` folder (next to `app/build.gradle`), then commit it. The file holds public identifiers, not secrets.
3. Build as usual. The Gradle build sees the file and sets Firebase up. Events show in Firebase **Analytics > Realtime** within a minute on a debug build; reports take a day.
4. Merge the privacy text first (`docs/privacy.html`, `store/` files) and update Play's **Data safety** form (`store/data-safety-and-declarations.md`, "Firebase Analytics").

The events and their values are fixed in `TelemetryRules`; nothing the person writes, no names and no times are ever sent.

## Publish on Google Play

Everything below is something only the owner of the Google accounts can do. The code, the
build workflow, the privacy policy, the listing text and the graphics are ready (`docs/`, `store/`).

**Plan for the time it takes:** a Google Play developer account is quick, but a *personal* account
created after November 2023 must first run a **closed test with at least 12 testers for 14 days
in a row** before Google lets you publish publicly. Start that as early as you can.

1. **Create a Google Play developer account** at play.google.com/console (one-time US$25 fee, ID
   check, and a payments profile if you will sell Pro).
2. **Make your own upload key (once).** The test key in this project is public to anyone who sees
   the project, so it must never be used for Google Play.
   - Put this project in a **private** GitHub repository (**Settings > General > Change visibility**).
   - Open **Actions > Make my Google Play upload key > Run workflow**. When it finishes, download
     **my-upload-key** (kept for 2 days) and save `upload.jks` and `upload-key-secrets.txt` somewhere
     safe, such as a password manager. **If you lose this key you will need Google's help to replace
     it.** Delete the download from your computer afterwards.
   - In the repository open **Settings > Secrets and variables > Actions > New repository secret**
     and add the four secrets named in `upload-key-secrets.txt`: `UPLOAD_KEY_ALIAS`,
     `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_PASSWORD` and `UPLOAD_KEYSTORE_BASE64`.
3. **Put in your real ad and product settings** (see "Earn from the app" below). At least replace the
   test AdMob IDs in `monetization.xml`.
4. **Build the bundle.** **Actions > Build for Google Play > Run workflow**, then download
   **Dinacharya-play-bundle**, which contains `app-release.aab`. For every later update raise
   `versionCode` (and `versionName`) in `app/build.gradle`: Google refuses a number it has seen.
5. **Create the app in Play Console** (**Create app**: name, default language, App, Free). Then fill
   **Dashboard > Set up your app**: use the answers in `store/data-safety-and-declarations.md`
   (privacy policy, ads, content rating, target audience, data safety, foreground service,
   exact alarms), and `store/listing.md` plus the pictures in `store/graphics/` for the store listing.
6. **Turn on GitHub Pages for the privacy policy.** In the repository: **Settings > Pages > Source:
   Deploy from a branch > main > /docs**. A **private** repository can only do this on a paid
   GitHub plan; on the free plan make a second, public repository that contains only the `docs`
   folder. The policy is now at `https://dinacharya.codeavirata.in/privacy.html` (repository `codeavirata/Dinacharya`). The
   contact email in `docs/privacy.html` is `codeavirata.support@gmail.com`; change it there if it ever moves.
7. **Upload and test.** **Testing > Closed testing > Create track/release**, upload the `.aab`, accept
   **Play App Signing**, add your testers' Gmail addresses (or a Google Group), and send them the
   opt-in link. They must stay opted in for 14 days. The same `.aab` can go to **Internal testing**
   first (up to 100 testers, no wait) to try Pro, ads and sign-in on a phone.
8. **Make Google sign-in work for the Play build.** Google re-signs the app, so the Play version has a
   **different fingerprint** from the test APK. In Play Console open **Test and release > App
   integrity > App signing** and copy the **SHA-1 of the app signing key certificate** (also
   the SHA-1 of the upload key, for builds you install yourself from the bundle). In Google Cloud,
   open **Google Auth Platform > Clients > Create client > Android**, with package
   `app.dinacharya.launcher` and that SHA-1. Make one client for each SHA-1; keep the one for
   the test key too. Wait about 10 minutes. The consent screen must be **In production**.
9. **Apply for production** once the closed test has run its 14 days (Play Console shows a
   countdown and an **Apply for production** button), then choose countries and roll out.
   Google reviews the app; the first review can take several days.

**Things that will confuse you**

- The Play version and the test APK have the same package name but different signatures. Android will
  not install one over the other: uninstall one before installing the other (backup first).
- Google may ask for a short screen recording of the alarm ringing (for the foreground-service and
  full-screen declarations). `store/data-safety-and-declarations.md` says what to show.
- A launcher is the phone's home screen, so test it carefully on a real phone before a public release:
  several phone makers change how home apps are chosen, how the notification shade can be opened, and how
  apps behave in the background. The fallback screen and the **Change home app** button are there for that.
- Google Play requires apps to target a recent Android version. This project targets Android 16
  (API 36). Raise `targetSdk` and `compileSdk` (and the Android Gradle Plugin) when Google's yearly
  deadline moves on; the rules and dates are on developer.android.com.
- The Billing, Ads and consent libraries could not be downloaded where this project was written
  (see "Limits"), so the first online build is the first time they compile for real. If the build
  prints an error in `Pro.java`, `Ads.java` or `AdSlot.java`, copy it and send it to me.

## Invite server (Cloudflare Workers)

A tiny server in `server/` that holds invite codes so a friend who uses your invite code gets free Pro days (7 for the friend; for the person who invited, 7 days for each of their first 4 friends and 3 days for each of the next 6, at most 10 rewarded invites and 46 days in all; the app shows this schedule to the person). It stores only random ids, one-way hashes of ids and codes (see "Stable invite ids" below): no names, emails or phone numbers. It runs free on Cloudflare Workers (100,000 requests a day) with a D1 database.

1. Make a free account at dash.cloudflare.com. Note the **Account ID** (right side of the dashboard).
2. **My Profile > API Tokens > Create Token > Edit Cloudflare Workers** template, add **D1: Edit**, and choose your account as its resource. An account with no domains has nothing to pick for the template's zone permission (Workers Routes), so delete that policy. Copy the token.
3. In GitHub: **Settings > Secrets and variables > Actions**: add `CLOUDFLARE_API_TOKEN` and `CLOUDFLARE_ACCOUNT_ID`.
4. **Actions > Deploy invite server > Run workflow.** When it finishes, the Worker's address (`https://dinacharya-invites.<your-subdomain>.workers.dev`, now `https://dinacharya-invites.codeavirata.workers.dev`) is shown in the log. It is the one line `InviteClient.BASE` in the app; the invite link and every call to the server are built from it.
- Tests: `cd server && npm test` (no Cloudflare account needed).
- **SQL injection.** Every statement is a fixed text with `?` for the values, and the values are always bound (`prepare(...).bind(...)`); nothing a caller sends is ever part of the SQL text, and D1 runs one statement per call, so stacked statements cannot happen. The phone id and the code are also checked for their format first (a code is cleaned to A to Z and 0 to 9; a phone id is 16 to 64 letters, digits and dashes). `test/injection.test.mjs` fails if any `prepare()` is given anything but a fixed string, and runs the whole Worker on a real SQLite with about 1,300 hostile requests (quotes, comments, `DROP TABLE`, `UNION`, odd types, huge bodies, bad links), then checks that the tables are unchanged, no 500 came back and nothing hostile was stored. The Worker's own answers are JSON only, with `x-content-type-options: nosniff`; the website's pages are plain files served beside it (see "The website"), and no input of a caller is ever put in a page.
- Endpoints (POST, JSON, `device` = a random id the app makes): `/v1/code`, `/v1/check`, `/v1/redeem`, `/v1/status`, `/v1/active`, `/v1/claim`.
- **Stable invite ids (branch `feature/stable-invite-id`).** Before, a person was only the random id that an install makes, so deleting and installing the app again gave a new code, lost the rewards waiting under the old one, and let the same phone redeem another friend's code. Now every call may also carry `hw` (a SHA-256 hash of Android's `ANDROID_ID`, which a reinstall of this app does not change; only a factory reset does) and `acct` (a SHA-256 hash of Google's permanent account id, `sub`, kept only while signed in to backup). Both are made on the phone with a fixed text in front (`DeviceKey`); neither the id nor the email ever leaves the phone. The Worker adds each key it has not seen to table `idents` (`hw:`, `ac:` or `dv:` plus the hash) pointing at the person's id, so a new install of the same phone, or the same Google account on another phone, is the same person: same code, same rewards, cannot use their own code, and cannot redeem a second code (`who()` in `src/index.js`). A phone that only knows its random id (an older app) works as before, and a phone known only by its old random id keeps its old code. Ids that are not 64 lower-case hex letters are ignored. If the secret `ID_PEPPER` is set (GitHub secret of that name; the Deploy workflow puts it on the Worker), the stored keys are keyed hashes of those hashes, so the database alone says nothing about any phone or account: set it once, before the first phone sends its ids, and never change it. Deploy the server first and the app after it (the server accepts both). Not covered: a factory reset, or a new phone with no Google sign-in, is a new person; a person who signs in with a Google account that is already another person's code keeps the phone's own code (the account is only added as a way to recognise them). Tests: `server/test/invites.test.mjs` (the `ids:` lines), `DeviceKeyTest`, `InviteTest`.
- **`/v1/check` (build 90).** Says whether this phone could use a code (a real code, not its own, and the phone has not used one yet) and uses nothing up. The app asks it before it shows "A friend invited you", so a made-up link, or a real code a phone cannot use, shows nothing and is forgotten. When the server cannot be reached, or says "too many tries", the app keeps the code and asks again later (not more than every ten minutes).
- **Time gate (build 90).** `/v1/active` (the friend's phone says the app has been used on two days) releases the inviter's reward only when at least 18 hours have passed since the code was used (`MIN_ACTIVE_MS` in `src/index.js`); sooner it answers `early` and releases nothing, and the friend's app asks again at its next opening. This is a speed bump, not a wall: a person making fake friends can wait 18 hours once, for all of them together.
- **Rate limits (build 90).** Cloudflare's rate-limit binding (`[[ratelimits]]` at the end of `wrangler.toml`) allows 15 tries a minute per address and route for `/v1/check` and `/v1/redeem` and 60 for the other routes; over that the server answers **429** "Too many tries. Please wait a minute and try again." The counters are kept per Cloudflare location and are approximate, the address is the only thing an unsigned call has (phones on one mobile network can share one), so the numbers are generous. A limited address is still sent on to Google Play from a shared link, but its open is not counted. If the limiter is missing or fails the server carries on without it. If Cloudflare refuses the binding when you deploy (older Wrangler, or a plan without it), the Deploy workflow prints a warning, removes that part of `wrangler.toml` and deploys without limits.
- **The website.** The address itself is now a page, "Dinacharya by Code Avirata": what each part of the app does, with real pictures from an emulator, ten small interactive demos built from the app's own rules, and a Free and Pro table. The files are in `server/public/` (`index.html`, `privacy/index.html`, `404.html`, `assets/`) and Cloudflare serves them as static files; `wrangler.toml` runs the Worker first only for `/v1/*`, `/i/*` and `/health`, so the invite calls and links work as before and `GET /health` answers `{"ok":true,"service":"dinacharya-invites"}` (what `/` used to answer). `public/_headers` gives every page a strict content-security policy (scripts and styles only from the site itself, no framing, no forms), `nosniff`, no referrer and HSTS. The page loads nothing from another host and runs with JavaScript off (a still picture instead of the live home screen, and the pictures as a swipeable row). The tests (`server/test/site.test.mjs`, part of `npm test`) check that every file the pages name exists, that nothing is loaded from another host, that no page has script or style written inside it (the policy would block it), that the privacy page is `docs/privacy.html` word for word, and that the Worker leaves page addresses to the site.
  - The pictures are made by the emulator tour kept on branch `shots-run` (the `shots` build type in `app/src/shots`, run by its `shots.yml` workflow, which is not part of main) and turned into the small WebP files by `python3 tools/site/make_images.py PICTURES_DIR`; nothing in them is drawn by hand. The app shown in the pause and lock pictures is made up (it is called Reels). The invite code in the invite picture is an example.
  - `python3 tools/site/make_privacy.py` rebuilds the privacy page from `docs/privacy.html` (`--check` for a test), `python3 tools/site/make_og.py` redraws the link-preview picture, `python3 tools/site/gen_data.py` writes `assets/data.js` (the six ready-made days and the seven languages' words, from the app's own files), and `python3 tools/site/preview.py OUT` makes a one-file copy for a private preview.
  - The Play buttons use the "Get it on Google Play" badge picture (`server/public/assets/img/google-play-badge.png`), unchanged and with room around it as Google's badge rules ask; Google's own badge generator is the place to get a fresh copy or another language. The Play button works once the app's page is live. `run_worker_first` as a list needs wrangler 4.20 or later; the Deploy workflow (`deploy-invites.yml`) uses the newest 4.
- The shared link `GET /i/CODE` shows nothing: it counts the open for that code (table `clicks`: a count and the last time, only for a code that exists; nothing about who opened it; the programs that make link previews, such as WhatsApp's, are not counted) and answers **302** to the app's page on Google Play with `&referrer=invite_CODE`. The Deploy workflow runs `schema.sql` every time, so the new table needs no manual step. After a deploy, tap a link on a phone to see it land on Play.

## Earn from the app

Nothing here changes how the app works; it is the account setup that only you can do.


### Quiet mode

In **Focus and locks > Library and Quiet mode > Quiet mode**: rules that set the phone by themselves, made the way locks are made.

- A **rule** has a name, what the phone does (**Ring**, **Vibrate**, **Silent** or **DND**) and when:
  - **Time**: hours on chosen days (the same days and hours as a lock; an end at or before the start runs into the next morning),
  - **Activity**: while a slot of the chosen activity types is going on (a type such as Study, or "Any rest"), at any hour,
  - **Time + activity**: only when a slot of the chosen types is going on inside the hours,
  - and **Also in library mode**, so the rule holds whenever library mode is on.
- **Ring** turns the ringer up. **Vibrate** and **Silent** only turn it down (a ringer that is quieter already is left alone). **DND** switches
  Do Not Disturb on (priority only): notifications of other apps are held back and calls from people the phone allows still ring.
- When rules overlap the quietest wins (Ring, Vibrate, Silent, DND). A break, a skipped slot and the gaps between slots do not count.
- When no rule holds any more, the phone goes back to how it was, unless you changed the ringer yourself meanwhile. Do Not Disturb that you had
  on already is never touched. Up to 10 rules.
- **Silent** and **DND** need **Do Not Disturb access**; it is asked when you save such a rule, and without it the phone only vibrates. Nothing else
  is read.
- The older "put the phone on vibrate in library mode" choice became a rule for library mode by itself.

### Pro purchase: monthly and lifetime

1. Upload your first build (step 7 above), at least to **Internal testing**. Google only lets you
   create products for an app that already has a build with the Billing permission in it.
2. **The lifetime plan: Monetize with Play > Products > In-app products > Create product.** Product ID exactly
   `pro_unlock`. Name "Dinacharya Pro (lifetime)", a description, the price **Rs 499** (India; Play Console converts it
   for other countries, and you can edit each country's price), status **Active**. If you made it earlier at Rs 99,
   change the price to 499; people who already bought it keep Pro.
3. **The monthly plan: Monetize with Play > Products > Subscriptions > Create subscription.** Product ID exactly
   `pro_monthly`. Name "Dinacharya Pro (monthly)", then **Add base plan**: auto-renewing, billing period **Monthly**, price
   **Rs 49** (India), then **Activate** it. One base plan only. (Details in `store/data-safety-and-declarations.md`, section 8.)
   The app shows both plans on its Pro screen. Pro is on while either the lifetime purchase is owned or the monthly plan is
   running; if a monthly plan lapses, Pro turns off the next time the app starts online.
4. Finish the **payments profile** (Play Console > Setup > Payments profile) and your **tax**
   information, or the purchase will not work in production.
5. **Test both without paying:** **Settings > License testing**, add your own Gmail and your testers'.
   They get test purchases that charge nothing (test subscriptions renew every few minutes and stop after a few
   cycles, so you can see a plan lapse). Install the app from the testing track (a purchase only works for an app
   installed from Google Play).

### Ads (AdMob)

1. Make an account at admob.google.com and **Add app**: Android, say it is **not yet published** (or
   link it once it is listed), name Dinacharya.
2. Create the ad units: a **Banner** (the small ad on the dashboard) and **up to three Rewarded** ones (the "watch videos to
   open Pro features" choices; see "Ad layers" under Dinacharya Pro and ads). AdMob gives you an **App ID** (it looks like
   `ca-app-pub-1234567890123456~1234567890`) and an **Ad unit ID** for each (`ca-app-pub-1234567890123456/1234567890`).
   For the three Rewarded units set **eCPM floors** that fall: for example the first unit a high floor, the second a lower one
   and the third **no floor**. (AdMob: Ad units > the unit > eCPM floors; use the floors AdMob suggests for your countries,
   and look at the results after a few weeks, then move the floors. One rewarded unit with no floor also works, it just
   earns the average.) Do not put the same unit id twice.
3. Paste them into `app/src/main/res/values/monetization.xml` as `admob_app_id`, `admob_banner_id`, `admob_rewarded_id`
   (the top layer), `admob_rewarded_id_2` and `admob_rewarded_id_3`, then build again. Until you do, all are Google's test
   ones.
4. In AdMob open **Privacy & messaging** and create the **European regulations** message (the
   consent form the app already requests) and, if you want, the US states one.
5. In AdMob link your **payments** details and complete your address verification: AdMob pays out
   only when the balance passes its payout threshold.
6. **Never tap the real ads in your own app, and never ask friends to.** Google treats that as invalid
   traffic and can close the account. Until step 3 the app shows Google's **test ads**, which are safe
   to tap and pay nothing. **If you publish without doing step 3, the ads you ship are test ads and
   earn nothing.**
7. Tell Play about the ads (content: "Contains ads", Advertising ID, Data safety). The answers are in
   `store/data-safety-and-declarations.md`.

### Honest expectations

A small banner on three screens, and the optional video, earn very little until many people use the app, and only a small
share of free users ever buy Pro. Both pay better the more people install, so the closed test, a
good listing and real screenshots matter more than any setting here. Google takes a share of Pro
sales (and its rate has changed recently: see Play Console's **Fees** page for what applies to you),
and AdMob pays out only after your balance passes its threshold.

## Limits and what has been tested

The schedule engine (including weekday/weekend routines), alarm timeline, bedtime options, slot
editing, goals, streaks, type totals, reports, score, suggestions, usage counting, the Drive
backup and restore (against a pretend Google: sign-in, upload, replace, restore byte for byte,
damaged or foreign files refused) and the backup schedule are covered by automated tests. The
day poster that is the home screen, in all eight colour looks with the developer mark, the report pages, the PDF layout,
and the footer were rendered and inspected as images.

Also covered by tests: the alarm timeline (`AlarmPlanTest`), including the test alarm. The tests are in `tests/`; run
`./tests/run-core-tests.sh` (needs only a JDK) to compile the pure-Java core and run all of them. They cover the swipe
defaults, the pause rules and the pause challenges (sums, sentence matching, rounds, the way past), the snooze cost,
the midnight-to-wake-up scroll timing and the locked-group rules (daily windows, overnight windows, whole-day windows,
locks started by hand, Free against Pro, saving and loading groups), the video pass rules (one item for a day, the same
item for three days, a whole group for a day, stretching a pass, one at a time, a pass that is too long or not started yet
counts for nothing; every one of the 14 items opens exactly that item and no other, in the pause, lock and report rules),
what goes back to the free version when a pass ends (`PassResetTest`: each pause, lock, routine, goal and look item puts
back only its own part, a whole group puts back every part, an older one-item note is still understood, what was there
before stays, a second run changes nothing), the ad layers (`AdLayersTest`: the order of the ad units, leaving a unit alone
after it failed, never refusing a video because of earlier failures, how long a loaded ad lasts, the day's cap), the Strong
lock (`GuardTest`: which app is in front from Android's usage events, what is held and what never is, passes and strict
locks, and each single "look" of the loop: a cover is not put up twice, comes down when the lock screen or another app is in
front, Settings and Dinacharya itself are never held), the "Dinacharya is not your home app any more" rule (`HomeWatch`) and the first-run order
(welcome, setup, tour), the translation engine (`TranslatorTest`) and the six shipped language files (`LangFilesTest`), and, since 3.0,
the repeating to-dos and the way the wallpaper pages through a long list (`TodoRepeatTest`: every day, every other day, chosen days,
one copy per day, a renamed or removed slot, stopping a repeat, the 20-item limit, old saved lists still loading, finished items
scrolling up first, paging through the rest). The screens of 3.0 (the parts that open and close, the break box, the slot-start
screen) compile against the real Android library, but their layout, sizes and animations have not been seen on a screen.

Build 21 added tests for the day as it really goes (`LiveDayTest`, 116 checks): the schedule that Home and the wallpaper show when a start is put
off, a break is taken, the slot before is carried on, a slot starts or ends early, or the day is taken off (and that the saved plan is never changed); the
alarms that must not ring on a day off, in a break or before a later start; when "Finish early" is offered and what each answer does; the reports for early
starts and early finishes; and library mode (when it is on, when it ends, fixed hours that run past midnight). `WakeLockTest` (113 checks) covers the locks by time, by activity type and by both together, and in library mode, the quotes (a different one
each day, "another quote", your own line), the shake counter (the count, a sensor that never reports), the wake-up settings and how a day off is shown in
reports. `LangFilesTest` also checks that the new sentences (breaks, late and early starts, lock lines, library mode, day off), all 49 quotes and the sentences to type come out with no English left in all six languages, and that the sentences to start the day have no comma or full stop to mistype.
These are logic tests of the pure-Java part; the screens, the alarm ringing in vibrate-only, the phone's sensor and ringer, and the lock-screen display have **not**
run on a phone.

Build 23 added `SlotUseTest` (other phone use against the apps of an activity, joined stretches, focus, longest focus, a focus that is running, the 40-stretch limit,
a slot with a break, no permission), `SlotReportTest` (the slot and activity lines of the analysis, the timeline marks, the one-line-open rule
with thousands of random taps, saving and loading a report with its stretches, a 4000-round random check) and `HabitsTest` (the habit cards agree with the
old suggestion rules in 6000 random days, tones, heads and the "not enough days" case). `SlotUseTest` also covers saving and loading the per-activity apps. Tests and
language checks cover the new sentences in all six languages. The wallpaper marks and the PDF analysis were drawn to images and looked at. The settings card, the
dropdowns of the analysis (and the switch between By slot and By activity), the habit cards and the arrows that turn **have not been seen on a phone**: they compile
against the Android library, but their layout, sizes and animation are untested.

Build 24 added `SlotGoalTest` (a goal for one slot: which days and slots it counts, a slot renamed or skipped, a goal with no to-dos ticked by hand or by time and
not un-tickable once time did it, a goal with to-dos struck only when all are done, the to-do list of a slot as Home, the to-do box and the wallpaper build it, one tick
everywhere, older goals for a whole type, saving, loading and damaged lines) and `PlanScreenTest` (the Free and Pro table agrees with the limits the app enforces, and the
slot choices of the goal editor). `PassLedgerTest`, `PassResetTest`, `LauncherTest`, `GuardTest` and `LockTypeTest` were brought to the new rules: three videos open everything for a day and then it all goes back,
one paused app and one locked app in Free, today's report only. `LangFilesTest` checks the new sentences in all six languages. The wallpaper poster with goal headings and
their to-dos and the PDF were drawn to images and looked at. The new screens (the Free and Pro page, the goal editor with its to-do list, the locked notes in Insights,
the to-do rows with headings) compile against the Android library but **have not been seen on a phone**.

Build 26 extended `GuardTest`: the lock follows the settings (nothing runs while nothing is locked, a lock or a pause starts it, switching it off by hand stops it, an old saved config now loads with it on),
which permission is asked first and when the next one is, and the ways round the home screen replayed through the watcher's own pieces (Recents, App info > Open, a notification, a watcher that starts while the app is
already open, another launcher, an app whose group hides it from the list). `LangFilesTest` checks the new sentences in the six languages.

Build 25 added `AlarmWatchTest` (when an alarm counts as missed or lost, which ways of closing the app clear the alarms, when the wallpaper counts as in place or lost and when it is asked
for again), `AlarmChainTest` (the alarm planner followed day after day through eleven routine options, with skipped slots and a day off: the alarms come forward in time, once each,
and the wake-up alarm is there every morning; the marks of slots started early are dropped when the schedule changes) and `EarlySkipTest` (a day that starts early: the plan of both
days, the alarms and the bedtime choices; Finish early, Early sleep and Early wake offered in every slot; skipping a slot, also over slots that are off, the first slot and the one before
sleep; the report and the history). A fuzz run of random routines through the alarm planner found nothing wrong. The new screens and flows (the skip button, Early sleep, Early wake, the
wallpaper chip and card, the Missed alarm notification) compile against the Android library but **have not been seen on a phone**, and Force stop could not be tried.

The home screen's logic (search, the pause rules, the settings text, the pause counts in reports) is covered by
automated tests (`LauncherTest`). Its screens, the tour and its pictures are compiled against the real
Android 14 library; the tour's pictures were also drawn to images and checked. The home screen itself, the
live wallpaper, the first-start setup, the all-apps list (its slide-in and blur), the pause and lock screens with their
challenges, the group editor, the swipes and the alarm screen **have never run on a phone**: launchers differ between phone
makers, so expect a round of fixes there. The same goes for the **Strong lock** (the service, the cover and the lock screen it
brings up, on different phone makers' Android), and for the **rewarded video layers** (they were compiled against stand-ins for
Google's ads library and the sequences were run against pretend storage, never against real ads).

The whole app is compiled against the real Android 14 (API 34) library with no errors (the
project itself targets Android 16, API 36, whose library was not available there). The Google
sign-in, Google Play Billing, AdMob and consent libraries could not be downloaded where this was
written, so those parts were compiled against stand-ins that copy their published interfaces. The
three GitHub workflows (debug APK, Play bundle, upload key) have only been checked for correct
format, never run. A full APK could not be built there and the app has **not** been run on a real
phone, so expect a round of small fixes for: the new screens' look and feel on a real display,
swiping and dragging, the alarm sound and lock-screen screen, notifications and permissions
(**the alarms in particular must be tried on your own phone with the test alarm**), Usage access,
the real PDF writer, the first Google sign-in and backup against Google's live service, and
the Pro purchase and the ads, which only work for an app installed from Google Play.

### If the app closes unexpectedly

The app writes down what went wrong. Next time you open it, a yellow card on Home says so; tap
**Copy details** and send the text. You can also copy a report any time from **Settings > Help
and problem report**. Problems in background work (reports, backup, phone-time reading) do not
close the app: they are written down and that one job is skipped.

### Version notes

**1.0, build 119 (branch `theme_change`, not in main): the home screen and the launcher stay upright**
- `LauncherActivity` (the home screen), `WelcomeActivity` (what the icon opens) and `MainActivity` (the dashboard) are fixed to portrait (`android:screenOrientation="portrait"`), so they do not turn with the phone. The other screens (reports, PDF views, settings pages) still follow the phone's rotation setting. Android 16 can ignore an orientation lock on a large screen (a tablet or an unfolded foldable, 600 dp wide or more); on phones the lock holds.

**1.0, build 118 (branch `theme_change`, not in main): Insights has three tabs, Today so far, Analytics and Reports**
- **Analytics** (`AnalyticsTab`): the pills (Daily, Weekly Trends, Monthly, Custom Range), one card with "Plan kept" and "Focus", the figures of the period under it (Plan kept, Focus and the change in points), and the app audit. Daily shows bars (separate days); weeks, months and a custom range show a **wave**: two smooth lines with a soft fill, a gap where nothing was saved, and a touch or drag that picks a point and shows its figures in the line under the chart (`WaveChart`).
- **Reports** (`ReportsTab`): only the saved days. The week as seven score rings, today's report (free, with its PDF), the saved days newest first (each opens its own report; 14 shown, then "Show all saved days"), and "Export saved days (CSV)". The hero card, "Open Daily Archives", the export card and the big Pro card of build 117 are gone, because the two tabs repeated each other.
- **The curve** (`WaveMath`, tested by `WaveMathTest`, 18 checks): a monotone cubic, so the line never goes above the highest or below the lowest of its neighbours and a wave never claims a figure the days did not have.
- **Free and Pro (nothing moved):** free users see a dimmed example wave with a padlock and no numbers on Analytics, and padlock rows (dates only) for the saved days on Reports; today stays open. The tabs ask again each time they are drawn, so they close when a pass ends.
- 7 new lines in each of the 14 language files.

**1.0, build 117 (branch `theme_change`, not in main): Insights > Reports redesigned, with the weekly and monthly trends, an app audit and CSV export**
- **Reports tab** (`ReportsTab`, drawn in the app theme's colours): a row of pills (Daily, Weekly Trends, Monthly, Custom Range; the last three carry a crown while they are Pro), the hero card "Every day, saved" with the week as seven small score rings and a tick under each saved day, **Open Daily Archives**, then three Pro cards (trend chart, app audit, export) and where the person stands with Pro.
- **What is free and what is Pro (nothing moved):** today's report, its PDF and the score ring of today stay free. The other days of the week, saved days (`DayPass.REPORT_DAYS`), the weekly, monthly and custom views (`REPORT_WEEK`) and the audit (`ANALYSIS`) open with Pro or a video pass. While shut, each card shows what it holds, a padlock and an **example** drawn without numbers (never a made-up percentage); a tap opens the usual "Part of Pro" offer with the three-video day pass. The tab asks again each time it is drawn, so it closes when the pass ends (`PassReset`).
- **Numbers** (`ReportsStats`, plain Java, tested by `ReportsStatsTest`, 52 checks): the Monday-to-Sunday strip; the trend (the 7 days before today, 8 weeks, 3 calendar months, or a range of up to 60 days picked with two date dialogs) as pairs of bars, **Plan kept** and **Focus**, with the change in points (this week against last week, this month against last month, otherwise the period against the one before); the audit (task slots only, share of their time with no other app, the three apps that broke in most, phone use in the hour before bed).
- **Export:** "Export PDF / CSV" offers today's report as a PDF (free, as before) and every saved day as a CSV (Pro): one line a day, a header, a UTF-8 mark so spreadsheets read it right, and text that starts with `=`, `+`, `-` or `@` is made plain so it cannot run as a formula. `ReportProvider` serves `.csv` as `text/csv`.
- **Drawing:** `ScoreRingStrip`, `TrendBars` and `MeterBar` are small Canvas views (no libraries), mirrored for right-to-left languages, with spoken descriptions. `PerformanceActivity` takes `EXTRA_TAB` so the buttons open the week, the days or today directly. 35 new lines in each of the 14 language files.
- Not in this build, because the app has no such thing: "forecasts", a multi-day PDF, an Excel file, a "certified" PDF.

**1.0, build 116 (branch `theme_change`, not in main): the Library row "Settings" link was cut short ("Setting")**
- Cause: in the Library row the column that holds the switch and the link was measured narrower than the word, so the last letter was cut off at the card edge. The column now has a width of its own (at least 88 dp, never shrunk); the words beside it ("Library mode", "Silence notifications...") give way instead.

**1.0, build 115 (branch `theme_change`, not in main): "Share anonymous usage numbers" moved into About**
- The switch is no longer in the Settings menu (Support group); it is on the About page, under the support email. Same switch, same wording, same setting. The privacy page now says Settings > About.

**1.0, build 114 (branch `theme_change`, not in main): one bottom bar, install no longer counted as Force stop, Library row link**
- **Bottom bar:** Fluid Horizon now has the same bar as the other themes (the floating glass bar, a pill under the tab that is on), in its own colours. The hairline bar is gone (`HAIRLINE_BAR = false` in `MainActivity`).
- **Update is not Force stop:** Android reports "stopped to install a new version" with the same code as Force stop from App info. `Keeper.endedByUpdate` tells them apart by the description ("installPackage..."), so after an update the wallpaper gets its 20 seconds to come back, no "closed from App info" note is shown, no problem is recorded, and the report says "It was stopped to install an update."
- **Home, Library row:** the "Settings" link is its own row: the word on one line with a small arrow glyph after it (no "›" character, no number-width font feature).

**1.0, build 113 (branch `theme_change`, not in main): one design for every app theme, and "App colours" is now "App theme"**
- **One design:** the Fluid Horizon layouts (quiet cards with a hairline, compact menu rows, small capital headings, the calm Home and Routine, Insights tabs, Backup, Pro, Focus and locks, Settings menu, the Look page of build 112) now draw in **every** app theme (Dark, Light, Lemon, System default), in that theme's own colours. In code `Ui.modern` (always true) is the design; `Ui.fluid` now only means "the theme is Fluid Horizon" and is kept for what is drawn in its colours alone (its palette, ground, the alarm screen, the welcome, setup and tour screens, the walkthrough, the report skin).
- **Tab bar:** unchanged, it keeps each theme's own design (Fluid Horizon's hairline bar with a dot; the others' pill bar).
- **Colours that follow the theme:** `Ui.ACCENT_SOFT` is the soft tint behind accent words and icon discs (teal in Fluid Horizon, amber on Dark, grey on Light, lemon on Lemon); the teal-only tints of Home, Insights, Routine, Pro, Backup, Focus and locks and Settings now use it. `Ui.cta` is deep teal only in Fluid Horizon; in the others it is the theme's accent with its own words. Ticks on an accent fill use the theme's `ON_FILL`.
- **Renamed:** Settings > **App theme** (was App colours): the menu item, the page title, the row on the Look page and the Help topic, with the 14 word lists.
- **Library row on Home:** the "Settings ›" link is kept on one line.
- **Not run here:** none of these screens has been drawn or seen in the other themes.

**1.0, build 112 (branch `theme_change`, not in main): Home screen look, Look part, drawn from the picture the person sent**
- **What it is:** the Look part of **Settings > Home screen look** in Fluid Horizon now follows the person's screenshot, top to bottom: **LIVE PREVIEW** (a band across the whole screen with a hairline above and below; a teal dot and the label; the top of the home screen in a rounded frame that is open at the foot; under it a pill with a dot and what the preview shows, e.g. *Day sky · Graphite · Auto*), **THEME** (Light | Night | Auto), **BACKGROUND** (the looks in one row that slides sideways and runs to both edges of the screen, the line about the chosen one under it), **COLOURS** (four big swatches spread across the whole width, the chosen one ringed with a tick) and **APP COLOURS** (one bordered row with the palette icon, the name of the colours and a chevron). The headings are small, muted capitals; there are no cards.
- **Background tiles:** 100dp wide, 12dp apart; the picture of the look at a set height (126dp), centred; the chosen one has a teal ring and tint, a teal tick on the corner of its picture and its name in teal with a tick; a look that needs Pro has a teal **PRO** on the foot of its picture (not an amber pill beside its name). **Fluid Horizon** is two tiles, **Timeline** and **Sun arc** (the person's choice), both named *Fluid Horizon* with the second line under the name. This is the one thing that is not in the picture, which has four looks.
- **Display and Sleep screen parts** use the same small capital headings and no cards. The tabs and the Theme switch are 40dp high (they were 52).
- **Other app colours** (not Fluid Horizon) keep their old page.
- **Not run here:** no Android view has been drawn or seen (no phone or emulator here); the sizes were measured from the picture (the picture is of a screen with a wide margin on each side, so they are read as phone dp and may be off by a few dp).

**1.0, build 111 (branch `theme_change`, not in main): the sun arc is a look of its own, and Home screen look is a quiet page**
- **Why:** build 109 made the sun arc a *Layout* switch under Display, which changed the wallpaper, the lock screen, every preview and the sleep picker at once. The sun arc is one look of the home screen, not a setting of the whole app, and the Look page had become a pile of cards and long paragraphs.
- **Two looks, no layout setting:** the backgrounds are now **Simple, Fluid Horizon (Timeline), Fluid Horizon (Sun arc), Day sky and Scenic** (`DaySky.FLUID_SUN = 4`, both are free). The sun arc look is Fluid Horizon in every other way (colours, scene, lock screen, pause screen, drawer): `DaySky.isFluid()` stands wherever the code asked "is this Fluid Horizon?". `PosterRenderer.setStyle` picks the layout from the look (`SunRules.layoutOf`). The **Layout** control, `DayBackground.layout/saveLayout`, the `prefs/day_layout.txt` backup file and the layout lines of the 14 word lists are gone. The look is kept (and backed up) as the background, like the others.
- **Moved once:** a phone that chose *Sun arc* as a layout in build 109 or 110 now has the *Fluid Horizon (Sun arc)* look (`SunRules.fromOldLayout`, run by `FluidDefault.apply`; the old `day_layout` key is removed).
- **Home screen look, Fluid Horizon, redesigned to be minimal** (`SettingsPage.look`, `BackgroundPicker`): the preview sits on the page with one quiet line under it (*Fluid Horizon · Sun arc · Teal · Auto*), with no "Live preview" card. **Theme**, **Colours** and **Background** are plain parts of one column, each with a small title and no card around it (the Display and Sleep screen parts too), and **App colours** is a single row at the end. The five looks are one row that slides sideways (100dp wide each; the chosen one is brought into view); the two Fluid Horizon looks are both named *Fluid Horizon* with *Timeline* or *Sun arc* under them. The long paragraphs about Pro and Night are gone from the Fluid page (the PRO mark on a look says it). The other app colours keep their old cards.
- **Also in this build:** the wallpaper clears to black before every frame (`PosterWallpaperService.drawFrame`), so nothing of an earlier frame can ever show through, whatever a look draws.
- Checked by compiling and 81 unit-test suites (`DaySkyTest`, `SunRulesTest` and `FluidDefaultTest` changed), and by drawing the five looks' previews with the real poster code on a desktop. **Not run here:** none of the Android views (the Look page, the sliding row) have been seen on a phone.

**1.0, build 110 (branch `theme_change`, not in main): the wallpaper no longer draws over its own last frame (overlapping clocks and old looks showing through)**
- **What the person saw:** two clocks on top of each other (12:10 over 12:09 or 12:00), a faint light poster behind the night one (or the other way round), and on one phone the old Simple poster ghosting behind Fluid Horizon (23:26 over 23:23).
- **Cause:** a bug of mine in `FluidScene` (Fluid Horizon's backdrop). One `Paint` was reused for the gradient, the stars and the hills, and a paint keeps the alpha of the last colour it was given, which a gradient is multiplied by. The last star left it at about a fifth. The first frame was fine, but from the second frame on (the wallpaper and the home screen draw again every minute, on the same surface, which is not cleared) the whole backdrop was painted at about 22% over the previous frame, so each minute's picture stayed under the next. The hills were also drawn at about a fifth, which is why they looked so faint on the phone.
- **Fix:** the backdrop's paint is made opaque before each gradient (`FluidScene`), and the same for the three other gradients of the Fluid code that sit after a colour with alpha (the scrubber's trail, the sun arc's glow, the swipe knob). The mountains now have the strength they have in the design.
- **Why it was not caught:** every check here drew one new frame on a new bitmap, and the desktop stand-in for Android's canvas ignored a paint's alpha on gradients (Android does not). The stand-in now applies it, and a frame is drawn again over the same uncleared bitmap, which reproduced the bug and shows it gone. New `PaintAlphaTest` fails if a gradient of the Fluid code is drawn without making the paint opaque first.
- **Not run here:** the phone itself. The other looks (Simple, Day sky, Scenic) were drawn again and again the same way and do not show it.

**1.0, build 109 (branch `theme_change`, not in main): follow the written spec, one look everywhere, and the sun arc home layout**
- **Why:** build 108 followed numbers measured off the mockup pictures where the written spec gave other numbers, mixed old and new looks on one phone and left cards on the Home tab that the design does not have. Where the written spec and the pictures disagree, **the written spec wins** (the person's decision).
- **Wallpaper numbers (spec):** dark top colour `#081014`; frosted glass `#B8121E24` with a `#26FFFFFF` hairline (light: `#D9FFFFFF` with `#E5E7EB`); header and card start 24dp from the left, the card and the rows stop 56dp from the right; card radius 20dp, padding 16dp; rows 40 high with an 8dp dot, names 15sp, times 13sp; card name 20sp, its time 13sp, to-dos 13sp with 16dp boxes of 5dp radius; the 24-hour line 20dp from the right edge, 18% to 86% of the height, a 10dp node and a 12dp stem; credit 11sp. All of them are constants in `FluidRules` and are asserted in `FluidRulesTest`.
- **One look everywhere:** the first start after this build moves a saved *App colours* choice (Dark, Light, Lemon, System) and a saved *Background* (Simple, Day sky, Scenic) to **Fluid Horizon**, once (`FluidDefault`, rules in `FluidDefaultRules`, tested). After that the person's own choices are never touched: **Settings > Home screen look** switches back. Day sky and Scenic stay Pro.
- **Home tab (Fluid Horizon):** only the design's cards stay: Now, To-do, Library, the preview, and (only when needed) the warning, changes and set-up cards. The healthy **Next alarm** card, **Goals** and the rate card are not shown. The set-up card offers **Show me around** (the guided walkthrough) in place of **Take the tour**.
- **Quick card:** 24dp margins on both sides (the sun arc layout moves it to the right, see below). Tour art, the sheet cards (24dp) and the pill buttons (50 and 46 high) follow Fluid Horizon.
- **Sun arc, a second layout of the Fluid Horizon home screen** (`SunRules`, drawn by `PosterRenderer.sunScreen`): under **Settings > Home screen look > Display > On the home screen > Layout** choose **Timeline** (the default) or **Sun arc**. The sun arc has a glass **Phone use** pill at the top right (the total, and a bar for each of the 24 hours), the 62sp clock and the date at the left, a shallow arc with an amber sun that moves from the left end at 06:00 to the right end at 18:00 (it waits dimmer at an end outside those hours), and a rail with one entry for each slot: the time (13sp bold) over the name (15sp). The slot going on is bright with a bigger node, a stronger line under it and a knob that says *swipe right*; a skipped slot is struck out. A long day is packed closer (never under 36 apart); when it still does not fit, the finished slots from long ago go first, then the ones late in the day, and the night stays. The swipe-right and long-press shortcuts, the quick card and the walkthrough work from the entry going on exactly as they do from the timeline's card. The choice is kept on the phone (`day_layout`) and goes into a backup (`prefs/day_layout.txt`).
- **Not in the picture, kept from the timeline:** the sun arc has no 24-hour line at the right edge and no hourly strip under the clock (the picture has neither).
- **Where this build differs from the pictures, on purpose (the spec wins):** the clock is 62sp (the picture's is about 52); the sun is the spec's amber `#F59E0B` (the picture's is a paler gold); the backdrop is the Fluid scene, the same as the timeline's.
- Checked by compiling and 80 unit-test suites (new: `FluidDefaultTest`, `SunRulesTest`), and by drawing the real poster code on a desktop next to the picture (the entries, the sun and the arc land on the picture's positions). **Not run here:** none of the Android views (the Display picker, the quick card's new position, the walkthrough over the sun arc) have been seen on a phone.

**1.0, build 108 (branch `theme_change`, not in main): the home screen and quick card to the design, and the new guided walkthrough**
- **Guided walkthrough, new:** a spotlight with a teal ring and halo, a finger that shows each gesture (tap, swipe right, drag up and down, press and drag) and a frosted card with **STEP N OF 14**, **Back**, **Skip** and **Next →**, over the dashboard and the home screen. See "The guided walkthrough". It replaces the old ring walkthrough (`Walkthrough`), **and the old hints are gone**: the one-line "Got it" bars on each tab, the first-run flag that turned them on (`tab_hints_on`) and the hint chip on the home screen. The "?" beside a tab's title stays. The first run's "You're all set" message gained **Show me around**.
- **Home screen wallpaper** retuned to the design's measurements (header, strip, scrubber, slot rows, the card of the slot going on, the to-do list, the credit, the mountains and the sky).
- **Quick card:** swipe right on the slot that is going on, or hold it, and a frosted card floats over the day (Finish early, Take a break, Adjust time, Change plan, To-do, Library). **Change plan** and the to-dos run in place on the home screen; nothing sends you to the dashboard. A swipe or a hold anywhere else keeps its old job (the two shortcuts, the settings). **Fixed in this build:** where the slot going on is drawn was only known while the launcher drew its own picture, so with the live wallpaper in place (the usual case) the swipe and the hold could not tell where the slot was; the picture is now worked out once, unseen, for each touch.
- **List of all apps:** without the phone's blur the tint is the design's (`#D90B1418` by night, `#E6F5F6F8` by day).
- Checked by compiling and the tests (`WalkStepsTest` rewritten, `GestureMotionTest` and `GuidePlaceTest` new). **Not run here:** none of the Android views (the spotlight, the finger, the card, the quick card) have been seen on a phone; the finger's outline was drawn on a desktop to check its shape.

**1.0, build 107 (branch `theme_change`, not in main): Fluid Horizon across the whole app**
- **App colours:** a new set, **Fluid Horizon**, is now the default under **Settings > General > App colours** (the other four are still there). Night: a flat `#0B0C0E` canvas, `#14171A` cards with a hairline, teal `#2DD4BF`. Day: `#F5F6F8` canvas, white cards, deep teal `#0F766E`. It follows the phone's dark mode. Anyone who never picked colours gets it; anyone who picked Dark, Light, Lemon or System keeps that.
- **Screens restyled to the design:** the bottom bar (full width, hairline on top, teal tab with a dot under its name); **Home** (26sp greeting with the Day off pill on the right, the Now card with a teal "NOW · 09:00 – 11:00" pill, 22sp title, 8dp teal progress and a 2 by 2 grid of Finish early, Take a break, Change plan and To-do); **Routine** (solid pill for the routine that is on, hairline pills for the others, 26sp title); **Backup** (teal "Back up now"); **Settings** (dark-charcoal-to-teal Pro banner with a white "See Pro" pill, groups in the order Home screen, Focus and locks, Alarms and phone, General, one-line rows with a value on the right for Home app and Home screen look); **Focus and locks** (the four tiles as 20dp cards with a round icon, a chevron and their state, a summary card, a teal "Add a locked group" button); segmented controls (pill track, raised pill for the one picked); **Pro** (hero card, Monthly and Lifetime side by side with Google Play's own prices, "Best value", one teal button for the one picked); **Welcome** (sunrise, name, three promises on a card, "Get started") and the **Setup** picker (plain cards, teal checks, one teal button).
- **Over the home screen:** the lock (one glass card with the lock, "STRICT LOCK · GROUP", "Instagram is locked", time remaining in 32sp, "Ends at …", "Go back to your day"), the pause (a pill "MINDFUL PAUSE · APP", rings round the breathing circle, "Go back to your day" and a quiet "Open anyway"), the alarm (the twilight and hills behind it, 64sp light clock, a glass quote card, a teal "Start my day") and the sleep screen (midnight teal, teal/amber/coral/indigo marks) all use the same sky as the home wallpaper (`FluidBackdrop`).
- Not done: the strict lock has no progress bar (the lock does not know when it began); the Insights and Routine slot rows keep their present layout (they take the new colours, radii and fonts only); the feature art in Setup is hidden in this look.
- Checked by compiling and the tests (all suites pass). **Not run here:** none of the Android screens have been seen on a phone.

**1.0, build 106 (branch `theme_change`, not in main): Fluid Horizon, the home screen and the list of all apps (first pass of the new design)**
- **New look, the default:** **Fluid Horizon** is a fourth choice under **Home screen look > Background** (Simple, Fluid Horizon, Day sky, Scenic), free, and what a new install, and anyone who never chose, gets. Anyone who chose Simple, Day sky or Scenic keeps it. When a pass for Day sky or Scenic ends, the wallpaper now falls back to Fluid Horizon (it was Simple). It follows the Light, Night or Auto theme and the four colours (Teal is the design's own teal: `#2DD4BF` on night, `#0F766E` by day).
- **Home screen:** a large light clock and the date with the phone use so far, a strip of the hours of phone use, the schedule low on the screen (a finished slot struck out, the slot going on on a frosted card with its to-dos and phone-use lines, the rest as plain rows with a dot in the colour of the kind), and a thin **24-hour line down the right edge** with ticks every hour, labels at 00, 06, 12, 18 and 24, and a glowing mark at this minute. It is drawn by `PosterRenderer.drawFluid` with the numbers in `FluidRules` and the backdrop in `FluidScene` (twilight, still stars, three layers of hills; a dawn mist in the light theme). Nothing on it moves, so reduced motion needs no variant.
- **Swipe right over the day** (the lower part of the screen) floats the **quick card** (`SlotCard`): the slot, its time and progress, **Finish early**, **Take a break (10 min)** (or **Back to work** on a break), **Change plan for today**, **Slot to-dos** with how many are done, and the **Library mode** row. Finish early and Take a break are done on the spot with the code of the Now card; Change plan and Slot to-dos open the dashboard on that sheet. A swipe right higher up, and a swipe left, still open the two shortcuts. Press and hold still opens the home settings.
- **List of all apps:** with Fluid Horizon the rows are 52dp with 19sp names, the search is a glass pill at the bottom (where the thumb is), the A to Z strip is a **wave** (`WaveRail`): letters near the finger swing out to the left along a curve and the chosen letter sits in a pill at the peak. With animations off in the phone's settings the letters stay put and only the pill shows. **Dashboard** (the Dinacharya entry), **Locked** and **Paused** tags follow the names; locked and paused apps are dimmed.
- **Small differences from the design file:** the light theme's secondary ink is `#5B6472` (the file's `#6B7280` is 4.3:1 on the mist; this one passes 4.5:1); the "space at the bottom" setting is counted 5% less in this look, so the credit sits near the bottom as in the mockup; long press stays "settings" rather than opening the card; the app name reads "Dinacharya Minimalist Launcher".
- **Not in this pass:** the dashboard tabs, the sleep screen, the lock, pause and alarm screens, the welcome and setup screens, the look picker's own page and the Pro page (they keep their current look).
- Checked by compiling, the tests (`FluidRulesTest` new, the look tests changed for four looks) and by drawing the home screen on this computer with the real drawing code (dark and light, 24-hour and 12-hour, two colours). **Not run here:** the quick card, the wave and the new app list are Android views and have not been seen on a phone.

**1.0, build 105: anonymous usage numbers with Firebase Analytics, and the new name Dinacharya Minimalist Launcher**
- **New:** three counted events (`setup_done`, `pro_page_opened`, `pro_bought` with the value monthly or lifetime) through Firebase Analytics, on from the start, with **Settings > Support > Share anonymous usage numbers** to turn it off. The advertising ID is not used for it.
- **Active:** `app/google-services.json` (project `dinacharya-minimalist-launcher`) is in the project, so Gradle sets Firebase up. Without that file the build and the app would be as before, and every call would do nothing (see "Firebase Analytics").
- **Texts changed to match:** the privacy policy (new section, 9 December 2026), the store description and the Data safety notes. The line "Nothing is sent to the developer" now applies to backup only.
- **New name:** the app is now called **Dinacharya Minimalist Launcher** everywhere (the app name Android shows, the screens, the texts in the other languages, the store text, the privacy policy and the site). The package name `app.dinacharya.launcher` and the short name "Dinacharya" (as in "Dinacharya Pro") are unchanged.
- Checked by compiling and the tests (`TelemetryRulesTest` new, 75 suites in all). **Not run here:** the Firebase library is not available on this computer, so the Gradle build with the file, and the events in the console, have not been seen.

**1.0, build 104: the Pro check goes on after the first one, the Pro page shows what Google Play says, and the watcher and the sleep screen use less battery**
- **Pro check:** the app asks Google Play what the account owns when the home screen is opened again (at most once in five minutes), and asks again up to three times, 20 seconds apart, when Play gives no clear answer (no connection, Play busy). An unclear answer still changes nothing. When Play clearly lists no plan, Pro goes off and a notice says **Pro has ended**. Before, the check ran only when a screen opened for the first time or when **Restore my purchase** was tapped.
- **Pro page:** a line shows what Play last said for each plan (lifetime and monthly: owned, not owned, pending, or no answer with its code). It is there so a refund that does not clear Pro can be traced to Play or to the app.
- **Battery, the watcher of the strong lock:** while the same app has been in front for 15 seconds and nothing is being held, it looks about once a second (900 ms) instead of 2 to 3 times a second. A new app is looked at quickly again, so a lock shows within about a second. Nothing else about the locks changes.
- **Battery, the sleep screen:** the stars twinkle about four times a second, not ten.
- **Not done:** running the watcher only in the time windows of the locks. The rules (activity types, library mode, limits, quiet times) make that too easy to get wrong without a phone to try it on.
- Checked by compiling and the tests (`ProCheckTest` new, `GuardTest` extended, 74 suites in all). **Not seen on a phone:** how much battery this saves has not been measured (compare Settings > Battery > Dinacharya before and after).

**1.0, build 103: the sections of Focus and locks open again; a restore brings back the background look, and under a strict lock everything except the locked groups**
- **Cause found (from a problem report of build 102 on a phone):** opening one section of **Focus and locks** (Locked apps, App pauses, Library and Quiet mode, Phone use in slots) put its card on the page, but took it out of the wrong place first, so Android refused it with "The specified child already has a parent". Build 100 turned the app closing into the message "This page could not be drawn" but did not remove the fault, which was in the code since the page was split into sections. It is now taken out of the page it stands in. Checked against stand-ins that keep Android's two rules for it (`ReparentTest`: the old way fails with the same message, the new way works). **Not seen on a phone:** the page itself cannot be opened here.
- **Restore while a strict lock holds:** the whole home and focus settings were skipped (the colours and text size of the list of all apps, swipes, hidden apps, pauses, phone use), and the message still said the settings came back. Now they all come back, and only what makes the lock stays as it is: the locked groups and the strong-lock switch. The message says so when that happened ("except your locked groups: a strict lock is holding now, so they were left as they are"). Without a strict lock holding, a restore is as before.
- **The background of the schedule (Simple, Day sky, Scenic) is now part of a backup.** It is a setting of its own, apart from the routine, and no backup held it: after a restore, a new phone or cleared app data the schedule came back on the flat Simple look, with its plainer type. It is saved with the backup now and put back by a restore. A backup made before this build does not have it, so a restore from one leaves the choice that is on the phone; choose the look again under Settings > Home screen look, and the next backup keeps it.
- **What a new install looks like:** the Simple background in the Teal colours, with the theme on **Auto** (light by day, the night colours when the phone is in dark mode). It started on Night before. A routine that is already saved keeps its theme, and so does a restore; to switch a phone that is on Night, use Settings > Home screen look > Auto.
- Checked by compiling and the tests (`RestoreLockTest`, `ReparentTest`, `BackupStyleTest` and `DefaultLookTest` new, 73 suites in all).

**1.0, build 102: on Day sky and Scenic the © Developed by mark is at the bottom, under the sun path**
- **Reported:** with the morning scene on (a day with few slots), the mark stood right under the last slot, above the sun path. That was how build 99 left it on the two Pro looks (Simple already had it at the bottom).
- **Fix:** when the sun path is drawn on **Day sky** or **Scenic**, the mark now sits at the bottom of the screen, under the path, the tiles and the hills, as on Simple (in light text over the hills in Day sky, on its small dark chip in Scenic). The path and its scene are centred in the space between the last slot and the mark. A little room was kept above the mark so the line "Add slots in Routine to plan this day" never touches it on a short screen.
- **Unchanged:** Simple; a day with more slots, where there is no room for the path (the mark stays under the list, as designed); the list moving to another day; the mark switched off (the path then has the space down to the bottom, as before).
- Checked by compiling, the tests (`DayPathTest` extended, 69 suites in all) and pictures of the poster drawn on a computer with the app's own drawing code (Simple, Day sky and Scenic; 2, 3, 4 and 5 or 6 slots; light and dark; three screen heights), compared with build 101 pixel by pixel where nothing should change. **Not seen on a phone:** the wallpaper itself cannot be run here.

**1.0, build 101: the sleep screen follows Early sleep and Early wake, not only the schedule**
- **Cause:** the sleep screen read only the saved schedule. Early sleep is applied on top of it as the day goes (the slot before Sleep ends now and Sleep begins now), which the Home card and the wallpaper's poster already followed, so choosing Early sleep did not bring the sleep screen up until the planned bedtime.
- **Fix:** the sleep screen now reads the day as it is going, as they do. It also comes up from the moment you answer "I am going to sleep" at the bedtime question, even when nothing could be cut short (a gap before Sleep, a slot taken off), because that answer is written down with its time.
- **Early wake:** the next day starts now and the night ends, as before, and the earlier records of going to sleep do not bring the screen back (tested). If the sleep screen stays after Early wake on a phone, send the problem report from Settings, Help.
- Still the schedule: with nothing said, the screen comes up at the planned bedtime and ends at the planned wake-up, as before.
- Checked by compiling and the tests (`SleepRunTest` new, 69 suites in all). **Not seen on a phone:** the wallpaper itself cannot be run here.

**1.0, build 100: Settings screens no longer close the app when one part fails; the home app question asks once a day**
- **Reported:** opening Lock or Quiet mode in Settings closed the app, and the app kept asking to be made the home app. **The exact cause of the closing was not found:** it could not be reproduced (no phone or emulator here), and the code of those screens reads sound. The crash text the app saves when it closes (shown the next time it opens, with a Copy button) would name the line; build 100 makes the likely causes harmless and records any new one.
- **Settings (Focus and locks, Home screen):** each part (App pauses, Locked apps, Library and Quiet mode, Phone use in slots, Home app, Shortcut, App list, Hidden apps) is now drawn on its own. If one cannot be drawn, a short note stands in its place and the cause goes to the problem report; the other parts and the app keep working. If the whole page cannot be drawn, a plain message is shown. A part now finds its own frame instead of counting the views before it.
- **Library mode** (in Library and Quiet mode) opened as an empty form (blank times, the switch showing Off even when library mode was on). It now shows how library mode is set as soon as it opens. Found while reading the screen; not the reported closing.
- **Home app question:** "Dinacharya Minimalist Launcher is not your home app any more" came back every time the dashboard was opened again (for example after Android's permission pages, the system home-app dialog, or tapping outside the question). It is now asked once, and again no sooner than a day later, however it is answered. The card on the dashboard's Home tab and the "Make this your home app" button stay until it is put right, so it is still one tap away. The question is not drawn on a screen that is closing.
- **Settings tab (the menu and its pages):** a page that cannot be drawn (Home screen look, Alarms, Permissions, Help, Feature guide, About, App colours) now shows a short note and the way back, and every row and Allow button runs on its own, so one that fails tells you and writes the cause down instead of closing the app. Each part of the problem report is made on its own, and the email of a report falls back to copying it for any failure.
- **After a crash, an abrupt close or Force stop:** Force stop (from App info) cancels every alarm and job the app had set. The alarms, the wallpaper look-out and the strong lock were already set again when the home screen, the dashboard or the health job came up; now **Quiet mode** is too. Before, a phone left silent or on Do Not Disturb by a quiet rule when the app was stopped stayed that way until the dashboard was opened (the home screen did not look). The cloud backup job is set again the same way. A home screen that fails to draw still has the alarms, wallpaper and quiet rules looked after. What no app can do: while the app is stopped nothing runs, so a phone stopped in the middle of a quiet rule stays as the rule left it until the app is opened, for example by pressing Home.
- **Strong lock:** if a phone refuses the declared service type, the lock service now starts as a plain foreground service instead of stopping without ever starting (which Android ends with a crash).
- Checked by compiling and the tests (`SettingsSafetyTest` new, checked to fail on build 99's code; 68 suites in all). **Not run on a phone:** none of the Settings screens could be opened here.

**1.0, build 99: a morning scene fills the empty space of a day with few slots**
- A day with only a few slots left most of the screen empty. On all three looks (**Simple**, and the Pro looks **Day sky** and **Scenic**), the space under the slots now holds a **morning scene**: a greeting for the hour (Good morning, afternoon, evening or night), the path of the sun from the wake-up to bedtime with the sun where the time is now, clouds, three hills in the colour of your look, and three tiles: time **awake**, time **until bed** (or **until wake-up** while Sleep goes on) and **sleep tonight**. Before the wake-up and from bedtime on, the sun waits at the end of the path as a pale disc and the greeting is Good night. On a day that is only the wake-up and Sleep it also says "Add slots in Routine to plan this day".
- It is drawn only when the room under the last slot is big enough (it grows smaller as the room does), so it goes away as slots are added and never appears on a full day, while the list scrolls or while the plan changes day. A hidden Free time is not a slot of it. On Simple the © Developed by mark stays at the very bottom, drawn over the hills in light text; on Day sky and Scenic it stays under the list as before.
- Checked by compiling and the tests (`DayPathTest` new; 67 suites in all) and by drawing the real code on a desktop for 2 and 3 slots, a full day, the night look and another colour, on all three looks (different font from a phone's). **Not yet seen on a phone.** The words are English in every language for now.

**1.0, build 98: an empty new routine no longer stretches Sleep to 23 hours**
- **Cause:** a new routine with only the wake-up alarm and Sleep gave Sleep the other 23 hours 30 minutes, past the app's own 4 to 12 hour limit for Sleep.
- **Fix:** **Based on > Empty day** now starts with the wake-up alarm (30 min), a hidden **Free time** and Sleep (8 hours), 24 hours in all. Free time is never drawn or counted (Routine list, Home, wallpaper, share picture, report rows, Insights and goal lists skip it); the day total stays 24 hours. A slot you add or lengthen takes its time from Free time first, then from Sleep; a slot you delete or shorten gives it back to Free time while Free time exists. Under 10 minutes Free time is used up: its minutes go to Sleep (up to 12 hours; any rest to the slot before Sleep) and it never returns, and from then on the ordinary Sleep rules apply. Template routines and copies have no Free time.
- A routine already saved with a 23-hour Sleep is **not** changed. An older app version reading a routine that has Free time would misread its alarm code, so going back to an older build is not safe for such a routine.
- The label was "Wake-up and sleep only"; it is now **Empty day**.
- Checked by compiling and the tests (`EmptyDayTest` new, with 400 random sequences of adds, resizes and deletes; `BareRoutineTest` rewritten). **Not yet run on a phone:** the Routine screen, the Based on list and the Home day list were compile-checked and read, not seen.

**1.0, build 97: seven more ready-made days, and a new routine can start from any template**
- **Seven new templates**, each a full 24 hours with Sleep of 6 to 9 hours: **Exam day** and **Revision week** (in the **Exam Specific** group), and, in **Everyday**, **Office day** (with the commute both ways), **Work from home**, **School day**, **Weekend and holiday** and **Homemaker**. College and Working professional are as before. The first run still offers the same four exam preparations. There are thirteen now (`RoutineTemplates`).
- **New routine > Based on** also lists every template ("Template: Office day"). A recurring or a one-time routine can start from one, and the name fills in from the template unless you typed your own. Activity types a template brings (for example Exam) are added to the routine.
- Not added: a night-shift day, because the app's tests and screens assume the day starts between 4:00 and 7:30 in the morning and that was not checked for a 5:00 PM start.
- Checked by compiling and by the tests (`NewTemplatesTest` new; `ShareTest` and `FirstDayTest` updated for the thirteen; 65 suites in all). **Not yet run on a phone:** the longer "Based on" list and the name that fills in are compile-checked and read, not seen. The new words are English in every language for now.

**1.0, build 96: the guided walkthrough**
- **Guided walkthrough** in **Settings > General**: ten steps on the real Home, Routine, Insights, Backup and Settings screens, with a ring round the place, a short card and Back / Next / Skip. It is opt-in (nothing changes in the first run), changes nothing and saves nothing. See "The guided walkthrough".
- Step 4 rings the **Change plan** chip on the Now card instead of opening the Change plan sheet as the mock-up showed, because the sheet needs a slot that is running and the walkthrough has to work at any hour.
- Checked by compiling and by the tests (`WalkStepsTest` new: the ten steps, the way through them, that each place a step points at is marked on the right screen; `VocabularyTest` also reads the new words; 64 suites in all). **Not yet run on a phone:** the ring, the card's position and the scrolling are drawn by Android views that were compile-checked and read, not seen.

**1.0, build 95: one vocabulary, one New routine sheet, a clearer Home screen look and Focus and locks**
- **One vocabulary on every screen.** The same thing now has the same name everywhere: **Wake-up alarm** (it was start-of-day, wake-up and first alarm), the **alarm switch** on a slot (it was a bell), **Category** (Task, Rest, Meal, Personal, Sleep) and **Activity type** (never "sub type"), **Break** for pausing a slot (**Rest** stays only a category), **Insights** for both the tab and its screen (it was Performance), **Phone use** (it was phone time, screen time and phone today), **Skipped** for a slot dropped for today (it was taken off), **Started late** and **Today only** in sentence case, **Wallpaper** for the live picture and **Home screen** for the launcher (no more "poster"), and **Charcoal & Amber** for the app's dark colours (the wallpaper look keeps **Graphite**). The English side of every translation file was renamed with it, so the translations are kept; a native speaker should still look at them. New words in the screens below are in English until they are translated. `VocabularyTest` reads every string in the app and fails when a retired word comes back.
- **One New routine sheet** replaces **＋ Weekend routine**, **＋ New** and **＋ One day only**: a **Recurring** or **One-time** switch, **Repeat on** day chips or a **Date** (Today, Tomorrow, Choose date…), and **Based on**. Nothing about how routines are kept changed. See "Weekday, weekend and other routines".
- **Home screen look** is three parts with a switch (Look, Display, Sleep screen), nothing folded away, the Sleep screen previews larger. See "The Home screen look page".
- **Focus and locks** is an overview of four tiles with their state, with each section on a page of its own and a Back to the overview. The locked-group editor keeps all its choices; its headings are now small section labels.
- Checked by compiling, by the tests (`VocabularyTest` new, `BareRoutineTest` extended for one-time and day-chip routines; 63 suites in all) and by reading the screens' code. **The new screens (the New routine sheet, the three look parts, the Focus and locks overview) have been compile-checked but not yet run on a phone.** The pictures made on a desktop use a different font from a phone's.

**1.0, build 94: day backgrounds for the schedule, and a new routine starts with wake-up and sleep**
- **Two new backgrounds behind the schedule, both Pro:** **Day sky** and **Scenic**, chosen in **Settings > Home screen look > Background** (Simple, the flat poster, stays free and is the default, so nobody sees a change unless they choose). The sun moves across the sky through the day, the four colours drive the sky (Graphite has a slate one), and Night changes only the schedule panel. See "Background behind the schedule". The Pro pass has 17 items now (the two backgrounds are items 16 and 17; a video for one opens only that one).
- **New routine:** the New routine box starts on "Only wake-up and sleep" (the wake-up alarm and Sleep, 24 hours in all, starting when the first routine does). Copying an existing routine is still the other choice. A routine for one day is unchanged (it still starts as a copy of the usual day).
- Checked by compiling, by the tests (`DaySkyTest` 110 checks, `BareRoutineTest`, the 17-item checks in `LauncherTest`, `PassLedgerTest` and `PassResetTest`; 62 suites in all) and by drawing the real code on a desktop for the four colours, light and night panels, six times of day and three screen sizes, with a different font from a phone's. Not yet on a phone. The words in the new Settings card and the New routine box are English in every language for now.

**1.0, build 93: the day report on the wallpaper while you sleep**
- A new wallpaper screen from the start of the Sleep slot to the wake-up time: the day's score, slots, most used apps, social media, calls and a tip, over a night sky. Three screens: **Starry sky** (Teal, free, the default), **Dusk hills** (Sunset look, Pro) and **Aurora** (Ocean look, Pro), or **Off**. Chosen in **Settings > Home screen look > Sleep screen**, with a preview of each. A tap on the home screen then opens the full report. See "Sleep screen".
- Calls are the Phone app's time on screen (the call log is not read). The words are English in every language for now. The drawing has been checked by compiling, by the tests of its rules (`SleepReportTest`; 60 suites in all) and by drawing the real screen code on a desktop at four phone sizes (with a different font from a phone's), not yet on a phone.

**Swap and "Start it now" begin at the moment you press them (no build number yet)**
- **The gap.** Change plan already began at the minute you pressed it (the minutes before stay as they were). **Swap** counted from the slot's planned start instead, so on a slot that was already running it gave the minutes already gone a new name, "first 30 minutes" counted from the slot's start (all of them already over), and **Swap places** moved the done minutes too. The same went for **Start it now** on an alarm answered late.
- **Now.** Swap names trades only what is left of the slot, and the minutes you ask for count from now. Swap places leaves the done part where it was and trades the rest of the slot with the other one, which then begins at once. The sheet says "Starts now, at 7:55" (Swap names) or "From now, at 7:55, what is left of this slot and the other one trade places" (Swap places), and "Rest of the slot (80 min)" replaces "Whole slot" when some of it has gone. The same on the alarm screen.
- **Only slots that have not begun can be traded.** A slot that is over, or going on, is no longer in the list (trading it would have renamed minutes that are done). A slot that is running trades only with one after it.
- **Unchanged:** a trade made before the slot begins, or in its first minute, is exactly what it was; trades saved by the older app still read the same. The trade is saved with the minute it was made (one extra number on its line in the day's changes).
- Not translated yet: the new note under Swap places (English in every language).
- Tests: `SwapFromNowTest` (46 checks; 58 suites in all). The checks fail when the fix is taken out.

**Website at the server address (no app build; the app is unchanged)**
- `GET /` on the invite server used to answer a line of JSON. It now shows "Dinacharya by Code Avirata": a one-page site with the app's logo, real pictures of each screen (taken from the app on an emulator, not drawn), a short live home screen, ten small demos built from the app's own rules, a Free and Pro table, and the privacy policy at `/privacy/`. Files are in `server/public/`; the Worker serves them as static assets and still answers `/v1/*`, `/i/*` and `/health` itself, so invites work as before. See the invite server section.
- The page runs with JavaScript off, loads nothing from another host, and its policy (`server/public/_headers`) blocks inline scripts. New checks in `npm test` (`server/test/site.test.mjs`).
- Nothing is live until the Deploy workflow runs on main with the new Cloudflare token.

**1.0, build 92: the invite code stays the same after a reinstall**
- Same code as build 91 plus the stable invite ids (README, "Stable invite ids"): the app sends the invite server a one-way hash of the phone's Android ID and, when signed in, of the Google account's ID number, so a reinstall keeps the same invite code and cannot claim another friend's code. Build 91 was made before this code, so Google Play needed a new number. Deploy the server first, then the app (the server accepts both).

**1.0, build 91: the invite server moved to the `codeavirata` Cloudflare account**
- The server address in the app (`InviteClient.BASE`, from which the invite link is built too) is now `https://dinacharya-invites.codeavirata.workers.dev`; the old one had the owner's name in it. Nothing else changed. The new account's database starts empty, so codes made on the old server are gone: a phone asks the new server for its code the first time and gets a new one. Builds 87 to 90 still call the old address and stop working when it is switched off.

**1.0, build 90: invite safeguards (server asks before the offer, time gate, rate limits)**
- **The offer is checked first.** "A friend invited you" is shown only after the server answers `/v1/check` with yes (`InviteOffer`, `InviteCheck`, `InviteClient.check`). A refused code (not a real code, the phone's own code, a phone that already used one) is forgotten (`InstallReferrerReader.clear`), so a link someone made up by hand shows nothing. No answer (no network, server down, 429) shows nothing and keeps the code; it is asked again later, not more often than every ten minutes, and again at once if the screen went away while the server was asked.
- **"Too early" is not "used".** `/v1/active` now answers `early` for the first 18 hours after a code was used. The friend's app (`InviteSync`) marks the server as told only when the answer is ok and not early (`InviteClient.released`), so it asks again at its next opening until the reward is released.
- **Rate limits** on the server (see the invite server section), with a 429 sentence the invite screen shows.
- **Server sentences translated.** The four server sentences ("That code is not valid.", "You cannot use your own code.", "This phone has already used an invite code.", "Too many tries. Please wait a minute and try again.") are in the Hindi, Marathi, Gujarati, Bengali, Tamil and Telugu files (by hand, not checked by native speakers); they showed in English before.
- **Not built: Play Integrity.** Checking that a request comes from the real app, installed from Play, on a real phone needs a Google Cloud project linked to the Play Console and a service-account key kept as a secret in Cloudflare, and Google's library in the app; only the owner of the account can create those. Until then the server cannot tell a real phone from a program that makes up phone ids, so fake friends are limited only by the time gate and the rate limits.
- Tests: `InviteTest` (check, 429, early, released, the ten-minute wait) and the server's 72 checks (a fake limiter for 429, per route and per address, a limiter that fails, the 18-hour gate); 57 suites in all, each rule also checked by breaking the code on purpose.

**1.0, build 89: a clearer Routine tab, a sheet for changes that start tomorrow, and an invite link that goes straight to Google Play**
- **When a change to today is refused (build 88's rule).** Nothing is saved, the screen goes back to the saved routine, and a sheet comes up (`SaveTomorrowDialog`): **Save this change from tomorrow?**, which started slot is in the way, a box **Your change** listing up to three lines of what the change is (a new name `A → B`, `Lunch: 60 min → 45 min`, `Deleted: X`, `Added: X`, the start of the day, a new order; `+ N more` after three; `RoutineDiff`), and **Save from tomorrow** or **Discard** (a tap outside does not close it). Saving from tomorrow saves the change as the routine from now on and keeps today exactly as it was by making a one-day routine for today (named "... (today)") from the saved one, with today's Change plan edits and skip marks kept for it. When today already follows a one-day routine, or Strict routine is on and today cannot be kept, the sheet only explains, with OK.
- **The Routine tab, redesigned.** The "More tools" card is gone. The title has two round buttons (long press shows their names: **Templates** and **Share**). **Templates** opens a sheet with every ready-made day in two groups, **Exam Specific** (UPSC Civil Services, SSC / Banking, Board exams, JEE / NEET) and **Everyday** (College, Working professional, and **Sample day**, which replaces "Reset to sample"), each with what it is, when it starts and the shape of the day as a bar in the five colours of the kinds of slot (slots of the same kind next to each other are one run). **Share** opens a sheet with **Send my routine**, **Share my day as a picture** and **Paste a routine**. Choosing a template still asks first and can be undone (`RoutineSheets`, `RoutineTemplates`).
- **Exam Specific on the Routine tab.** A new person sees the four exam days as tiles at the top (name, "Wakes at 5:00 AM", the day's shape). **Hide** hides the section only for the rest of this session while the person still has no schedule of their own: it comes back when the app is opened again. A schedule of their own means the slots are no longer the sample day (a slot renamed, resized, added or deleted, another routine, a routine for a date, or a template taken); changing only the start time does not count. Once there is one the section is gone for good, even if the routine is set back to the sample day (`FirstDay`, pref `first_day_done`).
- **Invite friends: one Share button.** The WhatsApp, Telegram and Copy buttons are gone; the phone's share sheet is the way to send the message. The link in the message goes to the invite server, which counts it and sends the friend straight to Google Play (see "Invite server"). Nothing is shown and nothing needs a tap.
- **The code reaches the friend's app.** After an install from Play the app reads, once, the referrer Play kept (`invite_CODE`) through the Play Store service, the same call Google's install-referrer library makes, without adding the library (`InstallReferrerReader`, `ReferrerCode`). The code is kept and offered once in a sheet, **A friend invited you**, which says what the friend gets and that the inviter earns days once the friend has used the app on two different days; **Get 7 days of Pro** uses the code, **Not now** leaves it filled in on the Invite friends screen. It works only for an app installed from Google Play with the link, and it has not been tried on a phone.
- Translated into Hindi, Marathi, Gujarati, Bengali, Tamil and Telugu in `assets/lang` by hand, not checked by native speakers.
- Tests: `RoutineDiffTest`, `FirstDayTest`, `ReferrerCodeTest` (57 suites in all, each also checked by breaking the code on purpose), `LangFilesTest` checks the new sentences, and the server has 51 checks in build 89, 72 from build 90 (the click statement and a barrage of SQL-injection attempts are run against a real SQLite). The new screens and the Play referrer call have not been run on a phone.

**1.0, build 88: today's started slots can no longer be changed from the Routine tab**
- **The gap.** Changing the routine in the Routine tab changed the day that was running, so a slot you did not want to do could be renamed, shortened or deleted there, and the day (and its report) followed. Today is meant to be changed with Change plan, Continue, Swap, Finish early and Day off on Home, which keep a record.
- **The rule (on for everyone, free).** When the Routine tab saves, every slot of the running schedule day whose **start time has passed** may not change: not its name, length, type, activity, alert or start-of-day mark, and not its start time (so the day's start time, the length of any slot before it, or adding or moving a slot before it, are refused too). It does not matter whether alarms are on, whether the slot has an alert, or whether anything rang: the clock decides. Slots that have not started, every other day, the other routines, notes, goals and settings save as before. After midnight the day that began yesterday is still the running day until its own end, so all of its slots are locked until then (`RoutineLock`, `RoutineGuard`).
- **A day to set up.** For 24 hours after the **first** time the setup is finished (not when it is replayed, and not on a phone that finished it in an older build), the started-slot lock is off, so a new person can arrange the routine on the first day without being stopped. The Strict switch still applies. A clock put back before the setup time gives no grace.
- **When it is refused.** Nothing is saved, the screen goes back to the saved routine, and a bar says which slot has started and to use Change plan on Home. The bar has **FROM TOMORROW**: it saves the change as the routine from now on and keeps today exactly as it was by making a one-day routine for today (named "... (today)") from the saved one, with today's Change plan edits and skip marks kept for it. The button is not offered when today already follows a one-day routine. (Build 89 replaces the bar with a sheet.)
- **Strict routine (Settings > Alarms > Strict routine, free).** Off by default. On, nothing of the day that is running can be changed from the Routine tab, started or not; changes for tomorrow and later are never blocked, and FROM TOMORROW works the same.
- **Also fixed on the way.** Editing a routine that today does not use (the weekend routine on a weekday, say) used to throw away today's Change plan edits and skip marks, because the saved routine's signature changed. Today's are now kept when today's own schedule is not changed.
- **The history.** An allowed edit that changes the slots of the running day (one that only touches slots that have not started, or one made in the first day after the setup) is noted as `planedit` in the history. The report does not show it yet.
- **Not covered.** Setting the phone's clock back makes a started slot look not started yet; restoring a backup, and a Pro video pass that ends and puts the routine back, still replace the routine.
- Translated into Hindi, Marathi, Gujarati, Bengali, Tamil and Telugu (by hand, not checked by native speakers).
- Tests: `RoutineLockTest` (54 suites in all; the rules were also checked by breaking the code on purpose and seeing the tests fail), and `LangFilesTest` checks the new sentences.

**1.0, build 87: invite friends, routine templates, sharing, and the new words in six languages**
- **Invite friends** (Settings > Support). Your code, and one button to share it (the phone's share sheet). A friend who enters it gets 7 days of free Pro at once; you get 7 days for each of your first 4 friends and 3 days for each of the next 6 (46 in all), once the friend has opened the app on two different days. The free days open everything like Pro and add up; when they end the phone goes back to what it was (no purchase is touched, and video passes are separate). The screen shows the schedule openly. Everything goes through the invite server (see "Invite server"); if it cannot be reached the screen says so and nothing else in the app notices (`InviteActivity`, `InviteClient`, `InviteSync`, `InviteDays`, `InviteActive`, `Pro.addInviteDays`).
- **Invite link.** The link in a shared invite goes to the Worker, which counts it and sends the friend on to Google Play with the code attached (a web page with buttons was tried first and dropped: it needed a tap); the app also opens its invite screen from `dinacharya://invite/CODE`.
- **Routine templates.** Routine > **Templates** (round button at the top): UPSC, SSC / Banking, Board exams, JEE / NEET, College, Working professional. Each fills the whole 24 hours; you can undo it (`RoutineTemplates`).
- **Share and paste a routine.** **Send my routine** (in the Share sheet) sends the slots (name, start time, slots; not the look, goals or alarms) as a message with one line of code; **Paste a routine** reads such a message, or the web app's plain text (`RoutineShare`).
- **Share my day as a picture.** Routine > **Share** (round button at the top) > **Share my day as a picture** draws today's slots as a 1080 by 1920 image in the colours of the chosen look and opens the share sheet (`DayCard`, `DayCardLayout`).
- **Languages.** The new texts are added to the Hindi, Marathi, Gujarati, Bengali, Tamil and Telugu files by hand in `assets/lang` (do not run `tools/i18n/build.py`: it would drop the entries that were added to those files directly). They have not been checked by native speakers.
- Tests: 53 suites (`InviteTest`, `ShareTest`, and `LangFilesTest` now checks the new sentences); the server has 24 checks.

**1.0, build 86: restoring a backup that Google Drive marked as spam**
- **The cause.** Drive sometimes marks a backup file as "malware or spam" by mistake, and then refuses to download it: Restore said "Download failed (This file has been identified as malware or spam and cannot be downloaded.)" and changed nothing.
- **The fix.** When Drive answers that (and only that), the app asks once more, saying it accepts the warning, which Drive allows for the owner of a file. The backup is the app's own file in its hidden space. Any other error is still shown as before (`CloudDrive.download`).
- Tests: `CloudTest` has a pretend Drive that flags the file (51 suites in all).

**1.0, build 85: rate on Google Play, and Light, Dark or System default for everyone**
- **App colours for everyone.** Settings > App colours now offers three looks, all free: **Dark** (Graphite & Amber), **Light** (White & Black, until now part of Pro) and **System default**, which follows the phone's own dark mode and changes with it. The choice is kept across restarts, as before, and each tile is a small preview of the look. The wallpaper keeps its own Light, Night and Auto look (`Ui.COLOURS_SYSTEM`, `Ui.phoneNight`).
- **Rate on Google Play.** Settings > Support has **Rate Dinacharya**, and About has a button, both opening the app's page in the Play Store app (or on the web when it is not there). Home shows a small card offering the same, only after the app has been used on 5 different days and a week has passed since the first; **Not now** puts it away for two weeks, a second **Not now** or a rating puts it away for good. The card asks nothing about whether the person likes the app, as Google Play's rules require (`RatePrompt`, `RateApp`).
- **Send feedback.** Settings > Support has **Send feedback**, and About has the button and the address: the phone's email app opens with a message to codeavirata.support@gmail.com, with the app version, Android version, phone model and language at the end. Help > Problem report has **Email problem report**, which puts the whole report in the message (Copy problem report is still there). The app sends nothing itself; with no email app on the phone, the address and the message are copied instead (`SettingsPage.mail`, `SUPPORT_EMAIL`).
- Translated into Hindi, Marathi, Gujarati, Bengali, Tamil and Telugu.
- Tests: `RateTest` (51 suites in all).

**1.0, build 132 (branch `simple_mode`, not in main): Simple style and calm wallpapers**
- A style choice after the welcome (Simple or Routine), a switch in Settings, six built-in calm wallpapers and extra ones from the website. See "Simple style and calm wallpapers".
- Existing users stay in Routine, alarms untouched. Simple has no alarms, slots, day reports or Insights.
- New screens only (`ChooseActivity`, `CalmGalleryActivity`, `SimpleHomePage`), built from the app's own look (`Ui` tokens); the existing screens are not changed except for the **Style** row in Settings and the tab bar showing three tabs in Simple.
- Privacy: the wallpaper list and a chosen picture are plain downloads from the app's own website; no ID is sent.

**1.0, build 131: updates inside the app**
- **What it does.** When the dashboard comes up, the app asks Google Play (in-app updates) whether a new version is there, at most once every 6 hours. If there is, Google Play's own sheet offers it, the download runs in the background, and the app restarts to finish it the next time the dashboard comes up. It asks at most once in 2 days and 3 times for one version (Google Play's own automatic updates carry on after that). Only an update marked **critical (priority 5)** in the Play Console is a full-screen update that is offered every time.
- **When it stays out of the way.** Never during a Monk mode run or an alarm, and never from the home screen, the app list or the wallpaper: only the dashboard looks.
- **Settings > General > App updates** looks now and says what it found ("Up to date", "Update found", "Ready to install"). No card on Home, so the Fluid Horizon design is unchanged.
- **Where it works.** Only on a phone where the app came from Google Play. A test APK (GitHub Actions) has nothing to update from, and the row says "From Google Play".
- **Privacy.** Only Google Play's own question about this app; nothing of the person's data is sent by this code.
- Tests: `UpdateRulesTest` (when to look, when to ask, three offers a version, critical updates, never during Monk mode or an alarm, a clock set back).

**1.0, build 84: a slot you changed in the middle, answered on the right part**
- **The cause.** A slot you change while it runs ("Change plan") is several parts with one number: the time before, the new plan, and what is left. Several answers looked up "the slot" by its number alone, so they landed on the first part (long over) or on the whole slot, and a second change wiped out the first.
- **The alarm at the rest of a changed slot** (the 11:30 question of a slot changed at 10:00, say). **Continue** now carries on the replaced task, not the slot before. **Rest first** shows the wait on the rest, not as a late start of the earlier part. **Skip** takes off only the rest, and the next slot begins. **Change plan** again keeps the first change. **Swap** keeps what was done before. An alarm for a later part that nobody answers shows **No response** (`LivePlan`, `NoResponse.untilPart`, `Ev` answers now name the part: `src@plannedStart`; older ones read as before).
- **On the Home card.** **Finish** on the replaced task or on the rest of a changed slot works (finish, rest, start next). A second **Change plan** keeps the first. After **Adjust time**, **Change plan** begins when you pressed it, not later by the minutes that were added (changes are now applied in the order they were made: `Overrides` keeps an order number, older files read as before). **Continue** while waiting and then **Finish** no longer leaves "Delayed start" on until the Continue time ends. **Finish** on a break at the end of a carried slot hands over to the next slot, and a break that is going on when you Finish ends then, so it cannot come back if the slot is carried on later. **Finish** in the first minute of a slot was ignored (the slot went on, and the next slot's alarm was silenced): it now shows that slot for one minute and hands over (`LivePlan`, found on the emulator).
- **Not offered, on purpose** (the saved plan cannot show them, and they did nothing or did the wrong thing): **New activity** under **Finish** on a slot that began early; **Continue** under **Change plan** on a slot that began early, on a slot that is itself carried on, and on a part that never ran (its time was a wait).
- **Left as it was:** **Change plan** on a slot that began early renames the whole slot, including the minutes already done (the saved plan has it starting later). Two parts next to each other with exactly the same name become one part, so a carry-on written for the first one then ends with the joined part. Swap on a part that is being carried on can show the old name until the carry ends. Day off and the break-over notification buttons were not tried again.
- Tests: `PartsTest` (50 suites in all). Plan changes checked in combination (every answer at the alarm of every kind of part, and every action on the Home card, two and three in a row) and on an Android 14 emulator.

**1.0, build 83: the slot card and the buttons on an alarm notification**
- **Break and Finish did nothing on the Home card after "Change plan".** A slot changed while it runs is several parts with one number (the time before, the new plan, what is left). The card put a break on the first part (long over) and cut the first part when you finished or carried on, so after a change of plan the break never showed, and a finished slot kept running on the card while the app already counted the next one as begun. They now go to the part that is going on (`LivePlan.partAt`, `LivePlan.lastPartBefore`).
- **The card was up to half a minute late.** The card draws whole minutes, to the nearest one, so a Break, Finish, Back to work, Start or Day off pressed in the second half of a minute was drawn from the next minute. Something that has already happened is never drawn later than the minute the card is in.
- **The buttons were missing from the alarm notification on a new install.** Android 14 and later do not let the ringing service run until "Alarms & reminders" is allowed, so the alarm is shown as the backup notification. That one had no buttons. It now has the same ones as the ringing notification (`NoticeButtons`): **Start now** and **In 10 min** for a slot; **Back to work**, **+5 min** and **Stop** for a break that is over; **Stop** for the rest. Pressing one also removes the backup notification and its repeating sound.
- **Left as it was:** alarms still come late (up to a few minutes) until "Alarms & reminders" is allowed, which Android decides, not the app. After "Adjust time" in a slot, a later "Change plan" in the same slot begins the new plan late by the minutes that were added.
- Tests: `CardAtOnceTest`, `ChangedSlotCardTest`, `BreakEndTest`, `NoticeButtonsTest` (49 suites in all). Checked on an Android 14 emulator with exact alarms off and on.

**1.0, build 82: Home always shows your day, also right after a Force stop**
- **The cause.** From build 80 (and, after twenty seconds, before it) the home screen opened Android's own *Set wallpaper* preview half a second after it started whenever the live wallpaper was gone. After a Force stop the wallpaper is always gone, so pressing Home showed a system screen over the launcher, with the phone's default wallpaper behind it, and it looked as if the launcher had not come back.
- **The fix.** The home screen never opens Android's preview by itself any more. It starts at once, paints your day itself while the wallpaper is gone (`WallpaperWatch`, `Keeper.lastEndWasForceStop`), and shows the button **Bring back your day wallpaper**.
- **The wallpaper is still required.** The first-start setup asks for it, and the dashboard (opened from the app icon) opens Android's preview when the wallpaper is gone: at once, and again after ten minutes if you turned it down (once a day when it was never set), after the home-app question if that is also open (`MainActivity.askForWallpaper`). The Home tab keeps its card and the home screen its button until it is back.

**1.0, build 81: build 78's fixes and build 80's force-stop help, together**
- Back from build 78 (see its notes below): alarms that stay on screen, a changed plan that begins when you change it, the Home card showing the new plan at once, and the first-timer changes. Together with build 80's help after a Force stop.
- **Not back: the optional wallpaper.** The live wallpaper is required again, as in build 77: the setup asks for it, and the home screen asks for it again when it is lost. The "optional wallpaper" paragraph and the "No thanks" texts of build 78 are not part of this build (the work is kept on the branch `preview/first-timer-and-slot-fix`, commit `1920cf3`).
- Made as the build-78 commits (without `1920cf3`) put back on top of build 80, so the history shows each change.

**1.0, build 80: after a Force stop, the app helps you get your home screen back**
- On some phones, closing the app from App info (**Force stop**) also switches the Home button back to the phone's own launcher with its own wallpaper. Android decides that, not the app, and the app cannot start itself again afterwards. What the app can do now:
  - **A card that stays.** While Dinacharya used to be your home app and is not now, the Home tab shows *Dinacharya is not your home app* with *Make it my home app* and *Stop asking*. It does not go away for a day after *Not now* like the pop-up does.
  - **Plain words.** The pop-up and Settings > Home app now say that some phones switch back to their own launcher after Force stop, and what to tap.
  - **A report that tells.** The problem report has a *Home app* part: which launcher Home opens, whether Dinacharya was the home app before, whether Android's home role is held by it, and how the app last ended.
  - **No plain wallpaper for 20 seconds.** After a Force stop the launcher used to wait 20 s for Android to put the live wallpaper back (it does so after a crash or a memory clean-up, never after Force stop). It now knows the last end was a Force stop (`Keeper.lastEndWasForceStop`, Android 11 and later) and paints its own day poster and asks for the wallpaper at once (`WallpaperWatch.status` with `forceStopped`).

**1.0, build 79: build 77 again (build 78 taken back)**
- Build 78 was rolled back: the code is exactly build 77's, with a higher build number (79) so Google Play accepts it as the newer upload. Everything build 78 held (alarms that stay on screen, a changed plan that begins when you change it, the first-timer changes, the optional wallpaper) is kept on the branch `preview/first-timer-and-slot-fix` (commit `2a7e75a`, the old main) and can be brought back with `git revert` of this commit.
**1.0, build 78: alarms that stay on screen**
- **The banner stays until the alarm is answered.** With the phone in use in another app, the alarm showed a banner without Android's full-screen setting (build 77 took it off to avoid two windows). Android hides such a banner after a few seconds, and the alarm went on ringing with nothing on screen to answer it. Now the notification carries the setting in that case too (`AlarmSurface.carriesFullScreen`: not only when locked): Android shows one **sticky banner** instead of a window, and opens the question itself if banners are turned off for the alarm. The app still opens nothing on top of what you are doing.
- **Shown at once.** From Android 12 a ringing service's notification may be held back for up to ten seconds unless it has buttons; a break that is over, the bedtime question and the plan question had none, so the sound came first and the banner late. The notification is now marked `FOREGROUND_SERVICE_IMMEDIATE`.
- **Buttons on every alarm.** A break that is over has **Back to work**, **+5 min** (only while two minutes of the slot are left, `SlotPlay.canExtendBreak`) and **Stop**; the bedtime and plan questions have **Stop**. Stop silences the alarm and leaves a quiet notification with the question one tap away. A break-over alarm nobody answers for five minutes now leaves that quiet note instead of vanishing.
- **Settings > Alarms** says how the last alarm showed (over the lock screen, a banner that stays, or in the app), and the two checklist lines (**Alarm screen over the lock screen**, **Alarm pop-up allowed**) now say what they do for an alarm while you use another app.

**1.0, build 78, slot times: a changed plan begins when you change it**
- **Change plan on a slot that is running starts now.** The minutes you ask for ("Gym for 30 minutes") used to be counted from the slot's planned start, so a late start or an unanswered alarm ate into them (09:30 to 11:00, answered at 09:50, Gym for 30: Gym showed 10 minutes). Now the plan stores a **start offset** (`Overrides.Edit.from`, saved as one extra column only when there is one) and `Plan.plan` splits the slot into **before / new plan / rest** (`ReplaceFromNow` works out the numbers). The example gives *No response* 09:30 to 09:50, **Gym 09:50 to 10:20**, the slot again 10:20 to 11:00; the parts add up to the 90 minutes. A change made before the slot begins is exactly as it was.
- **The time before is named for what it was.** The stretch where the alarm rang and nobody answered stays **No response** after the answer (it used to turn into "Delayed start"), and a start you put off after that is **Delayed start**; the report counts them the same way (`SlotGaps`). If you started the slot on time and worked at it, those minutes stay the slot's own and are not rewritten as the new plan.
- **One path, three places.** The Home sheet, the alarm window and the wait for a put-off start all use `SlotActions.changePart`; ending a wait by changing the plan ends it **now** (it used to be pushed back to the slot's start, which wiped the delay out of the day). The sheet counts from what is left ("Rest of the slot (70 min)", "Starts now, at 9:50 AM. The time before stays as it was."), and the message says when it runs ("Changed for today from 9:50 AM to 10:20 AM: Gym, then back to the plan").
- **The Home card shows the new plan at once.** A slot changed in the middle is three parts with one slot number (the time before, the new plan, the rest), and the Home card found "its" part by the number alone, which is the first part: the time before, with the old name. Right after "Gym" was chosen the card still said *Reading & notes* (or *No response*). The part is now found by the number and the minute (`SlotPlay.indexOfPart`; Home, the "slot now" snapshot and the Change plan sheet use it), and the minutes that went by before the change are counted in whole minutes, not to the nearest, so the new plan never begins after the moment you made it (`ReplaceFromNow`). The test now looks at the day at the moment of the change, not five minutes after it.
- Known limit: changing the plan of the same slot a second time replaces the first change (as before), so the part that already passed is shown as the slot's own again. New test `ReplaceFromNowTest` (the cases above, rounding, the last minute, a slot across midnight, reports, saved data from an older build). Six languages (6 new lines).

**1.0, build 78, first-timers: less to take in, nothing to fear**
- **Welcome says three plain things** (all your apps are still there and *swipe up* lists them; the routine and reports stay on the phone and no sign-up is needed; you can switch back to your old home screen any time).
- **A shorter first tour.** The first run shows five cards (the home screen, every app, the routine, the alarms, changing the plan) and the last check, then goes straight to the dashboard; the **Free / Pro table is no longer put in front of someone who has not used anything yet** (it is in Settings and comes up when a Pro feature is tapped). **Settings > Take the tour** still plays all fourteen cards and ends with that table (`TourActivity.FIRST_RUN`).
- **Permission pages say what will happen.** What each page asks for is named by what it lets the app do ("ring on the minute", "stay awake", "show locks over apps"; `Features.stepName`), and a box **What happens next** says what Android will put on the screen and what to tap (`Features.stepNext`).
- **A calmer dashboard for a start that is not finished.** While alarms have never worked (`alarms_worked_once` is set the first time they are on with everything allowed), the alarm card is a quiet **Next step** card ("Switch on your day alarms", "One more thing before alarms can ring") and only that card is shown; a wallpaper that was never set is a quiet card too. Amber stays for things that broke: a missed alarm, a lost wallpaper, locks that hold only on the home screen, alarms that worked before and stopped.
- **Safety lines:** the lock editor says *Phone, emergency calls, Settings and Dinacharya are never locked* (this is `GuardRules.alwaysSafe`; the line was checked against the list), and Settings > Home app says you can switch back to your old home app any time.
- **One-line help on each tab, once.** *(Removed in build 108: the guided walkthrough replaces it. `Page.hint` is now only what the "?" beside a tab's title explains.)*
- Not done on purpose: a three-item "first day" checklist (the dashboard already lists the next step, and a second list would be one more thing to read). Six languages (34 new lines).

**1.0, build 77: one alarm window, and a setup that asks which features you want**
- **One window for an alarm.** On a phone in use an alarm showed a drop-down banner and a full-screen window at once. Now the app decides when the alarm rings (`AlarmSurface`, with `AlarmService.surfaceNow`): phone locked or screen off, the full screen (the loud notification carries it); phone in use, a banner only, with *Start now* and *In 10 min* and no full screen over it; Dinacharya in front, the question opens in the app and the notification goes to the quiet channel (and is made quiet again once the question is on screen). The test alarm and the missed-alarm path use the same choice.
- **A setup that starts with the person's choice.** The first-start setup asks which of five features you want (**Day alarms**, **Phone time and app limits**, **Pause and lock apps**, **Home screen and wallpaper**, **Quiet phone**), each with an animated picture (`FeatureScenes`, drawn with `android.graphics` only, no image files; a still frame when the phone has animations off). It asks the phone for a permission only when a feature you chose needs it, one page at a time with a picture, the reason and what happens without it, and **Not now** on every page. What was chosen is kept (`features_chosen`); the dashboard's Home tab and the tour mention only chosen features that are not finished. **Settings > Features** (was Check phone settings) reopens it. Two things are new: **Display over other apps** is asked for with locks, and **Do Not Disturb** access with Quiet phone. People who installed before keep alarms as their chosen feature when alarms are on. A setup cut short (for example by Android opening the home screen after the home app page) is now picked up again where it was, not started over from the welcome. **Pause and lock apps** now also asks for the home app.
- New tests `AlarmSurfaceTest` and `FeaturePlanTest`. `tools/preview/run.sh` draws the animated scenes on a computer into contact sheets of six frames, so they can be looked at without a phone. Six languages updated (71 new lines each).

**1.0, build 26: locks hold wherever an app is opened from**
- **Why locks failed.** A lock (and a pause) held only when an app was opened from this home screen. Opened from **Recents**, from **App info** (Settings > Apps > the app > Open), from a notification
  or from another launcher, it opened as if nothing was locked. The part that holds those ways, the **Strong lock**, was an extra that was **off until you found it in the home settings**,
  needed two permissions that nothing asked for, and nothing started it again if Android stopped it. So a person who made a lock had a lock that looked set and did not hold.
- **Now it is part of a lock.** The Strong lock is **on from the start** and runs by itself as soon as something is locked or paused (and not at all while nothing is, so there is no
  notification and no battery use before that). Saving a lock or a pause **asks for the two permissions at once** (a plain message first, then Android's page; the second after the first is given).
  While one is missing, the home screen shows the chip **Make your locks hold everywhere** and the dashboard a card **Your locks hold only on the home screen** with **Hold them everywhere**; the lock
  and pause notes say the same instead of claiming it holds. Anyone can still switch the Strong lock off by hand (Settings > Home screen > Strong lock); that is kept.
- **Kept running.** The watcher is looked at every time the home screen or dashboard comes up, after a restart or an update, on the three-hourly job, and when its task is swiped away (it asks Android to
  start it again in two seconds). It writes a beat at every look, and **Settings > Help > Copy problem report** now has a **Locks** section: switched on or off, something locked or not, each permission,
  and whether the watcher is running. **A Force stop of the app from App info still ends it** (Android stops everything the app has, alarms and the live wallpaper too) until the app is opened or Home is pressed; that is Android's rule.
- Texts that were never translated are now in all six languages: the Strong lock card, the lock and pause notes, and the first sentences of the group editor's note (they went through a helper the text finder skips).
  About 40 other help sentences in Settings and the Backup page are still English in the six languages (found by checking, not changed in this build).

**1.0, build 25: alarms and the wallpaper checked and put back by the app, skip a slot, Early sleep and Early wake**
- **The wallpaper is part of the launcher.** It is checked every time the home screen comes up, from the dashboard, after a restart and every few hours; when it is gone the
  launcher paints your day itself at once, shows **Bring back your day wallpaper** and asks Android for it again at once (and after 10 minutes if turned down). The old rule that
  trusted a note and stopped asking for 30 days is gone. The wallpaper's callbacks are guarded, so an error in one cannot make Android drop it. See "The home screen".
- **Alarms check themselves.** Each time the app starts it sets the next alarm again, checks that Android still holds it and notes when one that was set never arrived (a **Missed
  alarm** notification and a line on Home). It also asks Android why it was last closed and says so in Settings > Alarms. A background check runs every three hours. **A Force stop
  from App info still clears Android's alarms and the live wallpaper until the app is opened again; that is Android's rule.** All eleven routine options (every day, weekday and
  weekend routines, a routine for today only or one date, taking slots off, a day off) were run through the alarm planner in tests: the alarms come in order, once each, and the
  start-of-day alarm is there every morning. The marks that keep a slot's own alarm quiet are tied to the schedule they were made for. See "If Android closes the app".
- **Skip this slot** on the slot-start question: the slot is taken off and the next one begins now. **Every slot has an early finish**: **Finish early**, **Early sleep** (the slot
  before sleep) and **Early wake** (sleep). See "When the day does not go as planned".
- New texts were translated into the six languages by the developer: please read them once on a phone. Nothing in this build was seen on a phone.

**1.0, build 24: goals for slots with to-dos, one free day for three videos, a Free and Pro page**
- **Goals belong to a slot** of your routine (not to a whole activity type) and can have **their own to-do list**. A goal with no to-dos is one more to-do of its
  slot (tick it, or time ticks it at the target); a goal with to-dos is a heading, struck only when all its to-dos are done. They are one list: a tick anywhere is a tick
  everywhere (Home, the to-do box, Insights, the live wallpaper, the reports). Goals that were made before keep working. See "Goals and streaks".
- **Free keeps** the home screen, alarms, to-dos, **today's report** (with its PDF), one paused app and one locked app. **Pro adds** goals, every saved day, the week view,
  the deeper analysis (slot analysis, habit cards, phone use in slots), more pauses and locks, routines and colour looks, and removes the ads. Nothing already made is deleted.
- **Three short videos open everything in Pro for a day**, then it all goes back (the old per-item videos and 3-day passes are gone from the screens). One button, one offer.
- A new **Free and Pro** page (the last page of the tour and a button on the Pro screen) shows both side by side, in groups that open one at a time.
- Everything else is as in build 23. New texts were translated into the six languages by the developer: please read them once on a phone.

**1.0, build 23: phone use in slots, slot analysis, habit cards**
- **Phone use in slots** (optional, Settings > Phone use in slots, off to begin with): choose the apps that belong to each activity; any other
  phone use during a slot is marked on the live wallpaper with the exact times and in the reports. See "Phone use in slots".
- **Slot analysis** on the report (and in the PDF): for each slot and each activity, the focus, the time devoted, the other phone use with exact times, the
  longest focus and the apps used. See "Insights, reports and PDF".
- **Habits** in Insights is now a short list of cards that open one at a time (what I noticed, try this), not a long block of text.
- The Focus part of the score and the suggestions count only other phone use when apps are chosen and the switch is on; otherwise nothing changed.
- Everything else is as in build 22. New texts were translated into the six languages by the developer: please read them once on a phone.

**1.0, build 22: a simpler lock editor**
- The editor for a locked group is shorter. A **Lock by** choice at the top (**Time**, **Activity** or **Time + activity**) shows only what that
  choice needs; Lock now, library mode, hide and strict moved into a closed **More options**. Locks saved before keep working the same way.
  Nothing else changed. See "The group editor: choose how it locks".

**1.0, build 21: the day as it really goes**
- **Home and the wallpaper follow what you do.** Starting a slot later, carrying the last slot on, taking a break, starting early or finishing early
  now change the schedule you see ("STARTING LATER", "STARTED LATE", "RAN LONGER", "STARTED EARLY", "FINISHED EARLY", a break row). The saved routine and the
  alarms are not changed by it. See "When the day does not go as planned".
- **Finish early** under the slot going on: start the next slot now, take a break first, start it after a while, or take the rest of today off.
- **Take the day off** from Finish early or from the start-of-day alarm: no alarm rings; the app asks "Plan your day now, later, or leave it?"
  and the alarms come back when you plan the day again, or tomorrow.
- **Locks** can now be by time, by activity type, or by both together (a switch on the group), and a group can also be locked in library mode.
- **Start-of-day alarm:** turn it off by a tap, three sums, a short pause (four breaths), a shake of the phone, or a typed sentence;
  a motivating quote (49 lines, a different one each day); and a **Take the day off** button.
- **Library mode** (Home card and Focus and locks > Library and Quiet mode): every alarm only vibrates; optional fixed hours and days; locks in library mode.
- New texts were translated into the six languages by the developer, not by a native speaker: please read them once on a phone.

**1.0 (first release on Google Play)**
- **Pro has two plans:** **Rs 49 a month** (a Google Play subscription, product `pro_monthly`) or **Rs 499 once for life** (the one-time product `pro_unlock`). The Pro screen shows both side by side with the prices Google Play reports; Pro is on while either is active. A monthly subscriber who buys lifetime is told to cancel the monthly plan in Google Play, and "Manage subscription" opens Google Play's page for it. Anyone who bought `pro_unlock` before keeps Pro. In Play Console create the subscription and set `pro_unlock` to Rs 499 (see "Pro purchase: monthly and lifetime").
- The app is named **Dinacharya Minimalist Launcher** and is credited "© 2026 | Developed by Code Avirata" on one line (home screen mark, Settings > About, store text, privacy page). The version shown in Settings > About is **1.0**. Google Play's internal build number (`versionCode`) is **45** and goes up by one with every build you install or upload, because Google only accepts a number higher than every one it has seen. Settings > About shows it after the version ("1.0 (build 45)"), so you can tell which build is on the phone. The notes below, from 2.2 to 3.0.1, are the private test builds that came before.

**2.2**
- **Dinacharya is now a home screen (launcher), not a wallpaper app.** No apps on it: the whole screen is your
  day (the time, the date and every slot, the current one highlighted), shown by the Dinacharya Minimalist Launcher live wallpaper that
  comes with the launcher. It asks Android to put the wallpaper in place (you confirm once), so your day is also on
  the lock screen and in the recent-apps screen; until then the launcher paints the same day itself. Tap your day for
  the dashboard, swipe up for all apps, swipe down for notifications, left for the camera and right for the phone
  (both changeable), press and hold for settings.
- **The all-apps list** is a plain list of names, with a see-through blurred background and a slide-in. There are no
  icons. Dinacharya is in the list; opening it shows the dashboard (a pause or lock is never put on it).
- **At midnight** the old schedule scrolls up and the new day rises and fully replaces it by the wake-up time.
- **Focus pauses:** apps can wait a few seconds before they open (Go back or Open anyway). A new rule pauses
  in focus times by default. Strict pauses, daily limits, any number of apps and **playful pauses** (a quick sum, a
  sentence to type, slow breaths, say why) are part of Pro; the day report counts pauses and what you did.
- **Bedtime:** "It will take more time" now shows what that costs: minutes of sleep lost before your alarm, the
  sleep you would still get, the shortfall against your plan and how much you have snoozed today.
- **Alarm screen:** the question is brought up more reliably (see "If an alarm is late"); a new checklist line
  checks the alarm pop-up.
- **A setup on first start** asks for every permission the app needs (home app, wallpaper, notifications, alarms,
  exact alarms, full-screen alarm, battery, phone-maker lists, usage access), one screen each, ticking each as it is
  done. It can be skipped and reopened from **Settings > Check phone settings**. A **tour** follows.
- **The home screen no longer shows a wallpaper chip.** The wallpaper is asked for in the setup, then at most once a day.
- **Locked groups:** lock a set of apps for hours you choose, or for the next few hours. Free: one group. Pro: more
  groups and strict locks.
- The dashboard (routine, insights, backup, settings) is opened from the home screen and had no icon of its own (from 2.4 the app's icon opens it, through the welcome).
- **Fixes after the first phone tests:** the wallpaper is no longer asked for again once it is set (the check now
  uses two sources, handles lock-screen-only, and remembers a confirmed preview); the battery step opens the app's
  own info page (the general battery list hid Dinacharya); and a greyed-out Usage access on a file-installed app
  comes with the one-time "Allow restricted settings" steps.
- **Free and Pro, reshaped:** free users see today and the last 3 saved days of the report (the week tab and older
  days are Pro), pause 2 apps (was 3) and lock 2 apps in one lock; groups, many locks, strict locks and playful
  pauses are Pro. Pro is Rs 49 a month or Rs 499 once for life (both set in Play Console).
- **A See Pro screen** of its own (Free against Pro, the price, Get Pro, Restore). The old "See Pro" button in the
  home settings did nothing because Android did not pass the request on to the dashboard; all of them now open this
  screen directly.
- **Dinacharya is in the all-apps list again** (opening it shows the dashboard).
- **Ads:** the banner is always shown while ads are on (with a loading or "no ad" line), retries, also sits on the
  report screen, and the problem report carries the ad and consent status.
- **The tour** has eleven pictures plus the setup page, including **Lock apps for a while** and **Free, and Pro**.
- Version 9 (2.3).

**2.4**
- **Watch videos, use Pro features for a while** (see "Dinacharya Pro and ads"): rewarded videos open Pro features, one pass at a
  time (from 2.6 one item per video, from 2.7 up to a whole group, see below). AdMob ad units of type Rewarded are needed for real
  ads (`admob_rewarded_id`, and from 2.7 `_2` and `_3`).
- **One entry in recent apps.** Dinacharya used to show twice: the home screen and the dashboard were two separate tasks.
  The home screen no longer has an icon and is excluded from recents, so only the dashboard shows there.
- **A proper first start.** The app's icon now opens a **welcome** screen, then the setup, then the tour, then the dashboard
  with a "You're all set" message, instead of dropping straight onto the bare home screen. After that the icon opens the
  dashboard. Pressing Home before the first run is finished picks it up where it stopped. Updating from an older version
  skips straight to the dashboard (the setup and the tour were already done).
- Version 10 (2.4).

**2.5**
- **A video pass now really ends.** Before, the 24 hours only switched the Pro feature off; whatever had been made with it
  stayed saved. Now, when the day is over, the extra pauses, locks, routines, goals and colour look made with the pass go
  back to the free version, and what you had before stays (see "Dinacharya Pro and ads"). Pro, bought before or after,
  keeps everything. The wording on the Pro screen, the "Part of Pro" message, the tour and the home settings says so before
  you watch.
- Version 11 (2.5).

**2.6**
- **One video opens ONE thing.** Before, a video opened a whole area at once (watching for "Pauses" gave strict pauses,
  daily limits, playful pauses and as many paused apps as you like together). Now there are 14 items (saved days, week
  view, more paused apps, strict pauses, daily limits, playful pauses, more locks, more apps in a lock, strict locks,
  routines, goals, and the Sunset, Ocean and Graphite looks), and a video opens exactly the one asked for. Each one also
  goes back to the free version on its own when the day ends, and only what it made. Pro (the purchase) still opens
  everything. If every Pro feature seems open without any video, the Pro screen shows "Dinacharya Pro" with a tick (Pro
  is owned), or, in the test (debug) build, "Pretend I have Pro" under "For testing" is switched on.
- **A way back when Dinacharya stops being your home app.** Android keeps the home app choice outside the app and can
  drop it (after an update, a reinstall or when another launcher is picked). The app now remembers when it was the home
  app. When it is not any more, the dashboard asks once each time it is opened: "Make it my home app" (Android's own
  dialog), "Not now" (quiet for a day) or "Stop asking". Launcher > Home app in the settings shows the state at any
  time. The home screen's start-up is also guarded against any failure, so it comes up with a plain list of apps instead
  of an error. If the Home button shows another launcher, check Android's Settings > Apps > Default apps > Home app.
- Version 12 (2.6).

**2.7**
- **Strong lock (optional; on from the start since build 26).** Locks and pauses now also hold an app opened from the recent-apps screen, a notification, a widget
  or another launcher, and an app that is open when a lock starts, which they could not before (they worked only from
  Dinacharya's home screen, and not at all while another launcher was the home app). It is off by default; turn it on in
  Settings > Home screen > Strong lock and allow Usage access and Display over other apps (see "The home screen"). The phone,
  Settings and system screens are never covered. Tested in rules and in the one-look logic, never on a real phone.
- **Videos in layers, to earn more without more ads in the way.** (1) Ad layers: the video is asked for from up to three
  AdMob ad units, best paying first, with one video loaded ahead of time. (2) Reward layers: 1 video opens one item for a
  day, 2 videos the same item for 3 days, 3 videos the whole group for a day; "Stop here" between videos keeps what was
  earned, and a day-long pass can be stretched to 3 days with one more video. What a pass made goes back to the free version
  when it ends, for a whole group too. Passes now keep a set of items (the old one-item record is still read).
- You need to create the extra Rewarded ad units in AdMob and put their ids in `monetization.xml` (see "Earn from the app").
- Version 13 (2.7).

**3.0.1**
- **To-dos are slot-only.** The goal to-do lists are gone: the To-do box, the Home card and the wallpaper show the lists of the slot
  only, and goals in Insights no longer have a To-do button. Goal lists made in 3.0 stay saved but are not shown. Version 17 (3.0.1).

**3.0**
- **To-do:** an item can repeat (every day, every other day, on chosen days; up to 20); **Home** shows every item of the slot
  with tick boxes; the live wallpaper shows up to 8 lines and pages through the rest every 8 seconds, finished items first.
- **Take a break** uses − and + and an **Until this slot ends** switch instead of a list; so does **More time** when a break is over.
- **Slot start question:** one big **Start now** button, with **Start later** and **Other options** opening under it, and normal-size text on
  every alarm screen.
- **A calmer layout:** parts that open and close on Home, Routine, Insights, Backup and Settings, with a one-line summary and the open
  or closed state remembered. Nothing was removed.
- Translations for the new text in the six languages. Version 16 (3.0).

**2.9**
- **Home:** **Take a break** on the Now card; to-do lists for a slot and for goals, drawn on the live wallpaper only while that slot runs.
- **Routine:** a **routine for one day** (today, tomorrow or a date); **Time by type** under Start of day; every type has a kind
  ("Other" replaces "no type") and the types Meal, Personal and Sleep were added; each type has its own automatic colour in the charts.
- **Insights:** a fuller **Today so far** (ring chart by type, time on apps and without apps for each slot, goals with their apps and to-dos);
  goals only for activities in that day's schedule, today-only goals only for what is left today, repeat every day, every other
  day, on chosen days or only on days with certain activities, and a to-do list (repeating to-dos came in 3.0).
- **Time recording:** a slot and a goal each show the time in every app and the time without an app; the slot-start question now has
  start now / start after / continue the slot before / other plan / take it off, all limited to the current slot; a break and its extension
  stay inside the slot.
- **Alarms:** four things a slot can do when it starts (ring, vibration, silent, none), the silent ones asking by default; one
  **start-of-day alarm** that rings until the day starts or is put off, with a line to read first and an optional challenge.
- **Lock:** lock a group during an activity type; optionally hide the locked apps.
- Home-screen pause rules now also lift during a break. New texts were translated into the six languages by the developer, not by a
  professional translator.
- Version 15 (2.9). Older saved data is read and kept: slots with no type become Other, a bell that was off becomes a silent notification.
- Tested by compiling every source against the Android API and by the program's own test files and checks; **not yet run on a phone**.

**2.8**
- **Fixed: a video unlocking more than was asked for, and rewards without a video.** Passes are now a list, one entry per
  thing with its own timer (`PassLedger`): a video for a colour look opens that look and nothing else; a video for strict pauses
  opens strict pauses and nothing else; strict pauses on a third app needs its own video(s) and is not covered by a pass for
  "pauses for more than two apps". A reward is given only after an ad was actually shown and its reward fired; a failed or
  closed ad opens nothing and costs nothing, and the messages and toasts say what was really opened.
- **Languages:** English, हिन्दी, मराठी, ગુજરાતી, বাংলা, தமிழ், తెలుగు, Français, Italiano, Русский, Deutsch, Español, Bahasa Indonesia, Português, العربية (see "Languages").
- **The all-apps list opens the keyboard** with the cursor in the search box (can be turned off).
- Translated text must be whole sentences, so a few messages in the program were rewritten (the video dialog, the tour's Pro
  page, a streak tip, "Used on N days").
- Version 14 (2.8).

**2.1**
- **Alarms:** a Home card, guided permission steps, a test alarm, a phone checklist with buttons for
  each setting (including common phone makers' background lists), and a notice when an alarm
  never reached the app. The ringing service uses Android's "system exempted" type for alarm apps.
- **Dinacharya Pro** (Rs 49 a month or Rs 499 once, through Google Play) and small ads with a consent form.
- **Google Play ready:** targets Android 16, edge-to-edge screens, swipe-back support, a separate
  upload key for Google Play, a bundle (`.aab`) workflow, a privacy policy page and store listing text.
- Usage access is now explained in a message before Android's settings open.

**2.0**
- Five tabs with a bottom bar; settings grouped into menus.
- Google sign-in (account picker, with code sign-in as fallback) and WhatsApp-style Drive backup
  with Daily/Weekly/Monthly schedule, Wi-Fi only option and restore. Replaces the old visible
  "Dinacharya" PDF folder upload.
- Weekday/weekend (and any other) routines, used on the days you pick.
- Daily goals per activity type with streaks; time by type in reports and PDFs.
- Notes per slot (shown on the slot, on Home and on the alarm), Duplicate, and Undo.
- Small developer mark on the home screen (can be hidden); developer mark and About page in the app.
- New fixed signing key (uninstall version 1 first).

**1.1**
- Fixed the crash when switching alarms on (missing exact-alarm permission on Android 12+), and
  slot times disappearing. Crash guard and problem reports. New look with cards, switches,
  segmented choices, − / + minute stepper and animations.

## Privacy

The full policy is `docs/privacy.html` (the page you give to Google Play).

Your routine, answers and reports stay on the phone. The home screen reads the list of apps on the phone
only to show it on the phone; the list, your pauses and your choices are never sent anywhere (they are
included in your own Drive backup only if you turn that on). Data leaves the phone in these cases only:
your own backup, sent to your own Google Drive after you sign in; in the free version, what
Google AdMob collects to show ads (advertising ID, IP address, ad interactions, diagnostics); and,
only if the person uses invites, a random install ID, a one-way hash of the Android ID and (when signed
in) a one-way hash of the Google account ID, sent to the invite server (see "The invite server" and
"Stable invite ids"). In the Simple style the wallpaper screen also downloads the list of extra
wallpapers, and a picture when it is tapped, from the app's own website; that request carries no ID
(see "Simple style and calm wallpapers"). Buying Pro removes the ads. Payments are handled by Google Play; the app only
learns whether Pro is owned. The developer's only server is the invite server, which holds those IDs
and invite codes and nothing from the routine. The app asks for:

| Permission | Why |
| --- | --- |
| Usage access (you grant it in Settings) | Phone time on the home screen and in reports, and the minutes for daily app limits (Pro). Explained in the app before Android's settings open. |
| Open the notification shade | Lets swiping down on the home screen show your notifications. An ordinary permission; nothing is read. |
| Notifications, full-screen notifications | Show the alarm question, also when the phone is locked |
| Alarms and reminders (exact alarms) | Ring each alarm at the exact minute a slot starts |
| Foreground service (system exempted), keep awake, vibrate | Ring the alarm, and keep the phone awake while it rings |
| Display over other apps (you grant it in Settings; only for the Strong lock, which runs while something is locked or paused) | Show your own lock or pause screen in front of an app you locked or paused |
| Foreground service (special use; only while something is locked or paused and the Strong lock is on) | Keep watching which app is in front so a lock or pause holds wherever the app was opened from |
| Run at start-up | Set the alarms and the backup schedule again after a restart |
| Internet, network state | Google sign-in, the Drive backup, ads, and checking Pro with Google Play |
| Google Play billing | The Pro purchase (monthly plan or lifetime) |
| Advertising ID (added by the ads library) | Ads in the free version |
| Google account (when you sign in) | Your name and email, and the app's own private space in your Drive. The app cannot see your other Drive files. |

Android 8.0 or newer.

**1.0, build 27: finish any slot early, a small Day off button, named goals, goals for tomorrow**

- **Finish early works almost everywhere.** It now also shows on a break (finishing ends the break and the next slot starts), on a slot that was carried on past its end (the next slot starts now) and when only one minute is left. It is still not offered on a slot you took off, a waiting row, a cut slot or when no slot follows. The "wait" choice is not offered on a carried slot or on sleep.
- **A small "Day off" chip** sits at the top right of the Home page and of the Routine tab. It asks the same confirmation as before and says so if today is already a day off.
- **Goals can have a name** ("Goal name (optional)", up to 30 letters). The name is only a label: which slot the goal belongs to, and how it is counted, did not change. Old goals load as before.
- **Goals for tomorrow.** "＋  Goal for tomorrow" in the Goals section, and "Tomorrow only" in the way-to-repeat list. It lists the slots of tomorrow's schedule and counts only tomorrow.
- New test `AnySlotTest`; `EarlySkipTest` updated for the shorter room. Six languages updated.

**1.0, build 28:** the small "Day off" chip is now white with a teal outline so it stands out, and on Home it sits on its own line under the greeting (right side) instead of sharing the greeting row. Nothing else changed.

**1.0, build 29:** the small "Day off" chip is removed from the Routine tab (it stays on Home). Nothing else changed.

**1.0, build 36:** a strict lock cannot last for ever. Because there is no way past a strict lock, saving one is refused when it would hold for more than **12 hours in a row**, or would leave less than **2 free hours** in any day of the week, or when it includes **library mode** (which can have no end). The check lays the week out minute by minute: the daily window (back-to-back windows count as one run) and, for locks by activity type, the slots of those types in the routine of each day; with "Time + activity" only the minutes that are both count. A strict lock that was saved before this build is left as it is. The rule is in `LockRules.strictProblem` and has its own test (`StrictCapTest`).

**1.0, build 37:** the start-of-day alarm's own line (Settings > Alarms > Start-of-day alarm). Typing in the box no longer sends the cursor back to the first letter (the saved line has its spaces trimmed, so the box was being rewritten while you typed; it is now left alone while it has focus). A new choice, **How your own line is used**, says what the line is for: shown as the quote (the default, as before), typed to put the day off, typed to start the day, or typed for both. A line meant for typing is not also shown as the quote, is limited to **80 letters** in the box (cut at a word if an older, longer line is used), and is used only where that challenge is set to "Type a sentence"; otherwise the built-in sentences come up as before. The rules are in `Routine.quoteLine`/`typeLine` and have their own test (`WakeLineTest`).

**1.0, build 45:** **No response**. When a slot's alarm or notification goes off (written to the history as `rang`) and you do not answer, the slot counts from the moment you answer, and the time before is marked **No response**. Answering within 3 minutes of the alarm counts as answering in time. Any answer counts (start, start later, take a break, rename, take it off, and so on). Until you answer, the Home card says **NO RESPONSE** with the same choices as a delayed start (Start now, Continue the slot before, Other plan); if you never answer, the whole slot is no response and counts as no active time. In reports and Insights the slot shows a **No response** line with its time; a start you then put off counts from the answer, so the two never count twice. Every slot that rings is covered; sleep keeps its own bedtime question. A slot started before its alarm has no no-response time. Code: `NoResponse`, `LivePlan` (the wait), `SlotGaps.noRespMs`, `DayReport.Row.noRespMs`. Test: `NoResponseTest`.

**1.0, build 44:** fix: after "Early sleep" the bedtime alarm could still ring when the routine was edited afterwards (editing the routine makes slot numbers mean other slots, so the early start was forgotten). The bedtime alarm now also stays quiet when you already went to sleep that night (`AlarmPlanner.sleptAlready`, from the sleep entry in the history, which does not depend on slot numbers). Test: `EarlySkipTest`.

**1.0, build 43:** fix: after "Early sleep" (or a slot started early) the slot's own notification and alarm could still ring at its planned time. The alarm now checks the history when it is due (`AlarmPlanner.begunEarly`) and stays quiet when that slot began early or the slot before it was skipped; going to sleep early also clears a bedtime question that was set to be asked again. Test: `EarlySkipTest`.

**1.0, build 42:** fix: Library mode could not be found or switched on. Focus and locks > **Library and Quiet mode** is now listed in Settings (under Focus and locks), and library mode is a plain **switch** (on until you switch it off; the fixed hours stay as before) on both the Home card and in that card, with no dialog. The Home card's **Settings** button opens that card (it used to open Alarms, where library mode no longer is). If library mode is also on by the clock, switching off the switch says it stays on until those hours end.

**1.0, build 41:** **Quiet mode**, as its own part. Focus and locks has a new card, **Library and Quiet mode**, with two parts: Library mode (moved there from Alarms, unchanged) and Quiet mode. `QuietRules` holds the rules (what the phone does, and when: hours, activity types, both, or library mode; the quietest wins) and the pure steps that set the ringer and Do Not Disturb and put them back (`ringerStep`, `holdStep`); `QuietDialog` edits a rule; `Quiet` applies them and looks again when the app opens, after a restart, when you answer a slot, and at the next window edge, slot start or end, end of a break or library switch (it replaces `LibraryRinger`). The hours code of locks (`LockRules.windowEnd`, `nextStart`, `during`) now works on plain values so rules and locks share it. The goal rings on the wallpaper from build 38 are removed (`GoalGlance` and its test are gone; the goals stay in Insights). Test: `QuietRulesTest`.

**1.0, build 39:** changing the plan while a slot runs or waits. **Change plan** is a small pill on the Home tab's Now card. It renames the running slot for today only (its type stays, so strict locks and alarms keep working); the slots before and after do not move. While a slot's start is put off, the Now card offers three answers, the same as the alarm screen: **Start now** (the wait ends), **Continue the slot before** with a − and + for the time (the wait ends there and the slot before goes on until then, at most an hour and never past the slot's end), and **Other plan** (a new name replaces the slot for today). The last answer about a late start is the one that counts (`LivePlan`, `SlotGaps`), so a wait can be shortened; reports show a replaced slot under its new name. Actions are `SlotActions.startWaitingNow`, `continuePreviousWhileWaiting`, `changePlan`. Test: `WaitChoicesTest`.

**1.0, build 38:** goals and Insights. **Time by type** now counts a slot that is running right now (a slot without an alarm showed 0 until it ended; the report calls it "upcoming", and the part that has passed now counts). **Daily goals** are lighter: a summary ring ("3 of 5 goals", the minutes still to go), and one slim line per goal with a small clock-style ring (`GoalRing`: quarter ticks, a tick mark when met; tap for the details as before). The three big add buttons are one small plus that opens a short sheet (every day, today only, tomorrow only). The summary is `TypeStats.summary` (each goal capped at its target). The wallpaper does not show goal rings (tried, then removed). Tests: `TypeStatsTest` (running slot, summary).

**1.0, build 35:** fixed: an app turned off and then on again in Settings was missing from the list of all apps (the list was only read again when an app changed while the home screen was open; it is now read again every time the home screen comes to the front). New: press and hold an app, then **Uninstall** opens Android's own uninstall screen, which asks to confirm. It is offered for apps you installed in the main profile, not for phone apps, work apps or Dinacharya itself. This adds the `REQUEST_DELETE_PACKAGES` permission.

**1.0, build 35:** the list of all apps is read again when an app is turned off or on, installed, removed or updated (Android's package broadcast, and once more a moment after you come back to Home), and an open list follows what you just changed in the settings (an app shown again in Hidden apps is there at once). Press and hold an app: **Uninstall** now also appears for a phone app that has had updates (it is called "Uninstall updates" there, and Android takes the updates off); a phone app with no updates can only be turned off, in App info.

**1.0, build 34:** in the Focus card the "Pause during" switches are in their own dropdown (it shows the ticked kinds when closed), so the card is shorter. Nothing else changed.

**1.0, build 33:** "Swipes" is now **Shortcut**. The strong lock has no switch of its own any more: the **strict** choice switches it on. A strict lock group (or a strict pause, both Pro) makes the watcher run, so the lock also holds an app opened from Recents, App info, a notification, a widget or another home app, and one that is already open when the lock starts. Ordinary locks and pauses hold when an app is opened from the home screen, as before. The two things the strong lock needs (Usage access, Display over other apps) show in the **Locked apps** card only while a strict lock or pause is set, and Android asks for them when the strict lock is saved. The Focus card now shows only pauses, Locked apps only locks and Phone use in slots only phone use.

**1.0, build 31:** the settings are sorted into categories in Settings, with nothing removed. **General** has Language, Take the tour and Check phone settings. **Home screen** has Home app, Swipes, App list, Hidden apps and Home screen look. **Focus and locks** has Focus (the pauses), Locked apps and Phone use in slots. **Alarms and phone** has Alarms and Permissions. Each line opens its page with its card open, and on every settings page only one card is open at a time: opening one closes the other. The strong lock is now a switch inside the Locked apps card, next to the locks it makes hold everywhere (a group's own *strict* choice is separate: it only decides whether that lock can be broken). Removed as duplicates: the second Language, Take the tour and Check phone settings lines that were inside the old Home screen page, and the button that sent you from the home settings to the look page (Home screen look is in the Settings list).

**1.0, build 30:** the app's Google Play package name (`applicationId`) is now `app.dinacharya.launcher` (the code keeps its folders and `namespace`). The report-sharing provider uses the new name too, so the new app installs beside an older build. Nothing else changed.

## Study groups (called Circle before version 139)

On the screen this is **Study groups**, with the tab **Groups**; in the code, the server and the links it is still *circle*. `CircleClient.groups` puts the server's sentences into the new words.

- **My own study** comes first on the tab and needs no account: `StudyData` (the rules, tested by `StudyDataTest`), `StudyStore` (keeps it, runs the timer with its notification, reminds of
  revisions) and `StudyActivity` (timer, time by subject, exam countdown, syllabus, revision after 1, 3, 7 and 21 days, mock tests). It stays on the phone and goes into the person's own backup.
- **A group has three parts** (`CircleActivity`): *Today* (who studies now, Start studying, my place, what is coming; for a mentor the board), *Ranking* (people or teams, then the challenges) and
  *Group* (rooms, common time, what I share, members, and the settings or mentor tools for those who may use them). The ring of the day and the menu behind the three dots are gone.
- **Start studying** is one timer: it counts by subject, and a group that may see it shows that the person studies, never what.

Groups of people who know each other, ranked by the week's average of the app's daily score, with live study, rooms, teams, challenges and a mentor. The screens
were drawn first (24 of them) and approved by the owner.

- **Screens:** `CirclePage` (the tab: each circle with its small ring, and "For you"), `CircleActivity` (one group), `CircleMoreActivity` (the pages behind it: live, rooms, common, person, result, task, notices, join, mine, share, timer), `CircleScreen` (what they
  have in common), `CircleDraw` (everything that is drawn), `CircleKit` (rows, chips, buttons), `CircleRules` (the sums, tested without Android),
  `CircleLinkActivity` (`dinacharya://circle/CODE`, which the page `/c/CODE` of the server opens). A card on Home once the person is in a circle. Not in
  Simple.
- **Tabs:** Home, Routine, Groups, Insights, Settings. Backup is a page of Settings; Simple keeps it on its bar (`AppMode`).
- **Numbers:** `CircleClient.Day.of(report)` reads the score, its plan and focus parts and the minutes of study slots. `CircleStore` sends the last days
  again each time (when the app opens, about once an hour, after a day closes), so a day that could not be sent is made up later.
- **Ranking:** the average of the daily scores since Monday or since joining. A finished day without numbers is 0; a day off or a paused day does not count.
- **Server:** `server/src/circle.js` (sign-in, circles, sharing, live) and `server/src/circlemore.js` (all the rest) on the same Worker and D1. Tables are made by
  the deploy workflow (`schema.sql`). That file runs at every deploy and leaves a table that exists as it is, so a new column goes into a table of its own.
  The numbers of a circle are kept in `boards`: a big circle is counted at most once a minute, not again for everyone who looks. D1 allows 50 questions for
  one call on the free plan; `test/circlemore.test.mjs` checks this with 100 people.
- **Mentors:** they are in no ranking. The owner names them; whoever makes a circle can be its mentor from the start. A mentor's task goes into the to-do list of
  the next study slot (`CircleTasks`), and its tick there is told to the circle. "A lighter day" takes the last study slots off tomorrow, if the student agrees
  (`CircleDay`).
- **Alerts:** there is no push service. The phone reads its circles when the app is opened and about once an hour (`CircleJob`), so a nudge can take an hour.
  `CircleAlerts` shows what is important at once, holds it back while the person studies, and puts the rest into one line at 9 PM.
- **Sign-in:** the app asks Google for a token with the profile scope only and shows it to the server, which asks Google whose it is and accepts it only
  when it was made for our Google Cloud project. Nothing new is needed in Google Cloud beyond the Android client that Backup uses, but its **project
  number** must be in `server/wrangler.toml` (`GOOGLE_PROJECT`). It is 577670501709, the project "Dinacharya" that holds
  the Android clients. The Firebase project (344157082467) is another one and has no clients.
  When the number is wrong the app says "The server does not know this app yet" with the number that belongs there. Any other refusal ends with its reason in
  brackets: `token`, `google` (Google does not know the token), `audience`, `expired` or `person`.
- **Live study:** `CircleLive` (what I am doing, its notification, telling the server), `LiveTimer` (the rounds of a session, the same rules as `phase()` on
  the server), the page `timer`. Off in every circle until "Studying now" is switched on there. The phone says how long it will last, so
  nothing has to run or be sent in between, and a forgotten one ends after at most four hours. The front page asks once a minute while it is open.
  "Start live study by itself" follows the answer to a study slot (`SlotActions.finish`), not the clock, so nobody is shown who did not begin.
  A room (`rooms`) is open once, every day or every week; while it is open it has a row in `together` under the room's own id. The turns between study and break
  ring through an alarm on each phone that is in it.
- **Limits:** without Pro one circle, and 10 people in a circle you make; with Pro 10 circles and 150 people. The app says whether it has Pro and the server
  believes it, so this is a limit for honest phones.

**Before it goes live:** 1) the project number, 2) `docs/privacy.html`, `docs/terms.html` and `docs/circle-delete.html` on the website, 3) "Deploy invite
server" from this branch (`circle_dashboard`), 4) the Play forms (`store/data-safety-and-declarations.md`, "Circle").

## The name (branch `focus_launcher_name`)

The app is called **Dinacharya Minimalist Launcher** (from 25 to 31 December 2026: Dinacharya: Focus Launcher). The full name stands where Android or
Google shows it (the app label, "find ... in the list", the PDF, About, the store, the legal pages); inside sentences the app is just **Dinacharya**, in all
15 languages. The package name, the Firebase project id and the styles "Minimalist only" and "Minimalist with routine" stay as they are. The name also
has to be changed by hand in Play Console (store listing) and in Google Cloud (Google Auth Platform > Branding).

## Words on the calm wallpapers (branch `clear_words`)

In **Minimalist only** the clock, the date and every app name take their colour from the wallpaper right behind them (`CalmInk`, `CalmPainter.behind`): near-black
or white, whichever has the higher contrast there at this minute, so it is right by day, at dusk, in rain, at night and on pictures. The names of one home screen
share a colour when it reads well on all of them. The names and the date are medium weight without a glow; a word that crosses a moon or a ridge gets a
stronger edge. The phone's own icons at the top and the bottom follow the same rule.

## The look of Minimalist only (branch `minimal_look`)

`CalmScenes` draws the six built-in wallpapers, each with its own land (mountains, lake, dunes, a wood in mist, round hills, a night range). The land lies low
and pale behind the app names. Clouds are long and soft, rain, snow and fog come from `SkyPaint.falling`, and the colours follow the sun with a blue hour between
day and night. The time, date, weather and app names are set in **Figtree** (`assets/fonts`, SIL Open Font License); letters it does not have come from the phone.
