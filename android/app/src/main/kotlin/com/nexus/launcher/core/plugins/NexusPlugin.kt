package com.nexus.launcher.core.plugins

import androidx.compose.runtime.Immutable

enum class NexusPluginState(val label: String) {
    REGISTERED("Registered"),
    ACTIVE("Active"),
    DISABLED("Disabled"),
    FAILED("Error")
}

@Immutable
data class NexusPluginMetadata(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val requiresPermissionHint: String? = null,
    val trustedBuiltIn: Boolean = true
)

@Immutable
data class NexusPluginConfig(
    val enabled: Boolean = true,
    val options: Map<String, String> = emptyMap()
)

@Immutable
data class NexusPluginSnapshot(
    val metadata: NexusPluginMetadata,
    val state: NexusPluginState,
    val errorMessage: String? = null
)

/**
 * Contract for trusted built-in NEXUS extension modules.
 * Security rule: NEXUS never dynamically loads or executes arbitrary downloaded code.
 */
interface NexusPlugin {
    val metadata: NexusPluginMetadata
    fun validateConfig(config: NexusPluginConfig): Result<Unit> = Result.success(Unit)
    fun onInit(): Result<Unit> = Result.success(Unit)
    fun onStart(): Result<Unit> = Result.success(Unit)
    fun onStop() {}
}
