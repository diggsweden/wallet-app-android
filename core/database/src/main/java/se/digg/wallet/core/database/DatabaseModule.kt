// SPDX-FileCopyrightText: 2026 Digg - Agency for digital government
//
// SPDX-License-Identifier: EUPL-1.2

package se.digg.wallet.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabaseResetMarker(@ApplicationContext context: Context): DatabaseResetMarker =
        DatabaseResetMarker { File(context.noBackupFilesDir, "app-db.reset") }

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        resetMarker: DatabaseResetMarker,
    ): AppDatabase = Room
        .databaseBuilder(
            context,
            AppDatabase::class.java,
            "app-db",
        ).openHelperFactory(
            EncryptedOpenHelperFactory(keyFileName = "app-db.key", resetMarker = resetMarker),
        ).addMigrations(AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_6_7)
        .build()

    @Provides
    fun provideUser(database: AppDatabase): UserDao = database.userDao()
}
