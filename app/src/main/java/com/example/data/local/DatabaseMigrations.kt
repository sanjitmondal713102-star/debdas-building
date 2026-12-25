package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Centralized Room database migrations registry.
 * Add explicit non-destructive Migration(oldVersion, newVersion) definitions here
 * whenever schema changes occur so existing production worker data is never wiped.
 */
object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_attendance_status ON attendance(status)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_workers_job_type ON workers(job_type)"
            )
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2
    )
}
