package com.warmhouse.device.models

import kotlinx.serialization.Serializable

@Serializable
data class DeviceDTO(
    val id: Int,
    val name: String,
    val typeId: Int,
    val houseId: Int,
    val serialNumber: String,
    val status: String,
    val location: String,
    val lastUpdated: String,
    val createdAt: String,
)

@Serializable
data class CreateDeviceRequest(
    val name: String,
    val typeId: Int,
    val houseId: Int,
    val serialNumber: String,
    val location: String,
)

@Serializable
data class UpdateDeviceRequest(
    val name: String? = null,
    val location: String? = null,
    val status: String? = null,
)

@Serializable
data class DeviceCommandRequest(
    val command: String,
    val parameters: Map<String, String> = emptyMap(),
)

@Serializable
data class CommandResponse(
    val success: Boolean,
    val message: String,
)
