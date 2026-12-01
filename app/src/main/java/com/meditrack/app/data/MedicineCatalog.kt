package com.meditrack.app.data

import androidx.annotation.StringRes
import com.meditrack.app.R

enum class ShopCategory(@StringRes val labelRes: Int) {
    PAIN(R.string.shop_cat_pain),
    COLD(R.string.shop_cat_cold),
    DIGESTION(R.string.shop_cat_digestion),
    VITAMINS(R.string.shop_cat_vitamins),
    FIRST_AID(R.string.shop_cat_first_aid),
    PRESCRIPTION(R.string.shop_cat_prescription)
}

data class CatalogMedicine(
    val id: String,
    val name: String,
    val generic: String,
    val category: ShopCategory,
    val price: Int,
    val requiresRx: Boolean = false
)

/**
 * A small offline catalogue used by the pharmacy tab. It is intentionally
 * local-only; ordering is a demo flow and no payment or network call is made.
 */
object MedicineCatalog {

    val items: List<CatalogMedicine> = listOf(
        CatalogMedicine("para500", "Paracetamol 500 mg", "Acetaminophen", ShopCategory.PAIN, 30),
        CatalogMedicine("para650", "Paracetamol 650 mg", "Acetaminophen", ShopCategory.PAIN, 38),
        CatalogMedicine("ibu400", "Ibuprofen 400 mg", "Ibuprofen", ShopCategory.PAIN, 45),
        CatalogMedicine("aspirin75", "Aspirin 75 mg", "Acetylsalicylic acid", ShopCategory.PAIN, 32),
        CatalogMedicine("diclofenac", "Diclofenac gel 1%", "Diclofenac diethylamine", ShopCategory.PAIN, 110),
        CatalogMedicine("cetirizine", "Cetirizine 10 mg", "Cetirizine", ShopCategory.COLD, 28),
        CatalogMedicine("loratadine", "Loratadine 10 mg", "Loratadine", ShopCategory.COLD, 45),
        CatalogMedicine("cough", "Cough syrup 100 ml", "Dextromethorphan", ShopCategory.COLD, 95),
        CatalogMedicine("saline", "Nasal saline spray", "Sodium chloride", ShopCategory.COLD, 120),
        CatalogMedicine("steam", "Steam inhaler", "Vaporiser", ShopCategory.COLD, 349),
        CatalogMedicine("ors", "ORS sachet", "Oral rehydration salts", ShopCategory.DIGESTION, 22),
        CatalogMedicine("antacid", "Antacid gel 170 ml", "Aluminium hydroxide", ShopCategory.DIGESTION, 105),
        CatalogMedicine("omeprazole", "Omeprazole 20 mg", "Omeprazole", ShopCategory.DIGESTION, 68),
        CatalogMedicine("domperidone", "Domperidone 10 mg", "Domperidone", ShopCategory.DIGESTION, 55),
        CatalogMedicine("probiotic", "Probiotic capsules", "Lactobacillus", ShopCategory.DIGESTION, 180),
        CatalogMedicine("vitc", "Vitamin C 500 mg", "Ascorbic acid", ShopCategory.VITAMINS, 140),
        CatalogMedicine("vitd", "Vitamin D3 60K", "Cholecalciferol", ShopCategory.VITAMINS, 165),
        CatalogMedicine("multivit", "Multivitamin tablets", "Multivitamin", ShopCategory.VITAMINS, 210),
        CatalogMedicine("bcomplex", "B-complex capsules", "Vitamin B complex", ShopCategory.VITAMINS, 125),
        CatalogMedicine("zinc", "Zinc 50 mg", "Zinc sulphate", ShopCategory.VITAMINS, 90),
        CatalogMedicine("bandage", "Adhesive bandages (20)", "First aid", ShopCategory.FIRST_AID, 60),
        CatalogMedicine("antiseptic", "Antiseptic liquid 100 ml", "Chlorhexidine", ShopCategory.FIRST_AID, 85),
        CatalogMedicine("thermometer", "Digital thermometer", "First aid", ShopCategory.FIRST_AID, 199),
        CatalogMedicine("gloves", "Nitrile gloves (10)", "First aid", ShopCategory.FIRST_AID, 150),
        CatalogMedicine("azithro", "Azithromycin 500 mg", "Azithromycin", ShopCategory.PRESCRIPTION, 145, true),
        CatalogMedicine("amox", "Amoxicillin 500 mg", "Amoxicillin", ShopCategory.PRESCRIPTION, 120, true),
        CatalogMedicine("metformin", "Metformin 500 mg", "Metformin", ShopCategory.PRESCRIPTION, 75, true),
        CatalogMedicine("amlodipine", "Amlodipine 5 mg", "Amlodipine", ShopCategory.PRESCRIPTION, 65, true),
        CatalogMedicine("salbutamol", "Salbutamol inhaler", "Salbutamol", ShopCategory.PRESCRIPTION, 285, true)
    )

    private val byId: Map<String, CatalogMedicine> = items.associateBy { it.id }

    fun find(id: String): CatalogMedicine? = byId[id]

    fun search(query: String, category: ShopCategory?): List<CatalogMedicine> {
        val term = query.trim().lowercase()
        return items.filter { item ->
            (category == null || item.category == category) &&
                (term.isEmpty() ||
                    item.name.lowercase().contains(term) ||
                    item.generic.lowercase().contains(term))
        }
    }

    fun suggestionLabels(): List<String> = items.map { it.name }
}
