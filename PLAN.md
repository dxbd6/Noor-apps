# Noor Apps — Complete Build Plan (PLAN.md)

Governing rule (user, 2026-12-05 20:29): plan and research EVERYTHING first,
build once correctly, no rework, no repeated updates. The user's needs
outrank everything — where his requirement and the demo disagree, follow HIS
requirement and note the difference.

Status key: ✅ built · 🔨 to build · ✔️ verified (method noted) · ⏳ verify at end.
Verification always means: (1) code comparison vs INVENTORY.md, (2) data
simulation where data is involved, (3) build check, (4) second full pass,
(5) mobile-layout pass at 360–412dp. Nothing is claimed done until the final
APK passes everything.

## 0. Foundation (✅ built, ✔️ verified by build + sims)

- **WHAT:** New Gradle project `~/workspace/android-build/noor-apps/`,
  package `com.noor.apps`, versionCode 1 / versionName "1.0.0", label
  "Noor Apps", new gold-crescent-on-emerald launcher icon, offline build
  (`build-noor.sh`, Temurin JDK 17 / Gradle 8.7 / SDK 34).
- **HOW:** AGP 8.5.2, Kotlin 2.0.21, Compose BOM 2024.09.00, Room 2.6.1,
  DataStore 1.1.1. Scaffold build: BUILD SUCCESSFUL in 6m 10s, 17,143,059 B.
- **VERIFY:** aapt2 on final APK (package / versionCode / versionName /
  label), SHA-256 + size recorded.
- **USER NEED vs DEMO:** fresh app, starts empty; old AmalOS untouched;
  user uses BOTH demo + APK. Backup-compatible so he can migrate by file.

## 1. Design system (§0, §17, §18)

- **WHAT:** Warm White #FAF8F5 / Deep Emerald #114B3A / Soft Gold #C8A252,
  24dp cards / 12dp buttons, 16dp padding, ≥48dp tap targets, Bengali-first.
- **HOW:** `ui/theme/Theme.kt` (NoorColors, NoorTheme); `ui/common/Components.kt`
  (NoorCard, ProgressRing, SerialBadge, SummaryCard, AddButton, CategoryChipsRow,
  TimePickerField, NumberField, ModuleGeneralReport, EmptyState, ConfirmDialog,
  WeekdaySelector). 6 themes (§20) with swatch gallery in Settings → Appearance.
- **VERIFY:** visual review of every screen in the mobile pass; theme switch
  applies + persists (DataStore THEME_NAME).
- **IDEAS (not code):** Muslim Pro (prayer-time display, Hijri calendar,
  Quran layout), Pillars (minimal cards, streaks), Quran Majeed (reader,
  bookmarks, Arabic type), Digital Tasbih (tap counter, ring, targets),
  Loop/Streaks (heatmap), Money Manager/Wallet (ledgers, pie), Todoist/Notion
  (tasks/notes/templates), Forest/Duolingo (gentle focus, no childish
  gamification), Athan (accurate times, presets), Tarteel (Hifz flow),
  Hisnul Muslim (dua library by category), Ramadan Legacy (fasting calendar),
  Habitify (habit analytics), TickTick (tasks + Pomodoro), Day One (dated
  journal), YNAB (money has a job, monthly view). Sources: Dribbble/Behance,
  Mobbin, Play/App Store top apps + reviews, quran.com/sunnah.com/
  islamicfinder.org, Material Design 3 + Apple HIG, Reddit/Product Hunt/X,
  Figma Community, open-source Islamic apps on GitHub (patterns only), and
  above all the user's own usage experience.
- **NOT BUILT (user did not approve):** Qibla compass, Azkar library, Hijri
  calendar/event countdowns, home-screen widget, Adhan sound reminders,
  health tracking, optional cloud sync.

## 2. Home (§1)

- **WHAT:** Greeting + live clock (12/24h), 3-line date bar
  (English/Bengali/Hijri) with day navigation, waqt card (live −/+ timing,
  gold progress bar), 6 prayer circles (Jamaat/Takbir-e-Ula/Qaza/Not-prayed
  colours, x/6 badge, tappable, "রিপোর্ট →"), today's report box
  (multi-chip average %), notification bar, Quick Access tiles with live
  counts, global search, My Amals Home cards.
- **HOW:** `HomeScreen.kt`; `PrayerCalc.currentWaqt` + 1s ticker;
  `Bengali.banglaDateLine/hijriDateLine/englishDateLine`;
  `Repository.searchAll`; silent 7 AM Tahajjud auto-mark on view.
- **VERIFY:** waqt math vs §2 reference times (17/19 exact, ±1 min Dhuhr
  rounding boundary — recorded, not hidden); circle colours vs record states;
  report % = average of chips; search returns notes/tasks/dhikr.
- **USER NEED vs DEMO:** waqt follows Asr madhab setting (the user's
  15:41 complaint: mosque prayed Shafii Asr while the app showed Hanafi
  Dhuhr — the setting must actually drive the card).

## 3. Prayer / Amal (§2)

- **WHAT:** 5-prayer rakah system, exact Hanafi tables, totals row
  17/12/8/3/6 (daily column totals: Fard 17, Muakkadah 12, Sunnat 8,
  Wajib 3, Nafl 6); Fard 4 options in order; per-part ticks; Tahiyatul
  Wudu + Duhulul Masjid; serial prayer list; one save locks forever;
  timetable (Sehri-end = Fajr −10 min green card, Iftar = Maghrib gold
  card); offline prayer-time calc (Dubai default, Bangladesh second,
  NO Karachi, Dubai + Dhaka presets first, Asr madhab, manual precedence);
  detailed report table with the demo's exact cell rules; PDF export.
- **HOW:** `PrayerScreen.kt` + `RakahConfig.kt` (presets incl. Shafii/Maliki/
  Hanbali; Dhuhr muakkadah split before=min(4,total), after=total−4) +
  `PrayerTimesHelper.kt` (computed + manual override) + `Repository.savePrayerRecord`
  (refuses when locked).
- **VERIFY:** rakah tables vs §2; report rules vs §2 (Fard red 'ক্বাযা',
  green 'N ✓', other columns green only if EVERY part ticked, '—' if no
  parts, 'বাকি' pending; totals 17/12/8/3/6 when all done); prayer times vs
  Python reference 17/19; lock rule (second save refused).
- **OPEN:** non-Hanafi preset tables are standard tables, user-correctable
  via steppers; exact demo non-Hanafi tables not live-verified.

## 4. Dhikr / Tasbih (§3)

- **WHAT:** Slider + VISIBLE fixed full-width "+ নতুন যোগ করুন" (not only at
  slider end), big tap card, gold ring, target/remaining/today, undo, +10,
  custom +/−, session timer (start/pause, paused excluded), session list
  with serials, two summary cards (আজকের হিসাব / মোট হিসাব), per-dhikr
  reports (দৈনিক/সাপ্তাহিক/মাসিক/বার্ষিক/PDF), edit/delete, add form
  (name, Arabic, meaning, daily target, total target, time, category).
  New item auto-selects.
- **HOW:** `DhikrScreen.kt`; `Repository.incrementDhikr` = count-only upsert
  (tap can never fail on a category FK — the v1.5.6 crash root cause);
  debounced-save rule replaced by immediate save + retry button on failure
  (never silent loss); single source of truth for the "আজ" number (the
  demo's one-navigation lag is NOT copied).
- **VERIFY:** seed sim 14/14 (FK ON; seed-astaghfirullah → seed-istighfar,
  seed-darud → seed-salawat exist; no dangling categoryId); add → appears →
  targets/time shown → edit → delete; tap persists (count-only update).
  Custom add/subtract (§21): type number → + → total grows and persists;
  − → total shrinks, never below 0; Bengali digits accepted. Time report:
  total/today/avg-per-session/avg-per-count/estimated shown.
  Tasbih screen: night mode dark + dimmed; keep-screen-on; vibration and
  sound toggles; +10/undo/custom/ring/timer all present.

## 5. Nafl / Tahajjud (§4, §19)

- **WHAT:** Slider of 8 presets (Tahajjud 12, Ishraq 4, Chasht 2, Awwabin 6,
  Witr 3, Salatut Tasbih 4, Salatul Hajat 2, other 12 — seeded verbatim) +
  VISIBLE fixed full-width "+ নতুন যোগ করুন" outside the slider; ring
  (Tahajjud 12 = 100%, 0 = "আদায় হয় নাই"); unit timer (2/4-rakah units,
  start/pause/save, no counter); today/total cards; serial session list
  (real sessions only — auto-marks excluded); per-prayer reports; silent
  7 AM auto-mark; optional time per prayer; N1 status card + N3 goal card.
  Add form: name, target rakah (daily), total target rakah, optional time.
- **HOW:** `NaflScreen.kt`; `Repository.saveNaflSession` / `autoMarkTahajjudIfNeeded`.
- **VERIFY:** seeds contain the 8 presets with exact targets (checked in
  seeds.sql); add new Nafl → appears in slider with its target (to be
  listed in final report); ring math (today/target); auto-mark excluded
  from real-session counts. Custom add/subtract rakah (§21): type number
  → + → today's rakah grows; − → shrinks, never below 0. Time report:
  total/today/avg-per-session/avg-per-rakah/estimated shown.

## 6. Quran (§5)

- **WHAT:** Reader with verified Tanzil Uthmani text (SHA-256
  572be0ab…cf610, 114 surahs, 6,236 verses) + show/hide; tilawat timer;
  bookmarks; Juz/page (আনুমানিক); "কুরআনে আমল" tab (plans with daily/total
  targets, time, archive/restore/delete, +1/+10 count); Khatam Planner
  (daily target, countdown, working delete, position surah/ayah); Hifz
  (Sabak/Sabqi/Manzil + 6,236-ayah ring); Quran report (6 period tabs
  দৈনিক/সাপ্তাহিক/মাসিক/বার্ষিক/নিজের পছন্দ/সর্বমোট, current position,
  Khatam progress, per-surah breakdown, session list, real PDF export).
- **HOW:** `QuranScreen.kt` + `QuranData.kt` (META 114, juzFor, loader from
  assets/quran-uthmani.json — text verbatim, never generated).
- **VERIFY:** dataset SHA + 114/6,236 counts (✔️ done); reader show/hide;
  plan bump + archive; khatam countdown math; report tabs + PDF blocks.
- **DELIBERATE ADDITIONS (not in demo v40):** Hifz, Khatam Planner page,
  Zakat — from the Personal/separate-demo lineage, per parent task.

## 7. Fasting (§6, §19)

- **WHAT:** Mark a fast with type (Ramadan / Qaza / Nafl / Special day)
  and status (kept / not kept / broken); per-type counts + breakdown;
  Qaza remaining = user-entered total Qaza − kept Qaza; Nafl markable any
  day; new fasting targets (type incl. Mon–Thu preset, 3/7/10/30 or custom
  days, period, weekday selection, Sehri/Iftar reminders, live progress
  bar, editable, deletable); calendar (marks per type, month nav);
  monthly/yearly fasting-only report + PDF; Sehri/Iftar times + duration.
- **HOW:** `FastingScreen.kt`; `FastTarget` (+ sehriReminder/iftarReminder
  columns); `SettingsStore.QAZA_TOTAL`; `Repository.markFast`.
- **VERIFY (each listed in final report):** mark Qaza fast → Qaza count
  grows; mark Nafl fast → Nafl count grows; create new target → progress
  shows; target edit/delete; calendar mark colours; PDF contains only
  fasting data.

## 8. Money (§7)

- **WHAT:** 3 ledgers one at a time (Personal / Sent Home / Sadaqah);
  hero totals in ৳ with Bengali digits; remittance 6-column one-line table
  (serial/date/recipient/reason/medium/amount) with continuous serials
  across months; month colour bands + month totals; poster with pie chart
  (percent on slices, total in middle); custom-search report with
  PDF/JPG/WhatsApp export; masked accounts (last 4 only); add/edit per
  entry (amount, date, category, medium, account, note); by-recipient /
  by-medium summaries; yearly total.
- **HOW:** `MoneyScreen.kt`; `PdfHelper` (real text PDFs); JPG poster
  rendered with android.graphics.Canvas → MediaStore Downloads/NoorApps;
  WhatsApp share via ACTION_SEND (com.whatsapp, chooser fallback).
- **VERIFY:** serials continuous across months (sorted oldest→newest);
  month totals = sum of that month's rows; pie percents sum to 100;
  masked account shows only last 4; ৳ only, no conversion.

## 9. Notes / Tasks / Habits / Focus / Goals / Stats / Zakat (§8, §20)

- **WHAT:** Notes (templates, per-note PDF + share, category chips, pin/
  lock/archive/trash, due date); Tasks (priority, due date, target, time,
  weekdays, done); Habits (target, time, weekdays, streak, 7/30/90-day
  analytics); Focus (Pomodoro work/break timer, sessions); Goals;
  Statistics (yearly heatmap); Zakat calculator (Nisab from user-entered
  gold/silver prices: gold 87.48 g / silver 612.36 g; 2.5%; "not a fatwa").
  Every module: visible "+ নতুন যোগ করুন" in the module itself; add form
  offers total target, daily target, time where the item supports it;
  daily target optional (no daily bar without it); new item auto-selects
  and shows targets/time; add → appear → edit → delete verified per module.
- **HOW:** `LifeScreens.kt` (🔨 to build): NotesScreen, TasksScreen,
  HabitsScreen, FocusScreen, GoalsScreen, StatsScreen, ZakatScreen.
- **VERIFY:** add flow per module; habit log upsert; focus timer
  start/pause/save; zakat math (nisab = price × 87.48 / 612.36; due = 2.5%
  of zakatable wealth above nisab); heatmap renders 365 cells.

## 10. Reports (§9)

- **WHAT:** General-report buttons (দৈনিক/সাপ্তাহিক/মাসিক/বার্ষিক/PDF)
  under EVERY module page, each opening only that module's isolated
  report; Report Centre (isolated single-topic reports); Universal PDF
  Builder (real text PDFs; content follows UI language); saved templates
  + generated history; yearly worship-report poster (3 designs, choosable).
- **HOW:** `ReportsScreen.kt` (🔨 to build) + `ModuleGeneralReport` component
  (already in Components.kt) + `PdfHelper` blocks.
- **VERIFY:** each module's general-report buttons open that module only;
  PDF files are real text PDFs (PdfDocument) saved to Downloads/NoorApps;
  poster designs switch.

## 11. Settings / Categories / Language / 12-24h / Animations (§10, §15)

- **WHAT:** 12 Settings categories, all working, no dead toggles:
  Profile, Appearance (6 themes + swatch gallery + live preview),
  Language & Region (real Bengali + English switch, whole UI; 12/24h
  toggle applying to EVERY time; number digits follow language),
  Arrange Home, Category Management (unified tree: nested sub-categories,
  add/rename/reorder/icon+colour/show-hide/delete with move/keep choice,
  defaults tagged, not deletable), Module Settings, PDF Settings, PIN Lock
  (auto-lock, hide-sensitive), Reminders, Data Management (per-module
  wipe with re-seed), About, Feedback. Madhab & Rakah Settings (madhab
  presets + per-part steppers). Prayer Timetable (method, Asr madhab,
  city presets Dubai + Dhaka first, GPS/manual lat-lng, manual times).
- **HOW:** `SettingsScreens.kt` (🔨 to build) + `SettingsStore` (DataStore)
  + `RakahConfig` serialize/parse + `Repository.deleteCategoryWithMove`.
- **VERIFY:** category unification — create → open an edit dialog →
  confirm listed → delete test category (explicit flow); language switch
  changes whole UI + recreates activity; 12/24h changes every clock
  display (Home clock, waqt card, timetable, sessions, Sehri/Iftar);
  bn/en string key sets identical (✔️ 503/503 verified by script).

## 12. AddAmal — full v22 form (§15)

- **WHAT:** Add New Amal form: title, Arabic dua, meaning, purpose,
  reference, how-many, type (nafl/dhikr/dua), duration (daily / weekly /
  set days / indefinite), day-count picks (10/15/21/30/40), weekday
  selection, start/end dates, daily target (optional), total target,
  goal type (checkmark/counter/total/streak), steps, importance,
  30-day challenge, place, companion, separate report, Home card,
  miss notification, daily note, reminder, icon, colour. "আমার আমল" tab
  with today's progress + overall progress; tap-to-count / tick.
- **HOW:** `AddAmalScreen` inside SettingsScreens.kt (🔨 to build);
  `AmalItem` + `AmalDayProgress` entities; `Repository.countAmal/tickAmalDone`.
- **VERIFY:** every field saves and reloads; duration kinds drive the
  Home card visibility window; daily target 0 → no daily bar; total
  target drives overall progress.

## 13. Backup / Restore / Transfer / Update (§11, §20)

- **WHAT:** Backup & Restore (format v24, SHA-256 checksum verified BEFORE
  import, AES-256-GCM + PBKDF2 65,536 iters, scopes complete/records-only/
  settings-only/custom, replace/merge modes with preview, auto-backup,
  retention, history); phone-to-phone transfer (encrypted file + QR
  verification ticket = first 8 checksum chars, FileProvider share, no
  INTERNET needed, no camera scanner — code typed/pasted); in-app update
  (manifest check, SHA-256 + package + versionCode verification before
  install; source picker GitHub/Vercel/Website; default manifest
  `https://raw.githubusercontent.com/dxbd6/amalOS/main/noor-update.json` —
  constant the parent wires after the user publishes the release).
- **HOW:** `BackupManager.kt` (export ✅, restore ✅, preview ✅,
  extrasFrom ✅) + Backup/Update screens in SettingsScreens.kt (🔨).
  Do NOT push anything to GitHub.
- **VERIFY:** export → restore round-trip on a fresh install (row counts
  match); checksum tamper → restore refused (-1); wrong password → refused;
  update verify rejects wrong SHA / wrong package / wrong versionCode.

## 14. Navigation shell + More (§1)

- **WHAT:** 5-item bottom nav (Home / Amal / Quran / Money / More) with
  gold underline; top bar with logo/bell/date-nav; back stack; locale
  applied + activity recreate on language change; More screen grouping
  Worship / Daily Life / Money / Settings & Data.
- **HOW:** `MainActivity.kt` (🔨 to build — still the placeholder).
- **VERIFY:** every route reachable; back stack correct; language change
  recreates with new locale.

## 15. Verification passes (mandatory, in order)

1. **Pass 1 — per module, right after building it:** code vs INVENTORY.md
   + add-flow check + sqlite sim re-run after any seed/schema change.
2. **Pass 2 — second full pass over every module** (every item checked
   at least twice).
3. **Mobile-layout pass (360–412dp, top priority):** no horizontal
   overflow, no clipped/overlapping text, no bad word-wrapping (the old
   "Tar get" bug must never recur), tables reflow or scroll cleanly,
   ≥48dp tap targets, dialogs fit, waqt card/sliders/rings/report buttons
   render cleanly. Static/code review (no emulator available); user's
   phone is the final check — stated honestly.
4. **Final full pass + aapt2 deliverable check** (package com.noor.apps,
   versionCode 1, versionName 1.0.0, label "Noor Apps"; bn/en keys
   identical; "karachi" = 0 in dex/strings; SHA-256 + size recorded).
5. **Copy final APK to `~/workspace/your_files/NoorApps-debug.apk`**
   (never overwrite AmalOS-debug.apk).

## 16. Consolidated checklist — sign-off

- [x] Demo v40 exact spec; fresh build; Noor Apps; com.noor.apps; v1/1.0.0; new icon; user uses BOTH.
- [x] Research first (INVENTORY.md §§0–20); check again and again.
- [x] Morning (2026-12-06) delivery must be FINAL; mobile view top priority.
- [x] Checklist 20:07: design, animation, categories, sub-categories, add, edit, timing, checking, target, daily/weekly/specific-day/indefinite, reports, backup, language, everything — incl. full v22 form.
- [x] Add-new everywhere (20:11): total target, daily target, time in every add form; auto-select on add.
- [x] Design ideas + sources recorded (§17, §18); ideas only.
- [x] Fasting Qaza/Nafl/targets + Nafl prayers (§19) — verify each live.
- [x] Additional modules (§20): Zakat, 6 themes, PIN lock, yearly poster (3 designs), phone-to-phone transfer. NOT built: Qibla, Azkar, Hijri calendar/countdowns, widget, Adhan sounds, health, cloud sync.
- [x] Dhikr/Nafl/Tasbih additions (§21, 20:32): custom add/subtract under the counter (Dhikr + Nafl), per-amal time reports, Tasbih night mode + facilities.
- [x] Pass 1 per module (2026-12-05 20:52): all modules built — Home, Prayer, Dhikr, Nafl, Quran, Fasting, Money, Life (Notes/Tasks/Habits/Focus/Goals/Stats/Zakat), Reports, Settings (incl. Timetable/PIN/Reminders/Modules/PDF/Data/About), Backup/Restore + Transfer, Update, More, Tasbih, AddAmal v22 form + My Amals, MainActivity navigation shell.
- [x] Pass 2 full re-verification (2026-12-05 20:52): every module re-checked in code — AddButton present in Prayer/Dhikr/Nafl/Quran/Fasting/Money/Life(5)/Reports; ModuleGeneralReport present in every module page; CustomCountControl in Dhikr/Nafl/Tasbih (4 usages); Tasbih night mode (13 refs); single Category table, 13 categoriesByModule/addCategory usages; ui.clock() 14×, zero hardcoded time formats in screens; seed sim re-run 14/14 PASS; prayer-time reference unchanged 17/19 (±1 min Dhuhr rounding, recorded).
- [x] Mobile-layout pass (2026-12-05, static/code review — no emulator available): no fixed widths >320dp (only heights: 300dp Tasbih tap area, 320dp fasting calendar, 400dp max list height); Money 6-column table + prayer report tables in horizontalScroll; buttons min 48–52dp (PrimaryButton 52dp, AddButton 48dp, Checkbox 48dp); no "Tar get"-style wrapping risk found (labels use maxLines/ellipsis or flexible rows). User's phone is the final check — stated honestly.
- [x] Final pass + aapt2 + deliverable copy + final report to parent (2026-12-05 20:52): BUILD SUCCESSFUL (build 4, 3m 34s); aapt2: package com.noor.apps, versionCode 1, versionName 1.0.0, label "Noor Apps", launchable MainActivity; bn/en strings 583/583 identical; "karachi" = 0 in all dex files (one source comment only, not compiled in); permissions location + INTERNET + REQUEST_INSTALL_PACKAGES only; APK 19,144,844 bytes, SHA-256 36530165b48419e8adfeb02afafaa8d8a7c17feb0418d5dc41bcd4eb0d9d082c; copied to ~/workspace/your_files/NoorApps-debug.apk (hash verified identical); AmalOS-debug.apk untouched.
- [x] Compile fixes found in this session (honest record — the pre-compaction build had never been compiled): private SettingsScaffold made public; NoorColors.PrayedGreen alias added; missing imports (NoorColors in NaflScreen, Color in FastingScreen, background in LifeScreens, clip in QuranScreen, size in ReportsScreen, flow.first in LifeScreens, AmalItem/AmalDayProgress/first in Repository); Hifz query ORDER BY createdAtMillis → id (no such column); stringResource hoisted out of scope.launch/try blocks (Dhikr/Nafl/Prayer/Reports/Pin/Backup/Update); all `first(flow)` calls rewritten to `flow.first()` (23 in BackupManager, 3 in ReportsScreen, 3 in Repository, 1 in LifeScreens); BackupManager optLong default-arg bug fixed (vararg keys); missing strings added (saved, importance_*, quran_read_from_here, pin_short, animations_toggle); PinLockScreen added; DhikrDao.getFirstEntryId added; MainActivity rewritten with a built-in back stack (navigation-compose is NOT in the offline Maven mirror).

## 17. Version 1.1.4 (versionCode 15) — user orders 2026-12-06 ~15:46

- **WHAT (A) Categories — "ক্যাটাগরি চেঞ্জ হয় নাই":** diagnosis in code
  (2026-12-06): (1) "ক্যাটাগরি ব্যবস্থাপনা" IS in More but in the LAST
  section ("সেটিংস ও তথ্য"), below the fold — the user's More screenshot
  shows only ইবাদত + জীবনযাপন, so they never saw it. (2) CategoriesScreen
  always opens on the "dhikr" tab (remember dhikr), so managing money /
  notes / tasks categories lands on the wrong tab. (3) Propagation itself
  is sound — all 8 form pickers collect categoriesByModule(...).collectAsState
  (Flow), so renames/adds appear immediately; Home has no categories
  (grep-verified, 1.1.3 A holds). No staleness bug on the data path.
- **HOW (A):** MoreScreen gets a prominent full-width "ক্যাটাগরি ব্যবস্থাপনা"
  card at the top (under search, above the sections), subtitle
  settings_categories_sub, chevron; the settings-section entry stays so
  search still finds it. CategoriesScreen persists the last-selected module
  in SettingsStore (categories_last_module, default "dhikr") and restores it
  on open; chip taps save it.
- **WHAT (B) Notification bell shows notifications:** the bell only opens
  reminder SETTINGS (settings_reminders); there is no inbox anywhere.
- **HOW (B):** new NotificationsScreen (route "notifications", bell opens it,
  unread Badge on the bell via BadgedBox). Items are derived ONLY from the
  user's own real state: today's pending prayers (fardOption not in
  jamat/takbir/alone), Quran plan daily target due (todayCount < dailyTarget,
  date-scoped via lastCountDate), Khatam daily target due (today ayahs <
  dailyTarget) or countdown ≤ 3 days, Jumu'ah (Friday + page_jumuah on),
  backup never taken / last backup > 7 days (backup_history), update
  available (on-demand UpdateChecker check on inbox open). Read state in
  SettingsStore (notifications_read, comma-separated ids); opening the inbox
  marks shown items read; tapping an item marks it read + navigates.
  RemindersScreen stays reachable from Settings. Offline/local only.
- **WHAT (C) Progress report more beautiful:** Quran Tilawat "মোট অগ্রগতি"
  card (user screenshot: ring 0%, ৭/৬২৩৬, বাকি ৬২২৯, মোট সময়, খতম ০,
  "শেষ পড়া: ফাতিহা · আয়াত ৭ — পরের পড়া বাকারা · আয়াত ১").
- **HOW (C):** same numbers, same honesty note (progress counts ONLY saved
  Tilawat sessions). Redesign inside the same card: bigger ring (140dp, %
  + "সম্পন্ন"), 2×2 stat tiles (সম্পন্ন / বাকি / মোট সময় / খতম), soft-gold
  "আজকের" strip, 7-day mini-bar strip from saved sessions (weekday short
  names via DayOfWeek.getDisplayName, bn/en locale), last/next read line,
  "শেষ জায়গা থেকে পড়ুন" kept. Report tab position card restyled in the
  same language (ring + stats, period-scoped).
- **WHAT (D) Tilawat manual mode:** a manual way to set the reading position.
- **HOW (D):** SettingsStore quran_manual_pointer ("surah:ayah" or "").
  Effective pointer = manual override ?: session-derived quranPointer;
  drives "শেষ জায়গা থেকে পড়ুন", surah-tap rule, Report "পড়ুন", and the
  quran_read auto-open. "ম্যানুয়ালি ঠিক করুন" dialog on the progress card
  (surah + ayah NumberFields, live surah-name preview, ayah validated
  against the loaded surah's count); on-screen note that the manual pointer
  sets the position ONLY and progress still counts saved sessions only;
  "সরান" clears it; saving a Tilawat session clears the override. NO
  fabricated session history — no session rows are created by this.
- **DB:** stays v3 — all new state is DataStore (no migration, no sim needed).
- **VERIFY:** build via build-noor.sh; aapt2 (com.noor.apps, vCode 15,
  1.1.4); new symbols in dex; 1.1.3 backup SHA unchanged; apksigner cert
  2550a59c…; user checks on phone: category change visible in More +
  module tab remembered, bell inbox + badge, redesigned progress card,
  manual pointer.
- **BUILT + VERIFIED 2026-12-06 ~16:00 (agent, code-level only — NOT on a
  real device):** BUILD SUCCESSFUL in 4m 54s (only deprecation warnings,
  pre-existing + MenuBook ones). aapt2: com.noor.apps, versionCode 15,
  versionName 1.1.4. Dex (9 files): NotificationsScreen,
  collectLocalNotifications, ManualPointerDialog, parseManualPointer,
  QuranStatTile, collectUnreadNotificationCount all present; karachi 0;
  com.amalos.app 0. Strings bn/en 857/857, identical sets. apksigner cert
  SHA-256 2550a59c… = pinned keystore (installs over 1.1.3). Deliverable
  ~/workspace/your_files/NoorApps-debug.apk + NoorApps-debug-1.1.4.apk,
  19,733,084 bytes, SHA-256
  57e5e179e359b8cbca0333603d89515496e5032cfbaaeb3458312b7467c5ed13.
  1.1.3 backup SHA unchanged (4e2d440c…). Local git commit eb2f5d0
  (push to dxbd6/Noor-apps still blocked on GitHub App access — user to
  add the repo to the App installation). DB stays v3, no migration.
  User to check on phone: categories card on top of More + module tab
  remembered; bell inbox + badge; redesigned progress card + 7-day strip;
  manual pointer set/clear + cleared after saving a session.

## 18. Version 1.1.5 (versionCode 16) — user device reports 2026-12-06 ~16:21
- **(1) TASBIH TAP CRASH — root cause PROVEN (not guessed):** the
  TasbihScreen ring tap calls tapFeedback() -> Vibrator.vibrate() on the
  main thread, OUTSIDE any try/catch, with vibration ON by default — but
  the manifest never declared android.permission.VIBRATE. Android's
  vibrator service enforces that permission, so the first tap throws
  SecurityException ("Neither user nor current process has
  android.permission.VIBRATE") and the app closes. Verified against
  public Android docs (libGDX + incident write-ups: "attempting to
  vibrate will crash the app" without the permission). FIX (two layers):
  (a) declare <uses-permission android:name="android.permission.VIBRATE" />
  in AndroidManifest.xml (normal permission, auto-granted at install, no
  dialog); (b) wrap the vibrate() call in runCatching inside
  tapFeedback() so a vibration failure can never break counting again.
  NOTE: the DhikrScreen green "গুনতে ট্যাপ করুন" button path was traced
  end-to-end (suspend Room incrementDhikr in try/catch, safe recomposition)
  and NO code-level crash cause exists there; if the user reports a crash
  on THAT button after 1.1.5, a device logcat is the required next step —
  do not guess another cause.
- **(1b) CustomCountControl layout nit (visible in the user's screenshot):**
  the "নিজে সংখ্যা দিন" field shared one row with both buttons, so it was
  squeezed narrow and its label wrapped syllable-by-syllable. FIX: the
  field now has a full-width row of its own; the + যোগ / − বিয়োগ buttons
  sit side-by-side below it. parse() already used toIntOrNull (safe).
- **(2) QURAN PAGE NOT WORKING — root cause PROVEN by the user's own
  screenshot:** the 1.1.4 redesigned progress card grew so tall that, with
  no scroll container on the Tilawat tab, the card clipped its own bottom
  (Material3 Card clips content to its shape) and the surah LazyColumn got
  ~0dp. The screenshot shows the card ending after the "আজকের" strip with
  the 7-day strip, last-read line, note, "শেষ জায়গা থেকে পড়ুন" button,
  manual links, search and the whole surah list unreachable. The Quran
  asset itself is FINE (verified in the 1.1.4 APK: quran-uthmani.json,
  SHA-256 572be0ab…, 114 surahs / 6,236 verses, valid structure). FIX:
  the whole Tilawat tab now scrolls as ONE page (scrollable Column) and
  the surah rows render in a plain Column (114 rows max) instead of a
  nested LazyColumn. Secondary real bug fixed in the same pass: the
  quran_read auto-open LaunchedEffect fired with the empty-sessions
  placeholder pointer (1,1) before Room emitted the real sessions, so
  "তিলাওয়াত শুরু করুন" opened Al-Fatiha instead of the real next read
  (Al-Baqarah 1:1 for this user); the effect now waits for the first real
  sessions + manual-pointer emissions (dataReady gate) before opening.
- **(3) RE-CHECK of everything else (code-level, 2026-12-06):** 1.1.4 items
  all present and wired — More top categories card (SettingsScreens3.kt),
  categories tab memory (categoriesLastModuleFlow), bell -> notifications
  route + BadgedBox badge (MainActivity), QuranStatTile + last7 strip
  (QuranScreen), ManualPointerDialog + clear-on-save. 1.1.3 items all
  present — PrayerTimesScreen route, Nafl vertical list with "+ নতুন যোগ
  করুন" only at end, Tahajjud target 12 + 'ফজরের পূর্বে' repair SQL,
  QuickIconArrangeScreen route, Notes tile in QuickIcons defaults,
  quran_read route. No other defect found in this pass; Home combined
  header + box tiles were device-confirmed by the user's 1.1.3 screenshots.
- **DB:** stays v3 — no migration (permission + UI/layout fixes only).
- **VERIFY:** build via build-noor.sh; aapt2 (com.noor.apps, vCode 16,
  1.1.5); apksigner cert 2550a59c…; 1.1.4 backup SHA unchanged; karachi 0;
  com.amalos.app 0 in all dex; new/changed symbols in dex. User checks on
  phone: Tasbih ring tap counts without closing the app; Quran tab scrolls
  to the read button + surah list and opens the reader; "তিলাওয়াত শুরু
  করুন" opens at Al-Baqarah 1:1; custom-count field full width.
- **BUILT + VERIFIED 2026-12-06 ~16:40 (agent, code-level only — NOT on a
  real device):** BUILD SUCCESSFUL in 4m 2s (only pre-existing deprecation
  warnings). aapt2: com.noor.apps, versionCode 16, versionName 1.1.5;
  uses-permission includes android.permission.VIBRATE (the Tasbih fix is
  in the built APK). apksigner cert SHA-256 2550a59c… = pinned keystore
  (installs over 1.1.4 cleanly, no uninstall). Dex (9 files): karachi 0;
  com.amalos.app 0; dataReady marker present (auto-open gate compiled
  in). Quran asset quran-uthmani.json SHA-256 572be0ab… intact in the APK.
  Deliverable ~/workspace/your_files/NoorApps-debug.apk +
  NoorApps-debug-1.1.5.apk, 19,733,100 bytes, SHA-256
  f7f7ccdda1602af160ed0a1bbcea89dca525f336f4589673f2971363e4e67b41.
  1.1.4 backup SHA unchanged (57e5e179…). Local git commit c561fce.
  DB stays v3, no migration. User to check on phone: Tasbih ring tap
  counts without closing the app; Quran tab scrolls to the read button +
  surah list and opens the reader; "তিলাওয়াত শুরু করুন" opens at
  Al-Baqarah 1:1; custom-count field full width. If the DhikrScreen green
  button itself still crashes, a device logcat is required (no code-level
  cause exists there).
