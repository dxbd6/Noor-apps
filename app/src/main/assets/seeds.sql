-- Noor Apps v1 seed data. ONE source of truth: executed by
-- NoorDatabase.Callback on fresh install AND by the sqlite3 simulation
-- (FK enforcement ON). Order matters: categories BEFORE the entries that
-- reference them. No statement contains a semicolon inside a string literal,
-- so the file can be split on ";\n".
-- Colours are ARGB Longs as integers.

-- ---------- Categories (unified, one table) ----------
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-after-prayer', 'dhikr', 'প্রতিদিনের যিকির', '', '📿', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-istighfar', 'dhikr', 'ইস্তিগফার', '', '🤲', 4291338834, 2, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-salawat', 'dhikr', 'দরুদ শরীফ', '', '🌙', 4278607686, 3, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-uncategorized', 'dhikr', 'ক্যাটাগরি ছাড়া', '', '', 4279323450, 99, 0, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-prayer-fard', 'prayer', 'ফরজ নামাজ', '', '🕌', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-prayer-nafl', 'prayer', 'নফল নামাজ', '', '🌙', 4291338834, 2, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-money-personal', 'money', 'ব্যক্তিগত', '', '💰', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-money-home', 'money', 'বাড়িতে পাঠানো', '', '🏠', 4278607686, 2, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-money-sadaqah', 'money', 'সাদকা', '', '🤲', 4291338834, 3, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-note-dua', 'notes', 'দোয়া', '', '🙏', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-note-diary', 'notes', 'ডায়েরি', '', '📖', 4291338834, 2, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-note-personal', 'notes', 'ব্যক্তিগত', '', '📝', 4278607686, 3, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-quran-tilawat', 'quran', 'তিলাওয়াত', '', '📖', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-nafl-general', 'nafl', 'নফল', '', '🌙', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-task-general', 'tasks', 'সাধারণ', '', '✅', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-habit-general', 'habits', 'সাধারণ', '', '🔁', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-fast-general', 'fasting', 'রোজা', '', '🌙', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-focus-general', 'focus', 'ফোকাস', '', '⏱️', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-health-general', 'health', 'স্বাস্থ্য', '', '💚', 4279323450, 1, 1, 1);
-- Time-of-day categories for Nafl/Dhikr (module 'time').
-- 1.1.3 (D): 'ফজরের পূর্বে' (before Fajr) — Tahajjud's time; sortOrder 0
-- so it sorts first (it is the earliest time of day).
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-before-fajr', 'time', 'ফজরের পূর্বে', '', '🌙', 4279323450, 0, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-morning', 'time', 'সকালে', '', '🌅', 4279323450, 1, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-fajr', 'time', 'ফজরের পর', '', '🌄', 4279323450, 2, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-noon', 'time', 'দুপুরে', '', '☀️', 4279323450, 3, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-dhuhr', 'time', 'যোহরের পর', '', '🌞', 4279323450, 4, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-afternoon', 'time', 'বিকেলে', '', '🌤️', 4279323450, 5, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-asr', 'time', 'আসরের পর', '', '🌇', 4279323450, 6, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-maghrib', 'time', 'মাগরিবের পর', '', '🌆', 4279323450, 7, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-night', 'time', 'রাতে', '', '🌙', 4279323450, 8, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-before-sleep', 'time', 'ঘুমের আগে', '', '😴', 4279323450, 9, 1, 1);
INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-anytime', 'time', 'যেকোনো সময়', '', '🕐', 4279323450, 10, 1, 1);

-- ---------- Dhikr entries (categories above must exist first) ----------
INSERT OR IGNORE INTO dhikr_entries (id, name, arabic, meaning, target, categoryId, preferredTime, sortOrder, isVisible) VALUES ('seed-subhanallah', 'সুবহানাল্লাহ', 'سُبْحَانَ اللهِ', 'আল্লাহ পবিত্র ও মহান', 100, 'seed-after-prayer', '', 1, 1);
INSERT OR IGNORE INTO dhikr_entries (id, name, arabic, meaning, target, categoryId, preferredTime, sortOrder, isVisible) VALUES ('seed-alhamdulillah', 'আলহামদুলিল্লাহ', 'الْحَمْدُ لِلَّهِ', 'সকল প্রশংসা আল্লাহর', 100, 'seed-after-prayer', '', 2, 1);
INSERT OR IGNORE INTO dhikr_entries (id, name, arabic, meaning, target, categoryId, preferredTime, sortOrder, isVisible) VALUES ('seed-allahu-akbar', 'আল্লাহু আকবর', 'اللَّهُ أَكْبَرُ', 'আল্লাহ সবচেয়ে বড়', 100, 'seed-after-prayer', '', 3, 1);
INSERT OR IGNORE INTO dhikr_entries (id, name, arabic, meaning, target, categoryId, preferredTime, sortOrder, isVisible) VALUES ('seed-astaghfirullah', 'আস্তাগফিরুল্লাহ', 'أَسْتَغْفِرُ اللَّهَ', 'আমি আল্লাহর কাছে ক্ষমা চাই', 100, 'seed-istighfar', '', 4, 1);
INSERT OR IGNORE INTO dhikr_entries (id, name, arabic, meaning, target, categoryId, preferredTime, sortOrder, isVisible) VALUES ('seed-darud', 'দরুদ শরীফ', 'اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ', 'নবী (সা.)-এর প্রতি দরুদ', 100, 'seed-salawat', '', 5, 1);

-- ---------- Nafl presets (demo NAFL_SLIDER_DEFAULTS 12/4/2/6/3/4/2/12) ----------
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-tahajjud', 'তাহাজ্জুদ', 12, '', 1, 1);
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-ishraq', 'ইশরাক', 4, '', 2, 1);
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-chasht', 'চাশত', 2, '', 3, 1);
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-awwabin', 'আওয়াবিন', 6, '', 4, 1);
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-witr', 'বিতর', 3, '', 5, 1);
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-tasbih', 'সালাতুত তাসবিহ', 4, '', 6, 1);
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-hajat', 'সালাতুল হাজত', 2, '', 7, 1);
INSERT OR IGNORE INTO nafl_prayers (id, name, targetRakah, preferredTime, sortOrder, isVisible) VALUES ('nafl-other', 'অন্যান্য', 12, '', 8, 1);

-- ---------- Note templates ----------
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-grocery', 'বাজার সদাই', '🛒', 'বাজার সদাই', 'ব্যক্তিগত', '☐ চাল
☐ ডাল
☐ তেল
☐ সবজি', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-homework', 'হোমওয়ার্ক', '📚', 'হোমওয়ার্ক', 'ব্যক্তিগত', 'বিষয়ঃ
জমা দেওয়ার তারিখঃ
কাজঃ', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-study', 'লেখাপড়া', '🎓', 'লেখাপড়া', 'ব্যক্তিগত', 'বিষয়ঃ
শিখলামঃ
প্রশ্নঃ', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-research', 'গবেষণা', '🔬', 'গবেষণা', 'ব্যক্তিগত', 'বিষয়ঃ
সূত্রঃ
সারাংশঃ', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-dua', 'দোয়া', '🙏', 'দোয়া', 'দোয়া', 'দোয়াঃ
অর্থঃ
কখন পড়বঃ', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-diary', 'ডায়েরি', '📖', 'ডায়েরি', 'ডায়েরি', 'আজকের দিনঃ
ভালো লাগাঃ
শিখলামঃ', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-travel', 'ভ্রমণ', '✈️', 'ভ্রমণ', 'ব্যক্তিগত', 'গন্তব্যঃ
তারিখঃ
যা লাগবেঃ', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-money', 'হিসাব', '💰', 'হিসাব', 'ব্যক্তিগত', 'খাতঃ
টাকাঃ
মন্তব্যঃ', 1);
INSERT OR IGNORE INTO note_templates (id, name, icon, title, category, body, isDefault) VALUES ('tpl-goal', 'লক্ষ্য', '🎯', 'লক্ষ্য', 'ব্যক্তিগত', 'লক্ষ্যঃ
কেনঃ
কবে নাগাদঃ', 1);
