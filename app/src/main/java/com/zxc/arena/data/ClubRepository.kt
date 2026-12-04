package com.zxc.arena.data

import android.content.Context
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
import com.zxc.arena.util.sha256
import com.zxc.arena.util.sqlNow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Репозиторий предметной области. Работает с Room: сущности, DAO и представления.
 * Бизнес-проверки, расчёт стоимости и ограничения остаются на уровне SQLite-триггеров.
 */
class ClubRepository(private val context: Context) {

    private val database: AppDatabase get() = AppDatabase.get(context)

    // ---------------------------------------------------------
    // Авторизация
    // ---------------------------------------------------------
    fun login(login: String, password: String): Employee? {
        return database.employeeDao().login(login.trim(), sha256(password))
    }

    // ---------------------------------------------------------
    // Рабочие места и сеансы
    // ---------------------------------------------------------
    fun computers(): List<ComputerRow> = database.computerDao().computers()

    fun activeSessions(): List<SessionRow> = database.sessionDao().activeSessions()

    /**
     * Запуск сеанса. Тариф выбирается по зоне компьютера,
     * проверки выполняют триггеры базы.
     */
    fun startSession(clientId: Long, computerId: Long, employeeId: Long): Long {
        var sessionId = 0L
        database.runInTransaction {
            val zoneId = database.computerDao().zoneId(computerId)
                ?: throw IllegalStateException("Компьютер не найден")
            val tariffId = database.tariffDao().firstForZone(zoneId)
                ?: throw IllegalStateException("Для зоны не задан тариф")

            val now = sqlNow()
            sessionId = database.sessionDao().insert(
                SessionEntity(
                    clientId = clientId,
                    computerId = computerId,
                    employeeId = employeeId,
                    tariffId = tariffId,
                    startedAt = now,
                    createdAt = now,
                    status = "active"
                )
            )
        }
        return sessionId
    }

    /**
     * Завершение сеанса: время окончания фиксируется, триггеры
     * считают стоимость, списывают деньги и освобождают компьютер.
     */
    fun stopSession(sessionId: Long): Double {
        var cost = 0.0
        database.runInTransaction {
            database.sessionDao().close(sessionId, sqlNow())
            cost = database.sessionDao().cost(sessionId) ?: 0.0
        }
        return cost
    }

    fun currentSessionCost(sessionId: Long): Double {
        return database.sessionDao().currentCost(sessionId) ?: 0.0
    }

    // ---------------------------------------------------------
    // Клиенты
    // ---------------------------------------------------------
    fun clients(search: String = ""): List<ClientRow> {
        return database.clientDao().search("%${search.trim()}%")
    }

    fun client(id: Long): ClientRow? = database.clientDao().byId(id)

    fun clientHistory(clientId: Long): List<HistoryRow> {
        return database.historyDao().forClient(clientId)
    }

    fun addClient(fullName: String, phone: String, email: String, discount: Int): Long {
        return database.clientDao().insert(
            ClientEntity(
                fullName = fullName.trim(),
                phone = phone.trim(),
                email = email.trim().ifEmpty { null },
                discount = discount,
                registeredAt = sqlNow()
            )
        )
    }

    fun updateClientStatus(clientId: Long, status: String) {
        database.clientDao().setStatus(clientId, status)
    }

    /** Пополнение баланса: платёж и изменение баланса выполняет триггер. */
    fun topUp(clientId: Long, employeeId: Long, amount: Double) {
        database.paymentDao().insert(
            PaymentEntity(
                clientId = clientId,
                employeeId = employeeId,
                amount = amount,
                type = "top_up",
                comment = "Пополнение через мобильное приложение",
                createdAt = sqlNow()
            )
        )
    }

    // ---------------------------------------------------------
    // Услуги
    // ---------------------------------------------------------
    fun services(): List<ServiceRow> = database.serviceDao().all()

    /** Продажа услуги: остаток и баланс изменяются триггерами. */
    fun sellService(sessionId: Long, serviceId: Long): Double {
        val service = database.serviceDao().byId(serviceId)
            ?: throw IllegalStateException("Услуга не найдена")

        database.runInTransaction {
            database.serviceDao().insertOrder(
                ServiceOrderEntity(
                    sessionId = sessionId,
                    serviceId = serviceId,
                    qty = 1,
                    price = service.price,
                    orderedAt = sqlNow()
                )
            )
        }
        return service.price
    }

    // ---------------------------------------------------------
    // Бронирование
    // ---------------------------------------------------------
    fun reservations(): List<ReservationRow> = database.reservationDao().all()

    fun addReservation(clientId: Long, computerId: Long, start: String, end: String) {
        database.reservationDao().insert(
            ReservationEntity(
                clientId = clientId,
                computerId = computerId,
                startTime = start,
                endTime = end,
                createdAt = sqlNow()
            )
        )
    }

    // ---------------------------------------------------------
    // Отчёты
    // ---------------------------------------------------------
    fun revenueByDay(): List<DayRevenue> = database.reportDao().revenueByDay()

    fun zoneLoad(): List<ZoneLoad> = database.reportDao().zoneLoad()

    fun topServices(): List<ServiceSale> = database.reportDao().topServices()

    fun dashboard(): DashboardStats = database.reportDao().dashboard()

    // ---------------------------------------------------------
    // Экспорт и импорт данных (обмен с центральной БД)
    // ---------------------------------------------------------
    fun exportJson(): String {
        val root = JSONObject()
        root.put("exported_at", sqlNow())
        root.put("club", "zxcArena")

        val clientsArray = JSONArray()
        for (client in database.clientDao().all()) {
            clientsArray.put(
                JSONObject().apply {
                    put("full_name", client.fullName)
                    put("phone", client.phone)
                    put("balance", client.balance)
                    put("discount", client.discount)
                    put("status", client.status)
                }
            )
        }
        root.put("clients", clientsArray)

        val servicesArray = JSONArray()
        for (service in database.serviceDao().all()) {
            servicesArray.put(
                JSONObject().apply {
                    put("name", service.name)
                    put("category", service.category)
                    put("price", service.price)
                    put("stock", service.stock)
                }
            )
        }
        root.put("services", servicesArray)
        return root.toString(2)
    }

    /** Импорт клиентов и услуг: существующие записи не дублируются. */
    fun importJson(json: String): Int {
        val root = JSONObject(json)
        var imported = 0
        val now = sqlNow()

        database.runInTransaction {
            val clientsArray = root.optJSONArray("clients") ?: JSONArray()
            for (i in 0 until clientsArray.length()) {
                val item = clientsArray.getJSONObject(i)
                val id = database.clientDao().insertIgnore(
                    ClientEntity(
                        fullName = item.optString("full_name"),
                        phone = item.optString("phone"),
                        balance = item.optDouble("balance", 0.0),
                        discount = item.optInt("discount", 0),
                        status = item.optString("status", "active"),
                        registeredAt = now
                    )
                )
                if (id != -1L) imported++
            }

            val servicesArray = root.optJSONArray("services") ?: JSONArray()
            for (i in 0 until servicesArray.length()) {
                val item = servicesArray.getJSONObject(i)
                val id = database.serviceDao().insertIgnore(
                    ServiceEntity(
                        name = item.optString("name"),
                        category = item.optString("category", "other"),
                        price = item.optDouble("price", 0.0),
                        stock = item.optInt("stock", 0)
                    )
                )
                if (id != -1L) imported++
            }
        }
        return imported
    }

    fun resetDemoData() {
        AppDatabase.reset(context)
    }
}
