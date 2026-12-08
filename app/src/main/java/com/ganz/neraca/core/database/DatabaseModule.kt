package com.ganz.neraca.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ganz.neraca.data.local.dao.AccountDao
import com.ganz.neraca.data.local.dao.AccountingPeriodDao
import com.ganz.neraca.data.local.dao.AppSettingsDao
import com.ganz.neraca.data.local.dao.CategoryDao
import com.ganz.neraca.data.local.dao.JournalDao
import com.ganz.neraca.data.local.dao.TransactionDao
import com.ganz.neraca.data.local.database.NeracaDatabase
import com.ganz.neraca.data.local.database.NeracaSeedData
import com.ganz.neraca.data.local.datastore.SettingsDataStore
import com.ganz.neraca.data.repository.AccountRepositoryImpl
import com.ganz.neraca.data.repository.AccountingPeriodRepositoryImpl
import com.ganz.neraca.data.repository.AppVersionRepositoryImpl
import com.ganz.neraca.data.repository.BackupRepositoryImpl
import com.ganz.neraca.data.repository.CategoryRepositoryImpl
import com.ganz.neraca.data.repository.JournalRepositoryImpl
import com.ganz.neraca.data.repository.SettingsRepositoryImpl
import com.ganz.neraca.data.repository.TransactionRepositoryImpl
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
import com.ganz.neraca.domain.repository.AppVersionRepository
import com.ganz.neraca.domain.repository.BackupRepository
import com.ganz.neraca.domain.repository.CategoryRepository
import com.ganz.neraca.domain.repository.JournalRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import com.ganz.neraca.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class DatabaseInitializer @Inject constructor(
    private val databaseProvider: Provider<NeracaDatabase>,
    private val settingsDataStore: SettingsDataStore
) {
    suspend fun ensureInitialized() {
        val db = databaseProvider.get()
        val accountDao = db.accountDao()
        val periodDao = db.accountingPeriodDao()
        val categoryDao = db.categoryDao()
        val settingsDao = db.appSettingsDao()

        if (accountDao.getAll().isEmpty()) {
            accountDao.upsertAll(NeracaSeedData.defaultAccounts())
        }
        if (categoryDao.getAll().isEmpty()) {
            categoryDao.upsertAll(NeracaSeedData.defaultCategories())
        }
        val periods = periodDao.getAll()
        val defaultPeriod = if (periods.isEmpty()) {
            val created = NeracaSeedData.defaultPeriod()
            periodDao.upsert(created)
            created
        } else {
            periods.first()
        }

        val currentPrefs = settingsDataStore.getSettings()
        if (currentPrefs.activePeriodId == null) {
            settingsDataStore.updateActivePeriodId(defaultPeriod.id)
        }
        if (settingsDao.get() == null) {
            settingsDao.upsert(NeracaSeedData.defaultSettings(defaultPeriod.id))
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        initializerProvider: Provider<DatabaseInitializer>
    ): NeracaDatabase {
        return Room.databaseBuilder(
            context,
            NeracaDatabase::class.java,
            "neraca_accounting.db"
        )
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        initializerProvider.get().ensureInitialized()
                    }
                }
            })
            .build()
    }

    @Provides fun provideAccountDao(db: NeracaDatabase): AccountDao = db.accountDao()
    @Provides fun provideCategoryDao(db: NeracaDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideAccountingPeriodDao(db: NeracaDatabase): AccountingPeriodDao = db.accountingPeriodDao()
    @Provides fun provideTransactionDao(db: NeracaDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideJournalDao(db: NeracaDatabase): JournalDao = db.journalDao()
    @Provides fun provideAppSettingsDao(db: NeracaDatabase): AppSettingsDao = db.appSettingsDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository

    @Binds
    @Singleton
    abstract fun bindAccountingPeriodRepository(impl: AccountingPeriodRepositoryImpl): AccountingPeriodRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindJournalRepository(impl: JournalRepositoryImpl): JournalRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    @Singleton
    abstract fun bindAppVersionRepository(impl: AppVersionRepositoryImpl): AppVersionRepository
}
