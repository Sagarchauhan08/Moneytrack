package com.moneytrack.domain.model

object CategoryDefaults {

    val expenseCategories: Map<String, List<String>> = mapOf(
        "Food & Dining" to listOf("Groceries", "Restaurants", "Tea & Snacks", "Food Delivery"),
        "Transport & Fuel" to listOf("Petrol / Diesel", "Metro / Bus / Auto", "Cab / Ride-share", "Vehicle Service"),
        "Housing & Rent" to listOf("House Rent", "Maintenance", "Property Tax", "Home Repairs"),
        "Bills & Utilities" to listOf("Electricity", "Mobile Recharge", "Broadband / Wi-Fi", "LPG Gas", "Water Bill"),
        "Shopping" to listOf("Clothing", "Electronics", "Home Essentials", "Online Shopping"),
        "Health & Medical" to listOf("Medicines", "Doctor Consultation", "Lab Tests", "Health Insurance"),
        "Loans & EMI" to listOf("Home Loan EMI", "Car / Bike EMI", "Personal Loan EMI", "Credit Card Bill"),
        "Family & Transfers" to listOf("Family Support", "Gifts", "Pass-through Transfer", "Education"),
        "Entertainment" to listOf("Movies & OTT", "Outings", "Subscriptions", "Hobbies"),
        "Investments & Savings" to listOf("SIP", "Mutual Funds", "Stocks", "Gold / FD", "Emergency Fund"),
        "Other Expense" to listOf("Miscellaneous", "Bank Charges", "Donations")
    )

    val incomeCategories: Map<String, List<String>> = mapOf(
        "Salary & Stipend" to listOf("Monthly Salary", "Apprenticeship Stipend", "Bonus", "Overtime"),
        "Business & Freelance" to listOf("Client Payment", "YouTube / Content Revenue", "Consulting", "Sales"),
        "Investment Returns" to listOf("Dividends", "Interest Earned", "Mutual Fund Redemption", "Capital Gains"),
        "Refunds & Cashback" to listOf("UPI Cashback", "Order Refund", "Tax Refund"),
        "Family & Other Income" to listOf("Family Transfer Received", "Gift Received", "Miscellaneous Income")
    )

    val allExpenseCategoryNames: List<String> = expenseCategories.keys.toList()
    val allIncomeCategoryNames: List<String> = incomeCategories.keys.toList()

    fun subcategoriesFor(category: String, isIncome: Boolean): List<String> {
        val map = if (isIncome) incomeCategories else expenseCategories
        return map[category] ?: listOf("General")
    }
}
