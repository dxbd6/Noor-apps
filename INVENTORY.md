# Noor Apps — Demo Inventory (source: amalos-mvp-demo v40)

Status: DRAFT — grounded in `parity-inventory.md` (516 lines, demo v38 + Personal
inspection), `step5-inventory.md` (v1.5.7 verification log), and the verified demo
history v1–v40. A live inventory inspection of the demo (id `56bde55d`) is running;
its findings will be folded in here before module code is written. No module is
built until its section below is marked inventoried. Every item is checked TWICE
(see §13 verification log).

## §0 Global rules & design tokens (apply to every module)

- UI language: Bengali by default. Noor ships a REAL Bengali + English switch
  (both fully translated) — this is a deliberate, parent-ordered improvement over
  the demo, where the language choice only changed date/time/number formats.
- Currency: Bangladeshi Taka (৳) ONLY. No AED, no conversion.
- Design tokens: Warm White #FAF8F5, Deep Emerald #114B3A, Soft Gold #C8A252,
  border #E9E1D1, 22px dot texture, 24px card corners, 12px buttons/inputs,
  Hind Siliguri / Noto Sans Bengali fonts, Amiri for Arabic.
- Bottom nav, 5 items: Home, Amal, Quran, Money, More — gold underline on the
  active tab. Top bar on every page: Noor Apps logo, bell (today's notifications),
  date navigation (waqt card only when viewing today, like the demo).
- No fabricated Islamic references, prayer times, or statistics. Prayer times
  only user-set in Settings or calculated from the user's location. Never copy
  screenshot/sample numbers in as data. All numbers come from the user's own records.
- App starts EMPTY. Backup & Restore must accept the existing backup format so the
  user can migrate records from the demo/old app via a backup file.
- No cloud sync, no push notifications, no mandatory account, no ads. Offline-first.
- In-app update: manifest JSON
  `{versionCode, versionName, apkUrl, sizeBytes, sha256, changelogBn, changelogEn}`;
  update exists only when versionCode > installed; install refused unless SHA-256
  matches AND package == com.noor.apps AND archive versionCode == manifest
  versionCode. Default manifest URL:
  `https://raw.githubusercontent.com/dxbd6/amalOS/main/noor-update.json`.

## §1 Home

- Bengali greeting + live clock in Bengali numerals (honors 12/24h setting) +
  date lines: English serif date, Bangabda in gold, Hijri in teal.
- Waqt card (deep-green gradient, −/+ live timing re-rendering every second,
  gold progress bar) directly above the 6-circle tracker. Shows only the nearest
  waqt, only today, only if times are set. Before a waqt starts it shows "−" time
  remaining; after it starts "+" elapsed. Isha end = next day Fajr.
- 6 circles in one line (5 prayers + Tahajjud): Jamaat green ✓, Takbir-e-Ula
  gold ✓, Qaza yellow, Not prayed red ✕, pending = first letter. x/6 badge +
  gold "রিপোর্ট →" button. Circles tappable; Tahajjud tile opens the
  Tahajjud/Nafl page (not the Prayer tab).
- Today's report: SMALL simple box — title + percent on top, small chips below
  (prayer, Awzifa, Quran ayats, Tahajjud, Dhikr, fasting, Sadaqah) — NO details.
  Percent = average of the chips' progress (prayer x/6, habits, Quran ayahs,
  Tahajjud rakah÷12, dhikr, fasting, sadaqah).
- Gold notification bar: today's Tahajjud status + backup status.
- Quick Access tiles with live counts. "আমার আমল" section for show-on-home amals.
- Global search bar (notes + Hifz + Khatam + tasks + dhikr + nafl).
- Date navigation (prev/next day); waqt card only when viewing today.

## §2 Amal / Prayer accounting

### Rakah tables (exact Hanafi; fresh-install default)
| Prayer | Fard | Sunnat Muakkadah | Sunnat (ghair) | Wajib | Nafl |
|---|---|---|---|---|---|
| Fajr | 2 | 2 | 0 | 0 | 0 |
| Dhuhr | 4 | 6 (4 before Fard + 2 after, separate steps) | 0 | 0 | 2 |
| Asr | 4 | 0 | 4 | 0 | 0 |
| Maghrib | 3 | 2 | 0 | 0 | 2 |
| Isha | 4 | 2 | 4 | 3 (Witr) | 2 |
| **TOTALS** | **17** | **12** | **8** | **3** | **6** |
- Note: the demo's stored user config once showed Dhuhr wajib 2 (totals
  17/12/8/5/6); the user ordered the verbatim tables above (17/12/8/3/6) as the
  fresh default. Per-part steppers in Settings let the user change it.
- Madhab picker: Hanafi default + Shafii/Maliki/Hanbali presets (verbatim
  standard differences), per-part +/- steppers, reset-to-default.
- Dhuhr muakkadah split rule: before = min(4,total), after = total−4.

### Per-prayer card
- Fard: 4 options, ONE required — তাকবিরে আউলা (gold #C8A252), জামাতে (green),
  ক্বাযা (amber), পড়া হয়নি (red). Order: জামাতে, তাকবিরে আউলা, ক্বাযা, পড়া হয়নি.
- Per-part tick boxes for every rakah part.
- One simple line at the top: "☐ তাহিয়াতুল ওজু · ☐ দুখুলুল মসজিদ" (2 rakah each).
- Serial prayer list below, bold with numbers (Dhuhr Muakkadah 4 before Fard and
  2 after as separate steps; Asr/Isha Sunnat before Fard).
- ONE save saves all parts, then the record is LOCKED forever (even server-side);
  locked summary shows "আদায় হয়েছে/আদায় হয়নি" + Tahiyatul Wudu/Duhulul Masjid
  with ✓/☐ in one line.
- No separate Jumu'ah — Friday's Jumu'ah counts under Dhuhr.

### Detailed prayer report (daily view)
- Title: 'বিস্তারিত রিপোর্ট — শুধু ৫ ওয়াক্ত নামাজ'; subtitle:
  '<madhab> মাযহাবের রাকাত হিসাব (শুক্রবারের জুমা যোহরের মধ্যেই ধরা হয়েছে)'.
- Columns: Fard / Sunnat Muakkadah / Sunnat / Wajib / Nafl.
- Cell rules: Fard red 'ক্বাযা' if Qaza/Not prayed, green 'N ✓' if Jamat/
  Takbir-e-Ula; other parts green 'N ✓' ONLY if EVERY part in the column is
  ticked (Dhuhr muakkadah needs BOTH before- and after-Fard ticks); '—' if no
  parts; 'বাকি' for pending. Totals row 17/12/8/3/6.
- "রিপোর্ট →" link beside the x/6 badge opens the prayer report page
  (daily/weekly/monthly/calendar).

### Prayer timetable & offline calculation
- Timetable page in screenshot style (alternating pale rows); Sehri-end green
  card = Fajr − 10 min; Iftar gold card = Maghrib time; times from Settings,
  "—" if unset — none invented.
- Methods (exact angles): dubai 18.2/18.2 (DEFAULT), bangladesh 18/18,
  mwl 18/17, isna 15/15, egypt 19.5/17.5, makkah 18.5 + Isha = Maghrib+90,
  qatar 18 + Isha = Maghrib+90, kuwait 18/17.5, singapore 20/18, turkey 18/17,
  tehran 17.7/4.5/14. NO Karachi anywhere. NO Pakistan.
- Dubai method: Fajr/Isha 18.2° + Adhan DUBAI offsets (sunrise −3, Dhuhr +3,
  Asr +3, Maghrib +3 min). Bangladesh (Islamic Foundation): Fajr/Isha 18°/18°.
- City presets: Dubai (25.2048, 55.2708) + Dhaka (23.8103, 90.4125) FIRST,
  then other UAE + Bangladeshi cities. GPS with in-app permission + timeout +
  last-known fallback; manual lat/lng with validation.
- Asr madhab: Hanafi (default) / Shafii. Live effective-Asr line under the
  madhab radios in Settings showing madhab + today's Asr time (in the chosen
  12/24h format), or "manual time" when a manual Asr overrides the madhab.
- Precedence: an item's own set time > calculated; sunrise/sunset overrides >
  calculated; manual times take precedence over calculated.
- Verified reference times (do not hardcode — verify the algorithm against these):
  Dubai 5 Dec 2026 (Dubai method, APK offsets): Fajr 05:28, Sunrise 06:47,
  Dhuhr 12:12, Shafii Asr 15:12, Hanafi Asr 15:56, Maghrib 17:32, Isha 18:51.
  Dhaka 4 Dec 2026 (Bangladesh/Hanafi): Fajr 05:06, Sunrise 06:26, Dhuhr 11:48,
  Asr 15:35, Maghrib 17:11, Isha 18:31. Dhaka 5 Dec: Fajr 05:06, Sunrise 06:27,
  Dhuhr 11:49, Maghrib 17:11, Isha 18:31, Hanafi Asr 15:35.

## §3 Dhikr / Tasbih

- Top slider of amal cards + "+ নতুন যোগ করুন" card at the end (in-page add form:
  name, Arabic text, meaning, daily target, time, category — no Settings needed;
  new entry auto-selects; shown even with zero entries) AND a VISIBLE fixed
  full-width "+ নতুন যোগ করুন" button outside/below the slider (v40).
- Title above the dua; Arabic text + meaning in a deep-green hero card.
- Large circular counter with gold progress ring; header 'জিকির ও তাসবিহ' + ↺
  reset (today's count to 0).
- Big tap card; Undo −1; +10; custom +/− (type a number, "+ যোগ" / "− বিয়োগ",
  clamped at 0).
- Session timer with "টাইমার চালু করুন" start button and pause (paused time
  excluded); timing as small coloured cards (today done, remaining, this session,
  total time, avg, estimated — avg/estimated only when todayCount ≥ 5).
- Session list with serial-number badges (date, start time, duration on one side,
  count on the other), latest 30, reverse-numbered, delete button.
- Two big summary cards: "আজকের হিসাব" (green) and "মোট হিসাব" (gold-bordered):
  count, time, sessions each.
- Report icons (দৈনিক/সাপ্তাহিক/মাসিক/বার্ষিক/PDF) opening colourful reports for
  ONLY that tasbih; red 'PDF সম্পূর্ণ' button.
- Seeds (fresh install; demo DB shows 4, Personal/APK seed 5 with Darud Sharif):
  SubhanAllah, Alhamdulillah, Allahu Akbar, Astaghfirullah, Darud Sharif.
  FK RULE: every seeded entry's categoryId MUST point to an existing category row
  (SubhanAllah/Alhamdulillah/Allahu Akbar → 'seed-after-prayer';
  Astaghfirullah → 'seed-istighfar'; Darud Sharif → 'seed-salawat'). Categories
  are seeded in the SAME step as the entries that reference them. Count updates
  are count-only (never rewrite categoryId).
- Save rule (v40 fix): a pending debounced save carries entry+date+count
  together, flushes on entry/date change and on leaving the page; a failed save
  shows a red warning with an "আবার সেভ করুন" retry button, never silent loss.
- Known demo v40 defect NOT to copy: the slider card's "আজ" number lags one
  navigation behind the tap (count itself saves fine). Noor must read today's
  count from the same flow as the counter (single source of truth).

## §4 Nafl / Tahajjud (ONE page; Tahajjud is the first slider item)

- Top slider: Tahajjud, Ishraq, Chasht, Awwabin, Witr, Salatut Tasbih,
  Salatul Hajat, Other. Each card shows today's rakah. ‹ › arrows + dots.
  Clicking a card switches ALL lower sections to that prayer.
- Targets (demo NAFL_SLIDER_DEFAULTS): Tahajjud 12, Ishraq 4, Chasht 2,
  Awwabin 6, Witr 3, Salatut Tasbih 4, Salatul Hajat 2, Other 12.
- "+ নতুন যোগ করুন" card at the slider's end (in-page add: name, target rakah,
  optional time; auto-selects) AND a VISIBLE fixed full-width
  "+ নতুন যোগ করুন" button outside/below the slider (v40).
- Progress ring: Tahajjud 12 rakah = 100%, 0 rakah = "আদায় হয় নাই"; no
  percent-detail table; Tahajjud ring colour steps every 2 rakah.
- Unit timer (2/4-rakah units, start/pause/save, paused time excluded, NO
  counter): '+ ২ রাকাত' / '+ ৪ রাকাত' during the timer, 'শেষ ইউনিট বাতিল',
  per-unit list with per-unit durations, totals (মোট রাকাত / ইউনিট /
  গড়/ইউনিট); save dialog pre-fills units/groups from the timed units;
  session start time saved; note field saved with the session.
- Today/total summary cards (rakah, time, sessions, average: avg time/rakah +
  avg rakah/session).
- Session list with serial numbers, newest first, dates, notes, two-step delete.
- Per-prayer report icons opening reports for ONLY that prayer; red
  'PDF সম্পূর্ণ' button.
- STRICT RULE: a rakah goal counts rakah (2 rakah = +2); a session goal counts
  exactly 1 per session; the two never mix.
- Silent 7:00 AM auto-mark: if no record/session by 7:00 AM, that day's
  Tahajjud is auto-saved as NotPrayed — NO message shown. Auto-marked rows are
  excluded from real-session counts.
- Optional time per Nafl prayer (24h picker in add + edit; fully optional;
  shown on the slider card gold hint line + detail header, Bengali digits).
- N1 status card: "আজকের {name} কীভাবে আদায় হয়েছে?" (done/partial/not
  performed + detail line). N3 goal/profile card.
- Monthly calendar was removed from this page in demo v18 — NOT built unless
  the user asks.

## §5 Quran

- 114 surahs; verified Tanzil Uthmani text (local copy
  `~/workspace/proactivity/quran-dataset/quran-uthmani.json`, SHA-256
  `572be0ab4af19599b34bfc55bc558f21fd90ba95483e8962da6e78041c9cf610`, 114
  chapters, 6,236 verses) bundled verbatim, with show/hide verse text
  (user wants BOTH modes). Quranic text must come from the licensed dataset,
  never generated from memory.
- Tilawat timer (pause-aware), auto end-ayah across surahs, Juz/Madani page
  numbers labeled আনুমানিক with manual override, bookmarks, search,
  tap-to-mark-read.
- "কুরআনে আমল" routines tab: plans with per-day/total progress, +/− counter
  (never below 0, todayCount resets on a new day), 'এখান থেকে পড়ুন' back to
  Tilawat, edit/archive/delete, archived section with restore. (Demo puts
  create/edit/archive in Settings → Quran panel; Noor keeps management in the
  tab AND a Settings → Quran panel.)
- Khatam Planner: days + unit, auto daily target, custom schedule slots,
  countdown, working delete button. Tilawat ayah-range feeds Khatam progress.
  INSPECTION 56bde55d: in THIS demo (v40) Khatam exists as cycles inside the
  Quran section — there is NO separate Khatam Planner page. Noor builds the
  full planner (daily target, countdown, working delete) per the parent task,
  from the Personal/separate-demo lineage.
- Hifz: Sabak/Sabqi/Manzil, progress ring out of 6,236 ayahs. INSPECTION
  56bde55d: Hifz is ABSENT from this demo (it lives in the separate demo and in
  Personal). Noor includes Hifz per the parent task, from that lineage — record
  this as a deliberate addition, not a demo feature.
- Quran report (v40 — REQUIRED, the APK previously had none): report panel with
  6 period tabs (দৈনিক/সাপ্তাহিক/মাসিক/বার্ষিক/নিজের পছন্দ/সর্বমোট), current
  position (সূরা/আয়াত), Khatam progress bar, per-surah breakdown, session list,
  and a "PDF রিপোর্ট" button using the real-PDF builder (genuine .pdf).
  Strictly Quran/tilawat data only.
- Quran Settings panel (Settings → Quran): manages plans
  create/edit/archive/unarchive/delete.

## §6 Fasting

- Today's fast one tap (kept / not kept / broken); type selectable
  (Ramadan / Qaza / Nafl / special day). INSPECTION 56bde55d confirms: 4 types,
  3 statuses.
- Sehri end (Fajr − 10 min, green card) and Iftar (Maghrib, gold card) with
  fasting duration; when no location/manual times are set, a clear guidance card
  points to Settings → Prayer timetable — never a dead screen, never an
  invented time.
- Counts (this month / this year / streak), breakdown by type, Qaza remaining
  from a user-entered total.
- Calendar (green ticks kept, ✕ not kept, ⚠ broken), tap a day to mark it,
  ‹ › month navigation + "back to this month".
- Targets settable any time: type (incl. Mon-Thu), 3/7/10/30 or custom days,
  period, weekday selection, Sehri/Iftar reminders, live progress bar,
  editable/deletable. Fasting type IS its category system (no separate field).
- Serial-numbered, newest-first list of the shown month's fasts.
- Monthly/yearly fasting-only report preview + PDF export. Reminder toggles
  shown as 🔔 lines on the page (no push notifications).

## §7 Money (৳ only)

- Three ledgers — personal / money sent home / Sadaqah — fully separate, one
  visible at a time. Large hero totals in ৳ with Bengali digits (remittance hero
  shows the big total too). Personal/Sadaqah rows serial-numbered, tap-to-edit.
- Money entries have a REAL category field (with "+ নিজে যোগ করুন" in the add
  dialog). Account numbers masked to last 4 digits only (•••• 5678); full
  number never shown.
- Remittance one-line table, exactly 6 columns:
  ক্রমিক নম্বর | তারিখ | কাকে | কেন | মাধ্যম | টাকা — grouped by month with the
  month's own colour band + month-total footer; CONTINUOUS serials across
  months; tapping a row opens the pre-filled edit form (two-step delete inside).
- Custom search ("কাস্টম রিপোর্ট — খুঁজে দেখুন") by recipient, reason, medium
  or date; results in the identical one-line table with that search's total
  amount + count on top; PDF / JPG / WhatsApp export of ONLY the searched
  records. Export layout: dark-green header, title "বাড়িতে টাকা পাঠানোর হিসাব",
  search condition + creation date, total-amount and total-count cards, same
  one-line table (medium masked), grand-total row, footer on every page.
- Remittance poster (graphical): deep-emerald header, big title
  "বাড়িতে টাকা পাঠানোর হিসাব", gold rule, period range + creation date; three
  big-number cards (total sent + count, this month, monthly average); recipient
  breakdown with counts + proportion bars; medium breakdown; donut pie chart
  (percent on each slice, money + percent + count in the legend, total in the
  middle); transaction table with total row + serial-number column; details
  (reason + note per transaction, masked account, monthly summary table, yearly
  totals with previous-year comparison, most-sent month and recipient). Same
  poster as PDF download, JPG download, WhatsApp share. 4 poster templates
  (Classic Table / Pie Chart Card / Receipt Style / Monthly Timeline), choosable.
  Settings → Money customize panel chooses which poster sections appear.
- Yearly worship-report poster in 3 designs (choosable).

## §8 Notes / Tasks / Habits / Focus / Goals / Statistics

- Notes: new-note flow starts with a template picker (blank + 🛒 বাজার সদাই,
  📚 হোমওয়ার্ক, 🎓 লেখাপড়া, 🔬 গবেষণা with source links, 🙏 দোয়া, 📖 ডায়েরি,
  ✈️ ভ্রমণ, 💰 হিসাব, 🎯 লক্ষ্য); picking one pre-fills title, category, body.
  Custom templates create/edit/delete. Grocery: per-item tick boxes with live
  cost card. Homework: due-date field with red overdue reminder on card and in
  editor. Optional category field (suggestion chips দোয়া/শিক্ষা/ডায়েরি/আইডিয়া/
  ব্যক্তিগত, custom allowed), shown as a chip on note cards. Per-note PDF
  (dark-green title, category + date-time meta, gold divider, body with Arabic
  in large Amiri font, checklist section, footer "AmalOS · Organize Your Life.
  Track Your Amal.") + "↗ শেয়ার" (system share sheet with the PDF file;
  fallback: download). Pin/lock/checklist/archive/trash. Locked notes' PDF/share
  blocked until unlock. HTML mode (লেখা/কোড/দেখুন) present in Live/Personal.
- Tasks: category field (consumed, chips with "+ নিজে যোগ করুন"), priority, due
  date, shown on the row meta line. Habits: category field (consumed), shown
  under the habit name. Goals: targets + progress. Statistics: 7/30/90-day
  splits + yearly heatmap.
- Focus: Pomodoro 25/5, save on finish/early stop, today's count, session list.

## §9 Reports

- Report Centre (strictly isolated: ONE topic + ONE period; preview and PDF show
  only that topic): 8 topics, period picker, per-topic summary + month-band
  lines, PDF via the real-PDF builder. Separate from the Smart PDF Builder.
- Universal Smart PDF Report Builder ("PDF Reports" page, More → হিসাব ও রিপোর্ট):
  Create New Report — 8 report types (daily/weekly/monthly/yearly/custom range/
  summary/comparative/progress), 10 modules multi-select + all modules, 4 designs
  (Emerald & Gold default, Minimal White, Dark, Print Friendly), A4 Portrait/
  Landscape and A5, donut/pie/bar/line/progress-ring/calendar graphs,
  cover/summary/statistics/charts/calendar/tables/notes/page-number/footer toggles;
  page-by-page live preview (zoom, prev/next, missing-data warning); PDF download,
  JPG download, print and share; Saved Report Templates (save/rename/duplicate/
  set default/delete); Recent Reports; Generated PDF History (regenerate/delete);
  Manage PDF Settings (default theme/page/file-name prefix). All calculations only
  from real records. On Android the PDFs are REAL text PDFs (Android PdfDocument),
  and PDF content follows the UI language.
- General reports under EACH module (v40): a shared report block at the bottom of
  each module page (Prayer, Tahajjud/Nafl, Dhikr, Quran, Fasting, Money, Tasks,
  Habits, Focus) with দৈনিক / সাপ্তাহিক / মাসিক / বার্ষিক / PDF buttons; 9
  isolated builders (Salah, Nafl, Dhikr, Quran, Fasting, Money, Tasks, Habits,
  Focus). All previous per-module reports kept.

## §10 Settings & Control Center + Categories + Language + 12/24h

- Settings Home: search bar (navigates directly to the matching page), profile
  card, 12 categories each with its own subpage, version, reset.
- The 12 categories: Profile (name, photo, intro line, mobiles, email, websites,
  social links — tap to open; edit + share; fully local; profile phone/email
  EMPTY by default — user fills them in), Appearance (themes, custom accent
  colour, font size, Bengali/Arabic/English fonts, animation toggle, live
  preview; 6 design themes — Emerald & Gold, Minimal White, Midnight Dark,
  Ocean Teal, Desert Sand, Rosewood — + system; swatch gallery + live preview),
  Language & Region (language choice, date/time/week/number formats, 12/24h
  toggle), Home dashboard arrangement, Category management, Module settings,
  PDF settings, PIN lock / auto lock / hide sensitive info, Reminders + quiet
  hours, Data management (storage, per-module delete with confirmation), About,
  Feedback. No dead toggles: every toggle does something visible (the 4 reminder
  toggles appear as 🔔 lines on Fasting, Dhikr, and Prayer timetable pages).
- Language: REAL switch, Bengali + English, both fully translated, applies
  immediately (recreate), persists across restarts. (Demo kept UI Bengali and
  only changed formats; Noor translates the UI — parent-ordered.)
- 12/24h toggle (Settings → Language & Region, default 12-hour): ONE shared
  formatter applies to EVERY time shown in the app — Home clock, waqt card,
  timetable, session times, fasting Sehri/Iftar, Notes/Transfer/Backup/Update
  timestamps. Durations (HH:MM:SS) are NOT clock times — unchanged. Time ENTRY
  stays 24-hour "HH:mm" (manual times, pickers, quiet hours); storage unchanged.
- Categories — UNIFIED, ONE source only (this is the critical v40 demo bug FIX):
  the demo has TWO systems — amal_categories (Settings → ক্যাটাগরি ব্যবস্থাপনা;
  prayer/dhikr only, 3 rows) vs per-module custom_components (0 rows) — and a
  category created in Settings does NOT appear in money/note edit forms.
  Noor has ONE categories table (id, module/kind, name, parentId, icon, colour,
  sortOrder, visible, isDefault). A category created ANYWHERE appears IMMEDIATELY
  in EVERY add/edit category picker (money, notes, dhikr, prayer, Quran plans,
  tasks, habits) with no restart. "+ নিজে যোগ করুন" at the end of EVERY chip
  list. Sections grouped by module (যিকির, নামাজ, কুরআন, টাকা, নোট, নফল, কাজ,
  অভ্যাস, রোজা, ফোকাস, স্বাস্থ্য), each with its own "+ নতুন" button;
  sub-categories as a nested tree (indented; orphans never hidden). Per category:
  add, rename (renaming updates saved records), reorder (up/down among siblings),
  icon picker (16 preset icons + custom text + "no icon") + colour swatches,
  show/hide (never deletes data), delete with a move/keep choice (dialog shows
  how many records are affected; "ক্যাটাগরি ছাড়াই রাখুন" or "অন্য ক্যাটাগরিতে
  সরান" with target picker; sub-categories always move up one level; nothing is
  ever deleted with the category). Default (seeded) categories show a "ডিফল্ট"
  tag and have no delete button. Parent pickers exclude the category itself and
  its descendants (no cycles). Reached from a prominent "ক্যাটাগরি ব্যবস্থাপনা"
  card near the top of Settings (right after Language & Region).
- Animations app-wide, gated by a Settings → Appearance toggle (default ON):
  page transitions (fade+slide), staggered card entry, animated rings + count-up
  numbers, growing chart bars, tap ripple. Toggle off = instant (snap).
  Skeleton loading deliberately NOT built (Room data arrives in one frame).

## §11 Backup & Restore + phone transfer + in-app update

- Backup format v24 with SHA-256 checksum. INSPECTION 56bde55d confirms: 14
  scopes, replace-or-merge import, snapshot vault. Scope selection (complete /
  records-only / settings-only / custom). Password-encrypted backup (AES-256-GCM;
  verified before showing success). Auto backup (daily/weekly/monthly, retention
  count, home warning on failure). 3 restore modes with preview
  (complete / selective / merge — user decides conflicts, safety backup mandatory
  first). QR verification-ticket phone transfer (ticket carries only a SHA-256
  checksum; data goes by file share; ticket code typed/pasted — no in-app camera
  QR scanner). Backup history (view/rename/verify/share/restore/delete).
- Backup JSON shape (v24-compatible; to be confirmed against a real demo backup
  file — see §13 open items): top-level `formatVersion`, `exportedAt`,
  `modules` keyed by module name (prayers, dhikr, nafl, quran, fasting, money,
  remittance, sadaqah, notes, tasks, habits, categories, settings, hifz,
  khatam). Restore accepts missing modules (old backups restore fine); unknown
  keys ignored.
- In-app update system: Settings → অ্যাপ আপডেট page (installed version, source
  picker GitHub/Vercel/Website default GitHub, editable website URL, auto-check
  toggle default ON once daily, "এখনই দেখুন" + last-checked time; when an update
  is found: version + changelog in the UI language + size + Download with
  progress → SHA-256 + package + versionCode verification → "ইনস্টল করুন" via
  FileProvider + system installer; if "install unknown apps" is not granted, open
  the system setting with guidance). Quiet gold Home notice when an update is
  pending (never a dialog). About shows the real installed version. INTERNET
  permission exists ONLY for update check/download; everything else stays offline.
  Manifest default: `https://raw.githubusercontent.com/dxbd6/amalOS/main/noor-update.json`
  (parent wires it once the user publishes the GitHub release under the new name).

## §12 Zakat

- Nisab from user-entered gold/silver prices — gold 87.48g / silver 612.36g —
  2.5% calculation. NO fatwa given.
- INSPECTION 56bde55d: Zakat is ABSENT from the main demo v40 (it lives in the
  separate demo and in Personal). Noor includes Zakat per the parent task, from
  that lineage — a deliberate addition, not a demo feature.

## §13 Build order & verification log (check EVERY item TWICE)

Build order (inventory order): 0 scaffold/design/strings → 1 data layer (Room v1,
FK-safe seeds) → 2 prayer-time calc → 3 Home → 4 Prayer → 5 Dhikr → 6 Nafl →
7 Quran → 8 Fasting → 9 Money → 10 Notes/Tasks/Habits/Focus → 11 Hifz/Khatam/
Zakat → 12 Reports (Centre + Builder + per-module general reports) → 13 Settings
+ Categories → 14 Backup/Restore + Transfer → 15 Update system → 16 animations +
language wiring → 17 SECOND full pass over every module.

Verification methods per module: (a) code comparison against this inventory,
(b) sqlite3 simulation with foreign keys ON for all seed/migration SQL,
(c) prayer-time algorithm checked against the §2 reference times (Dubai/Dhaka),
(d) successful offline build, (e) aapt2 deliverable check (package com.noor.apps,
versionCode 1, versionName 1.0.0, label "Noor Apps"), (f) bn/en string key sets
identical, (g) "karachi" = 0 in dex/strings.

Pass log (fill in as run — each module needs TWO passes):
- [ ] Pass 1 (build-time, per module): Home / Prayer / Dhikr / Nafl / Quran /
  Fasting / Money / Notes / Tasks / Habits / Focus / Hifz / Khatam / Zakat /
  Report Centre / PDF Builder / General reports / Settings / Categories /
  Backup-Restore / Update / Language / 12-24h / Animations
- [ ] Pass 2 (full re-check, after the build): same list
- [ ] sqlite3 FK simulation (fresh-install seeds, FK ON) — run, then re-run after
  any fix
- [ ] Prayer-time reference check (Dubai 5 Dec + Dhaka 4/5 Dec)
- [ ] Build via offline Gradle (noor-apps) — BUILD SUCCESSFUL
- [ ] Deliverable verify: aapt2, sha256, size, permissions, karachi=0
- [ ] bn/en string key sets identical
- [ ] Category unification flow verified (create → edit dialog lists it →
  delete test category)

## §15 User acceptance checklist (2026-12-05 20:07) — every item must exist and be verified

- ডিজাইন: the demo's exact design system (Warm White / Deep Emerald / Soft Gold), mobile-first layouts.
- এনিমেশন: app-wide, with a Settings toggle (default ON).
- ক্যাটাগরি + সাব ক্যাটাগরি: nested tree, unified single source (created category appears immediately in every add/edit picker), add/rename/reorder/icon+colour/show-hide/delete with move/keep choice, defaults tagged and not deletable.
- প্রতিটি বিষয় যোগ করা: "+ নতুন যোগ করুন" / add flows everywhere — Dhikr, Nafl, Quran plans, money entries, notes, tasks, habits, fasting targets, categories.
- সম্পাদনা করা: tap-to-edit with pre-filled forms for every item type (money rows, notes, Dhikr entries, Nafl prayers, Quran plans, tasks, habits, categories); delete inside the edit flow with confirmation.
- টাইমিং: waqt card with live −/+ timing, prayer timetable, Sehri/Iftar times, session start times, per-prayer optional time — all honoring the 12/24h setting and the Asr madhab setting.
- চেকিং: tick boxes and marking flows — prayer parts (Fard options + per-part ticks), Dhikr taps, fasting marks, task/habit checks, note checklist items.
- টার্গেট: Dhikr daily target, Nafl rakah targets, fasting targets, Khatam daily target, habit/goal targets — with progress shown.
- দৈনিক / সাপ্তাহিক / নির্দিষ্ট দিন / অনির্দিষ্ট (duration system — the demo's v22 full add-new-amal form; the old APK lacked this, it MUST exist in Noor): title → Arabic dua (with meaning) → purpose → reference → how many times (quick-pick 1/10/33/100/1000 + custom) and amal type (Nafl prayer / Dhikr / Amal-dua) → 1st category (duration: daily/weekly/set days/indefinite, 10/15/21/30/40-day picks) → 2nd sub-category (time of day) → rest (start/end dates, weekdays, time limit, daily count and total target — quick-pick + custom, goal type checkmark/counter/total/streak, steps, importance, 30-day challenge, place, companion, separate report, Home card, miss notification, daily note, reminder, icon and colour). Every chip list ends with "+ নিজে যোগ করুন". Custom options saved, appear in later lists, can be renamed (renaming updates saved amals too) or deleted from Settings; default options cannot be deleted. Amal page shows today's progress from the daily target and overall progress from the total target with bars; Home card and miss notification work. Unit follows the type (Nafl prayer → rakah, Dhikr/Amal → times, with type-matched quick-picks); daily target explicitly optional (without it, today's bar is not shown); total target drives overall progress; amals created from the form have no Jamat/Qaza options anywhere — just an "আদায় হয়েছে" tick, Dhikr still counted by tapping.
- রিপোর্ট: per-module reports + general-report buttons (দৈনিক/সাপ্তাহিক/মাসিক/বার্ষিক/PDF) under every module + Report Centre + real PDF export.
- ব্যাকআপ: full Backup & Restore (complete/records-only/settings-only/custom scope, encrypted backup, auto-backup, restore modes with preview) compatible with the existing backup format.
- ভাষা: real Bengali + English switch applying to the whole UI (and PDFs following the UI language).
- সব: the full demo v40 module list from the original brief. Each checklist item is listed present/verified in the final report.

## §16 Add-everywhere requirement (2026-12-05 20:11) — acceptance rule

- EVERY module gets a VISIBLE "+ নতুন যোগ করুন" (or equivalent add button) IN
  THE MODULE ITSELF — Dhikr, Nafl/Tahajjud, Quran plans, Money (personal /
  remittance / Sadaqah entries), Notes, Tasks, Habits, Fasting targets,
  Categories/Sub-categories, Focus. No module may be add-only-from-Settings.
- EVERY add form offers, wherever the item type supports it: মোট টার্গেট
  (total target), দৈনিক টার্গেট (daily target), সময় (optional time picker),
  plus the v22 fields where relevant (duration daily/weekly/specific
  days/indefinite, day-count picks, weekday selection, start/end dates, goal
  type, reminder). Daily target is explicitly optional — without it, no daily
  progress bar is shown; total target drives overall progress.
- Per-type add forms: new Dhikr → name, Arabic text, meaning, daily target +
  total target + time + category; new Nafl prayer → name, target rakah
  (daily + total), optional time; new Quran plan → surah range, daily ayah
  target, total target, time; new task/habit → title, target, time, weekdays;
  new money entry → amount, date, category, medium; new fasting target →
  type, days, weekdays, period.
- A newly added item auto-selects and appears immediately in its list/slider,
  with its targets and time shown on its card. Data fields added for this:
  DhikrEntry.totalTarget, NaflPrayer.totalTargetRakah,
  QuranAmalPlan.preferredTime, TaskItem.target/preferredTime/weekdays,
  Habit.preferredTime/weekdays, AmalItem + AmalDayProgress (full v22 form).
- Verify the add flow in EVERY module (add → appears → targets/time shown →
  edit the added item → delete it) and list each module's add flow as verified
  in the final report.

Open items (NOT verified yet — do not claim):
- Live demo inspection 56bde55d findings folded in below (§14). Remaining label
  gaps per that inspection: the exact bottom-nav labels and the 12 Settings
  category names need a live UI probe — not available to this agent; the user's
  hands-on check is the final word.
- Backup JSON exact schema vs a real demo backup file (no demo backup file found
  in the workspace; schema above is the v24-compatible design).
- NOT run on a real device or emulator — the user's phone is the final check
  (GPS flow, live ticking, WhatsApp share, PIN lock, backup/restore, QR transfer,
  in-app update download+install all untested on a real phone).
- Quran Amal "PDF upload for plans" NOT built (reading mode is a label only).
- No in-app camera QR scanner (code typed/pasted instead).
- Cloud sync NOT built (needs a separate user decision).
- Forbidden times (নিষিদ্ধ সময়) and the auto "আদায় হয় নাই" list when a waqt
  ends unrecorded were sampled in the demo, never built there — not built in Noor
  either (only the silent 7 AM Tahajjud auto-mark is built).

## §14 Inspection 56bde55d (2026-12-05 20:01) — folded in, repair NOT authorized

- Outcome: `diagnosis_submitted`, "report" — report-only inventory, no defect
  found, nothing changed in the demo.
- Direct observations (confirmed in the v40 build): Home — live clock, 3-line
  date bar, waqt timing card, 6 prayer circles, today report box, 5-button
  bottom nav. Prayer — Hanafi rakah defaults, 4 how-options, permanent save
  lock, detailed daily report. Dhikr — slider, tap counter, timer, today and
  total cards, per-dhikr reports. Nafl/Tahajjud — slider, Tahajjud target 12,
  Ishraq target 4, unit timer, 7 AM auto-mark rule. Quran — Tanzil Uthmani
  reader, tilawat timer, bookmarks, Khatam cycles, 6-tab report with real PDF.
  Fasting — 4 types, 3 statuses, calendar, targets, Qaza remaining,
  fasting-only report. Money — 3 separate ledgers, remittance 6-column one-line
  table with month colour bands. General reports under 9 modules, strictly
  isolated per module. Backup format v24, 14 scopes, SHA-256 checksum, replace
  or merge import, snapshot vault.
- Key corrections vs the draft: Hifz and Zakat are ABSENT from this demo; no
  separate Khatam Planner page (Khatam cycles inside Quran). Noor includes all
  three per the parent task, from the Personal/separate-demo lineage.
- Recommended by the inspector: use this inventory as the port specification
  with one unified category system; confirm the remaining label gaps by a live
  UI probe first.
- Unavailable evidence: live browser tap-through was not possible; App.tsx
  (903 KB) was not line-read in full. Source files enumerated: DATA-PLAN.md
  v1–v40, client/src/App.tsx, Customize.tsx, QuranSection.tsx, api.ts,
  prayerCalc.ts, quranMeta.ts, quranText.ts, theme.css,
  client/src/assets/quran-uthmani.json, server/src/schema.ts, actions.ts,
  drizzle/0001–0024 migrations.
- Preservation: do not change anything in the demo; preserve all existing user
  data and backup format v24 compatibility.

## §17 Design references (user, 2026-12-05 20:18–20:19) — ideas only

Rule for every reference below: study the design/UX pattern, adapt the idea
into Noor Apps' own Bengali, offline-first design. **Never copy code, text,
or assets from any of them.** Noor keeps its own identity throughout: Warm
White #FAF8F5 / Deep Emerald #114B3A / Soft Gold #C8A252, Bengali-first,
offline-first, privacy-first.

### First list (20:18)
- **Muslim Pro** — clean prayer-time display, Hijri calendar, Quran section
  layout, Islamic visual language. Adapted: Home waqt card + timetable layout
  (next prayer, live −/+ timing, gold progress bar); 3-line date bar
  (English / Bengali / Hijri); Quran section grouped as reader + plans +
  report, not a flat list.
- **Pillars** — minimal prayer tracking with streaks, elegant uncluttered
  cards. Adapted: 6 prayer circles with a single x/6 badge; one-tap save;
  restrained card density (one idea per card, generous padding).
- **Quran Majeed** — Quran reading experience: smooth surah navigation,
  bookmarks, beautiful Arabic typography. Adapted: surah list → reader flow,
  show/hide verse text, bookmarks, tilawat timer; Arabic text in large,
  readable Uthmani type.
- **Digital Tasbih / Dhikr apps** — big tap counter, daily targets, progress
  ring. Adapted: full-width tap card, gold progress ring, target/remaining/
  today line, +10/undo/custom amount, session timer.
- **Loop Habit Tracker / Streaks** — habit streaks and yearly heatmap for
  daily progress. Adapted: Habits streak counts + Statistics yearly heatmap
  (INVENTORY §8/§13).
- **Money Manager / Wallet** — simple ledgers, categories, monthly summaries,
  pie/donut charts. Adapted: 3 ledgers one at a time, hero totals in ৳,
  month colour bands + month totals, poster pie chart (percent on slices,
  total in the middle).
- **Todoist / Notion** — organized tasks and notes, templates, clean lists.
  Adapted: Notes templates, Tasks with priority/due date, clean one-line
  rows with serial badges.
- **Forest / Duolingo** — gentle daily-goal and focus-timer patterns (no
  childish gamification). Adapted: Focus Pomodoro-style timer, daily targets
  with quiet progress — no points, badges, or streak-shaming.

### Second list (20:19)
- **Athan (IslamicFinder)** — accurate prayer times, Qibla compass,
  mosque-finder patterns. Adapted: offline prayer-time calculation with
  method + Asr madhab choice and Dubai/Dhaka city presets; Qibla/mosque
  finder NOT built (needs live data — out of scope for offline-first v1).
- **Tarteel** — Quran memorization (Hifz) progress tracking and revision
  flow. Adapted: Hifz Sabak/Sabqi/Manzil + 6,236-ayah ring (§5).
- **Hisnul Muslim (Fortress of the Muslim)** — organized dua/adhkar library
  with categories. Adapted: Dhikr entries grouped by category, category
  chips with "+ নিজে যোগ করুন", unified category tree (§10).
- **Ramadan Legacy** — fasting calendar and Ramadan goal tracking. Adapted:
  Fasting calendar with month navigation, fast types (Ramadan/Qaza/Nafl),
  targets, Qaza remaining, streak (§6).
- **Habitify** — beautiful habit analytics and charts. Adapted: Habits
  analytics (7/30/90-day views) + Statistics charts (§8).
- **TickTick** — tasks with reminders plus a built-in focus (Pomodoro)
  timer. Adapted: Tasks with reminder time + Focus timer in the same app,
  sharing one reminders system (§8).
- **Day One** — dated journal/diary entries. Adapted: Notes as dated entries
  with templates, pin/lock/archive, per-note PDF (§8).
- **YNAB (You Need A Budget)** — budgeting pattern: giving every unit of
  money a job, monthly budget view. Adapted: Money monthly summaries and
  category-led ledgers; full envelope budgeting NOT built (out of scope —
  ledgers + monthly totals only).

## §18 More idea sources (user, 2026-12-05 20:25) — inspiration only

Same rule as §17: study the pattern, adapt the idea into Noor Apps' own
Bengali, offline-first design. **Never copy code, text, or assets.**
- **Dribbble / Behance** — designers' work: visual design, colour, layout
  ideas. Adapted: card spacing, gold accent usage, clean header hierarchy.
- **Mobbin** — library of real mobile-app screens: mobile UX patterns.
  Adapted: bottom-nav + card-list flows, thumb-friendly 48dp+ targets,
  scrollable chip rows.
- **Google Play / App Store top Islamic & productivity apps + their user
  reviews** — what users ask for and complain about. Adapted: the
  long-standing complaints (language that does not really switch, timers
  that lose counts, PDFs that do not work) are exactly what Noor verifies
  before delivery.
- **quran.com, sunnah.com, islamicfinder.org** — how Quran, Hadith, and
  prayer-time information is organized and presented. Adapted: surah list
  with Arabic + transliteration + meaning, per-surah breakdown, method
  choice for prayer times.
- **Material Design 3 (Google) and Apple Human Interface Guidelines** —
  spacing, typography, button and navigation rules for clean design.
  Adapted: 24dp cards / 12dp buttons, 16dp screen padding, 48dp minimum
  tap targets, single primary action per screen.
- **Reddit (r/islam, r/androidapps), Product Hunt, X** — what people
  discuss, what works and what does not in apps like this. Adapted:
  offline-first and no-ads as core promises (the most repeated asks).
- **Figma Community** — free design templates for page layout ideas.
  Adapted: report-page and poster layouts.
- **Open-source Islamic apps on GitHub** — study patterns only, never copy
  code. Adapted: prayer-time algorithm structure, Quran dataset handling.
- **The user's own usage experience (demo + his feedback)** — the most
  important source: his complaints and requests define what matters.
  Adapted: everything in §15/§16 and the morning-final bar.

## §19 Fasting + Nafl coverage (user, 2026-12-05 20:24)

- **Fasting types**, each selectable when marking a fast and counted
  separately: Ramadan (রমজান), Qaza (ক্বাযা), Nafl (নফল), Special day
  (বিশেষ দিন). Per-type counts and breakdown shown. Qaza remaining =
  user-entered total Qaza count (Settings → Qaza total) minus kept Qaza
  fasts. Nafl fasts markable on any day.
- **New fasting targets**, creatable any time: type (incl. Mon–Thu preset
  = weekdays Mon+Thu), 3/7/10/30 or custom days, period, weekday
  selection, Sehri/Iftar reminders, live progress bar, editable and
  deletable.
- Fasting calendar (marks per type), monthly/yearly fasting-only report +
  PDF export, Sehri/Iftar times with duration.
- **Nafl prayers**: the 8 presets (Tahajjud 12, Ishraq 4, Chasht 2,
  Awwabin 6, Witr 3, Salatut Tasbih 4, Salatul Hajat 2, other 12 — seeded
  verbatim) PLUS add-new Nafl prayer with target rakah and optional time;
  per-prayer ring, unit timer, today/total cards, serial session list,
  per-prayer reports, N1 status card + N3 goal card.
- Verification (to be run and reported): mark a Qaza fast → Qaza count
  grows; mark a Nafl fast → Nafl count grows; create a new fasting target
  → progress shows; add a new Nafl prayer → it appears in the slider with
  its target. Each listed as verified in the final report.

## §20 Additional modules (user, 2026-12-05 20:27) — part of this build

- **Zakat calculator**: Nisab from user-entered gold/silver prices (gold
  87.48 g / silver 612.36 g), 2.5% calculation, "this is only a
  calculation — not a fatwa" shown. (Strings already exist:
  zakat_gold_price / zakat_silver_price / zakat_nisab / zakat_due /
  zakat_no_fatwa.)
- **6 design themes** (Emerald & Gold, Minimal White, Midnight Dark,
  Ocean Teal, Desert Sand, Rosewood + system) with a swatch gallery and
  live preview in Settings → Appearance; choice saved (SettingsStore
  THEME_NAME / DARK_THEME).
- **PIN lock** (with auto-lock) in Settings; hide-sensitive-info option
  (SettingsStore PIN_HASH / AUTO_LOCK / HIDE_SENSITIVE).
- **Yearly worship-report poster** (3 designs, choosable) in the Report
  Centre / statistics (SettingsStore YEARLY_DESIGN / POSTER_TEMPLATE).
- **Phone-to-phone transfer**: password-encrypted AES-GCM backup file +
  QR verification ticket (SHA-256 checksum, first 8 chars), FileProvider
  share; no INTERNET needed for it; NO in-app camera QR scanner (ticket
  code typed/pasted).

### NOT approved — do NOT build
Qibla compass, Azkar library, Hijri calendar/event countdowns, home-screen
widget, Adhan sound reminders, health tracking, optional cloud sync. The
user will pick from those separately.

## §21 Dhikr / Nafl / Tasbih additions (user, 2026-12-05 20:32)

1. **Custom-number add/subtract UNDER the counter** (Dhikr counter screen
   AND Nafl prayer screen): a number field accepting Bengali and English
   digits + "+ যোগ" / "− বিয়োগ" buttons, below the main counter at the
   top. The user counts by hand (fingers / physical tasbih) and adds that
   count later. Typing a number and tapping + adds it to today's count;
   − subtracts it, never below 0. Saves immediately (no debounce loss —
   the count must stick) and the displayed total updates at once. For
   Nafl, the same control adds/subtracts rakah for the selected prayer
   (add → a "custom" session row; subtract → today's newest real sessions
   are reduced, deleted at 0, never below a 0 day total).
2. **Per-amal time report, as in the demo**: for each amal (each dhikr,
   each Nafl prayer) a report showing total time spent, today's time,
   average time per session, average time per count/rakah, and the
   estimated time to finish the remaining target at the current pace.
   Shown on that amal's detail/report view (dialog from the Dhikr and
   Nafl screens).
3. **Tasbih counting with night mode + facilities**: a dedicated Tasbih
   screen (route `tasbih/{entryId}`, opened from the Dhikr screen) with
   night mode (dark, low brightness — window brightness dimmed to 0.2,
   restored on leave), large tap area, keep-screen-on while counting,
   haptic vibration on tap (toggle, default ON), sound tick (toggle,
   default OFF), quick +10, undo −1, the custom add/subtract from (1),
   target + progress ring, session timer. Toggles saved in DataStore
   (TASBIH_NIGHT_MODE / VIBRATION / SOUND / KEEP_SCREEN_ON).
- Verification (to be run and reported): type a custom number → add →
  total grows and persists; subtract → total shrinks, never below 0;
  open a dhikr's and a nafl prayer's time report → times shown; turn on
  night mode → dark eye-friendly screen.
