package com.example

import com.example.domain.AllergenScreener
import com.example.domain.IngredientAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AllergenScreenerTest {

    @Test
    fun `screens sample biscuit ingredients and matches dairy on butter`() {
        val ingredients = IngredientAnalyzer.sampleBiscuitExtractedData().ingredientsList.normalizedValue()
        val matches = AllergenScreener.screen(
            ingredientsText = ingredients,
            userAllergens = listOf("Peanuts", "Dairy", "Soy")
        )

        assertEquals(listOf("Dairy", "Soy"), matches.map { it.userAllergen })
        val dairyMatch = matches.first { it.userAllergen == "Dairy" }
        assertTrue(dairyMatch.matchedTokens.any { it.contains("Butter", ignoreCase = true) })
    }

    @Test
    fun `matches custom user defined allergens case insensitively with plural support`() {
        val ingredients = "Refined palm oil, Roasted cashews (8%), Oats, Mustard seeds, Sea salt"
        val matches = AllergenScreener.screen(
            ingredientsText = ingredients,
            userAllergens = listOf("cashew", "palm oil", "mustard")
        )

        assertEquals(listOf("Cashew", "Palm oil", "Mustard"), matches.map { it.userAllergen })
    }

    @Test
    fun `avoids false positives on partial words using word boundaries`() {
        val ingredients = "Veggie broth, Coconut cream, Popcorn kernels, Sunflower oil"
        val matches = AllergenScreener.screen(
            ingredientsText = ingredients,
            userAllergens = listOf("Egg", "Corn", "Peanuts")
        )

        assertTrue(matches.isEmpty())
    }

    @Test
    fun `deduplicates repeated user allergens and handles blank ingredients`() {
        val dupMatches = AllergenScreener.screen(
            ingredientsText = "Wheat flour, Peanut butter, Whey powder",
            userAllergens = listOf("peanuts", "Peanuts", "DAIRY", "dairy")
        )

        assertEquals(listOf("Peanuts", "DAIRY"), dupMatches.map { it.userAllergen })
        assertTrue(AllergenScreener.screen(null, listOf("Peanuts", "Dairy")).isEmpty())
        assertTrue(AllergenScreener.screen("Sugar, Salt", emptyList()).isEmpty())
    }
}
