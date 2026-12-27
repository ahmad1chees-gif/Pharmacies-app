package com.example.ui.navigation

import androidx.compose.runtime.saveable.Saver

/**
 * Typed entity identifiers for contextual cross-module navigation.
 * Keeps route intents safe at compile time while preserving existing wire keys.
 */
enum class WorkspaceEntityType(val wireKey: String) {
    MEDICINE("med"),
    BATCH("bat"),
    PURCHASE_ORDER("po"),
    SUPPLIER("sup"),
    GOODS_RECEIPT("grn"),
    INVOICE("inv"),
    SALE_RETURN("ret"),
    PRESCRIPTION("rx"),
    EXPENSE("exp"),
    SHIFT("shf"),
    OFFICE_NOTE("note");

    companion object {
        fun fromWireKey(key: String?): WorkspaceEntityType? =
            key?.let { raw -> entries.firstOrNull { it.wireKey == raw || it.name == raw } }
    }
}

/**
 * Lightweight, strictly UI-layer navigation intent carrying entity IDs and origin context
 * between modules, global search results, and alerts without duplicating or mutating
 * SimulationStore state.
 */
data class WorkspaceNavRequest(
    val requestId: Long,
    val module: WorkspaceModule,
    val entityId: String? = null,
    val entityType: WorkspaceEntityType? = null,
    val tabHint: String? = null,
    val sourceModule: WorkspaceModule? = null
)

/**
 * Saveable saver preserving an unconsumed [WorkspaceNavRequest] across configuration changes.
 * Stores a Bundle-safe [ArrayList] of strings (matching Compose `listSaver` serialization).
 */
val WorkspaceNavRequestSaver: Saver<WorkspaceNavRequest?, ArrayList<String>> = Saver(
    save = { req ->
        if (req == null) arrayListOf()
        else arrayListOf(
            req.requestId.toString(),
            req.module.id,
            req.entityId.orEmpty(),
            req.entityType?.wireKey.orEmpty(),
            req.tabHint.orEmpty(),
            req.sourceModule?.id.orEmpty()
        )
    },
    restore = { saved ->
        if (saved.size < 6) null
        else {
            val reqId = saved[0].toLongOrNull() ?: return@Saver null
            WorkspaceNavRequest(
                requestId = reqId,
                module = WorkspaceModule.fromId(saved[1]),
                entityId = saved[2].ifBlank { null },
                entityType = WorkspaceEntityType.fromWireKey(saved[3].ifBlank { null }),
                tabHint = saved[4].ifBlank { null },
                sourceModule = saved[5].ifBlank { null }?.let { WorkspaceModule.fromId(it) }
            )
        }
    }
)
