package com.example.core.session

/**
 * Top-level active workspace selection for the Dual-System Architecture (Phase 1).
 *
 * Strictly manages which host screen is visible in the promotional prototype:
 * - [SYSTEM_GATE]: Unified Arabic RTL portal to choose between systems.
 * - [PHARMACY]: Contains the existing 10-module Pharmacy Management System untouched.
 * - [WHOLESALER_PREVIEW]: Honest coming-soon placeholder for the future Wholesaler system.
 *
 * Zero authentication, zero multi-tenant backend, and zero WholesalerStore in this phase.
 */
enum class EcosystemSystem(
    val id: String,
    val titleAr: String,
    val shortTitleAr: String
) {
    SYSTEM_GATE(
        id = "gate",
        titleAr = "بوابة المنظومة الصيدلانية",
        shortTitleAr = "البوابة"
    ),
    PHARMACY(
        id = "pharmacy",
        titleAr = "نظام إدارة الصيدليات",
        shortTitleAr = "نظام الصيدلية"
    ),
    WHOLESALER_PREVIEW(
        id = "wholesaler_preview",
        titleAr = "نظام إدارة المذاخر",
        shortTitleAr = "نظام المذاخر"
    );

    companion object {
        fun fromId(id: String?): EcosystemSystem = when (id) {
            "wholesaler" -> WHOLESALER_PREVIEW
            else -> entries.firstOrNull { it.id == id } ?: SYSTEM_GATE
        }
    }
}

/**
 * Lightweight UI session context tracking the currently selected system.
 */
data class EcosystemContext(
    val activeSystem: EcosystemSystem = EcosystemSystem.SYSTEM_GATE
)
