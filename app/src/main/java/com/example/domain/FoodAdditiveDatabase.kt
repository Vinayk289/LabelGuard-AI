package com.example.domain

import android.content.Context
import android.util.Log
import com.example.model.AdditiveDatabaseEntry
import com.example.model.HealthConcernLevel
import com.example.model.RegulatoryStatus

private const val TAG = "FoodAdditiveDatabase"
private const val ASSET_FILE_NAME = "food_additives_db.json"

object FoodAdditiveDatabase {

    @Volatile
    private var cachedEntries: List<AdditiveDatabaseEntry>? = null

    fun loadFromAssets(context: Context): List<AdditiveDatabaseEntry> {
        cachedEntries?.let { return it }
        synchronized(this) {
            cachedEntries?.let { return it }
            val loaded = try {
                context.assets.open(ASSET_FILE_NAME).bufferedReader().use { reader ->
                    parseJson(reader.readText())
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load $ASSET_FILE_NAME from assets; falling back to built-in minimal entries", e)
                fallbackEntries()
            }
            cachedEntries = loaded
            return loaded
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun parseJson(jsonString: String): List<AdditiveDatabaseEntry> {
        val root = PureJsonParser(jsonString).parseValue() as? Map<String, Any?>
            ?: error("Expected JSON object at root")
        val array = root["additives"] as? List<Any?>
            ?: error("Expected 'additives' JSON array")

        return array.mapNotNull { item ->
            val obj = item as? Map<String, Any?> ?: return@mapNotNull null
            val aliases = (obj["aliases"] as? List<Any?>).orEmpty()
                .mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
            val concerns = (obj["healthConcerns"] as? List<Any?>).orEmpty()
                .mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }

            AdditiveDatabaseEntry(
                canonicalName = obj["canonicalName"]?.toString().orEmpty(),
                category = obj["category"]?.toString()?.takeIf { it.isNotBlank() } ?: "Food Additive",
                aliases = aliases,
                insNumber = obj["insNumber"]?.toString()?.takeIf { it.isNotBlank() },
                eNumber = obj["eNumber"]?.toString()?.takeIf { it.isNotBlank() },
                healthConcernLevel = HealthConcernLevel.fromString(obj["healthConcernLevel"]?.toString()),
                healthConcerns = concerns,
                indiaStatus = obj["indiaStatus"]?.toString().orEmpty(),
                indiaSeverity = RegulatoryStatus.fromString(obj["indiaSeverity"]?.toString()),
                euStatus = obj["euStatus"]?.toString().orEmpty(),
                euSeverity = RegulatoryStatus.fromString(obj["euSeverity"]?.toString()),
                usStatus = obj["usStatus"]?.toString().orEmpty(),
                usSeverity = RegulatoryStatus.fromString(obj["usSeverity"]?.toString()),
                warningOrAdvisory = obj["warningOrAdvisory"]?.toString().orEmpty(),
                source = obj["source"]?.toString().orEmpty(),
                lastVerifiedDate = obj["lastVerifiedDate"]?.toString().orEmpty()
            )
        }
    }

    internal fun fallbackEntries(): List<AdditiveDatabaseEntry> = listOf(
        AdditiveDatabaseEntry(
            canonicalName = "Potassium bromate",
            category = "Flour Treatment Agent",
            aliases = listOf("potassium bromate", "kbro3", "bromate", "ins 924", "e924", "924"),
            insNumber = "INS 924",
            eNumber = "E924",
            healthConcernLevel = HealthConcernLevel.HIGH,
            healthConcerns = listOf("Possible human carcinogen (IARC Group 2B)"),
            indiaStatus = "Banned (FSSAI, 2016)",
            indiaSeverity = RegulatoryStatus.BANNED,
            euStatus = "Banned in food",
            euSeverity = RegulatoryStatus.BANNED,
            usStatus = "Permitted (State bans apply, e.g. CA)",
            usSeverity = RegulatoryStatus.RESTRICTED,
            warningOrAdvisory = "Classified as a possible human carcinogen (IARC Group 2B). Prohibited as a flour treatment agent in India and the EU.",
            source = "FSSAI Notification (2016) / EFSA / FDA 21 CFR",
            lastVerifiedDate = "2025-11-15"
        ),
        AdditiveDatabaseEntry(
            canonicalName = "Titanium dioxide",
            category = "Colouring Agent (White Pigment)",
            aliases = listOf("titanium dioxide", "tio2", "ins 171", "e171", "ci 77891", "171"),
            insNumber = "INS 171",
            eNumber = "E171",
            healthConcernLevel = HealthConcernLevel.HIGH,
            healthConcerns = listOf("Genotoxicity cannot be ruled out (EFSA)"),
            indiaStatus = "Permitted with GMP / Limits",
            indiaSeverity = RegulatoryStatus.NEEDS_REVIEW,
            euStatus = "Banned as food additive (2022)",
            euSeverity = RegulatoryStatus.BANNED,
            usStatus = "Permitted (<= 1% by weight)",
            usSeverity = RegulatoryStatus.RESTRICTED,
            warningOrAdvisory = "EU banned E171 in foods in 2022 because genotoxicity concerns could not be ruled out.",
            source = "EU Reg 2022/63 / FSSAI Food Additives / FDA 21 CFR 73.575",
            lastVerifiedDate = "2025-11-15"
        )
    )
}

private class PureJsonParser(private val input: String) {
    private var index = 0

    fun parseValue(): Any? {
        skipWhitespace()
        if (index >= input.length) error("Unexpected end of JSON")
        return when (val ch = input[index]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> parseNull()
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected token '$ch' at index $index")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        index++ // skip '{'
        skipWhitespace()
        val map = linkedMapOf<String, Any?>()
        if (peek() == '}') {
            index++
            return map
        }
        while (true) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            when (peek()) {
                ',' -> index++
                '}' -> {
                    index++
                    return map
                }
                else -> error("Expected ',' or '}' at index $index")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        index++ // skip '['
        skipWhitespace()
        val list = mutableListOf<Any?>()
        if (peek() == ']') {
            index++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWhitespace()
            when (peek()) {
                ',' -> index++
                ']' -> {
                    index++
                    return list
                }
                else -> error("Expected ',' or ']' at index $index")
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (index < input.length) {
            val ch = input[index++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (index >= input.length) error("Unterminated escape sequence")
                    when (val esc = input[index++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = input.substring(index, index + 4)
                            sb.append(hex.toInt(16).toChar())
                            index += 4
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("Unterminated JSON string")
    }

    private fun parseBoolean(): Boolean {
        return if (input.startsWith("true", index)) {
            index += 4
            true
        } else if (input.startsWith("false", index)) {
            index += 5
            false
        } else {
            error("Invalid boolean at index $index")
        }
    }

    private fun parseNull(): Any? {
        if (input.startsWith("null", index)) {
            index += 4
            return null
        }
        error("Invalid null at index $index")
    }

    private fun parseNumber(): Number {
        val start = index
        while (index < input.length && input[index] in "-+0123456789.eE") {
            index++
        }
        val token = input.substring(start, index)
        return token.toLongOrNull() ?: token.toDouble()
    }

    private fun skipWhitespace() {
        while (index < input.length && input[index].isWhitespace()) {
            index++
        }
    }

    private fun peek(): Char = if (index < input.length) input[index] else '\u0000'

    private fun expect(expected: Char) {
        if (index >= input.length || input[index] != expected) {
            error("Expected '$expected' at index $index")
        }
        index++
    }
}
