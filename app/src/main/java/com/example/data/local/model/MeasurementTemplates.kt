package com.example.data.local.model

import com.example.data.local.entity.GarmentCategoryEntity

data class MeasurementFieldTemplate(
    val fieldName: String,
    val sectionName: String
)

object MeasurementTemplates {

    private val femaleAdditionalFields = listOf(
        "Bust line",
        "Front length",
        "Back length",
        "Round armhole",
        "Tummy",
        "High hip",
        "Full hip",
        "Wrist"
    ).map { MeasurementFieldTemplate(it, "Additional Tailoring") }

    val femaleCategories: Map<String, List<MeasurementFieldTemplate>> = linkedMapOf(
        "BLOUSE / TOP" to (
            listOf(
                "Length", "Half length", "Bust", "Under bust", "Shoulder",
                "Waist", "Neck", "Hip", "Sleeve", "Round sleeve", "Nipple to nipple"
            ).map { MeasurementFieldTemplate(it, "Core Measurements") } + femaleAdditionalFields
        ),
        "JACKET" to (
            listOf(
                "Length", "Half length", "Collar", "Back", "Half back",
                "Chest", "Shoulder", "Armhole", "Waist", "Sleeve", "Round sleeve"
            ).map { MeasurementFieldTemplate(it, "Core Measurements") } + femaleAdditionalFields
        ),
        "TROUSER" to (
            listOf(
                "Full length", "Knee length", "Crotch length", "Crotch depth",
                "Waist", "Hip", "Thigh round", "Ankle round", "Inseam", "Outseam"
            ).map { MeasurementFieldTemplate(it, "Lower Body & Length") } +
                listOf("High hip", "Full hip", "Tummy").map {
                    MeasurementFieldTemplate(it, "Additional Tailoring")
                }
        ),
        "SKIRT" to (
            listOf("Length", "Waist", "Hip")
                .map { MeasurementFieldTemplate(it, "Core Measurements") } +
                listOf("High hip", "Full hip", "Tummy").map {
                    MeasurementFieldTemplate(it, "Additional Tailoring")
                }
        ),
        "GOWN / KAFTAN" to (
            listOf(
                "Length", "Half length", "Three-quarter length", "Bust",
                "Under bust", "Shoulder", "Waist", "Hip", "Sleeve", "Round sleeve"
            ).map { MeasurementFieldTemplate(it, "Core Measurements") } + femaleAdditionalFields
        ),
        "CORSET" to (
            listOf(
                "Full bust", "Under bust", "Overbust", "Shoulder to bust point",
                "Bust span / nipple to nipple", "Waist", "High hip", "Full hip",
                "Waist length", "Front waist length", "Back waist length",
                "Side length", "Corset length"
            ).map { MeasurementFieldTemplate(it, "Corset & Bodice") } +
                listOf("Bust line", "Back length", "Round armhole", "Tummy").map {
                    MeasurementFieldTemplate(it, "Additional Tailoring")
                }
        ),
        "SLEEVE" to (
            listOf("Full length", "Biceps", "Cap length")
                .map { MeasurementFieldTemplate(it, "Sleeve Details") } +
                listOf("Round armhole", "Wrist").map {
                    MeasurementFieldTemplate(it, "Additional Tailoring")
                }
        ),
        "JUMPSUIT" to (
            listOf(
                "Full length", "Half length", "Knee length", "Calf length",
                "Waist to hip", "Crotch length", "Shoulder", "Bust",
                "Front waist", "Back waist", "High hip", "Knee round",
                "Thigh round", "Calf round", "Ankle round", "Crotch depth", "Inseam"
            ).map { MeasurementFieldTemplate(it, "Upper & Lower Body") } +
                listOf("Full hip", "Bust line", "Back length", "Round armhole", "Tummy", "Wrist").map {
                    MeasurementFieldTemplate(it, "Additional Tailoring")
                }
        )
    )

    val maleCategories: Map<String, List<MeasurementFieldTemplate>> = linkedMapOf(
        "TOP / SHIRT / SENATOR" to listOf(
            "Chest", "Tummy", "Shoulder", "Sleeve length", "Armhole",
            "Round sleeve", "Neck", "Top length", "Hip", "Wrist round",
            "Across back", "Front length"
        ).map { MeasurementFieldTemplate(it, "Upper Body & Sleeve") },
        "TROUSER" to listOf(
            "Waist", "Hip", "Laps", "Thigh round", "Crotch length/depth",
            "Knee", "Calf round", "Ankle round", "Trouser length", "Inseam", "Outseam"
        ).map { MeasurementFieldTemplate(it, "Trouser Fit & Length") }
    )

    fun defaultGarmentCategories(): List<GarmentCategoryEntity> {
        val list = mutableListOf<GarmentCategoryEntity>()
        femaleCategories.keys.forEachIndexed { index, name ->
            list.add(GarmentCategoryEntity(name = name, genderProfile = "FEMALE", isCustom = false, sortOrder = index))
        }
        maleCategories.keys.forEachIndexed { index, name ->
            list.add(GarmentCategoryEntity(name = name, genderProfile = "MALE", isCustom = false, sortOrder = index))
        }
        return list
    }

    fun fieldsFor(profileGender: String, categoryName: String): List<MeasurementFieldTemplate> {
        val normalized = categoryName.trim().uppercase()
        return if (profileGender.equals("MALE", ignoreCase = true)) {
            maleCategories.entries.firstOrNull { it.key.equals(normalized, ignoreCase = true) }?.value
                ?: maleCategories["TOP / SHIRT / SENATOR"].orEmpty()
        } else {
            femaleCategories.entries.firstOrNull { it.key.equals(normalized, ignoreCase = true) }?.value
                ?: listOf(
                    "Length", "Bust", "Under bust", "Shoulder", "Waist",
                    "Hip", "Sleeve", "Round sleeve"
                ).map { MeasurementFieldTemplate(it, "Core Measurements") } + femaleAdditionalFields
        }
    }
}
