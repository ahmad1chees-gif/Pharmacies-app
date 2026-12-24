package com.example.domain.model

/**
 * Pure domain models for the offline Pharmaceutical Ecosystem Promotional Showcase.
 * Strictly representational — zero commercial persistence or live transactions.
 */
enum class ShowcaseSectionGroup(val id: String) {
    ALL("all"),
    DAILY_OPERATIONS("daily_ops"),
    INVENTORY_SUPPLY("inventory_supply"),
    FINANCE_ADMIN("finance_admin"),
    INTELLIGENCE_OFFICE("intelligence_office")
}

enum class ShowcaseAccentTone {
    PRIMARY,
    SECONDARY,
    WARNING,
    INFO
}

enum class ThemePreference(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorageKey(value: String?): ThemePreference =
            entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}

enum class MotionPreference(val storageKey: String) {
    AUTO("auto"),
    REDUCED("reduced");

    companion object {
        fun fromStorageKey(value: String?): MotionPreference =
            entries.firstOrNull { it.storageKey == value } ?: AUTO
    }
}

enum class BenefitCategory(val id: String) {
    ALL("all"),
    OPERATIONS("operations"),
    INVENTORY("inventory"),
    FINANCE("finance"),
    DECISIONS("decisions")
}

data class ShowcaseSectionItem(
    val id: String,
    val number: Int,
    val titleAr: String,
    val shortTitleAr: String,
    val subtitleAr: String,
    val problemAr: String,
    val benefitAr: String,
    val plannedPhaseLabel: String,
    val group: ShowcaseSectionGroup,
    val accentTone: ShowcaseAccentTone,
    val demoMetricLabel: String,
    val demoMetricValue: String,
    val highlightCapabilities: List<String>,
    val relatedSectionIds: List<String>,
    val isFeatured: Boolean = false
)

data class DemoKpiMetric(
    val id: String,
    val label: String,
    val value: String,
    val supportingText: String,
    val accentTone: ShowcaseAccentTone
)

data class DemoBarPoint(
    val label: String,
    val valueThousandsIqd: Int,
    val isPeak: Boolean = false
)

data class DemoShareSlice(
    val label: String,
    val percentage: Int,
    val accentTone: ShowcaseAccentTone
)

data class BenefitItem(
    val id: String,
    val title: String,
    val description: String,
    val category: BenefitCategory,
    val accentTone: ShowcaseAccentTone,
    val relatedSectionId: String
)

data class BenefitComparison(
    val id: String,
    val areaTitle: String,
    val challengeText: String,
    val solutionText: String,
    val category: BenefitCategory
)

data class AudienceItem(
    val id: String,
    val title: String,
    val description: String
)

data class RoadmapPhaseItem(
    val id: String,
    val phaseCode: String,
    val title: String,
    val description: String,
    val isCurrent: Boolean = false,
    val isCompleted: Boolean = false
)

data class ShowcasePreferences(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val motionPreference: MotionPreference = MotionPreference.AUTO,
    val lastVisitedRoute: String = "",
    val exploredSectionIds: Set<String> = emptySet()
)
