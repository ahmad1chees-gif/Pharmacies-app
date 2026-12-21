package com.example.data.showcase

import com.example.domain.model.AudienceItem
import com.example.domain.model.BenefitCategory
import com.example.domain.model.BenefitComparison
import com.example.domain.model.BenefitItem
import com.example.domain.model.DemoBarPoint
import com.example.domain.model.DemoKpiMetric
import com.example.domain.model.DemoShareSlice
import com.example.domain.model.RoadmapPhaseItem
import com.example.domain.model.ShowcaseAccentTone
import com.example.domain.model.ShowcaseSectionGroup
import com.example.domain.model.ShowcaseSectionItem

/**
 * Static local demo dataset for the Pharmaceutical Ecosystem Promotional Showcase.
 *
 * Notice:
 * - Zero network calls, zero live APIs, zero real pharmacy/patient records.
 * - All figures are internally consistent illustrative demo figures.
 */
object ShowcaseDemoDataSource {

    // Internally consistent weekly demo sales (in thousands IQD)
    // Sum = 1,250 + 1,480 + 1,320 + 1,640 + 1,590 + 1,820 + 1,100 = 10,200 (10.2M IQD)
    val weeklySalesDemoBars: List<DemoBarPoint> = listOf(
        DemoBarPoint(label = "السبت", valueThousandsIqd = 1250),
        DemoBarPoint(label = "الأحد", valueThousandsIqd = 1480),
        DemoBarPoint(label = "الاثنين", valueThousandsIqd = 1320),
        DemoBarPoint(label = "الثلاثاء", valueThousandsIqd = 1640),
        DemoBarPoint(label = "الأربعاء", valueThousandsIqd = 1590),
        DemoBarPoint(label = "الخميس", valueThousandsIqd = 1820, isPeak = true),
        DemoBarPoint(label = "الجمعة", valueThousandsIqd = 1100)
    )

    // Internally consistent payment mix summing to 100%
    val demoPaymentMix: List<DemoShareSlice> = listOf(
        DemoShareSlice(label = "نقداً", percentage = 62, accentTone = ShowcaseAccentTone.PRIMARY),
        DemoShareSlice(label = "بطاقة (توضيحية)", percentage = 28, accentTone = ShowcaseAccentTone.SECONDARY),
        DemoShareSlice(label = "ذمم عملاء", percentage = 10, accentTone = ShowcaseAccentTone.WARNING)
    )

    // Internally consistent inventory health summary summing to 1,420 items
    // 1,290 (91%) + 96 (7%) + 34 (2%) = 1,420 (100%)
    const val DEMO_TOTAL_PRODUCTS = 1420
    const val DEMO_HEALTHY_PRODUCTS = 1290
    const val DEMO_NEAR_EXPIRY_BATCHES = 96
    const val DEMO_QUARANTINED_BATCHES = 34

    val demoInventoryMix: List<DemoShareSlice> = listOf(
        DemoShareSlice(label = "متاح سليم", percentage = 91, accentTone = ShowcaseAccentTone.PRIMARY),
        DemoShareSlice(label = "قريب الانتهاء", percentage = 7, accentTone = ShowcaseAccentTone.WARNING),
        DemoShareSlice(label = "محجور/مراجعة", percentage = 2, accentTone = ShowcaseAccentTone.INFO)
    )

    val homeDemoKpis: List<DemoKpiMetric> = listOf(
        DemoKpiMetric(
            id = "kpi_products",
            label = "أصناف تجريبية",
            value = "1,420",
            supportingText = "متاح $DEMO_HEALTHY_PRODUCTS • قريب الانتهاء $DEMO_NEAR_EXPIRY_BATCHES",
            accentTone = ShowcaseAccentTone.PRIMARY
        ),
        DemoKpiMetric(
            id = "kpi_weekly_sales",
            label = "نشاط أسبوعي توضيحي",
            value = "10.2M د.ع",
            supportingText = "مجموع 7 أيام تجريبية",
            accentTone = ShowcaseAccentTone.SECONDARY
        ),
        DemoKpiMetric(
            id = "kpi_inventory_value",
            label = "قيمة مخزون افتراضية",
            value = "48.6M د.ع",
            supportingText = "تقدير توضيحي غير حقيقي",
            accentTone = ShowcaseAccentTone.INFO
        ),
        DemoKpiMetric(
            id = "kpi_expiry_alerts",
            label = "دفعات قريبة الانتهاء",
            value = "$DEMO_NEAR_EXPIRY_BATCHES",
            supportingText = "تنبيه استباقي توضيحي",
            accentTone = ShowcaseAccentTone.WARNING
        )
    )

    val sections: List<ShowcaseSectionItem> = listOf(
        ShowcaseSectionItem(
            id = "sec_01",
            number = 1,
            titleAr = "إدارة الصيدلية",
            shortTitleAr = "الإدارة",
            subtitleAr = "لوحة قيادة موحدة وصلاحيات وإعدادات تشغيل يومية",
            problemAr = "تشتّت الإعدادات والصلاحيات اليومية وغياب نظرة تنفيذية شاملة في شاشة واحدة.",
            benefitAr = "متابعة حالة الصيدلية والتنبيهات والمهام الأساسية بهدوء ووضوح منذ بداية اليوم.",
            plannedPhaseLabel = "تفاعلي • P2",
            group = ShowcaseSectionGroup.FINANCE_ADMIN,
            accentTone = ShowcaseAccentTone.PRIMARY,
            demoMetricLabel = "تنبيهات اليوم (تجريبي)",
            demoMetricValue = "4 مهام",
            highlightCapabilities = listOf(
                "لوحة تحكم تنفيذية تلخّص نبض الصيدلية",
                "إدارة أدوار المستخدمين ومستويات الوصول",
                "سجل تنبيهات إداري منظّم للأولويات",
                "إعدادات موحدة لهوية الصيدلية وطريقة العمل"
            ),
            relatedSectionIds = listOf("sec_07", "sec_08", "sec_10")
        ),
        ShowcaseSectionItem(
            id = "sec_02",
            number = 2,
            titleAr = "إدارة الأدوية والمنتجات",
            shortTitleAr = "الأدوية",
            subtitleAr = "بطاقة دواء ذكية، وحدات متعددة، وبدائل علمية منظمة",
            problemAr = "صعوبة البحث بين الأسماء التجارية والعلمية وتعدد الوحدات مثل العلبة والشريط والحبة.",
            benefitAr = "وصول أسرع للدواء المطلوب مع توضيح الوحدات والبدائل لتقليل الأخطاء اليومية.",
            plannedPhaseLabel = "تفاعلي • P2",
            group = ShowcaseSectionGroup.DAILY_OPERATIONS,
            accentTone = ShowcaseAccentTone.SECONDARY,
            demoMetricLabel = "أصناف الدليل (تجريبي)",
            demoMetricValue = "1,420 صنف",
            highlightCapabilities = listOf(
                "بطاقة شاملة للاسم التجاري والعلمي والتركيز والشركة",
                "دعم الوحدات المتعددة (علبة / شريط / حبة)",
                "عرض البدائل العلمية المرتبطة بالصنف",
                "تصفية وبحث سريع حسب التصنيف والباركود"
            ),
            relatedSectionIds = listOf("sec_03", "sec_04", "sec_06")
        ),
        ShowcaseSectionItem(
            id = "sec_03",
            number = 3,
            titleAr = "إدارة المخزون والدفعات",
            shortTitleAr = "المخزون والدفعات",
            subtitleAr = "تتبع الصلاحيات وأولوية الصرف FEFO وفصل الكميات المحجورة",
            problemAr = "هدر الأدوية بسبب انتهاء الصلاحية وتداخل الدفعات السليمة مع المحجورة أو المنتهية.",
            benefitAr = "رؤية مبكرة للدفعات القريبة الانتهاء وتقليل الخسائر بتوجيه الصرف نحو الأقرب انتهاءً.",
            plannedPhaseLabel = "تفاعلي • P2",
            group = ShowcaseSectionGroup.INVENTORY_SUPPLY,
            accentTone = ShowcaseAccentTone.WARNING,
            demoMetricLabel = "قريب الانتهاء (تجريبي)",
            demoMetricValue = "96 دفعة",
            highlightCapabilities = listOf(
                "تتبع دقيق لكل دفعة وتاريخ صلاحيتها",
                "ترتيب صرف استرشادي وفق الأقرب انتهاءً (FEFO)",
                "فصل الكميات المتاحة عن المحجورة والمنتهية",
                "تنبيهات مرئية واضحة قبل نفاد أو انتهاء الصنف"
            ),
            relatedSectionIds = listOf("sec_02", "sec_04", "sec_05", "sec_10"),
            isFeatured = true
        ),
        ShowcaseSectionItem(
            id = "sec_04",
            number = 4,
            titleAr = "المبيعات ونقطة البيع",
            shortTitleAr = "نقطة البيع",
            subtitleAr = "سلة بيع سريعة، فواتير واضحة، ومعاينة دفع مختلط ومرتجعات",
            problemAr = "بطء إتمام الفاتورة وأخطاء الحساب وصعوبة تتبع وسائل الدفع المختلطة والمرتجعات.",
            benefitAr = "تسريع خدمة المريض مع توثيق منظم لوسائل الدفع ومعاينة فاتورة واضحة ومفهومة.",
            plannedPhaseLabel = "تفاعلي • P2",
            group = ShowcaseSectionGroup.DAILY_OPERATIONS,
            accentTone = ShowcaseAccentTone.PRIMARY,
            demoMetricLabel = "متوسط اليوم (تجريبي)",
            demoMetricValue = "1.46M د.ع",
            highlightCapabilities = listOf(
                "واجهة بيع مريحة وسريعة للاستخدام اليومي",
                "دعم توضيحي للدفع النقدي والبطاقة والمختلط",
                "معاينة فاتورة منظمة وواضحة للعميل",
                "تصور لمسار المرتجع المنضبط والمرتبط بالفاتورة"
            ),
            relatedSectionIds = listOf("sec_02", "sec_03", "sec_06", "sec_07"),
            isFeatured = true
        ),
        ShowcaseSectionItem(
            id = "sec_05",
            number = 5,
            titleAr = "المشتريات والموردون",
            shortTitleAr = "المشتريات",
            subtitleAr = "مسار واضح من أمر الشراء حتى الاستلام ومطابقة البونص والمورد",
            problemAr = "ضياع تفاصيل العروض والبضائع المجانية (FOC) وصعوبة مطابقة المستلم مع الفاتورة.",
            benefitAr = "تنظيم التعامل مع الموردين وحفظ تفاصيل العروض ومراجعة الاستلام قبل الاعتماد.",
            plannedPhaseLabel = "تفاعلي • P2",
            group = ShowcaseSectionGroup.INVENTORY_SUPPLY,
            accentTone = ShowcaseAccentTone.SECONDARY,
            demoMetricLabel = "موردون نشطون (تجريبي)",
            demoMetricValue = "18 مورداً",
            highlightCapabilities = listOf(
                "خط سير واضح: أمر شراء ← استلام ← فاتورة",
                "متابعة عروض الموردين والبونص (FOC) بصورة منظمة",
                "ملف موحد لكل مورد وتفاصيل تعاملاته",
                "رؤية أوضح للمستحقات وجداول السداد"
            ),
            relatedSectionIds = listOf("sec_03", "sec_07", "sec_09")
        ),
        ShowcaseSectionItem(
            id = "sec_06",
            number = 6,
            titleAr = "الوصفات والخدمات الصيدلانية",
            shortTitleAr = "الوصفات",
            subtitleAr = "تنظيم الجرعات والتنبيهات الإرشادية والخدمات الاستشارية",
            problemAr = "نسيان تفاصيل الجرعات للمريض وضعف توثيق الخدمات الصيدلانية الإضافية.",
            benefitAr = "رفع جودة الرعاية الصيدلانية عبر بطاقات جرعات واضحة وتوثيق منظم للاستشارات.",
            plannedPhaseLabel = "Phase P3",
            group = ShowcaseSectionGroup.DAILY_OPERATIONS,
            accentTone = ShowcaseAccentTone.INFO,
            demoMetricLabel = "وصفات يومية (تجريبي)",
            demoMetricValue = "34 وصفة",
            highlightCapabilities = listOf(
                "بطاقة وصفة طبية منظمة وواضحة القراءة",
                "جدولة الجرعات (صباح / ظهر / مساء)",
                "تنبيهات إرشادية توضيحية لدعم سلامة المريض",
                "توثيق الخدمات الصيدلانية والاستشارية"
            ),
            relatedSectionIds = listOf("sec_02", "sec_04", "sec_09")
        ),
        ShowcaseSectionItem(
            id = "sec_07",
            number = 7,
            titleAr = "الإدارة المالية",
            shortTitleAr = "المالية",
            subtitleAr = "شفافية الإيرادات والتكاليف والصندوق والمستحقات وسجل التدقيق",
            problemAr = "غموض صافي الأرباح وصعوبة متابعة التدفق النقدي والمستحقات والذمم بدقة.",
            benefitAr = "متابعة أوضح للصحة المالية اليومية والشهرية والفصل بين البيع والتحصيل الفعلي.",
            plannedPhaseLabel = "Phase P3",
            group = ShowcaseSectionGroup.FINANCE_ADMIN,
            accentTone = ShowcaseAccentTone.PRIMARY,
            demoMetricLabel = "حركة الأسبوع (تجريبي)",
            demoMetricValue = "10.2M د.ع",
            highlightCapabilities = listOf(
                "ملخص الإيرادات مقابل التكلفة بصورة مرئية مبسّطة",
                "رؤية منظمة للصندوق والخزنة والتدفق النقدي",
                "تتبع واضح لذمم العملاء والموردين",
                "مبادئ تدقيق مالي وانضباط في الإغلاق الدوري"
            ),
            relatedSectionIds = listOf("sec_01", "sec_04", "sec_05", "sec_10")
        ),
        ShowcaseSectionItem(
            id = "sec_08",
            number = 8,
            titleAr = "الموظفون والورديات",
            shortTitleAr = "الورديات",
            subtitleAr = "انضباط المناوبات وتسليم الصندوق ومتابعة أدوار الفريق",
            problemAr = "فروقات الصندوق غير المفسرة وصعوبة تنظيم تسليم الورديات بين الصيادلة.",
            benefitAr = "توثيق أوضح لكل مناوبة ومسؤولية كل موظف لتسهيل المراجعة اليومية بهدوء.",
            plannedPhaseLabel = "Phase P3",
            group = ShowcaseSectionGroup.FINANCE_ADMIN,
            accentTone = ShowcaseAccentTone.SECONDARY,
            demoMetricLabel = "مناوبات اليوم (تجريبي)",
            demoMetricValue = "3 ورديات",
            highlightCapabilities = listOf(
                "جدول مناوبات واضح للصيادلة والموظفين",
                "مسار فتح وإغلاق وردية مع توثيق التسليم",
                "تصور لمفهوم الجرد الأعمى للصندوق",
                "تحديد صلاحيات واضحة لكل دور وظيفي"
            ),
            relatedSectionIds = listOf("sec_01", "sec_04", "sec_07")
        ),
        ShowcaseSectionItem(
            id = "sec_09",
            number = 9,
            titleAr = "المكتب الرقمي",
            shortTitleAr = "المكتب الرقمي",
            subtitleAr = "أرشفة النماذج والمراسلات الرسمية وقوالب المستندات الجاهزة",
            problemAr = "تكدّس الأوراق والنماذج والمحاضر وصعوبة الرجوع إليها عند الحاجة.",
            benefitAr = "بيئة رقمية مرتبة تحفظ القوالب والمستندات الرسمية والتذكيرات في مكان واحد.",
            plannedPhaseLabel = "Phase P3",
            group = ShowcaseSectionGroup.INTELLIGENCE_OFFICE,
            accentTone = ShowcaseAccentTone.INFO,
            demoMetricLabel = "قوالب جاهزة (تجريبي)",
            demoMetricValue = "12 قالباً",
            highlightCapabilities = listOf(
                "قوالب جاهزة لمحاضر التسليم والمراسلات الرسمية",
                "أرشفة رقمية منظمة لمستندات الموردين والعمل",
                "تذكيرات بالمهام والتقارير الدورية المطلوبة",
                "تقليل الاعتماد على الورق والملفات المبعثرة"
            ),
            relatedSectionIds = listOf("sec_01", "sec_05", "sec_06")
        ),
        ShowcaseSectionItem(
            id = "sec_10",
            number = 10,
            titleAr = "التحليلات وذكاء البيانات",
            shortTitleAr = "التحليلات",
            subtitleAr = "مؤشرات بصرية ورسوم توضح الأصناف النشطة ومخاطر الصلاحية",
            problemAr = "اتخاذ قرارات الشراء والتسعير بالتقدير الشخصي بدل قراءة اتجاهات واضحة.",
            benefitAr = "تحويل حركة الصيدلية اليومية إلى مؤشرات سهلة الفهم تدعم قرارات أذكى.",
            plannedPhaseLabel = "Phase P3",
            group = ShowcaseSectionGroup.INTELLIGENCE_OFFICE,
            accentTone = ShowcaseAccentTone.WARNING,
            demoMetricLabel = "تقارير ذكية (تجريبي)",
            demoMetricValue = "8 مؤشرات",
            highlightCapabilities = listOf(
                "رسوم بيانية توضيحية لاتجاهات المبيعات والنشاط",
                "رصد الأصناف السريعة والراكدة بصورة مرئية",
                "متابعة مخاطر انتهاء الصلاحية وتوزيع المخزون",
                "مقارنات دورية واضحة تدعم قرار الشراء"
            ),
            relatedSectionIds = listOf("sec_03", "sec_04", "sec_07")
        )
    )

    val benefitItems: List<BenefitItem> = listOf(
        BenefitItem(
            id = "ben_01",
            title = "تنظيم إدارة الصيدلية",
            description = "جمع التنبيهات والإعدادات والأدوار اليومية في مسار واضح يقلل الاعتماد على المتابعة الشفهية والورقية.",
            category = BenefitCategory.OPERATIONS,
            accentTone = ShowcaseAccentTone.PRIMARY,
            relatedSectionId = "sec_01"
        ),
        BenefitItem(
            id = "ben_02",
            title = "تسهيل متابعة الأدوية والمنتجات",
            description = "عرض موحد للأسماء التجارية والعلمية والوحدات والبدائل لتسريع الإجابة على احتياج المريض وتقليل الالتباس.",
            category = BenefitCategory.INVENTORY,
            accentTone = ShowcaseAccentTone.SECONDARY,
            relatedSectionId = "sec_02"
        ),
        BenefitItem(
            id = "ben_03",
            title = "تحسين رؤية المخزون والصلاحيات",
            description = "تمييز الدفعات القريبة الانتهاء والمحجورة عن المخزون المتاح، وترتيب الصرف حسب الأقرب انتهاءً.",
            category = BenefitCategory.INVENTORY,
            accentTone = ShowcaseAccentTone.WARNING,
            relatedSectionId = "sec_03"
        ),
        BenefitItem(
            id = "ben_04",
            title = "تنظيم عمليات البيع والمشتريات",
            description = "ربط مفهوم البيع والفاتورة والمرتجع بدورة الشراء والاستلام وعروض الموردين في تجربة عمل متجانسة.",
            category = BenefitCategory.OPERATIONS,
            accentTone = ShowcaseAccentTone.PRIMARY,
            relatedSectionId = "sec_04"
        ),
        BenefitItem(
            id = "ben_05",
            title = "متابعة الأداء المالي بوضوح",
            description = "عرض مبسط للتدفق النقدي والإيرادات والمستحقات مع الحفاظ على انضباط التدقيق والمراجعة الدورية.",
            category = BenefitCategory.FINANCE,
            accentTone = ShowcaseAccentTone.INFO,
            relatedSectionId = "sec_07"
        ),
        BenefitItem(
            id = "ben_06",
            title = "دعم اتخاذ القرارات بالتقارير",
            description = "مؤشرات بصرية مفهومة تلخّص الأصناف النشطة والراكدة وحالة المخزون دون تعقيد أو إغراق بالأرقام.",
            category = BenefitCategory.DECISIONS,
            accentTone = ShowcaseAccentTone.WARNING,
            relatedSectionId = "sec_10"
        )
    )

    val benefitComparisons: List<BenefitComparison> = listOf(
        BenefitComparison(
            id = "cmp_01",
            areaTitle = "متابعة الصلاحيات والدفعات",
            challengeText = "اكتشاف قرب انتهاء صلاحية الأدوية متأخراً أو اختلاط الدفعات على الرفوف.",
            solutionText = "تصنيف بصري مبكر للدفعات وتوجيه الصرف حسب الأقرب انتهاءً (FEFO).",
            category = BenefitCategory.INVENTORY
        ),
        BenefitComparison(
            id = "cmp_02",
            areaTitle = "إدارة البيع والفواتير",
            challengeText = "ازدحام وقت الذروة وبطء توثيق وسائل الدفع المختلطة أو المرتجعات.",
            solutionText = "واجهة سريعة وواضحة تفرز كل وسيلة دفع وتحفظ ربط المرتجع بالفاتورة الأصلية.",
            category = BenefitCategory.OPERATIONS
        ),
        BenefitComparison(
            id = "cmp_03",
            areaTitle = "الصورة المالية اليومية",
            challengeText = "صعوبة التفريق بين حركة البيع اليومية وما تم تحصيله أو ما يزال ذمماً.",
            solutionText = "ملخص مالي منظم يفصل الصندوق والمستحقات والتكلفة بصورة مفهومة للمالك.",
            category = BenefitCategory.FINANCE
        ),
        BenefitComparison(
            id = "cmp_04",
            areaTitle = "قرارات الشراء والطلب",
            challengeText = "الاعتماد على التقدير الشخصي عند تجديد المخزون أو مقارنة عروض الموردين.",
            solutionText = "تقارير ومؤشرات بصرية توضح سرعة دوران الأصناف والعروض الموثّقة.",
            category = BenefitCategory.DECISIONS
        )
    )

    val targetAudiences: List<AudienceItem> = listOf(
        AudienceItem(
            id = "aud_01",
            title = "أصحاب الصيدليات",
            description = "رؤية تنفيذية ومالية واضحة لمتابعة الصيدلية ودعم قرارات التشغيل والنمو."
        ),
        AudienceItem(
            id = "aud_02",
            title = "الصيادلة المناوبون",
            description = "بحث دوائي سريع، صرف واضح حسب الصلاحية، وتنظيم أسهل للوصفات والجرعات."
        ),
        AudienceItem(
            id = "aud_03",
            title = "مسؤولو المخزون والمشتريات",
            description = "متابعة الدفعات والعروض والبونص ومطابقة الاستلامات مع الموردين بانتظام."
        ),
        AudienceItem(
            id = "aud_04",
            title = "مديرو الحسابات والرقابة",
            description = "تصور محاسبي منظم يدعم متابعة الصندوق والذمم وسجلات المراجعة."
        )
    )

    val roadmapPhases: List<RoadmapPhaseItem> = listOf(
        RoadmapPhaseItem(
            id = "rm_p0",
            phaseCode = "P0",
            title = "المخطط وتجربة العرض",
            description = "اعتماد الرؤية وخريطة الشاشات والأقسام العشرة وتوثيق معايير التجربة.",
            isCompleted = true
        ),
        RoadmapPhaseItem(
            id = "rm_p1",
            phaseCode = "P1",
            title = "الأساس والتجربة الرئيسية",
            description = "الرئيسية الترويجية، مركز الاستكشاف، الفوائد، التعريف بالمشروع، والتنقل المتكيف.",
            isCurrent = true
        ),
        RoadmapPhaseItem(
            id = "rm_p2",
            phaseCode = "P2–P3",
            title = "صفحات الأقسام العشرة التفاعلية",
            description = "بناء نماذج واجهات تفصيلية وسيناريوهات عرض مبسّطة لكل قسم من الأقسام العشرة."
        ),
        RoadmapPhaseItem(
            id = "rm_p4",
            phaseCode = "P4",
            title = "التلميع النهائي للعرض",
            description = "مراجعة الاتساق البصري والأداء والتحقق الشامل قبل التقديم لأصحاب الصيدليات."
        )
    )

    fun findSectionById(sectionId: String): ShowcaseSectionItem? =
        sections.firstOrNull { it.id == sectionId }

    fun groupLabelResId(group: ShowcaseSectionGroup): Int = when (group) {
        ShowcaseSectionGroup.ALL -> com.example.R.string.explorer_group_all
        ShowcaseSectionGroup.DAILY_OPERATIONS -> com.example.R.string.explorer_group_daily_ops
        ShowcaseSectionGroup.INVENTORY_SUPPLY -> com.example.R.string.explorer_group_inventory_supply
        ShowcaseSectionGroup.FINANCE_ADMIN -> com.example.R.string.explorer_group_finance_admin
        ShowcaseSectionGroup.INTELLIGENCE_OFFICE -> com.example.R.string.explorer_group_intelligence_office
    }

    fun benefitCategoryLabelResId(category: BenefitCategory): Int = when (category) {
        BenefitCategory.ALL -> com.example.R.string.benefits_filter_all
        BenefitCategory.OPERATIONS -> com.example.R.string.benefits_filter_operations
        BenefitCategory.INVENTORY -> com.example.R.string.benefits_filter_inventory
        BenefitCategory.FINANCE -> com.example.R.string.benefits_filter_finance
        BenefitCategory.DECISIONS -> com.example.R.string.benefits_filter_decisions
    }
}
