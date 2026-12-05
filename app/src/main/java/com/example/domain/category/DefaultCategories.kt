package com.example.domain.category

import com.example.data.local.entity.CategoryEntity

object DefaultCategories {
    const val PERSONAL = "personal"
    const val OTP = "otp"
    const val BANKING = "banking"
    const val TRANSACTIONS = "transactions"
    const val PROMOTIONS = "promotions"
    const val OFFERS = "offers"
    const val ALERTS = "alerts"
    const val BILLS = "bills"
    const val DELIVERY = "delivery"
    const val TRAVEL = "travel"
    const val SPAM = "spam"
    const val SUSPICIOUS = "suspicious"
    const val UNKNOWN = "unknown"

    val all: List<CategoryEntity> = listOf(
        CategoryEntity(PERSONAL, "Personal", "person", "#38BDF8", 0),
        CategoryEntity(OTP, "OTP & Verification", "key", "#00E5FF", 1),
        CategoryEntity(BANKING, "Banking", "bank", "#3B82F6", 2),
        CategoryEntity(TRANSACTIONS, "Transactions", "payments", "#10B981", 3),
        CategoryEntity(PROMOTIONS, "Promotions", "campaign", "#A855F7", 4),
        CategoryEntity(OFFERS, "Offers & Discounts", "local_offer", "#EC4899", 5),
        CategoryEntity(ALERTS, "Important Alerts", "warning", "#F59E0B", 6),
        CategoryEntity(BILLS, "Bills & Payments", "receipt", "#6366F1", 7),
        CategoryEntity(DELIVERY, "Delivery & Shopping", "local_shipping", "#14B8A6", 8),
        CategoryEntity(TRAVEL, "Travel", "flight", "#0EA5E9", 9),
        CategoryEntity(SPAM, "Spam", "block", "#EF4444", 10, notificationsEnabled = false),
        CategoryEntity(SUSPICIOUS, "Suspicious Messages", "gpp_maybe", "#F97316", 11),
        CategoryEntity(UNKNOWN, "Unknown Senders", "help_outline", "#94A3B8", 12)
    )
}
