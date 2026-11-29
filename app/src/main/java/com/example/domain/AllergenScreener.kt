package com.example.domain

data class AllergenMatch(
    val userAllergen: String,
    val matchedTokens: List<String>,
    val matchedKeywords: List<String>
)

object AllergenScreener {

    val defaultAllergens: List<String> = listOf("Peanuts", "Dairy")

    val commonAllergenPresets: List<String> = listOf(
        "Peanuts",
        "Dairy",
        "Soy",
        "Wheat / Gluten",
        "Tree Nuts",
        "Eggs",
        "Sesame",
        "Shellfish",
        "Fish",
        "Mustard",
        "Sulfites"
    )

    private val synonymGroups: Map<String, List<String>> = mapOf(
        "peanuts" to listOf("peanut", "peanuts", "groundnut", "groundnuts", "arachis", "peanut butter", "peanut oil"),
        "peanut" to listOf("peanut", "peanuts", "groundnut", "groundnuts", "arachis", "peanut butter", "peanut oil"),
        "dairy" to listOf(
            "dairy", "milk", "butter", "cheese", "cream", "whey", "casein", "caseinate",
            "lactose", "ghee", "paneer", "curd", "buttermilk", "milk solids",
            "skimmed milk", "milk powder", "yogurt", "yoghurt", "khoya", "mawa"
        ),
        "milk" to listOf(
            "milk", "dairy", "butter", "cheese", "cream", "whey", "casein", "caseinate",
            "lactose", "ghee", "paneer", "curd", "buttermilk", "milk solids", "skimmed milk", "milk powder"
        ),
        "lactose" to listOf("lactose", "milk", "milk solids", "whey", "butter", "cream", "dairy"),
        "soy" to listOf("soy", "soya", "soybean", "soybeans", "soy lecithin", "soya lecithin", "edamame", "tofu", "soy protein"),
        "soya" to listOf("soy", "soya", "soybean", "soybeans", "soy lecithin", "soya lecithin", "edamame", "tofu", "soy protein"),
        "wheat" to listOf("wheat", "maida", "atta", "semolina", "suji", "durum", "farina", "gluten", "whole wheat"),
        "gluten" to listOf("gluten", "wheat", "maida", "atta", "barley", "rye", "spelt", "semolina", "suji", "malt", "triticale"),
        "wheat / gluten" to listOf("wheat", "gluten", "maida", "atta", "barley", "rye", "spelt", "semolina", "suji", "malt", "triticale"),
        "tree nuts" to listOf(
            "tree nut", "tree nuts", "almond", "almonds", "cashew", "cashews",
            "walnut", "walnuts", "pistachio", "pistachios", "hazelnut", "hazelnuts",
            "pecan", "pecans", "macadamia", "brazil nut", "pine nut", "pine nuts"
        ),
        "nuts" to listOf(
            "nut", "nuts", "almond", "almonds", "cashew", "cashews",
            "walnut", "walnuts", "pistachio", "pistachios", "hazelnut", "hazelnuts",
            "pecan", "pecans", "macadamia", "peanut", "peanuts", "groundnut"
        ),
        "eggs" to listOf("egg", "eggs", "egg white", "egg yolk", "albumin", "albumen", "lysozyme", "mayonnaise"),
        "egg" to listOf("egg", "eggs", "egg white", "egg yolk", "albumin", "albumen", "lysozyme", "mayonnaise"),
        "sesame" to listOf("sesame", "til", "tahini", "gingelly"),
        "shellfish" to listOf("shellfish", "shrimp", "prawn", "prawns", "crab", "lobster", "crustacean", "mollusc", "clam", "mussel", "oyster", "scallop"),
        "fish" to listOf("fish", "anchovy", "anchovies", "cod", "salmon", "tuna", "sardine", "mackerel", "fish oil"),
        "mustard" to listOf("mustard", "rai", "sarson"),
        "sulfites" to listOf("sulfite", "sulfites", "sulphite", "sulphites", "metabisulfite", "metabisulphite", "bisulfite", "bisulphite", "ins 220", "e220", "ins 221", "e221", "ins 222", "e222", "ins 223", "e223", "ins 224", "e224"),
        "sulphites" to listOf("sulfite", "sulfites", "sulphite", "sulphites", "metabisulfite", "metabisulphite", "bisulfite", "bisulphite", "ins 220", "e220", "ins 221", "e221", "ins 222", "e222", "ins 223", "e223", "ins 224", "e224")
    )

    fun normalizeAllergenName(raw: String): String {
        val collapsed = raw.trim().replace(Regex("\\s+"), " ")
        if (collapsed.isEmpty()) return ""
        return collapsed.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
        }
    }

    fun screen(
        ingredientsText: String?,
        userAllergens: List<String>
    ): List<AllergenMatch> {
        val raw = ingredientsText?.trim().orEmpty()
        if (raw.isBlank() || userAllergens.isEmpty()) return emptyList()

        val tokens = raw.split(Regex("[,;\\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        val matches = mutableListOf<AllergenMatch>()
        val seenAllergenLower = mutableSetOf<String>()

        for (rawAllergen in userAllergens) {
            val cleaned = normalizeAllergenName(rawAllergen)
            if (cleaned.isEmpty()) continue
            val lowerKey = cleaned.lowercase()
            if (!seenAllergenLower.add(lowerKey)) continue

            val candidateKeywords = expandKeywordsForAllergen(lowerKey)
            val matchedTokens = mutableListOf<String>()
            val matchedKeywords = mutableListOf<String>()

            for (token in tokens) {
                val matchedKeywordInToken = candidateKeywords.firstOrNull { keyword ->
                    Regex("""\b${Regex.escape(keyword)}\b""", RegexOption.IGNORE_CASE)
                        .containsMatchIn(token)
                }
                if (matchedKeywordInToken != null) {
                    if (token !in matchedTokens) matchedTokens.add(token)
                    if (matchedKeywordInToken !in matchedKeywords) matchedKeywords.add(matchedKeywordInToken)
                }
            }

            if (matchedTokens.isNotEmpty()) {
                matches.add(
                    AllergenMatch(
                        userAllergen = cleaned,
                        matchedTokens = matchedTokens,
                        matchedKeywords = matchedKeywords
                    )
                )
            }
        }

        return matches
    }

    private fun expandKeywordsForAllergen(lowerAllergen: String): List<String> {
        val keywords = linkedSetOf<String>()
        keywords.add(lowerAllergen)

        synonymGroups[lowerAllergen]?.let { keywords.addAll(it) }

        // Support composite labels such as "Wheat / Gluten" or "Milk, Soy"
        lowerAllergen.split(Regex("[/,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { part ->
                keywords.add(part)
                synonymGroups[part]?.let { keywords.addAll(it) }
                if (part.endsWith("s") && part.length > 3) {
                    keywords.add(part.dropLast(1))
                } else if (!part.endsWith("s") && part.length > 2) {
                    keywords.add("${part}s")
                    keywords.add("${part}es")
                }
            }

        return keywords.toList()
    }
}
