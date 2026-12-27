package com.example.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.simulation.model.SimMedicineCategory
import com.example.simulation.model.SimPaymentMode
import com.example.simulation.model.SimPurchaseOrderStatus

/**
 * Single source of truth for the Phase 6 Emoji-First visual language across `com.example.ui`.
 *
 * Conflict-free semantic mapping:
 * - Prescriptions: 📋 | Invoices / Financial Docs: 🧾 | Draft / Memo: 📝 | Generic Doc: 📄
 * - Vitamins: 🌿 | Light Theme: ☀️ | Dark Theme: 🌙 | Auto Theme: 🌓
 * - Alerts / Bell: 🔔 | Warning: ⚠️ | Error / Cancel: ❌ | Success: ✅ | Info: ℹ️
 * - Goods Receipt (GRN): 📥 | Dispatch / Transfer: 📤 | Purchasing: 🚚
 *
 * Geometric navigation/control glyphs (Close, ArrowBack, ArrowForward, OpenInNew, Menu, Apps,
 * Check, Remove, and Add inside numeric quantity steppers) remain vector icons by design.
 */
object PharmaEmoji {

    object Size {
        val Nav: TextUnit = 18.sp
        val HeaderWide: TextUnit = 18.sp
        val HeaderCompact: TextUnit = 16.sp
        val Kpi: TextUnit = 16.sp
        val Button: TextUnit = 14.sp
        val Inline: TextUnit = 14.sp
        val Badge: TextUnit = 13.sp
        val Hero: TextUnit = 20.sp
        val Empty: TextUnit = 28.sp
    }

    // --- Core Modules & Work Centers ---
    const val MODULE_ADMIN = "🏥"
    const val MODULE_POS = "🛒"
    const val MODULE_MEDICINES = "💊"
    const val MODULE_INVENTORY = "📦"
    const val MODULE_PURCHASING = "🚚"
    const val MODULE_PRESCRIPTIONS = "📋"
    const val MODULE_FINANCE = "💰"
    const val MODULE_STAFF_SHIFTS = "👥"
    const val MODULE_DIGITAL_OFFICE = "🗂️"
    const val MODULE_ANALYTICS = "📊"

    // --- Medicine Categories & Attributes ---
    const val CAT_PAIN_RELIEF = "🩹"
    const val CAT_ANTIBIOTICS = "🧫"
    const val CAT_CHRONIC = "❤️"
    const val CAT_VITAMINS = "🌿"
    const val CAT_CARE = "🧴"
    const val MED_ALTERNATIVES = "🔁"
    const val MED_RX_PROTECTED = "🛡️"
    const val MED_UNIT_LAYERS = "📐"

    // --- Inventory, Batches & FEFO ---
    const val STOCK_NEAR_EXPIRY = "⏳"
    const val STOCK_LOCKED = "🔒"
    const val STOCK_UNLOCKED = "🔓"
    const val STOCK_BLOCKED = "⛔"

    // --- POS, Payments & Returns ---
    const val POS_QUICK_ADD = "🛍️"
    const val INVOICE_RECEIPT = "🧾"
    const val SALE_RETURN = "↩️"
    const val PAY_CASH = "💵"
    const val PAY_CARD = "💳"
    const val PAY_SPLIT = "➗"
    const val CUSTOMER = "👤"
    const val OFFER_DISCOUNT = "🏷️"

    // --- Purchasing & Suppliers ---
    const val PO_DRAFT = "📝"
    const val SUPPLIER_STORE = "🏬"
    const val LOCATION_PIN = "📍"
    const val GOODS_RECEIPT = "📥"
    const val DISPATCH_SEND = "📤"

    // --- Documents & Services ---
    const val DOC_GENERIC = "📄"
    const val DOC_LINK = "🔗"
    const val SERVICE_REVIEW = "💬"
    const val SERVICE_CONSULT = "🧑‍⚕️"

    // --- Actions ---
    const val ACTION_SEARCH = "🔍"
    const val ACTION_SAVE = "💾"
    const val ACTION_EDIT = "✏️"
    const val ACTION_DELETE = "🗑️"
    const val ACTION_ADD = "➕"
    const val ACTION_REFRESH = "🔄"
    const val ACTION_SORT = "↕️"
    const val ACTION_CLEAR_FILTER = "🧹"

    // --- Status, Feedback & Notifications ---
    const val ALERT_BELL = "🔔"
    const val STATUS_SUCCESS = "✅"
    const val STATUS_WARNING = "⚠️"
    const val STATUS_ERROR = "❌"
    const val STATUS_INFO = "ℹ️"
    const val EMPTY_INBOX = "📭"

    // --- Theme & Motion Settings ---
    const val THEME_SYSTEM = "🌓"
    const val THEME_LIGHT = "☀️"
    const val THEME_DARK = "🌙"
    const val MOTION_DEFAULT = "✨"
    const val MOTION_REDUCED = "⚡"

    fun forMedicineCategory(category: SimMedicineCategory): String = when (category) {
        SimMedicineCategory.PAIN_RELIEF -> CAT_PAIN_RELIEF
        SimMedicineCategory.ANTIBIOTICS -> CAT_ANTIBIOTICS
        SimMedicineCategory.CHRONIC -> CAT_CHRONIC
        SimMedicineCategory.VITAMINS -> CAT_VITAMINS
        SimMedicineCategory.CARE -> CAT_CARE
    }

    fun forPaymentMode(mode: SimPaymentMode): String = when (mode) {
        SimPaymentMode.CASH -> PAY_CASH
        SimPaymentMode.CARD -> PAY_CARD
        SimPaymentMode.SPLIT -> PAY_SPLIT
        SimPaymentMode.CREDIT -> MODULE_FINANCE
    }

    fun forPurchaseOrderStatus(status: SimPurchaseOrderStatus): String = when (status) {
        SimPurchaseOrderStatus.DRAFT -> PO_DRAFT
        SimPurchaseOrderStatus.ORDERED -> MODULE_POS
        SimPurchaseOrderStatus.PARTIALLY_RECEIVED -> STOCK_NEAR_EXPIRY
        SimPurchaseOrderStatus.RECEIVED -> GOODS_RECEIPT
        SimPurchaseOrderStatus.INVOICED -> INVOICE_RECEIPT
        SimPurchaseOrderStatus.CANCELLED -> STATUS_ERROR
    }
}

/**
 * Lightweight accessible renderer for emojis across the active Compose UI.
 * Clears semantics when [contentDescription] is null so TalkBack announces only meaningful labels.
 */
@Composable
fun PharmaEmojiGlyph(
    emoji: String,
    modifier: Modifier = Modifier,
    size: TextUnit = PharmaEmoji.Size.Inline,
    contentDescription: String? = null,
    alpha: Float = 1f
) {
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics { }
    }
    Text(
        text = emoji,
        fontSize = size,
        modifier = modifier
            .then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier)
            .then(semanticsModifier)
    )
}
