package com.example.proyecto_esfocar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.proyecto_esfocar.model.Documento
import com.example.proyecto_esfocar.model.PreguntaCacheEntity
import com.example.proyecto_esfocar.model.RespuestaPendiente
import com.example.proyecto_esfocar.model.Usuario

@Database(
    entities = [
        Usuario::class,
        Documento::class,
        RespuestaPendiente::class,
        PreguntaCacheEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class EsfocarDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao
    abstract fun documentoDao(): DocumentoDao
    abstract fun respuestaPendienteDao(): RespuestaPendienteDao
    abstract fun preguntaCacheDao(): PreguntaCacheDao

    companion object {
        @Volatile
        private var INSTANCE: EsfocarDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `respuestas_pendientes` (
                        `idLocal` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `idIntento` INTEGER NOT NULL,
                        `idPregunta` INTEGER NOT NULL,
                        `idAlternativa` INTEGER NOT NULL,
                        `idUsuario` INTEGER NOT NULL,
                        `fechaRespuesta` INTEGER NOT NULL,
                        `estadoSincronizacion` TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `preguntas_cache` (
                        `keyComposite` TEXT PRIMARY KEY NOT NULL,
                        `idIntento` INTEGER NOT NULL,
                        `idPregunta` INTEGER NOT NULL,
                        `idUsuario` INTEGER NOT NULL,
                        `enunciado` TEXT NOT NULL,
                        `orden` INTEGER NOT NULL,
                        `respondida` INTEGER NOT NULL,
                        `idAlternativaSeleccionada` INTEGER,
                        `idAlternativaCorrecta` INTEGER,
                        `esCorrecta` INTEGER,
                        `retroalimentacion` TEXT,
                        `jsonAlternativas` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): EsfocarDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EsfocarDatabase::class.java,
                    "esfocar_database"
                )
                .addMigrations(MIGRATION_3_4)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
