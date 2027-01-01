# Play Console answers

These are suggested answers, based on what the app does today. You are the one who signs the
declarations, so read each question in Play Console and make sure the answer is still true for
the version you upload. If you add features later (analytics, crash reporting, more server calls),
these answers change. The invite server (section 1, "The invite server") is already counted in them.

## 1. Data safety form (App content > Data safety)

**Privacy policy URL:** the address of `docs/privacy.html` (see README, "Turn on GitHub Pages"). The policy
must be live with the 29 November 2026 text (it names the invite server) before the form is submitted, because
Play checks that the form and the policy agree. That means this branch has to be merged and the pages deployed first.

**Does the app collect or share any of the required user data types?** Yes. Ads (shared with Google), the invite server
(collected by the developer, hosted by Cloudflare) and Firebase Analytics (collected by the developer, processed by Google;
see "Firebase Analytics" below).

**Is all of the user data encrypted in transit?** Yes (Google AdMob, Google sign-in, Google Drive, Google Play
and the invite server, which is `https://dinacharya-invites.codeavirata.workers.dev`, use HTTPS).

**Do you provide a way for users to request that their data is deleted?** **Yes**, with
`https://dinacharya.codeavirata.in/circle-delete.html` (this version has Circle, and Circle has accounts). The policy's "Invites" section
also offers removal by email with the invite code. Ad data is held by Google (users can reset the advertising ID in Android settings); everything else
stays on the phone or in the user's own Drive.

**Account creation (same step of the form):** this version has Circle, so the app **does** let people make an account. Tick **OAuth**
(Google sign-in), and give `https://dinacharya.codeavirata.in/circle-delete.html` as the address where an account can be deleted. The
account can also be deleted inside the app: Groups > the person icon (My profile) > Delete my account.

### Data the Google Mobile Ads (AdMob) SDK handles in the free version

Google lists four kinds of data that the SDK collects and shares for advertising, analytics and fraud
prevention (page checked 19 October 2026, SDK 25.5.0):
https://developers.google.com/admob/android/privacy/play-data-disclosure

Re-open that page when you fill the form, because Google updates it, and copy what it says.
As of this writing:

| Google's data category | Collected | Shared | Purpose to tick | Required or optional |
| --- | --- | --- | --- | --- |
| Device or other IDs (advertising ID, app set ID; and Android ID, as a one-way hash, for the invite code) | Yes | Yes (Google) | Advertising or marketing; Analytics; Fraud prevention, security and compliance; App functionality | Required |
| App activity: app interactions (taps, launches, video views) | Yes | Yes (Google) | same | Required |
| App info and performance: diagnostics | Yes | Yes (Google) | same | Required |
| IP address (Google's page lists it separately) | Yes | Yes (Google) | same | Required |

In Play Console's list, IP address is reported under the location or device-ID groups; follow the
instruction on Google's page for where it belongs.

### The invite server (optional feature, added in this version)

Only used if the user opens **Invite friends**, installs through a friend's link, or has used it before.
What the phone sends and the server keeps (see `server/schema.sql`, `server/src/index.js`):

- a random install ID (made at install, not an advertising or hardware ID);
- a one-way SHA-256 hash of the phone's Android ID (the raw ID never leaves the phone);
- if signed in with Google, a one-way hash of the Google account's ID number (never the email or name);
- the invite code, which code a friend used and when, whether the reward was collected, and a count of link opens
  per code (nothing about who opened it).

The server (Cloudflare Worker + D1) keeps no name, email, phone number, location or IP address. Cloudflare sees the
network address of each request to run the service and limit abuse; the code does not store it.

How to answer in the form (declare these in addition to the AdMob rows above; nothing more is needed):

| Play Console category | Collected | Shared | Purpose to tick | Required or optional |
| --- | --- | --- | --- | --- |
| Device or other IDs (random install ID, hashed Android ID) | Yes | Yes (Google, because of AdMob; the invite IDs are not given to AdMob) | add **App functionality** and keep **Fraud prevention, security and compliance** | Required (set by AdMob; the invite part is optional) |
| Personal info > User IDs (hashed Google account ID) | Yes | No | **App functionality**; **Fraud prevention, security and compliance** | Optional (only for people who sign in and use invites) |

- "Shared" is **No** for the invite data: Cloudflare hosts the server and processes it for the developer, which Google's
  Data safety help treats as a service provider, not as sharing. Re-read that definition in the form's help when you fill it.
- Hashing: Play asks whether data is "processed ephemerally" (no, it is stored) and has no field for hashing, so say
  nothing about it in the form; the policy explains it.
- Keep the Android ID out of anything the ad code sees. Today only `InviteIds` and `DeviceKey` read it; the ad files
  (`Ads`, `AdSlot`, `VideoPass`) do not.
- Set the Worker secret `ID_PEPPER` before the first phone sends IDs and never change it (README, "Stable invite ids").
  Without it the server still keeps only SHA-256 hashes, but a keyed hash is stronger.

**Deleting one person's invite records** (from `server/`, with the Cloudflare login on this computer). Take the
8-letter code the person sends, then find their ID and remove everything linked to it:

```
npx wrangler d1 execute dinacharya-invites --remote --command "SELECT device FROM codes WHERE code = 'ABCD2345'"
# then, with the device value printed above in place of DEVICE and the code in place of ABCD2345:
npx wrangler d1 execute dinacharya-invites --remote --command "DELETE FROM idents WHERE device = 'DEVICE'; DELETE FROM redemptions WHERE friend = 'DEVICE' OR inviter = 'DEVICE'; DELETE FROM clicks WHERE code = 'ABCD2345'; DELETE FROM codes WHERE device = 'DEVICE'"
```

Deleting the person's own row as a friend lets them use an invite code again; that is the cost of deleting. Free Pro
days already added to the phone stay on the phone. Reply to the person when it is done.

### The weather on the wallpaper (optional feature, 24 December 2026)

Only when the person taps "Use my approximate location" and allows it. The app asks for `ACCESS_COARSE_LOCATION` alone (never the precise or
the background location), rounds the place to a tenth of a degree (about 11 km) and sends it to the developer's server, which asks MET Norway
for the weather there. The server code does not store it (`server/src/index.js`, `weather`); Cloudflare caches the weather of an area for half an hour.

| Play Console category | Collected | Shared | Purpose to tick | Required or optional |
| --- | --- | --- | --- | --- |
| Location > Approximate location | Yes (cautious) | No | **App functionality** | Optional |

- In the form, answer "processed ephemerally" with **Yes** for this row: the place is only used to answer the request. Google then may not show it on
  the store page. Read the form's own words on "ephemeral" before you tick it; without that tick the row is still right.
- "Shared" is **No**: MET Norway gets a rounded place with no ID or network address. Check it against the form's definition of sharing.
- **Ads:** the location is not given to AdMob. The app uses `play-services-ads` 25.5.0. Google's other library ("GMA Next-Gen SDK") collects the
  approximate location by default from version 1.7.0 when the app has the permission: do not move to it without turning that off first, and read the
  release notes before every update of the ad library. Also check in AdMob that no setting uses location data for this app.
- The privacy policy with "Sun and weather" (24 December 2026) must be live before a version with this permission is sent for review.

### Study tools (from version 139)

The study timer, exam dates, syllabus, revisions, mock test marks and the time by subject are kept on the phone only (`StudyStore`). They go nowhere except into the
person's own Drive backup, like the routine. Nothing new to declare. The feedback page opens the person's own email app; nothing is sent by the app itself.

### Study groups, called Circle before version 139 (optional feature)

Only for people who sign in to Circle (`server/src/circle.js`). **With Circle in the app, several older answers in this file are no longer right:**

- **Deletion:** "Do you provide a way for users to request that their data is deleted?" becomes **Yes**, with
  `https://dinacharya.codeavirata.in/circle-delete.html`.
- **Account creation:** the app now lets people make an account. Tick **OAuth** (Google sign-in) instead of "My app does not allow users to create an
  account", and give the same page as the account deletion address.
- **Content rating:** answer the questionnaire again. Users **do** interact and **do** share information with other users (names, daily numbers, ready-made cheers; mentors and owners
  write short notices, tasks and notes; no open chat, no pictures).
- **Target audience:** look at the section below again. Circle itself has no age limit in the app, by the owner's decision of 24 December 2026.

| Play Console category | Collected | Shared | Purpose to tick | Required or optional |
| --- | --- | --- | --- | --- |
| Personal info > Name (the name typed for Circle) | Yes | No | **App functionality** | Optional |
| Personal info > User IDs (hashed Google account ID) | Yes | No | add **Account management** | Optional |
| App activity > Other actions (daily score, plan, focus, minutes of study, studying now, rooms, challenges, and, if switched on, the hours of study and which slots were kept) | Yes | No | **App functionality** | Optional |
| App activity > Other user-generated content (notices, votes, tasks and notes that mentors and owners write) | Yes | No | **App functionality** | Optional |

- "Shared" is No because the person chooses to show the numbers to the members of a circle. Read the form's definition again when you fill it.
- **New with the study hall:** groups can be open to everyone (name, description, exam, goal and missions are then seen by people who are not members) and
  there is a ranking by exam with nicknames. So the content that people make is public in part. In the data safety form:
  "Personal info > Other info" (the nickname) and "App activity > Other user-generated content" (names, descriptions and missions of open groups) are
  collected for **App functionality**, optional. In the content rating, users can share content **with people they do not know**; there is no chat, no pictures, no
  camera. Words are checked for links, addresses, phone numbers and rude language, a group or a nickname can be reported, and three reports hide it.
- The time of study is kept for 62 days (`KEEP_STUDY` in `server/src/hall.js`), the other daily numbers for 21.
- **A group or nickname that was hidden:** if the reports were wrong, delete them and it is shown again:
  `npx wrangler d1 execute dinacharya-invites --remote --command "DELETE FROM reports WHERE circle = 'THE ID'"` (for a nickname: `WHERE person = 'THE TAG'`).
- The policy with "Circle", `terms.html` and `circle-delete.html` must be live first.
- **Reports:** read them with
  `npx wrangler d1 execute dinacharya-invites --remote --command "SELECT * FROM reports ORDER BY created DESC LIMIT 50"` (from `server/`). Play expects
  them to be looked at. To close an account, delete its row in `people`, `sessions`, `members`, `days`, `notices` and `tasks` by the person's id.

### The Drive backup (optional feature)

The backup file goes to the user's own Google Drive, in the app's hidden space, and the developer
never receives it. Google's Data safety guidance says an app does not have to declare data the user
uploads to the user's own cloud account when the app never collects or accesses it for the developer.
Because the app itself writes and reads this file, there are two defensible answers:

- **Cautious (recommended):** declare **App activity > Other user-generated content** (routine, notes,
  answers) as **collected**, **not shared**, **optional**, purpose **App functionality**, encrypted in transit.
- **Minimal:** declare nothing for it and explain in the privacy policy (already done).

Over-declaring has no penalty; under-declaring can be flagged. If unsure, take the cautious answer.

### The home screen (launcher)

The app is a home screen. To show the list of all apps it asks Android's launcher interface (the one every
home screen uses; it needs no permission) which apps can be opened. That list is used on the phone to draw the
screen and is **never sent to the developer or to anyone else**, so under Data safety's **App activity >
Installed apps** answer **not collected**. The user's choices (hidden apps, shortcuts, pause rules, locked groups) and the count
of pauses stay on the phone and, if the user turns on the Drive backup, go to the user's own Drive with the rest
(the cautious answer above already covers it). The app does **not** ask for `QUERY_ALL_PACKAGES`.
Locked groups need no extra permission: the lock is the launcher's own screen in front of the app. The first-start
setup only guides the user to Android's own screens for permissions the app already declares (notifications, exact
alarms, full-screen alarm, battery, usage access); it adds none.

### Firebase Analytics (added in build 105)

The app counts six events (`setup_started`, `features_chosen`, `setup_done` and `home_set`, each once for an install; `pro_page_opened`; `pro_bought` with the value monthly or lifetime), only in installs from Google Play, and Firebase adds
its own automatic data. The advertising ID is switched off for it in the manifest. Declare:
- **App activity > App interactions:** collected, **not shared** (Google processes it for the developer as a service provider),
  purpose **Analytics**. The user can turn it off in Settings (Support), so you may tick "Users can choose whether this data is
  collected" for as long as that switch stays in the app.
- **Device or other IDs > Device or other IDs:** collected (the Firebase app-instance ID), purpose **Analytics**.
- **App info and performance > Diagnostics:** only if you add Crashlytics later (not in this build).
- Data is encrypted in transit (HTTPS). Deletion: the app-instance ID resets when the app is uninstalled; offer removal by email
  if you want to answer the deletion question.
The privacy policy of 9 December 2026 (section "Anonymous usage numbers") says the same, so merge this branch and deploy the pages
before you submit the form.

### Not collected by the developer

Name and email (read by Google sign-in on the phone, never sent to the developer), phone-use time,
routine, purchase details (Google Play handles the payment; the app only learns whether Pro is owned),
location, contacts, photos, files, messages, the list of installed apps. The only things the developer
holds are the invite records described above.

## 2. Ads (App content > Ads)

**Does your app contain ads?** Yes. Banners on some dashboard pages, videos a person chooses to watch, and (from version 139) one full-screen ad after a Monk session or a study session of 45 minutes or more has ended, in the free version only.

## 3. Advertising ID (App content > Advertising ID)

**Does your app use an advertising ID?** Yes. Purposes: Advertising or marketing; Analytics; Fraud
prevention. (The Google Mobile Ads library adds the `AD_ID` permission by itself.)
If you build a version without ads (`ads_enabled` = false and the ads library removed), answer No.

## 4. Content rating (App content > Content rating)

Category: **Utility, Productivity, Communication or Other**. Answer **No** to violence, sexual content,
language, controlled substances and gambling. Answer **Yes** to "users can interact or share information" (Circle: a name, daily
numbers, ready-made cheers, and short notices, tasks and notes written by mentors and owners; people and circles can be reported and
blocked), and to "digital purchases" and "ads" if asked. The questionnaire has to be answered again for this version.

## 5. Target audience and content (App content > Target audience)

Choose **18 and over** unless you decide to serve teenagers. Choosing an age group below 18
triggers extra rules about ads and data, and under 13 triggers Google's Families policy, which this
app has not been built for. If you do want teenagers, say so before publishing so the ads can be set
to suit them (child-directed or under-age-of-consent ad settings).

## 6. Other App content forms

| Form | Suggested answer |
| --- | --- |
| App access | **Some functions need a sign-in.** Add an instruction: "Everything works without an account except two optional parts: Groups (study groups, called Circle before version 139) and the Drive backup. Both use Sign in with Google: open the Circle tab, type any name and tap Continue with Google. Any Google account works, there is no user name or password of our own." |
| Government apps | No |
| Financial features | None. (Buying Pro through Google Play is not a financial feature.) |
| Health apps | The app plans sleep and rest times but does not track or give health advice. Read Google's current list of health features and tick **None** only if none apply. |
| News apps / COVID-19 | No |

## 7. Permissions that Play asks you to explain

### Foreground service (App content > Foreground service permissions)

- Type: **System exempted** (`FOREGROUND_SERVICE_SYSTEM_EXEMPTED`).
- Why: "The app rings an alarm at the exact minute a slot of the user's routine starts, using the
  exact-alarm permission. The service plays the alarm sound and vibration until the user answers
  the question on screen, for at most five minutes, then stops."
- Google may ask for a short **screen recording**: schedule a test alarm (Settings > Alarms > Test alarm),
  lock the phone, show it ringing and the question screen, then answer it.

### Exact alarms

The app uses `SCHEDULE_EXACT_ALARM` (the user allows it in Android settings; the app checks it, explains
it and sends the user to the right setting). It does **not** use `USE_EXACT_ALARM`, which Google limits to
apps whose main job is alarms, timers or calendars. If Play Console asks about exact-alarm use, the
answer is: "Alarms at the start of each scheduled slot of the user's daily routine."

### Full-screen intent (`USE_FULL_SCREEN_INTENT`)

Used only to show the alarm question over the lock screen when an alarm rings. On Android 14 and later
the app checks whether it is allowed and shows a button to the setting if not. If Play Console asks
for a declaration, answer that alarms are how the user answers each slot's question, and the full-screen
screen is shown only while an alarm is ringing.

### Usage access (`PACKAGE_USAGE_STATS`)

This is a special permission that the user turns on in Android settings. I could not find a Play form
that is specific to it. Before the permission is requested, the app shows a plain message saying what is read,
that it stays on the phone, and that the user can switch it off. If Play review asks, the reason is:
"Shows the user's own phone-use time on their home screen and in their own reports, and counts the minutes for the
daily app limits the user sets on the home screen."

### Strong lock: Display over other apps (`SYSTEM_ALERT_WINDOW`) and a foreground service of type `specialUse`

Both are used only by the **Strong lock**, which holds the apps the user locked or paused when they are opened from Recents, App
info or a notification. It is **on by default but does nothing, and shows no notification, until the user has made a lock or a
pause**; the user can switch it off in Settings > Home screen > Strong lock. Nothing is granted silently: the user gives the two
special permissions (Usage access, Display over other apps) in Android's own settings, and the app explains each in a plain
message first (right after the user saves a lock or a pause, or from the Strong lock card). While a lock or a pause exists and both are given, a small foreground service (`GuardService`, type
`specialUse`, with a notification that says "Strong lock is on") looks at which app is in front, using the same Usage access the
daily limits use, and, only when that app is one the user locked or paused, covers it with the same lock or pause screen the
home screen shows. It reads nothing but the name of the app in front, compares it with the user's own list on the phone, keeps
nothing and sends nothing. The phone and dialer, Settings, system screens, the keyboard, home apps and Dinacharya Minimalist Launcher itself are
never covered, so the user can always call, undo the setting or uninstall.

What Play Console may ask, and a ready answer:

- **Foreground service permissions > Special use:** subtype text (also in the manifest):
  "Holds the apps the person has locked or paused, wherever they are opened from, by showing the lock or pause screen in front of
  them." Why: "The user chooses apps to lock or pause for a time. To hold such an app when it is opened from recent apps, a
  notification or another launcher, the app must keep watching which app is in front while the user's lock is on. The service
  runs only while the user has a lock or a pause, the user can switch it off in the app, and a notification is shown the whole time it runs."
  Google may want a **short screen recording**: lock an app (the app asks for the two permissions), open the app from the recent-apps
  screen and show the lock screen coming up in front of it.
- **Display over other apps / `SYSTEM_ALERT_WINDOW`:** "Used only to show the user's own lock or pause screen in front of an app
  the user locked or paused, and only while the user has a lock or a pause, has not switched the Strong lock off and has allowed the permission in Android settings.
  It is not used for ads, for anything the user did not choose, or to hide what the app is doing."
- This is not an accessibility service, and the app still does not use `QUERY_ALL_PACKAGES`. Be honest that this is a
  self-control feature the user sets up for themselves; Google's review may ask for a recording or decide that the permission is not
  acceptable for the app. If that happens, the app works without it (the Strong lock is optional): remove
  `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE_SPECIAL_USE` and the `GuardService` entries from the manifest, or switch the
  Strong lock card off in the code, and publish again.

### Battery limits

The app does **not** declare `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and does not show the one-tap allow pop-up (Play
accepts it only for a few kinds of app). It explains the setting and opens the app's own info page, and Android's
battery list, where the user chooses Unrestricted.

### Home screen (the `HOME` intent filter)

The main activity declares the `HOME` category so the user can choose Dinacharya Minimalist Launcher as the phone's home app
in Android's own setting (the app asks through Android's role request, which shows the system's question).
No Play Console form is specific to this. If review asks how the "pause" works, the answer is: "The pause is a
screen inside the app's own home screen, shown before the app opens an app the user chose to slow down. The
user can always tap Open anyway after a few seconds. By default the app does not draw over other apps, does not use an
accessibility service, and does not block or close any app. Only if the user switches on the optional Strong lock, the lock or
pause screen can also appear in front of an app they chose, using the permissions explained in the next section." The app does
not use accessibility services or `QUERY_ALL_PACKAGES`. It has `REQUEST_DELETE_PACKAGES` only so that "Uninstall" in the menu of an
app opens Android's own question; nothing is removed without it.

### The live wallpaper (`BIND_WALLPAPER` service)

The app contains a live wallpaper service that draws the user's own routine (a picture of the day). It is
not a separate product: it is how the launcher shows the day, so it also appears on the lock screen and in the
recent-apps screen. The launcher asks Android to switch to it with `ACTION_CHANGE_LIVE_WALLPAPER`; Android shows
its own preview and the user confirms. The wallpaper uses no permission, reads nothing but the user's routine on
the phone and sends nothing anywhere. The manifest marks the live-wallpaper feature as not required, so phones
without it can still install the app.

### The alarm screen (`USE_FULL_SCREEN_INTENT`)

The alarm question for each slot (and bedtime) opens as a full-screen notification over the lock screen, the
purpose Android reserves this permission for in alarm apps. On Android 14 and newer the user can switch it off in
Android's settings; the app's checklist has a button for it and the alarm still rings and notifies if it is off.

### Open the notification shade (`EXPAND_STATUS_BAR`)

An ordinary permission (granted at install, no form) that lets a swipe down on the home screen open the
notification shade. If a phone refuses, nothing happens and the system's own swipe still works.

### Billing

`com.android.vending.BILLING` is added for the Pro purchase (the monthly plan and the lifetime plan).

## 8. Pro: a lifetime product and a monthly subscription

Dinacharya Pro is sold two ways, and the app shows both on its Pro screen. Create both in Play Console (the app needs an
uploaded build with the Billing permission first). **The two IDs must match** `pro_product_id` and `pro_monthly_product_id` in
`app/src/main/res/values/monetization.xml`. The app shows whatever price Google Play reports; no price is written in the code.

### 8a. Lifetime: Monetize > Products > In-app products > Create product

- Product ID: `pro_unlock`
- Name: Dinacharya Pro (lifetime)
- Description: Removes ads and unlocks every saved day and the weekly view in reports, locked groups and strict locks, weekday and weekend routines, daily goals, all colour themes and the full focus rules (strict pauses, daily limits, any number of apps, playful pauses). Pay once, keep Pro for good.
- Price: **Rs 499** (India). Set it once, then Google converts it to other countries' prices.
- Status: Active.
- If you already created `pro_unlock` at Rs 99 for testing: open it, change the price to **499**, save. Nobody who bought it
  before loses Pro.

### 8b. Monthly: Monetize > Products > Subscriptions > Create subscription

- Product ID: `pro_monthly`
- Name: Dinacharya Pro (monthly)
- Benefits (up to 4 short lines): No ads; every saved day and the weekly view; locked groups and strict locks; all routines, goals and colours.
- Press **Add base plan**: Base plan ID `monthly` (any name you like), **Auto-renewing**, Billing period **Monthly**.
- Price: **Rs 49** (India). Set it once, then use "Update prices" to let Google convert it for other countries.
- Leave grace period and account hold at Google's defaults. No free trial or intro offer is needed (if you add one later the app
  still works: it offers the base plan, never the trial).
- Press **Activate** on the base plan. A subscription that is only saved as a draft is not offered to anyone.
- The app uses the single base plan. Do not add more than one base plan to `pro_monthly`.

### 8c. What the app does with them

- Pro is on while the lifetime product is owned **or** the monthly subscription is running. Someone who has both stays Pro
  until the lifetime product is refunded and the subscription has ended. The Pro screen tells a monthly subscriber who buys lifetime
  to cancel the monthly plan in Google Play (the app opens Google Play's own subscriptions page from "Manage subscription").
- People who bought `pro_unlock` before the monthly plan existed keep Pro; the app counts their old purchase as the lifetime plan.
- A monthly plan that is cancelled keeps Pro until the paid month ends; one that lapses (card declined, not renewed) loses Pro the
  next time the app starts with a network connection. Pro already earned is never taken away offline.
- Test both without paying: **Settings > License testing** (add your Gmail). Install from a testing track. Test subscriptions renew
  every few minutes and stop after a few cycles, which is a quick way to see the lapse.

## 9. Before you send the app for review

- Replace the **test AdMob IDs** in `monetization.xml` with your own: the App ID, the Banner and the Rewarded ad unit (README, "Earn from the app").
- Try the app as your **home app** on a real phone first (README, "The home screen"): the swipes, the all-apps list,
  the pause screen, and the way back with **Change home app**.
- Add testers in a **Closed test** and run it for 14 days with at least 12 testers (personal accounts).
- Add the **Play app signing SHA-1** to your Google Cloud Android client, or Google sign-in will fail
  for people who install from Play (README, "Publish on Google Play", step 8).
