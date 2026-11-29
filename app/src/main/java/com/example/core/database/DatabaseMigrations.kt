package com.example.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit Room schema migrations registry.
 * Daily Hisab preserves local financial ledgers across schema upgrades without destructive fallbacks.
 */
object DatabaseMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Upgrade user_profiles with isGuestMode
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `user_profiles_new` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `email` TEXT, `language` TEXT NOT NULL, `isGuestMode` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `syncStatus` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "INSERT INTO `user_profiles_new` (`id`, `name`, `email`, `language`, `isGuestMode`, `createdAt`, `updatedAt`, `syncStatus`) " +
                    "SELECT `id`, `name`, `email`, `language`, 1, `createdAt`, `updatedAt`, `syncStatus` FROM `user_profiles`"
            )
            db.execSQL("DROP TABLE `user_profiles`")
            db.execSQL("ALTER TABLE `user_profiles_new` RENAME TO `user_profiles`")

            // 2. Upgrade app_settings with autoCloudBackupEnabled and lastBackupAt
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `app_settings_new` (`id` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `themeMode` TEXT NOT NULL, `pinEnabled` INTEGER NOT NULL, `languageCode` TEXT NOT NULL, `autoCloudBackupEnabled` INTEGER NOT NULL, `lastBackupAt` INTEGER, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "INSERT INTO `app_settings_new` (`id`, `currencyCode`, `themeMode`, `pinEnabled`, `languageCode`, `autoCloudBackupEnabled`, `lastBackupAt`, `updatedAt`) " +
                    "SELECT `id`, `currencyCode`, `themeMode`, `pinEnabled`, `languageCode`, 0, NULL, `updatedAt` FROM `app_settings`"
            )
            db.execSQL("DROP TABLE `app_settings`")
            db.execSQL("ALTER TABLE `app_settings_new` RENAME TO `app_settings`")

            // 3. Upgrade accounts with version and isArchived index
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `accounts_new` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `accountType` TEXT NOT NULL, `subtype` TEXT NOT NULL, `currencyCode` TEXT NOT NULL, `openingBalanceMinor` INTEGER NOT NULL, `isSystemAccount` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `version` INTEGER NOT NULL, `syncStatus` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "INSERT INTO `accounts_new` (`id`, `name`, `accountType`, `subtype`, `currencyCode`, `openingBalanceMinor`, `isSystemAccount`, `isArchived`, `createdAt`, `updatedAt`, `version`, `syncStatus`) " +
                    "SELECT `id`, `name`, `accountType`, `subtype`, `currencyCode`, `openingBalanceMinor`, `isSystemAccount`, `isArchived`, `createdAt`, `updatedAt`, 1, `syncStatus` FROM `accounts`"
            )
            db.execSQL("DROP TABLE `accounts`")
            db.execSQL("ALTER TABLE `accounts_new` RENAME TO `accounts`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_currencyCode` ON `accounts` (`currencyCode`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_accountType` ON `accounts` (`accountType`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_isSystemAccount` ON `accounts` (`isSystemAccount`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_isArchived` ON `accounts` (`isArchived`)")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
}
