package com.monosubs.app.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v1 -> v2: impuestos sobre las suscripciones en USD. Las suscripciones y cobros que ya existían
 * quedan sin impuestos (DEFAULT 0), así ningún total cambia solo.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `taxes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `basisPoints` INTEGER NOT NULL)")
        db.execSQL("ALTER TABLE `subscriptions` ADD COLUMN `includeTaxes` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `charges` ADD COLUMN `taxCents` INTEGER NOT NULL DEFAULT 0")
    }
}
