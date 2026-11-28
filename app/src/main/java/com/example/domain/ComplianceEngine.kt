package com.example.domain

import com.example.model.CheckStatus
import com.example.model.ComplianceCheckResult
import com.example.model.ExtractedLabelData

object ComplianceEngine {

    private val netQuantityStandardRegex = Regex(
        pattern = """\b\d+(\.\d+)?\s*(g|gm|gms|gram|grams|kg|kgs|ml|l|litre|litres|liter|liters|nos|no|units?|pcs|pieces|n)\b""",
        option = RegexOption.IGNORE_CASE
    )
    private val anyNumberRegex = Regex("""\d+(\.\d+)?""")
    private val currencyOrMrpRegex = Regex("""(₹|rs\.?|inr|mrp|\$)""", RegexOption.IGNORE_CASE)
    private val dateCueRegex = Regex(
        """(\b\d{1,2}[/\-.]\d{1,2}[/\-.]\d{2,4}\b|\b\d{1,2}[/\-.]\d{2,4}\b|\b(jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*[\s,\-]*\d{2,4}\b|\b\d+\s*(month|months|day|days|year|years)\b)""",
        RegexOption.IGNORE_CASE
    )
    private val contactCueRegex = Regex("""(@|\+?\d[\d\s\-()]{6,}\d|toll[\s\-]?free|www\.|http)""", RegexOption.IGNORE_CASE)
    private val addressCueRegex = Regex("""(\d{5,6}|road|rd|street|st|plot|sector|industrial|midc|nagar|india|usa|uk|avenue|lane|floor|dist|city|state|pin)""", RegexOption.IGNORE_CASE)

    fun evaluate(data: ExtractedLabelData): List<ComplianceCheckResult> {
        return listOf(
            checkManufacturerDetails(data),
            checkGenericProductName(data),
            checkNetQuantity(data),
            checkMrp(data),
            checkManufacturingDate(data),
            checkConsumerCare(data),
            checkBestBeforeDate(data),
            checkCountryOfOrigin(data)
        )
    }

    private fun checkManufacturerDetails(data: ExtractedLabelData): ComplianceCheckResult {
        val name = data.manufacturerName.normalizedValue()
        val address = data.manufacturerAddress.normalizedValue()

        return when {
            name == null && address == null -> ComplianceCheckResult(
                id = "manufacturer_details",
                title = "Manufacturer / Packer Details",
                ruleReference = "LM(PC) Rule 6(1)(a)",
                status = CheckStatus.FAIL,
                reason = "Neither manufacturer/packer name nor address was found on the label. Mandatory declaration is missing.",
                extractedSummary = "Not declared"
            )
            name == null || address == null -> ComplianceCheckResult(
                id = "manufacturer_details",
                title = "Manufacturer / Packer Details",
                ruleReference = "LM(PC) Rule 6(1)(a)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = if (name == null) {
                    "Address is present, but the legal name of the manufacturer/packer/importer is missing."
                } else {
                    "Manufacturer name is present ($name), but the complete registered address is missing or unreadable."
                },
                extractedSummary = listOfNotNull(name, address).joinToString(" • ")
            )
            address.length < 10 || !addressCueRegex.containsMatchIn(address) -> ComplianceCheckResult(
                id = "manufacturer_details",
                title = "Manufacturer / Packer Details",
                ruleReference = "LM(PC) Rule 6(1)(a)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Manufacturer name is present, but the address appears abbreviated or lacks full postal/PIN details.",
                extractedSummary = "$name — $address"
            )
            else -> ComplianceCheckResult(
                id = "manufacturer_details",
                title = "Manufacturer / Packer Details",
                ruleReference = "LM(PC) Rule 6(1)(a)",
                status = CheckStatus.PASS,
                reason = "Complete manufacturer/packer name and postal address are declared.",
                extractedSummary = "$name — $address"
            )
        }
    }

    private fun checkGenericProductName(data: ExtractedLabelData): ComplianceCheckResult {
        val genericName = data.genericProductName.normalizedValue()

        return when {
            genericName == null -> ComplianceCheckResult(
                id = "generic_product_name",
                title = "Generic / Common Product Name",
                ruleReference = "LM(PC) Rule 6(1)(b)",
                status = CheckStatus.FAIL,
                reason = "Common or generic product name is missing. Brand name alone does not satisfy commodity identification.",
                extractedSummary = "Not declared"
            )
            genericName.length < 3 -> ComplianceCheckResult(
                id = "generic_product_name",
                title = "Generic / Common Product Name",
                ruleReference = "LM(PC) Rule 6(1)(b)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Extracted generic product name ('$genericName') is unusually short; verify it clearly describes the commodity.",
                extractedSummary = genericName
            )
            else -> ComplianceCheckResult(
                id = "generic_product_name",
                title = "Generic / Common Product Name",
                ruleReference = "LM(PC) Rule 6(1)(b)",
                status = CheckStatus.PASS,
                reason = "Common/generic commodity name is clearly declared.",
                extractedSummary = genericName
            )
        }
    }

    private fun checkNetQuantity(data: ExtractedLabelData): ComplianceCheckResult {
        val netQty = data.netQuantity.normalizedValue()

        return when {
            netQty == null -> ComplianceCheckResult(
                id = "net_quantity",
                title = "Net Quantity Declaration",
                ruleReference = "LM(PC) Rule 6(1)(c) & Rule 11",
                status = CheckStatus.FAIL,
                reason = "Net quantity (weight, volume, or count) was not found on the packaging.",
                extractedSummary = "Not declared"
            )
            netQuantityStandardRegex.containsMatchIn(netQty) -> ComplianceCheckResult(
                id = "net_quantity",
                title = "Net Quantity Declaration",
                ruleReference = "LM(PC) Rule 6(1)(c) & Rule 11",
                status = CheckStatus.PASS,
                reason = "Net quantity is declared using standard metric weight/volume/count units.",
                extractedSummary = netQty
            )
            anyNumberRegex.containsMatchIn(netQty) -> ComplianceCheckResult(
                id = "net_quantity",
                title = "Net Quantity Declaration",
                ruleReference = "LM(PC) Rule 6(1)(c) & Rule 11",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Quantity '$netQty' includes numbers but may use non-standard/imperial units or unclear metric formatting (g, kg, ml, L, Nos).",
                extractedSummary = netQty
            )
            else -> ComplianceCheckResult(
                id = "net_quantity",
                title = "Net Quantity Declaration",
                ruleReference = "LM(PC) Rule 6(1)(c) & Rule 11",
                status = CheckStatus.FAIL,
                reason = "Declared net quantity '$netQty' is missing numeric value and standard unit.",
                extractedSummary = netQty
            )
        }
    }

    private fun checkMrp(data: ExtractedLabelData): ComplianceCheckResult {
        val mrp = data.mrp.normalizedValue()

        return when {
            mrp == null -> ComplianceCheckResult(
                id = "mrp",
                title = "Maximum Retail Price (MRP)",
                ruleReference = "LM(PC) Rule 6(1)(e)",
                status = CheckStatus.FAIL,
                reason = "Retail sale price (MRP) declaration is missing from the label.",
                extractedSummary = "Not declared"
            )
            !anyNumberRegex.containsMatchIn(mrp) -> ComplianceCheckResult(
                id = "mrp",
                title = "Maximum Retail Price (MRP)",
                ruleReference = "LM(PC) Rule 6(1)(e)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "MRP text ('$mrp') was detected without a clear numeric price figure (may be stamped separately or obscured).",
                extractedSummary = mrp
            )
            !currencyOrMrpRegex.containsMatchIn(mrp) -> ComplianceCheckResult(
                id = "mrp",
                title = "Maximum Retail Price (MRP)",
                ruleReference = "LM(PC) Rule 6(1)(e)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Numeric price ('$mrp') found, but currency symbol (₹/Rs.) or 'MRP incl. of all taxes' phrasing should be verified.",
                extractedSummary = mrp
            )
            !mrp.contains("tax", ignoreCase = true) -> ComplianceCheckResult(
                id = "mrp",
                title = "Maximum Retail Price (MRP)",
                ruleReference = "LM(PC) Rule 6(1)(e)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Price '$mrp' is shown, but 'Inclusive of all taxes' declaration was not clearly detected.",
                extractedSummary = mrp
            )
            else -> ComplianceCheckResult(
                id = "mrp",
                title = "Maximum Retail Price (MRP)",
                ruleReference = "LM(PC) Rule 6(1)(e)",
                status = CheckStatus.PASS,
                reason = "MRP with currency indicator and tax-inclusive declaration is present.",
                extractedSummary = mrp
            )
        }
    }

    private fun checkManufacturingDate(data: ExtractedLabelData): ComplianceCheckResult {
        val mfgDate = data.manufacturingOrPackingDate.normalizedValue()

        return when {
            mfgDate == null -> ComplianceCheckResult(
                id = "mfg_date",
                title = "Manufacturing / Packing Date",
                ruleReference = "LM(PC) Rule 6(1)(d)",
                status = CheckStatus.FAIL,
                reason = "Month and year (or exact date) of manufacture, packing, or import is missing.",
                extractedSummary = "Not declared"
            )
            dateCueRegex.containsMatchIn(mfgDate) -> ComplianceCheckResult(
                id = "mfg_date",
                title = "Manufacturing / Packing Date",
                ruleReference = "LM(PC) Rule 6(1)(d)",
                status = CheckStatus.PASS,
                reason = "Manufacturing or packing date is declared in a recognizable date/month-year format.",
                extractedSummary = mfgDate
            )
            else -> ComplianceCheckResult(
                id = "mfg_date",
                title = "Manufacturing / Packing Date",
                ruleReference = "LM(PC) Rule 6(1)(d)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Date text ('$mfgDate') does not match a clear month/year format; verify stamped lot/inkjet print.",
                extractedSummary = mfgDate
            )
        }
    }

    private fun checkConsumerCare(data: ExtractedLabelData): ComplianceCheckResult {
        val care = data.consumerCareDetails.normalizedValue()

        return when {
            care == null -> ComplianceCheckResult(
                id = "consumer_care",
                title = "Consumer Care Details",
                ruleReference = "LM(PC) Rule 6(2)",
                status = CheckStatus.FAIL,
                reason = "Consumer care contact details (phone number, email, and grievance address) are missing.",
                extractedSummary = "Not declared"
            )
            !contactCueRegex.containsMatchIn(care) -> ComplianceCheckResult(
                id = "consumer_care",
                title = "Consumer Care Details",
                ruleReference = "LM(PC) Rule 6(2)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Consumer care text ('$care') lacks an actionable phone number, email address, or helpline contact.",
                extractedSummary = care
            )
            else -> {
                val hasPhone = Regex("""\+?\d[\d\s\-()]{6,}\d""").containsMatchIn(care)
                val hasEmail = care.contains("@")
                if (hasPhone && (hasEmail || care.length >= 25)) {
                    ComplianceCheckResult(
                        id = "consumer_care",
                        title = "Consumer Care Details",
                        ruleReference = "LM(PC) Rule 6(2)",
                        status = CheckStatus.PASS,
                        reason = "Actionable consumer care contact details (helpline/email) are declared.",
                        extractedSummary = care
                    )
                } else {
                    ComplianceCheckResult(
                        id = "consumer_care",
                        title = "Consumer Care Details",
                        ruleReference = "LM(PC) Rule 6(2)",
                        status = CheckStatus.NEEDS_REVIEW,
                        reason = "Partial consumer care info detected ('$care'). Verify both telephone number and email/postal officer details are present.",
                        extractedSummary = care
                    )
                }
            }
        }
    }

    private fun checkBestBeforeDate(data: ExtractedLabelData): ComplianceCheckResult {
        val bestBefore = data.bestBeforeOrExpiryDate.normalizedValue()

        return when {
            bestBefore == null -> ComplianceCheckResult(
                id = "best_before",
                title = "Best Before / Expiry Date",
                ruleReference = "LM(PC) Rule 6(1)(da) & FSSAI",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "No 'Best Before' or 'Use By' date detected. Verify if commodity qualifies for an exemption or if date is stamped elsewhere.",
                extractedSummary = "Not declared"
            )
            dateCueRegex.containsMatchIn(bestBefore) -> ComplianceCheckResult(
                id = "best_before",
                title = "Best Before / Expiry Date",
                ruleReference = "LM(PC) Rule 6(1)(da) & FSSAI",
                status = CheckStatus.PASS,
                reason = "Best before / shelf-life expiry declaration is clearly specified.",
                extractedSummary = bestBefore
            )
            else -> ComplianceCheckResult(
                id = "best_before",
                title = "Best Before / Expiry Date",
                ruleReference = "LM(PC) Rule 6(1)(da) & FSSAI",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Shelf-life text ('$bestBefore') is ambiguous; verify exact expiry date or duration from packaging.",
                extractedSummary = bestBefore
            )
        }
    }

    private fun checkCountryOfOrigin(data: ExtractedLabelData): ComplianceCheckResult {
        val origin = data.countryOfOrigin.normalizedValue()

        return when {
            origin != null -> ComplianceCheckResult(
                id = "country_of_origin",
                title = "Country of Origin",
                ruleReference = "LM(PC) Rule 6(1)(f) / Rule 6(10)",
                status = CheckStatus.PASS,
                reason = "Country of origin is explicitly declared ($origin).",
                extractedSummary = origin
            )
            data.isImportedProduct -> ComplianceCheckResult(
                id = "country_of_origin",
                title = "Country of Origin",
                ruleReference = "LM(PC) Rule 6(1)(f)",
                status = CheckStatus.FAIL,
                reason = "Product appears to be imported, but mandatory Country of Origin declaration is missing.",
                extractedSummary = "Not declared (Imported)"
            )
            else -> ComplianceCheckResult(
                id = "country_of_origin",
                title = "Country of Origin",
                ruleReference = "LM(PC) Rule 6(10)",
                status = CheckStatus.NEEDS_REVIEW,
                reason = "Country of Origin not explicitly detected. Required for imported products and e-commerce listings; verify domestic applicability.",
                extractedSummary = "Not declared"
            )
        }
    }

    fun summarizeOverallStatus(checks: List<ComplianceCheckResult>): CheckStatus {
        return when {
            checks.any { it.status == CheckStatus.FAIL } -> CheckStatus.FAIL
            checks.any { it.status == CheckStatus.NEEDS_REVIEW } -> CheckStatus.NEEDS_REVIEW
            else -> CheckStatus.PASS
        }
    }
}
