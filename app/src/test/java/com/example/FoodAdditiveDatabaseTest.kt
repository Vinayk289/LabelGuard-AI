package com.example

import com.example.domain.FoodAdditiveDatabase
import com.example.domain.IngredientAnalyzer
import com.example.model.CheckStatus
import com.example.model.HealthConcernLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FoodAdditiveDatabaseTest {

    private fun loadAssetJson(): String {
        val candidates = listOf(
            File("src/main/assets/food_additives_db.json"),
            File("app/src/main/assets/food_additives_db.json")
        )
        val jsonFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate food_additives_db.json from working dir ${File(".").absolutePath}")
        return jsonFile.readText()
    }

    @Test
    fun jsonAssetParsesAllCommonAdditivesWithHealthConcerns() {
        val entries = FoodAdditiveDatabase.parseJson(loadAssetJson())
        assertTrue(entries.size >= 20)
        assertTrue(entries.any { it.canonicalName == "Potassium bromate" && it.insNumber == "INS 924" })
        assertTrue(entries.any { it.canonicalName == "Titanium dioxide" && it.eNumber == "E171" })
        assertTrue(entries.all { it.healthConcerns.isNotEmpty() })
    }

    @Test
    fun flagPotentialHealthConcerns_matchesNamesInsAndENumbers() {
        val entries = FoodAdditiveDatabase.parseJson(loadAssetJson())
        val ingredients = "Wheat flour, Sugar, Colours (INS 102, E171), Preservative (INS 211), Sodium metabisulphite, Potassium bromate, Soy lecithin (INS 322)"

        val alerts = IngredientAnalyzer.flagPotentialHealthConcerns(ingredients, entries)

        assertTrue(alerts.any { it.additiveName == "Potassium bromate" && it.healthConcernLevel == HealthConcernLevel.HIGH && it.alertLevel == CheckStatus.FAIL })
        assertTrue(alerts.any { it.additiveName == "Titanium dioxide" && it.healthConcernLevel == HealthConcernLevel.HIGH })
        assertTrue(alerts.any { it.additiveName == "Tartrazine" && it.healthConcernLevel == HealthConcernLevel.MODERATE })
        assertTrue(alerts.any { it.additiveName == "Sodium benzoate" })
        assertTrue(alerts.any { it.additiveName == "Sodium metabisulphite" })
        assertTrue(alerts.any { it.additiveName.contains("Lecithin") && it.healthConcernLevel == HealthConcernLevel.LOW })
        // High concern / FAIL items are sorted first
        assertEquals(CheckStatus.FAIL, alerts.first().alertLevel)
    }

    @Test
    fun flagPotentialHealthConcerns_returnsEmptyForCleanWholeIngredients() {
        val entries = FoodAdditiveDatabase.parseJson(loadAssetJson())
        val alerts = IngredientAnalyzer.flagPotentialHealthConcerns("Rolled oats, Honey, Almonds, Sea salt", entries)
        assertTrue(alerts.isEmpty())
    }
}
