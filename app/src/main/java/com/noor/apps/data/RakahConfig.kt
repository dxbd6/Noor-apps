package com.noor.apps.data

import org.json.JSONObject

/**
 * Rakah tables (INVENTORY.md §2). Hanafi defaults are verbatim from the demo:
 * Fajr 2+2, Dhuhr 4+6+2, Asr 4+4 (ghair), Maghrib 3+2+2,
 * Isha 4+4 (ghair)+2+3 Witr+2. The report table's totals row "17/12/8/3/6"
 * is the DAILY total per column: Fard 2+4+4+3+4=17, Muakkadah 2+6+0+2+2=12,
 * Sunnat 0+0+4+0+4=8, Wajib 3, Nafl 0+2+0+2+2=6.
 *
 * Non-Hanafi presets are the standard tables for those madhabs; every part
 * is adjustable with steppers in Settings, so any difference from the demo's
 * exact non-Hanafi tables is user-correctable (recorded as an open item).
 */
data class RakahParts(
    val fard: Int,
    val muakkadah: Int,
    val sunnat: Int,
    val wajib: Int,
    val nafl: Int
) {
    fun total(): Int = fard + muakkadah + sunnat + wajib + nafl
}

/** One step in the serial prayer list: part key + rakah count. */
data class RakahStep(val part: String, val rakah: Int)

object RakahConfig {
    val PRAYERS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    val PRESETS: Map<String, Map<String, RakahParts>> = mapOf(
        "hanafi" to mapOf(
            "fajr" to RakahParts(2, 2, 0, 0, 0),
            "dhuhr" to RakahParts(4, 6, 0, 0, 2),
            "asr" to RakahParts(4, 0, 4, 0, 0),
            "maghrib" to RakahParts(3, 2, 0, 0, 2),
            "isha" to RakahParts(4, 2, 4, 3, 2)
        ),
        "shafii" to mapOf(
            "fajr" to RakahParts(2, 2, 0, 0, 0),
            "dhuhr" to RakahParts(4, 4, 0, 0, 0),
            "asr" to RakahParts(4, 0, 4, 0, 0),
            "maghrib" to RakahParts(3, 2, 0, 0, 0),
            "isha" to RakahParts(4, 2, 0, 3, 0)
        ),
        "maliki" to mapOf(
            "fajr" to RakahParts(2, 2, 0, 0, 0),
            "dhuhr" to RakahParts(4, 4, 0, 0, 0),
            "asr" to RakahParts(4, 0, 0, 0, 0),
            "maghrib" to RakahParts(3, 2, 0, 0, 0),
            "isha" to RakahParts(4, 2, 0, 3, 0)
        ),
        "hanbali" to mapOf(
            "fajr" to RakahParts(2, 2, 0, 0, 0),
            "dhuhr" to RakahParts(4, 4, 0, 0, 0),
            "asr" to RakahParts(4, 0, 0, 0, 0),
            "maghrib" to RakahParts(3, 2, 0, 0, 0),
            "isha" to RakahParts(4, 2, 0, 3, 0)
        )
    )

    /** Serial steps in prayer order. Dhuhr muakkadah split: before = min(4,total),
     * after = total − 4 (demo rule). */
    fun serialSteps(prayer: String, p: RakahParts): List<RakahStep> {
        val steps = mutableListOf<RakahStep>()
        when (prayer) {
            "fajr" -> {
                if (p.muakkadah > 0) steps += RakahStep("sunnat_muakkadah_before", p.muakkadah)
                steps += RakahStep("fard", p.fard)
            }
            "dhuhr" -> {
                val before = minOf(4, p.muakkadah)
                if (before > 0) steps += RakahStep("sunnat_muakkadah_before", before)
                steps += RakahStep("fard", p.fard)
                val after = p.muakkadah - before
                if (after > 0) steps += RakahStep("sunnat_muakkadah_after", after)
                if (p.nafl > 0) steps += RakahStep("nafl", p.nafl)
            }
            "asr" -> {
                if (p.sunnat > 0) steps += RakahStep("sunnat", p.sunnat)
                steps += RakahStep("fard", p.fard)
            }
            "maghrib" -> {
                steps += RakahStep("fard", p.fard)
                if (p.muakkadah > 0) steps += RakahStep("sunnat_muakkadah_after", p.muakkadah)
                if (p.nafl > 0) steps += RakahStep("nafl", p.nafl)
            }
            "isha" -> {
                if (p.sunnat > 0) steps += RakahStep("sunnat", p.sunnat)
                steps += RakahStep("fard", p.fard)
                if (p.muakkadah > 0) steps += RakahStep("sunnat_muakkadah_after", p.muakkadah)
                if (p.wajib > 0) steps += RakahStep("wajib", p.wajib)
                if (p.nafl > 0) steps += RakahStep("nafl", p.nafl)
            }
        }
        return steps
    }

    /** Report-table columns: Fard | Muakkadah (before+after) | Sunnat | Wajib | Nafl.
     * A column cell is green only when EVERY part in that column is ticked. */
    fun columnParts(column: String): List<String> = when (column) {
        "fard" -> listOf("fard")
        "muakkadah" -> listOf("sunnat_muakkadah_before", "sunnat_muakkadah_after")
        "sunnat" -> listOf("sunnat")
        "wajib" -> listOf("wajib")
        "nafl" -> listOf("nafl")
        else -> emptyList()
    }

    fun columnRakah(column: String, p: RakahParts): Int = when (column) {
        "fard" -> p.fard
        "muakkadah" -> p.muakkadah
        "sunnat" -> p.sunnat
        "wajib" -> p.wajib
        "nafl" -> p.nafl
        else -> 0
    }

    /** Parse the saved JSON config; empty/invalid → Hanafi preset. */
    fun parse(json: String): Pair<String, Map<String, RakahParts>> {
        if (json.isBlank()) return "hanafi" to PRESETS["hanafi"]!!
        return try {
            val obj = JSONObject(json)
            val madhab = obj.optString("madhab", "hanafi")
            val base = PRESETS[madhab] ?: PRESETS["hanafi"]!!
            val out = mutableMapOf<String, RakahParts>()
            for (prayer in PRAYERS) {
                val baseParts = base[prayer]!!
                val pObj = obj.optJSONObject(prayer)
                out[prayer] = if (pObj == null) baseParts else RakahParts(
                    fard = pObj.optInt("fard", baseParts.fard),
                    muakkadah = pObj.optInt("muakkadah", baseParts.muakkadah),
                    sunnat = pObj.optInt("sunnat", baseParts.sunnat),
                    wajib = pObj.optInt("wajib", baseParts.wajib),
                    nafl = pObj.optInt("nafl", baseParts.nafl)
                )
            }
            madhab to out
        } catch (e: Exception) {
            "hanafi" to PRESETS["hanafi"]!!
        }
    }

    fun serialize(madhab: String, parts: Map<String, RakahParts>): String {
        val obj = JSONObject()
        obj.put("madhab", madhab)
        for ((prayer, p) in parts) {
            val pObj = JSONObject()
            pObj.put("fard", p.fard)
            pObj.put("muakkadah", p.muakkadah)
            pObj.put("sunnat", p.sunnat)
            pObj.put("wajib", p.wajib)
            pObj.put("nafl", p.nafl)
            obj.put(prayer, pObj)
        }
        return obj.toString()
    }
}
