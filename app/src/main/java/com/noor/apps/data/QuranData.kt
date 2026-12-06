package com.noor.apps.data

import android.content.Context
import org.json.JSONArray

/**
 * Quran data: verified Tanzil Uthmani text (assets/quran-uthmani.json, SHA-256
 * 572be0ab4af19599b34bfc55bc558f21fd90ba95483e8962da6e78041c9cf610, 114 surahs,
 * 6,236 verses) + surah metadata (names, revelation). Verse text is NEVER
 * generated or edited — it comes verbatim from the licensed dataset.
 * Juz boundaries are the standard divisions, labeled আনুমানিক (approximate)
 * in the UI with a manual override.
 */
object QuranData {
    data class SurahMeta(
        val id: Int,
        val arabic: String,
        val transliteration: String,
        val meaning: String,
        val revelation: String, // makki | madani
        val bangla: String
    )

    data class Verse(val id: Int, val text: String)
    data class Surah(val id: Int, val verses: List<Verse>)

    val META: List<SurahMeta> = listOf(
        SurahMeta(1, "الفاتحة", "Al-Fatiha", "The Opening", "makki", "ফাতিহা"),
        SurahMeta(2, "البقرة", "Al-Baqarah", "The Cow", "madani", "বাকারা"),
        SurahMeta(3, "آل عمران", "Aal-e-Imran", "Family of Imran", "madani", "আলে ইমরান"),
        SurahMeta(4, "النساء", "An-Nisa", "The Women", "madani", "নিসা"),
        SurahMeta(5, "المائدة", "Al-Ma'idah", "The Table Spread", "madani", "মায়েদা"),
        SurahMeta(6, "الأنعام", "Al-An'am", "The Cattle", "makki", "আনআম"),
        SurahMeta(7, "الأعراف", "Al-A'raf", "The Heights", "makki", "আরাফ"),
        SurahMeta(8, "الأنفال", "Al-Anfal", "The Spoils of War", "madani", "আনফাল"),
        SurahMeta(9, "التوبة", "At-Tawbah", "The Repentance", "madani", "তাওবা"),
        SurahMeta(10, "يونس", "Yunus", "Jonah", "makki", "ইউনুস"),
        SurahMeta(11, "هود", "Hud", "Hud", "makki", "হুদ"),
        SurahMeta(12, "يوسف", "Yusuf", "Joseph", "makki", "ইউসুফ"),
        SurahMeta(13, "الرعد", "Ar-Ra'd", "The Thunder", "madani", "রা'দ"),
        SurahMeta(14, "إبراهيم", "Ibrahim", "Abraham", "makki", "ইবরাহীম"),
        SurahMeta(15, "الحجر", "Al-Hijr", "The Rocky Tract", "makki", "হিজর"),
        SurahMeta(16, "النحل", "An-Nahl", "The Bee", "makki", "নাহল"),
        SurahMeta(17, "الإسراء", "Al-Isra", "The Night Journey", "makki", "ইসরা"),
        SurahMeta(18, "الكهف", "Al-Kahf", "The Cave", "makki", "কাহফ"),
        SurahMeta(19, "مريم", "Maryam", "Mary", "makki", "মারইয়াম"),
        SurahMeta(20, "طه", "Taha", "Ta-Ha", "makki", "ত্ব-হা"),
        SurahMeta(21, "الأنبياء", "Al-Anbiya", "The Prophets", "makki", "আম্বিয়া"),
        SurahMeta(22, "الحج", "Al-Hajj", "The Pilgrimage", "madani", "হজ"),
        SurahMeta(23, "المؤمنون", "Al-Mu'minun", "The Believers", "makki", "মুমিনুন"),
        SurahMeta(24, "النور", "An-Nur", "The Light", "madani", "নূর"),
        SurahMeta(25, "الفرقان", "Al-Furqan", "The Criterion", "makki", "ফুরকান"),
        SurahMeta(26, "الشعراء", "Ash-Shu'ara", "The Poets", "makki", "শুআরা"),
        SurahMeta(27, "النمل", "An-Naml", "The Ant", "makki", "নামল"),
        SurahMeta(28, "القصص", "Al-Qasas", "The Stories", "makki", "কাসাস"),
        SurahMeta(29, "العنكبوت", "Al-Ankabut", "The Spider", "makki", "আনকাবুত"),
        SurahMeta(30, "الروم", "Ar-Rum", "The Romans", "makki", "রূম"),
        SurahMeta(31, "لقمان", "Luqman", "Luqman", "makki", "লুকমান"),
        SurahMeta(32, "السجدة", "As-Sajdah", "The Prostration", "makki", "সাজদাহ"),
        SurahMeta(33, "الأحزاب", "Al-Ahzab", "The Combined Forces", "madani", "আহযাব"),
        SurahMeta(34, "سبأ", "Saba", "Sheba", "makki", "সাবা"),
        SurahMeta(35, "فاطر", "Fatir", "The Originator", "makki", "ফাতির"),
        SurahMeta(36, "يس", "Ya-Sin", "Ya Sin", "makki", "ইয়াসিন"),
        SurahMeta(37, "الصافات", "As-Saffat", "Those who set the Ranks", "makki", "সাফফাত"),
        SurahMeta(38, "ص", "Sad", "The Letter Sad", "makki", "সোয়াদ"),
        SurahMeta(39, "الزمر", "Az-Zumar", "The Troops", "makki", "যুমার"),
        SurahMeta(40, "غافر", "Ghafir", "The Forgiver", "makki", "গাফির"),
        SurahMeta(41, "فصلت", "Fussilat", "Explained in Detail", "makki", "ফুসসিলাত"),
        SurahMeta(42, "الشورى", "Ash-Shuraa", "The Consultation", "makki", "শূরা"),
        SurahMeta(43, "الزخرف", "Az-Zukhruf", "The Ornaments of Gold", "makki", "যুখরুফ"),
        SurahMeta(44, "الدخان", "Ad-Dukhan", "The Smoke", "makki", "দুখান"),
        SurahMeta(45, "الجاثية", "Al-Jathiyah", "The Crouching", "makki", "জাসিয়া"),
        SurahMeta(46, "الأحقاف", "Al-Ahqaf", "The Wind-Curved Sandhills", "makki", "আহকাফ"),
        SurahMeta(47, "محمد", "Muhammad", "Muhammad", "madani", "মুহাম্মদ"),
        SurahMeta(48, "الفتح", "Al-Fath", "The Victory", "madani", "ফাতহ"),
        SurahMeta(49, "الحجرات", "Al-Hujurat", "The Rooms", "madani", "হুজুরাত"),
        SurahMeta(50, "ق", "Qaf", "The Letter Qaf", "makki", "ক্বাফ"),
        SurahMeta(51, "الذاريات", "Adh-Dhariyat", "The Winnowing Winds", "makki", "যারিয়াত"),
        SurahMeta(52, "الطور", "At-Tur", "The Mount", "makki", "তূর"),
        SurahMeta(53, "النجم", "An-Najm", "The Star", "makki", "নাজম"),
        SurahMeta(54, "القمر", "Al-Qamar", "The Moon", "makki", "কামার"),
        SurahMeta(55, "الرحمن", "Ar-Rahman", "The Beneficent", "madani", "রহমান"),
        SurahMeta(56, "الواقعة", "Al-Waqi'ah", "The Inevitable", "makki", "ওয়াকিআ"),
        SurahMeta(57, "الحديد", "Al-Hadid", "The Iron", "madani", "হাদীদ"),
        SurahMeta(58, "المجادلة", "Al-Mujadila", "The Pleading Woman", "madani", "মুজাদিলা"),
        SurahMeta(59, "الحشر", "Al-Hashr", "The Exile", "madani", "হাশর"),
        SurahMeta(60, "الممتحنة", "Al-Mumtahanah", "She that is to be examined", "madani", "মুমতাহিনা"),
        SurahMeta(61, "الصف", "As-Saf", "The Ranks", "madani", "সাফ"),
        SurahMeta(62, "الجمعة", "Al-Jumu'ah", "The Congregation", "madani", "জুমুআ"),
        SurahMeta(63, "المنافقون", "Al-Munafiqun", "The Hypocrites", "madani", "মুনাফিকুন"),
        SurahMeta(64, "التغابن", "At-Taghabun", "The Mutual Disillusion", "madani", "তাগাবুন"),
        SurahMeta(65, "الطلاق", "At-Talaq", "The Divorce", "madani", "তালাক"),
        SurahMeta(66, "التحريم", "At-Tahrim", "The Prohibition", "madani", "তাহরীম"),
        SurahMeta(67, "الملك", "Al-Mulk", "The Sovereignty", "makki", "মুলক"),
        SurahMeta(68, "القلم", "Al-Qalam", "The Pen", "makki", "কালাম"),
        SurahMeta(69, "الحاقة", "Al-Haqqah", "The Reality", "makki", "হাক্কাহ"),
        SurahMeta(70, "المعارج", "Al-Ma'arij", "The Ascending Stairways", "makki", "মাআরিজ"),
        SurahMeta(71, "نوح", "Nuh", "Noah", "makki", "নূহ"),
        SurahMeta(72, "الجن", "Al-Jinn", "The Jinn", "makki", "জিন"),
        SurahMeta(73, "المزمل", "Al-Muzzammil", "The Enshrouded One", "makki", "মুযযাম্মিল"),
        SurahMeta(74, "المدثر", "Al-Muddaththir", "The Cloaked One", "makki", "মুদ্দাসসির"),
        SurahMeta(75, "القيامة", "Al-Qiyamah", "The Resurrection", "makki", "কিয়ামাহ"),
        SurahMeta(76, "الإنسان", "Al-Insan", "The Man", "madani", "ইনসান"),
        SurahMeta(77, "المرسلات", "Al-Mursalat", "The Emissaries", "makki", "মুরসালাত"),
        SurahMeta(78, "النبأ", "An-Naba", "The Tidings", "makki", "নাবা"),
        SurahMeta(79, "النازعات", "An-Nazi'at", "Those who drag forth", "makki", "নাযিআত"),
        SurahMeta(80, "عبس", "Abasa", "He Frowned", "makki", "আবাসা"),
        SurahMeta(81, "التكوير", "At-Takwir", "The Overthrowing", "makki", "তাকভীর"),
        SurahMeta(82, "الإنفطار", "Al-Infitar", "The Cleaving", "makki", "ইনফিতার"),
        SurahMeta(83, "المطففين", "Al-Mutaffifin", "Defrauding", "makki", "মুতাফফিফীন"),
        SurahMeta(84, "الإنشقاق", "Al-Inshiqaq", "The Splitting Open", "makki", "ইনশিকাক"),
        SurahMeta(85, "البروج", "Al-Buruj", "The Mansions of the Stars", "makki", "বুরূজ"),
        SurahMeta(86, "الطارق", "At-Tariq", "The Nightcommer", "makki", "তারিক"),
        SurahMeta(87, "الأعلى", "Al-A'la", "The Most High", "makki", "আ'লা"),
        SurahMeta(88, "الغاشية", "Al-Ghashiyah", "The Overwhelming", "makki", "গাশিয়া"),
        SurahMeta(89, "الفجر", "Al-Fajr", "The Dawn", "makki", "ফাজর"),
        SurahMeta(90, "البلد", "Al-Balad", "The City", "makki", "বালাদ"),
        SurahMeta(91, "الشمس", "Ash-Shams", "The Sun", "makki", "শামস"),
        SurahMeta(92, "الليل", "Al-Layl", "The Night", "makki", "লাইল"),
        SurahMeta(93, "الضحى", "Ad-Dhuhaa", "The Morning Hours", "makki", "দুহা"),
        SurahMeta(94, "الشرح", "Ash-Sharh", "The Relief", "makki", "শারহ"),
        SurahMeta(95, "التين", "At-Tin", "The Fig", "makki", "তীন"),
        SurahMeta(96, "العلق", "Al-Alaq", "The Clot", "makki", "আলাক"),
        SurahMeta(97, "القدر", "Al-Qadr", "The Power", "makki", "কদর"),
        SurahMeta(98, "البينة", "Al-Bayyinah", "The Clear Proof", "madani", "বাইয়্যিনাহ"),
        SurahMeta(99, "الزلزلة", "Az-Zalzalah", "The Earthquake", "madani", "যিলযাল"),
        SurahMeta(100, "العاديات", "Al-Adiyat", "The Chargers", "makki", "আদিয়াত"),
        SurahMeta(101, "القارعة", "Al-Qari'ah", "The Calamity", "makki", "কারিআহ"),
        SurahMeta(102, "التكاثر", "At-Takathur", "The Rivalry in world increase", "makki", "তাকাসুর"),
        SurahMeta(103, "العصر", "Al-Asr", "The Declining Day", "makki", "আসর"),
        SurahMeta(104, "الهمزة", "Al-Humazah", "The Traducer", "makki", "হুমাযাহ"),
        SurahMeta(105, "الفيل", "Al-Fil", "The Elephant", "makki", "ফীল"),
        SurahMeta(106, "قريش", "Quraysh", "Quraysh", "makki", "কুরাইশ"),
        SurahMeta(107, "الماعون", "Al-Ma'un", "The Small Kindnesses", "makki", "মাউন"),
        SurahMeta(108, "الكوثر", "Al-Kawthar", "The Abundance", "makki", "কাওসার"),
        SurahMeta(109, "الكافرون", "Al-Kafirun", "The Disbelievers", "makki", "কাফিরূন"),
        SurahMeta(110, "النصر", "An-Nasr", "The Divine Support", "madani", "নাসর"),
        SurahMeta(111, "المسد", "Al-Masad", "The Palm Fibre", "makki", "লাহাব"),
        SurahMeta(112, "الإخلاص", "Al-Ikhlas", "The Sincerity", "makki", "ইখলাস"),
        SurahMeta(113, "الفلق", "Al-Falaq", "The Daybreak", "makki", "ফালাক"),
        SurahMeta(114, "الناس", "An-Nas", "The Mankind", "makki", "নাস")
    )

    /** Standard Juz start points (surah, ayah), 1-based Juz. */
    val JUZ_STARTS: List<Pair<Int, Int>> = listOf(
        1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148, 5 to 82, 6 to 111,
        7 to 88, 8 to 41, 9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1, 18 to 75,
        21 to 1, 23 to 1, 25 to 21, 27 to 56, 29 to 46, 33 to 31, 36 to 28, 39 to 32,
        41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1
    )

    fun juzFor(surah: Int, ayah: Int): Int {
        var juz = 1
        for ((i, start) in JUZ_STARTS.withIndex()) {
            if (surah > start.first || (surah == start.first && ayah >= start.second)) juz = i + 1
        }
        return juz
    }

    @Volatile
    private var cached: List<Surah>? = null

    /** Parses the bundled Tanzil dataset once and caches it. */
    fun load(context: Context): List<Surah> {
        cached?.let { return it }
        val text = context.assets.open("quran-uthmani.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<Surah>(114)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.getInt("id")
            val verses = obj.getJSONArray("verses")
            val list = ArrayList<Verse>(verses.length())
            for (j in 0 until verses.length()) {
                val v = verses.getJSONObject(j)
                list.add(Verse(v.getInt("id"), v.getString("text")))
            }
            out.add(Surah(id, list))
        }
        cached = out
        return out
    }

    fun ayahCount(surahs: List<Surah>, surahId: Int): Int =
        surahs.firstOrNull { it.id == surahId }?.verses?.size ?: 0

    fun totalAyahs(surahs: List<Surah>): Int = surahs.sumOf { it.verses.size }

    /**
     * Standard ayah counts per surah (1..114), verified to sum to 6,236.
     * Fallback when the Tanzil JSON has not loaded yet — the loaded list
     * is always preferred (see [ayahCountOf]).
     */
    val AYAH_COUNTS: List<Int> = listOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128,
        111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30,
        73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
        60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52,
        52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17,
        19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7,
        3, 6, 3, 5, 4, 5, 6
    )

    /** Ayah count for a surah: the loaded Tanzil list when available, else
     * the verified static table above. Never 0 for a valid surah id. */
    fun ayahCountOf(surahs: List<Surah>, surahId: Int): Int {
        val fromJson = surahs.firstOrNull { it.id == surahId }?.verses?.size ?: 0
        if (fromJson > 0) return fromJson
        return AYAH_COUNTS.getOrNull(surahId - 1) ?: 0
    }

    /** Absolute ayah index (1-based, 1..6236) of (surah, ayah). */
    fun idxOf(surahs: List<Surah>, surah: Int, ayah: Int): Int {
        var idx = ayah
        for (s in 1 until surah) idx += ayahCountOf(surahs, s)
        return idx
    }

    /** (surah, ayah) for an absolute ayah index (1-based). Clamps into 1..6236. */
    fun posOf(surahs: List<Surah>, idx: Int): Pair<Int, Int> {
        var remaining = idx.coerceIn(1, TOTAL_AYAHS)
        for (s in 1..114) {
            val count = ayahCountOf(surahs, s)
            if (remaining <= count) return s to remaining
            remaining -= count
        }
        return 114 to ayahCountOf(surahs, 114)
    }

    const val TOTAL_AYAHS = 6236
}
