package com.zxc.arena.data

import androidx.room.ColumnInfo
import androidx.room.DatabaseView

@DatabaseView(
    viewName = "v_active_sessions",
    value = """
        SELECT s.id AS id,
               s.client_id AS client_id,
               cl.full_name AS client_name,
               cl.phone AS phone,
               s.computer_id AS computer_id,
               cmp.code AS computer_code,
               z.name AS zone_name,
               s.started_at AS started_at,
               CAST((julianday('now', 'localtime') - julianday(s.started_at)) * 1440 AS INTEGER)
                   AS elapsed_minutes,
               ROUND((julianday('now', 'localtime') - julianday(s.started_at)) * 24
                     * CASE WHEN CAST(strftime('%H', s.started_at) AS INTEGER) BETWEEN 8 AND 17
                            THEN t.day_price ELSE t.night_price END
                     * (1.0 - cl.discount / 100.0), 2)
                   AS current_cost
          FROM sessions s
               JOIN clients   cl  ON cl.id  = s.client_id
               JOIN computers cmp ON cmp.id = s.computer_id
               JOIN zones     z   ON z.id   = cmp.zone_id
               JOIN tariffs   t   ON t.id   = s.tariff_id
         WHERE s.status = 'active'
    """
)
data class ActiveSessionView(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "client_id") val clientId: Long,
    @ColumnInfo(name = "client_name") val clientName: String,
    @ColumnInfo(name = "phone") val phone: String,
    @ColumnInfo(name = "computer_id") val computerId: Long,
    @ColumnInfo(name = "computer_code") val computerCode: String,
    @ColumnInfo(name = "zone_name") val zoneName: String,
    @ColumnInfo(name = "started_at") val startedAt: String,
    @ColumnInfo(name = "elapsed_minutes") val elapsedMinutes: Int,
    @ColumnInfo(name = "current_cost") val currentCost: Double
)

@DatabaseView(
    viewName = "v_computers_status",
    value = """
        SELECT cmp.id AS id,
               cmp.code AS code,
               z.name AS zone_name,
               cmp.cpu AS cpu,
               cmp.gpu AS gpu,
               cmp.monitor AS monitor,
               cmp.status AS status,
               cmp.is_active AS is_active,
               (SELECT cl.full_name
                  FROM sessions s
                       JOIN clients cl ON cl.id = s.client_id
                 WHERE s.computer_id = cmp.id AND s.status = 'active'
                 LIMIT 1) AS current_client
          FROM computers cmp
               JOIN zones z ON z.id = cmp.zone_id
         ORDER BY z.sort_order, cmp.code
    """
)
data class ComputerStatusView(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "code") val code: String,
    @ColumnInfo(name = "zone_name") val zoneName: String,
    @ColumnInfo(name = "cpu") val cpu: String?,
    @ColumnInfo(name = "gpu") val gpu: String?,
    @ColumnInfo(name = "monitor") val monitor: String?,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "is_active") val isActive: Int,
    @ColumnInfo(name = "current_client") val currentClient: String?
)

@DatabaseView(
    viewName = "v_daily_revenue",
    value = """
        SELECT day, ROUND(SUM(amount), 2) AS revenue
          FROM (SELECT date(ended_at) AS day, cost AS amount
                  FROM sessions
                 WHERE status = 'closed'
                UNION ALL
                SELECT date(ordered_at) AS day, price * qty AS amount
                  FROM service_orders)
         GROUP BY day
         ORDER BY day
    """
)
data class DailyRevenueView(
    @ColumnInfo(name = "day") val day: String,
    @ColumnInfo(name = "revenue") val revenue: Double
)

@DatabaseView(
    viewName = "v_client_stats",
    value = """
        SELECT cl.id AS id,
               cl.full_name AS full_name,
               cl.phone AS phone,
               cl.balance AS balance,
               cl.discount AS discount,
               COUNT(s.id) AS visits,
               ROUND(COALESCE(SUM(s.cost), 0), 2) AS total_spent,
               ROUND(COALESCE(AVG((julianday(s.ended_at) - julianday(s.started_at)) * 1440), 0), 0)
                   AS avg_minutes
          FROM clients cl
               LEFT JOIN sessions s ON s.client_id = cl.id AND s.status = 'closed'
         GROUP BY cl.id
    """
)
data class ClientStatsView(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "full_name") val fullName: String,
    @ColumnInfo(name = "phone") val phone: String,
    @ColumnInfo(name = "balance") val balance: Double,
    @ColumnInfo(name = "discount") val discount: Int,
    @ColumnInfo(name = "visits") val visits: Int,
    @ColumnInfo(name = "total_spent") val totalSpent: Double,
    @ColumnInfo(name = "avg_minutes") val avgMinutes: Double
)

@DatabaseView(
    viewName = "v_service_sales",
    value = """
        SELECT sv.id AS id,
               sv.name AS name,
               sv.category AS category,
               sv.price AS price,
               sv.stock AS stock,
               COALESCE(SUM(o.qty), 0) AS sold_qty,
               ROUND(COALESCE(SUM(o.price * o.qty), 0), 2) AS revenue
          FROM services sv
               LEFT JOIN service_orders o ON o.service_id = sv.id
         GROUP BY sv.id
    """
)
data class ServiceSalesView(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "price") val price: Double,
    @ColumnInfo(name = "stock") val stock: Int,
    @ColumnInfo(name = "sold_qty") val soldQty: Int,
    @ColumnInfo(name = "revenue") val revenue: Double
)

@DatabaseView(
    viewName = "v_zone_load",
    value = """
        SELECT z.id AS id,
               z.name AS name,
               COUNT(cmp.id) AS computers_total,
               SUM(CASE WHEN cmp.status = 'busy'        THEN 1 ELSE 0 END) AS busy,
               SUM(CASE WHEN cmp.status = 'free'        THEN 1 ELSE 0 END) AS free,
               SUM(CASE WHEN cmp.status = 'reserved'    THEN 1 ELSE 0 END) AS reserved,
               SUM(CASE WHEN cmp.status = 'maintenance' THEN 1 ELSE 0 END) AS maintenance
          FROM zones z
               LEFT JOIN computers cmp ON cmp.zone_id = z.id
         GROUP BY z.id
    """
)
data class ZoneLoadView(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "computers_total") val computersTotal: Int,
    @ColumnInfo(name = "busy") val busy: Int,
    @ColumnInfo(name = "free") val free: Int,
    @ColumnInfo(name = "reserved") val reserved: Int,
    @ColumnInfo(name = "maintenance") val maintenance: Int
)
