package com.samant.airsend.domain.model

/**
 * Application settings
 */
data class Settings(
    val deviceName: String = "Android Device",
    val deviceAvatarUri: String? = null,
    val visibilityMode: VisibilityMode = VisibilityMode.EVERYONE,
    val autoAcceptFromContacts: Boolean = false,
    val preferredProtocol: ConnectionProtocol? = null, // null = Auto
    val saveLocation: String = "", // Default download location
    val notificationsEnabled: Boolean = true
)

enum class VisibilityMode {
    EVERYONE, // Discoverable by everyone
    CONTACTS_ONLY, // Only discoverable by contacts
    OFF // Not discoverable
}
