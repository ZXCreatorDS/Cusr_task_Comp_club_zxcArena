package com.zxc.arena.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.zxc.arena.model.ClientRow
import com.zxc.arena.model.ComputerRow
import com.zxc.arena.model.DashboardStats
import com.zxc.arena.model.DayRevenue
import com.zxc.arena.model.Employee
import com.zxc.arena.model.HistoryRow
import com.zxc.arena.model.ReservationRow
import com.zxc.arena.model.ServiceRow
import com.zxc.arena.model.ServiceSale
import com.zxc.arena.model.SessionRow
import com.zxc.arena.model.ZoneLoad

@Dao
interface EmployeeDao {
    @Query(
        """SELECT id, full_name AS fullName, role
             FROM employees
            WHERE login = :login AND password_hash = :hash AND is_active = 1
            LIMIT 1"""
    )
    fun login(login: String, hash: String): Employee?
}

@Dao
interface ComputerDao {
    @Query(
        """SELECT c.id, c.code, z.name AS zone, c.status, c.gpu, c.monitor,
                  (SELECT cl.full_name
                     FROM sessions s JOIN clients cl ON cl.id = s.client_id
                    WHERE s.computer_id = c.id AND s.status = 'active'
                    LIMIT 1) AS clientName
             FROM computers c
                  JOIN zones z ON z.id = c.zone_id
            WHERE c.is_active = 1
            ORDER BY z.sort_order, c.code"""
    )
    fun computers(): List<ComputerRow>

    @Query("SELECT zone_id FROM computers WHERE id = :id")
    fun zoneId(id: Long): Long?
}

@Dao
interface TariffDao {
    @Query(
        """SELECT id FROM tariffs
            WHERE zone_id = :zoneId AND is_active = 1
            ORDER BY id LIMIT 1"""
    )
    fun firstForZone(zoneId: Long): Long?
}

@Dao
interface SessionDao {
    @Insert
    fun insert(session: SessionEntity): Long

    @Query("UPDATE sessions SET ended_at = :endedAt WHERE id = :id AND status = 'active'")
    fun close(id: Long, endedAt: String)

    @Query("SELECT cost FROM sessions WHERE id = :id")
    fun cost(id: Long): Double?

    @Query(
        """SELECT id, client_id AS clientId, client_name AS clientName,
                  computer_code AS computerCode, zone_name AS zone,
                  started_at AS startedAt, elapsed_minutes AS elapsedMinutes,
                  current_cost AS currentCost,
                  (SELECT planned_minutes FROM sessions s WHERE s.id = v.id) AS plannedMinutes
             FROM v_active_sessions v
            ORDER BY started_at"""
    )
    fun activeSessions(): List<SessionRow>

    @Query("SELECT current_cost AS currentCost FROM v_active_sessions WHERE id = :id")
    fun currentCost(id: Long): Double?
}

@Dao
interface ClientDao {
    @Query(
        """SELECT id, full_name AS fullName, phone, balance, discount, status
             FROM clients
            WHERE full_name LIKE :query OR phone LIKE :query
            ORDER BY full_name"""
    )
    fun search(query: String): List<ClientRow>

    @Query(
        """SELECT id, full_name AS fullName, phone, balance, discount, status
             FROM clients WHERE id = :id LIMIT 1"""
    )
    fun byId(id: Long): ClientRow?

    @Query(
        """SELECT id, full_name AS fullName, phone, balance, discount, status
             FROM clients ORDER BY full_name"""
    )
    fun all(): List<ClientRow>

    @Insert
    fun insert(client: ClientEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIgnore(client: ClientEntity): Long

    @Query("UPDATE clients SET status = :status WHERE id = :id")
    fun setStatus(id: Long, status: String)
}

@Dao
interface HistoryDao {
    @Query(
        """SELECT s.id, c.code AS computer,
                  s.started_at AS startedAt, s.ended_at AS endedAt,
                  CAST(COALESCE((julianday(s.ended_at) - julianday(s.started_at)) * 1440, 0) AS INTEGER)
                      AS minutes,
                  s.cost, s.status
             FROM sessions s
                  JOIN computers c ON c.id = s.computer_id
            WHERE s.client_id = :clientId
            ORDER BY s.started_at DESC
            LIMIT 50"""
    )
    fun forClient(clientId: Long): List<HistoryRow>
}

@Dao
interface ServiceDao {
    @Query(
        """SELECT id, name, category, price, stock
             FROM services WHERE is_active = 1
            ORDER BY category, name"""
    )
    fun all(): List<ServiceRow>

    @Query("SELECT * FROM services WHERE id = :id LIMIT 1")
    fun byId(id: Long): ServiceEntity?

    @Insert
    fun insertOrder(order: ServiceOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIgnore(service: ServiceEntity): Long
}

@Dao
interface PaymentDao {
    @Insert
    fun insert(payment: PaymentEntity): Long
}

@Dao
interface ReservationDao {
    @Insert
    fun insert(reservation: ReservationEntity): Long

    @Query(
        """SELECT r.id, cl.full_name AS clientName, c.code AS computer,
                  r.start_time AS startTime, r.end_time AS endTime, r.status
             FROM reservations r
                  JOIN clients cl ON cl.id = r.client_id
                  JOIN computers c ON c.id = r.computer_id
            ORDER BY r.start_time"""
    )
    fun all(): List<ReservationRow>
}

@Dao
interface ReportDao {
    @Query("SELECT day, revenue FROM v_daily_revenue ORDER BY day DESC LIMIT 14")
    fun revenueByDay(): List<DayRevenue>

    @Query(
        """SELECT name, computers_total AS total, busy, free, reserved, maintenance
             FROM v_zone_load ORDER BY id"""
    )
    fun zoneLoad(): List<ZoneLoad>

    @Query(
        """SELECT name, sold_qty AS soldQty, revenue
             FROM v_service_sales ORDER BY revenue DESC LIMIT 6"""
    )
    fun topServices(): List<ServiceSale>

    @Query(
        """SELECT (SELECT COUNT(*) FROM sessions WHERE status = 'active') AS activeSessions,
                  (SELECT COUNT(*) FROM computers WHERE status = 'free' AND is_active = 1) AS freeComputers,
                  (SELECT COUNT(*) FROM computers WHERE is_active = 1) AS totalComputers,
                  (SELECT COALESCE(SUM(cost), 0) FROM sessions WHERE status = 'closed')
                    + (SELECT COALESCE(SUM(price * qty), 0) FROM service_orders) AS totalRevenue,
                  (SELECT COUNT(*) FROM clients) AS clientsCount"""
    )
    fun dashboard(): DashboardStats
}
