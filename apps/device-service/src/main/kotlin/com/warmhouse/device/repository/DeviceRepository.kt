package com.warmhouse.device.repository

import com.warmhouse.device.models.DeviceDTO
import javax.sql.DataSource

class DeviceRepository(private val dataSource: DataSource) {

    fun findAll(): List<DeviceDTO> {
        val devices = mutableListOf<DeviceDTO>()
        dataSource.connection.use { conn ->
            conn.prepareStatement(
                "SELECT id, name, type_id, house_id, serial_number, status, location, last_updated, created_at FROM devices ORDER BY id"
            ).use { stmt ->
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        devices.add(mapRow(rs))
                    }
                }
            }
        }
        return devices
    }

    fun findById(id: Int): DeviceDTO? {
        dataSource.connection.use { conn ->
            conn.prepareStatement(
                "SELECT id, name, type_id, house_id, serial_number, status, location, last_updated, created_at FROM devices WHERE id = ?"
            ).use { stmt ->
                stmt.setInt(1, id)
                stmt.executeQuery().use { rs ->
                    return if (rs.next()) mapRow(rs) else null
                }
            }
        }
    }

    fun create(name: String, typeId: Int, houseId: Int, serialNumber: String, location: String): DeviceDTO {
        dataSource.connection.use { conn ->
            conn.prepareStatement(
                """INSERT INTO devices (name, type_id, house_id, serial_number, location)
                   VALUES (?, ?, ?, ?, ?)
                   RETURNING id, name, type_id, house_id, serial_number, status, location, last_updated, created_at"""
            ).use { stmt ->
                stmt.setString(1, name)
                stmt.setInt(2, typeId)
                stmt.setInt(3, houseId)
                stmt.setString(4, serialNumber)
                stmt.setString(5, location)
                stmt.executeQuery().use { rs ->
                    rs.next()
                    return mapRow(rs)
                }
            }
        }
    }

    fun update(id: Int, name: String?, location: String?, status: String?): DeviceDTO? {
        val setClauses = mutableListOf<String>()
        val params = mutableListOf<Any>()

        name?.let { setClauses.add("name = ?"); params.add(it) }
        location?.let { setClauses.add("location = ?"); params.add(it) }
        status?.let { setClauses.add("status = ?"); params.add(it) }

        if (setClauses.isEmpty()) return findById(id)

        setClauses.add("last_updated = NOW()")
        params.add(id)

        val sql = "UPDATE devices SET ${setClauses.joinToString(", ")} WHERE id = ? " +
                "RETURNING id, name, type_id, house_id, serial_number, status, location, last_updated, created_at"

        dataSource.connection.use { conn ->
            conn.prepareStatement(sql).use { stmt ->
                params.forEachIndexed { index, param ->
                    when (param) {
                        is String -> stmt.setString(index + 1, param)
                        is Int -> stmt.setInt(index + 1, param)
                    }
                }
                stmt.executeQuery().use { rs ->
                    return if (rs.next()) mapRow(rs) else null
                }
            }
        }
    }

    fun exists(id: Int): Boolean {
        dataSource.connection.use { conn ->
            conn.prepareStatement("SELECT 1 FROM devices WHERE id = ?").use { stmt ->
                stmt.setInt(1, id)
                stmt.executeQuery().use { rs -> return rs.next() }
            }
        }
    }

    private fun mapRow(rs: java.sql.ResultSet): DeviceDTO {
        return DeviceDTO(
            id = rs.getInt("id"),
            name = rs.getString("name"),
            typeId = rs.getInt("type_id"),
            houseId = rs.getInt("house_id"),
            serialNumber = rs.getString("serial_number"),
            status = rs.getString("status"),
            location = rs.getString("location"),
            lastUpdated = rs.getTimestamp("last_updated").toString(),
            createdAt = rs.getTimestamp("created_at").toString(),
        )
    }
}
