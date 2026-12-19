package com.example.data.local

import com.example.domain.model.ArchitectureLayerInfo
import com.example.domain.model.FutureDomainSlot
import com.example.domain.model.LayerStatus

/**
 * Provides static structural descriptors for the Phase 1 engineering foundation.
 * Contains strictly architectural metadata — zero mock sales, inventory, or financial figures.
 */
object LocalFoundationDataSource {

    fun architectureLayers(): List<ArchitectureLayerInfo> = listOf(
        ArchitectureLayerInfo(
            id = "presentation",
            titleAr = "طبقة الواجهات (Presentation)",
            packageName = "com.example.presentation",
            responsibilityAr = "شاشات Jetpack Compose وحالات الواجهة وViewModel عبر StateFlow.",
            status = LayerStatus.ACTIVE
        ),
        ArchitectureLayerInfo(
            id = "domain",
            titleAr = "طبقة منطق الأعمال (Domain)",
            packageName = "com.example.domain",
            responsibilityAr = "نماذج صافية وحالات استخدام وواجهات المستودعات مستقلة عن أندرويد.",
            status = LayerStatus.ACTIVE
        ),
        ArchitectureLayerInfo(
            id = "data",
            titleAr = "طبقة البيانات (Data)",
            packageName = "com.example.data",
            responsibilityAr = "تطبيق المستودعات والربط بين مصادر البيانات المحلية ومنطق الأعمال.",
            status = LayerStatus.ACTIVE
        ),
        ArchitectureLayerInfo(
            id = "database",
            titleAr = "طبقة قاعدة البيانات (Database)",
            packageName = "com.example.database",
            responsibilityAr = "إعداد Room بوضع WAL وتصدير المخطط وسجل الترحيل الآمن بدون حذف تدميري.",
            status = LayerStatus.READY_FOR_SCHEMA
        ),
        ArchitectureLayerInfo(
            id = "designsystem",
            titleAr = "نظام التصميم (Design System)",
            packageName = "com.example.designsystem",
            responsibilityAr = "الألوان الدلالية والخطوط العربية المحلية والأشكال وشبكة التباعد الموحدة.",
            status = LayerStatus.ACTIVE
        ),
        ArchitectureLayerInfo(
            id = "navigation",
            titleAr = "نظام التنقل (Navigation)",
            packageName = "com.example.navigation",
            responsibilityAr = "مسارات Navigation Compose متكيفة بين الشاشات الصغيرة والكبيرة.",
            status = LayerStatus.ACTIVE
        ),
        ArchitectureLayerInfo(
            id = "core",
            titleAr = "النواة المشتركة (Core)",
            packageName = "com.example.core",
            responsibilityAr = "مكونات الواجهة المشتركة، حقن الاعتماديات اليدوي، والـ Dispatchers.",
            status = LayerStatus.ACTIVE
        )
    )

    /**
     * Ten reserved structural domain slots for future phases.
     * Deliberately presented as non-interactive architectural slots (no fake workflows).
     */
    fun futureDomainSlots(): List<FutureDomainSlot> = listOf(
        FutureDomainSlot("slot_01", 1, "المجال التشغيلي الأول", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_02", 2, "المجال التشغيلي الثاني", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_03", 3, "المجال التشغيلي الثالث", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_04", 4, "المجال التشغيلي الرابع", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_05", 5, "المجال التشغيلي الخامس", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_06", 6, "المجال التشغيلي السادس", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_07", 7, "المجال التشغيلي السابع", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_08", 8, "المجال التشغيلي الثامن", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_09", 9, "المجال التشغيلي التاسع", "بانتظار اعتماد المتطلبات ومخطط البيانات"),
        FutureDomainSlot("slot_10", 10, "المجال التشغيلي العاشر", "بانتظار اعتماد المتطلبات ومخطط البيانات")
    )
}
