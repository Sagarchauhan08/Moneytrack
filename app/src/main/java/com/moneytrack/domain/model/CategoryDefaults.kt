package com.moneytrack.domain.model

import com.moneytrack.data.local.CategoryEntity
import com.moneytrack.data.local.TransactionEntity

object CategoryDefaults {

    const val INTERMEDIARY_TAG = "[INTERMEDIARY]"

    val expenseCategories: Map<String, List<String>> = mapOf(
        "Food & Dining" to listOf("Groceries", "Restaurants", "Tea & Snacks", "Food Delivery"),
        "Transport & Fuel" to listOf("Petrol / Diesel", "Metro / Bus / Auto", "Cab / Ride-share", "Vehicle Service"),
        "Housing & Rent" to listOf("House Rent", "Maintenance", "Property Tax", "Home Repairs"),
        "Bills & Utilities" to listOf("Electricity", "Mobile Recharge", "Broadband / Wi-Fi", "LPG Gas", "Water Bill"),
        "Shopping" to listOf("Clothing", "Electronics", "Home Essentials", "Online Shopping"),
        "Health & Medical" to listOf("Medicines", "Doctor Consultation", "Lab Tests", "Health Insurance"),
        "Loans & EMI" to listOf(
            "Appliance EMI",
            "Personal Loan EMI",
            "Home Loan EMI",
            "Car / Bike EMI",
            "Credit Card Bill"
        ),
        "Family & Transfers" to listOf("Family Support", "Pass-through Transfer", "Gifts", "Education"),
        "Entertainment" to listOf("Movies & OTT", "Outings", "Subscriptions", "Hobbies"),
        "Investments & Savings" to listOf("SIP", "Mutual Funds", "Stocks", "Gold / FD", "Emergency Fund"),
        "Other Expense" to listOf("Miscellaneous", "Bank Charges", "Donations")
    )

    val incomeCategories: Map<String, List<String>> = mapOf(
        "Salary & Stipend" to listOf("Monthly Salary", "Apprenticeship Stipend", "Bonus", "Overtime"),
        "Business & Freelance" to listOf("Client Payment", "YouTube / Content Revenue", "Consulting", "Sales"),
        "Investment Returns" to listOf("Dividends", "Interest Earned", "Mutual Fund Redemption", "Capital Gains"),
        "Refunds & Cashback" to listOf("UPI Cashback", "Order Refund", "Tax Refund"),
        "Family & Other Income" to listOf("Family Transfer Received", "Pass-through Received", "Gift Received", "Miscellaneous Income")
    )

    val allExpenseCategoryNames: List<String> = expenseCategories.keys.toList()
    val allIncomeCategoryNames: List<String> = incomeCategories.keys.toList()

    /**
     * Merges built-in categories with user-added categories AND user-added subcategories
     * attached directly to existing parent categories.
     */
    fun mergedCategoryNames(isIncome: Boolean, customCategories: List<CategoryEntity>): List<String> {
        val base = if (isIncome) allIncomeCategoryNames else allExpenseCategoryNames
        val extras = customCategories
            .filter { it.isIncome == isIncome }
            .map { normalizeCategoryName(it.name) }
        return (base + extras).distinct()
    }

    /**
     * Returns all subcategories for a given category, combining built-in defaults
     * with any custom subcategories added directly to that existing category.
     */
    fun subcategoriesFor(
        category: String,
        isIncome: Boolean,
        customCategories: List<CategoryEntity> = emptyList()
    ): List<String> {
        val normalized = normalizeCategoryName(category)
        val map = if (isIncome) incomeCategories else expenseCategories
        val defaults = map[normalized].orEmpty()

        val customSubs = customCategories
            .filter { it.isIncome == isIncome && normalizeCategoryName(it.name).equals(normalized, ignoreCase = true) }
            .flatMap { entity ->
                entity.subcategoriesCsv.split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
            }

        val combined = (defaults + customSubs).distinct()
        return combined.ifEmpty { listOf("General") }
    }

    /**
     * Normalizes legacy lowercase categories such as "loans" -> "Loans & EMI".
     */
    fun normalizeCategoryName(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.equals("loans", ignoreCase = true) ||
                trimmed.equals("loan", ignoreCase = true) ||
                trimmed.equals("loans & emi", ignoreCase = true) -> "Loans & EMI"
            else -> trimmed.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    /**
     * Formats "Category · Subcategory" consistently with proper casing.
     */
    fun formatCategorySubcategoryLine(category: String, subcategory: String): String {
        val cleanCat = normalizeCategoryName(category)
        val cleanSub = subcategory.trim()
        return if (cleanSub.isNotBlank()) "$cleanCat · $cleanSub" else cleanCat
    }

    /**
     * Detects intermediary pass-through money (e.g., family funds passed along to a third party)
     * so personal income/expense charts are never distorted.
     */
    fun isIntermediaryTransaction(tx: TransactionEntity): Boolean {
        return tx.notes.contains(INTERMEDIARY_TAG, ignoreCase = true) ||
            tx.subcategory.equals("Pass-through Transfer", ignoreCase = true) ||
            tx.subcategory.equals("Pass-through Received", ignoreCase = true)
    }
}
