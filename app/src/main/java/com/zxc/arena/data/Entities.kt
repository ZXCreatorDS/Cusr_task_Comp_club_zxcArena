package com.zxc.arena.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "zones")
data class ZoneEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "description") val description: String? = null,
    @ColumnInfo(name = "sort_order", defaultValue = "0") val sortOrder: Int = 0
)

@Entity(
    tableName = "tariffs",
    foreignKeys = [
        ForeignKey(
            entity = ZoneEntity::class,
            parentColumns = ["id"],
            childColumns = ["zone_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("zone_id")]
)
data class TariffEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "zone_id") val zoneId: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "day_price") val dayPrice: Double,
    @ColumnInfo(name = "night_price") val nightPrice: Double,
    @ColumnInfo(name = "min_minutes", defaultValue = "30") val minMinutes: Int = 30,
    @ColumnInfo(name = "valid_from", defaultValue = "CURRENT_DATE") val validFrom: String,
    @ColumnInfo(name = "is_active", defaultValue = "1") val isActive: Int = 1
)

@Entity(
    tableName = "computers",
    foreignKeys = [
        ForeignKey(
            entity = ZoneEntity::class,
            parentColumns = ["id"],
            childColumns = ["zone_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["code"], unique = true), Index("zone_id")]
)
data class ComputerEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "zone_id") val zoneId: Long,
    @ColumnInfo(name = "code") val code: String,
    @ColumnInfo(name = "cpu") val cpu: String? = null,
    @ColumnInfo(name = "gpu") val gpu: String? = null,
    @ColumnInfo(name = "monitor") val monitor: String? = null,
    @ColumnInfo(name = "status", defaultValue = "'free'") val status: String = "free",
    @ColumnInfo(name = "is_active", defaultValue = "1") val isActive: Int = 1
)

@Entity(
    tableName = "clients",
    indices = [Index(value = ["phone"], unique = true)]
)
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "phone") val phone: String,
    @ColumnInfo(name = "email") val email: String? = null,
    @ColumnInfo(name = "balance", defaultValue = "0") val balance: Double = 0.0,
    @ColumnInfo(name = "discount", defaultValue = "0") val discount: Int = 0,
    @ColumnInfo(name = "registered_at", defaultValue = "CURRENT_TIMESTAMP")
    val registeredAt: String,
    @ColumnInfo(name = "status", defaultValue = "'active'") val status: String = "active",
    @ColumnInfo(name = "note") val note: String? = null
)

@Entity(
    tableName = "employees",
    indices = [Index(value = ["login"], unique = true)]
)
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "phone") val phone: String? = null,
    @ColumnInfo(name = "role") val role: String,
    @ColumnInfo(name = "login") val login: String,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    @ColumnInfo(name = "hired_at") val hiredAt: String,
    @ColumnInfo(name = "is_active", defaultValue = "1") val isActive: Int = 1
)

@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["client_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ComputerEntity::class,
            parentColumns = ["id"],
            childColumns = ["computer_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employee_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TariffEntity::class,
            parentColumns = ["id"],
            childColumns = ["tariff_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["computer_id", "status"]),
        Index(value = ["client_id", "started_at"]),
        Index("employee_id"),
        Index("tariff_id")
    ]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "client_id") val clientId: Long,
    @ColumnInfo(name = "computer_id") val computerId: Long,
    @ColumnInfo(name = "employee_id") val employeeId: Long,
    @ColumnInfo(name = "tariff_id") val tariffId: Long,
    @ColumnInfo(name = "started_at", defaultValue = "CURRENT_TIMESTAMP")
    val startedAt: String,
    @ColumnInfo(name = "ended_at") val endedAt: String? = null,
    @ColumnInfo(name = "planned_minutes") val plannedMinutes: Int? = null,
    @ColumnInfo(name = "cost", defaultValue = "0") val cost: Double = 0.0,
    @ColumnInfo(name = "status", defaultValue = "'active'") val status: String = "active",
    @ColumnInfo(name = "created_at", defaultValue = "CURRENT_TIMESTAMP")
    val createdAt: String
)

@Entity(
    tableName = "services",
    indices = [Index(value = ["name"], unique = true)]
)
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "price") val price: Double,
    @ColumnInfo(name = "stock", defaultValue = "0") val stock: Int = 0,
    @ColumnInfo(name = "is_active", defaultValue = "1") val isActive: Int = 1
)

@Entity(
    tableName = "service_orders",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["service_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("session_id"), Index("service_id")]
)
data class ServiceOrderEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "service_id") val serviceId: Long,
    @ColumnInfo(name = "qty") val qty: Int,
    @ColumnInfo(name = "price") val price: Double,
    @ColumnInfo(name = "ordered_at", defaultValue = "CURRENT_TIMESTAMP")
    val orderedAt: String
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["client_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = EmployeeEntity::class,
            parentColumns = ["id"],
            childColumns = ["employee_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["client_id", "created_at"]), Index("employee_id")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "client_id") val clientId: Long,
    @ColumnInfo(name = "employee_id") val employeeId: Long,
    @ColumnInfo(name = "amount") val amount: Double,
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "comment") val comment: String? = null,
    @ColumnInfo(name = "created_at", defaultValue = "CURRENT_TIMESTAMP")
    val createdAt: String
)

@Entity(
    tableName = "reservations",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["client_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ComputerEntity::class,
            parentColumns = ["id"],
            childColumns = ["computer_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["computer_id", "start_time"]), Index("client_id")]
)
data class ReservationEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "client_id") val clientId: Long,
    @ColumnInfo(name = "computer_id") val computerId: Long,
    @ColumnInfo(name = "start_time") val startTime: String,
    @ColumnInfo(name = "end_time") val endTime: String,
    @ColumnInfo(name = "status", defaultValue = "'active'") val status: String = "active",
    @ColumnInfo(name = "created_at", defaultValue = "CURRENT_TIMESTAMP")
    val createdAt: String
)
