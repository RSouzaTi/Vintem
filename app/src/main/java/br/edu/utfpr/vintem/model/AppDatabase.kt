package br.edu.utfpr.vintem.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Lancamento::class,
        ContaBancaria::class,
        CartaoCredito::class,
        Objetivo::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lancamentoDao(): LancamentoDao
    abstract fun contaBancariaDao(): ContaBancariaDao
    abstract fun cartaoCreditoDao(): CartaoCreditoDao
    abstract fun objetivoDao(): ObjetivoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN pago INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN contaId INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `contas_bancarias` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nome` TEXT NOT NULL,
                        `instituicao` TEXT NOT NULL,
                        `saldoInicial` REAL NOT NULL,
                        `tipo` TEXT NOT NULL,
                        `conectada` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cartoes_credito` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nome` TEXT NOT NULL,
                        `bandeira` TEXT NOT NULL,
                        `limite` REAL NOT NULL,
                        `faturaAtual` REAL NOT NULL,
                        `diaFechamento` INTEGER NOT NULL,
                        `diaVencimento` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `objetivos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `titulo` TEXT NOT NULL,
                        `valorAlvo` REAL NOT NULL,
                        `valorAtual` REAL NOT NULL,
                        `prazo` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vintem_database"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationFrom(1)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
