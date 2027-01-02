package com.example.ui.shellv2

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest

/**
 * Navigation coordinator for PharmacyShellV2 supporting the 4 approved tracks,
 * loop-free contextual return stacks, and entity deep links across existing modules.
 */
@Stable
class WorkspaceRouter(
    initialDestination: PharmacyDestination = PharmacyDestination.DASHBOARD,
    initialBackStack: List<String> = emptyList(),
    initialRequestSeq: Long = 0L,
    initialPendingRequest: WorkspaceNavRequest? = null
) {
    var currentDestination by mutableStateOf(initialDestination)
        private set

    var backStack by mutableStateOf(initialBackStack)
        private set

    var requestSeq by mutableLongStateOf(initialRequestSeq)
        private set

    var pendingNavRequest by mutableStateOf(initialPendingRequest)
        private set

    val currentTrack: PharmacyTrack
        get() = currentDestination.track

    val canNavigateBack: Boolean
        get() = backStack.isNotEmpty() || currentDestination != PharmacyDestination.DASHBOARD

    fun navigateTo(destination: PharmacyDestination, clearPendingRequest: Boolean = true) {
        if (clearPendingRequest) {
            pendingNavRequest = null
        }
        if (destination != currentDestination) {
            val updated = if (backStack.lastOrNull() == currentDestination.key) {
                backStack
            } else {
                backStack + currentDestination.key
            }
            backStack = updated.takeLast(MAX_BACKSTACK_DEPTH)
            currentDestination = destination
        }
    }

    fun navigateToModule(module: WorkspaceModule) {
        navigateTo(PharmacyDestination.fromModule(module), clearPendingRequest = true)
    }

    fun navigateToTrack(track: PharmacyTrack) {
        if (currentTrack != track) {
            navigateTo(track.primaryDestination, clearPendingRequest = true)
        }
    }

    fun navigateWithEntity(
        target: PharmacyDestination,
        entityId: String?,
        entityType: WorkspaceEntityType?,
        tabHint: String? = null,
        source: PharmacyDestination? = currentDestination
    ) {
        if (!entityId.isNullOrBlank()) {
            val nextId = requestSeq + 1L
            requestSeq = nextId
            pendingNavRequest = WorkspaceNavRequest(
                requestId = nextId,
                module = target.module,
                entityId = entityId,
                entityType = entityType,
                tabHint = tabHint,
                sourceModule = source?.module?.takeIf { it != target.module }
            )
            navigateTo(target, clearPendingRequest = false)
        } else {
            navigateTo(target, clearPendingRequest = true)
        }
    }

    fun navigateWithOrigin(
        target: PharmacyDestination,
        source: PharmacyDestination,
        tabHint: String? = null
    ) {
        val nextId = requestSeq + 1L
        requestSeq = nextId
        pendingNavRequest = WorkspaceNavRequest(
            requestId = nextId,
            module = target.module,
            entityId = null,
            entityType = null,
            tabHint = tabHint,
            sourceModule = source.module.takeIf { it != target.module }
        )
        navigateTo(target, clearPendingRequest = false)
    }

    fun returnToSource(sourceModule: WorkspaceModule) {
        pendingNavRequest = null
        val target = PharmacyDestination.fromModule(sourceModule)
        val existingIdx = backStack.lastIndexOf(target.key)
        if (existingIdx >= 0) {
            backStack = backStack.take(existingIdx)
            currentDestination = target
        } else if (target != currentDestination) {
            currentDestination = target
        }
    }

    fun consumeNavRequest(consumedId: Long) {
        if (pendingNavRequest?.requestId == consumedId) {
            pendingNavRequest = null
        }
    }

    fun navigateBack(): Boolean {
        return when {
            backStack.isNotEmpty() -> {
                pendingNavRequest = null
                currentDestination = PharmacyDestination.fromKey(backStack.last())
                backStack = backStack.dropLast(1)
                true
            }
            currentDestination != PharmacyDestination.DASHBOARD -> {
                pendingNavRequest = null
                currentDestination = PharmacyDestination.DASHBOARD
                true
            }
            else -> false
        }
    }

    fun activeRequestFor(destination: PharmacyDestination): WorkspaceNavRequest? =
        pendingNavRequest?.takeIf { it.module == destination.module }

    companion object {
        const val MAX_BACKSTACK_DEPTH = 16
    }
}
