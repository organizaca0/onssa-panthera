package org.onssa.model

// Removed Contact definition as it is now in Contact.kt

data class ConnectedDevice(
    val id: String,
    val name: String,
    val status: String,
    val macAddress: String
)

// Mock data has been removed.
