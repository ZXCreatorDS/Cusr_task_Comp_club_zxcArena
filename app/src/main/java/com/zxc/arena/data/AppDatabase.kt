package com.zxc.arena.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ZoneEntity::class,
        TariffEntity::class,
        ComputerEntity::class,
        ClientEntity::class,
        EmployeeEntity::class,
        SessionEntity::class,
        ServiceEntity::class,
        ServiceOrderEntity::class,
        PaymentEntity::class,
        ReservationEntity::class
    ],
    views = [
        ActiveSessionView::class,
        ComputerStatusView::class,
        DailyRevenueView::class,
        ClientStatsView::class,
        ServiceSalesView::class,
        ZoneLoadView::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun employeeDao(): EmployeeDao
    abstract fun computerDao(): ComputerDao
    abstract fun tariffDao(): TariffDao
    abstract fun sessionDao(): SessionDao
    abstract fun clientDao(): ClientDao
    abstract fun historyDao(): HistoryDao
    abstract fun serviceDao(): ServiceDao
    abstract fun paymentDao(): PaymentDao
    abstract fun reservationDao(): ReservationDao
    abstract fun reportDao(): ReportDao

    companion object {
        const val DB_NAME = "zxcarena.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }
        }

        private fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
                .allowMainThreadQueries()
                .addCallback(SeedCallback(context))
                .build()
        }

        fun reset(context: Context) {
            synchronized(this) {
                instance?.close()
                instance = null
                context.deleteDatabase(DB_NAME)
            }
        }
    }
}

/**
 * Триггеры и демонстрационные данные создаются после того,
 * как Room построит таблицы и представления.
 */
private class SeedCallback(private val context: Context) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        runScript(db, "db/triggers.sql")
        runScript(db, "db/seed.sql")
    }

    private fun runScript(db: SupportSQLiteDatabase, asset: String) {
        val script = context.assets.open(asset)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        for (statement in splitStatements(script)) {
            db.execSQL(statement)
        }
    }

    /**
     * Разбирает SQL-файл на инструкции. Тело триггера содержит
     * внутренние точки с запятой и завершается строкой END;.
     */
    private fun splitStatements(script: String): List<String> {
        val statements = mutableListOf<String>()
        val current = StringBuilder()
        var insideTrigger = false

        for (rawLine in script.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("--") || line.startsWith("PRAGMA")) continue

            current.append(line).append('\n')
            val upper = line.uppercase()

            if (upper.startsWith("CREATE TRIGGER")) {
                insideTrigger = true
            }

            if (insideTrigger) {
                if (upper == "END;") {
                    statements += current.toString().trim().removeSuffix(";").trim()
                    current.clear()
                    insideTrigger = false
                }
            } else if (line.endsWith(";")) {
                statements += current.toString().trim().removeSuffix(";").trim()
                current.clear()
            }
        }
        if (current.isNotBlank()) {
            statements += current.toString().trim()
        }
        return statements
    }
}
