package com.warmhouse.device.routes

import com.warmhouse.device.models.CommandResponse
import com.warmhouse.device.models.CreateDeviceRequest
import com.warmhouse.device.models.DeviceCommandRequest
import com.warmhouse.device.models.UpdateDeviceRequest
import com.warmhouse.device.repository.DeviceRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing

fun Application.configureDeviceRoutes(repository: DeviceRepository) {
    routing {
        route("api/v1/devices") {
            get {
                call.respond(repository.findAll())
            }

            get("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid device id"))

                val device = repository.findById(id)
                    ?: return@get call.respond(HttpStatusCode.NotFound, mapOf("error" to "Device not found"))

                call.respond(device)
            }

            post {
                val request = call.receive<CreateDeviceRequest>()
                try {
                    val device = repository.create(
                        name = request.name,
                        typeId = request.typeId,
                        houseId = request.houseId,
                        serialNumber = request.serialNumber,
                        location = request.location,
                    )
                    call.respond(HttpStatusCode.Created, device)
                } catch (e: Exception) {
                    if (e.message?.contains("unique") == true || e.message?.contains("duplicate") == true) {
                        call.respond(HttpStatusCode.Conflict, mapOf("error" to "Device with this serial number already exists"))
                    } else {
                        throw e
                    }
                }
            }

            put("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@put call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid device id"))

                val request = call.receive<UpdateDeviceRequest>()
                val device = repository.update(id, request.name, request.location, request.status)
                    ?: return@put call.respond(HttpStatusCode.NotFound, mapOf("error" to "Device not found"))

                call.respond(device)
            }

            patch("/{id}/command") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@patch call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid device id"))

                val request = call.receive<DeviceCommandRequest>()

                if (!repository.exists(id)) {
                    return@patch call.respond(HttpStatusCode.NotFound, mapOf("error" to "Device not found"))
                }

                call.respond(
                    CommandResponse(
                        success = true,
                        message = "Command '${request.command}' sent to device $id",
                    )
                )
            }
        }
    }
}
