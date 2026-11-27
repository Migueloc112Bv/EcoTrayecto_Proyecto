package com.android.proyecto.dblocal

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ViajeEntity::class,
        UsuarioEntity::class,
        UsuarioGamificacionEntity::class,
        RetoEntity::class,
        InsigniaEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class EcoTrayectoDatabase : RoomDatabase() {

    abstract fun viajeDao(): ViajeDao
    abstract fun usuarioDao(): UsuarioDao
    abstract fun gamificacionDao(): GamificacionDao

    companion object {
        @Volatile
        private var INSTANCE: EcoTrayectoDatabase? = null

        fun getDatabase(context: Context): EcoTrayectoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EcoTrayectoDatabase::class.java,
                    "ecotrayecto_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
