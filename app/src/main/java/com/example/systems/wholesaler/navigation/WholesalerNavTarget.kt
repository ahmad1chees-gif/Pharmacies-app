package com.example.systems.wholesaler.navigation

import androidx.compose.runtime.saveable.Saver

/**
 * Typed entity identifiers for contextual navigation inside the Wholesaler system.
 * Completely independent from Pharmacy's WorkspaceEntityType.
 */
enum class WholesalerEntityType(val wireKey: String) {
    PRODUCT("wh_prod"),
    BATCH("wh_bat"),
    CUSTOMER("wh_cust"),
    ORDER("wh_ord"),
    INVOICE("wh_inv");

    companion object {
        fun fromWireKey(key: String?): WholesalerEntityType? =
            key?.let { raw -> entries.firstOrNull { it.wireKey == raw || it.name == raw } }
    }
}

data class WholesalerNavRequest(
    val requestId: Long,
    val module: WholesalerModule,
    val entityId: String? = null,
    val entityType: WholesalerEntityType? = null
)

val WholesalerNavRequestSaver: Saver<WholesalerNavRequest?, ArrayList<String>> = Saver(
    save = { req ->
        if (req == null) arrayListOf()
        else arrayListOf(
            req.requestId.toString(),
            req.module.id,
            req.entityId.orEmpty(),
            req.entityType?.wireKey.orEmpty()
        )
    },
    restore = { saved ->
        if (saved.size < 4) null
        else {
            val reqId = saved[0].toLongOrNull() ?: return@Saver null
            WholesalerNavRequest(
                requestId = reqId,
                module = WholesalerModule.fromId(saved[1]),
                entityId = saved[2].ifBlank { null },
                entityType = WholesalerEntityType.fromWireKey(saved[3].ifBlank { null })
            )
        }
    }
)
