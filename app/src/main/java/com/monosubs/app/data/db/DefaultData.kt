package com.monosubs.app.data.db

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** Categorías que se crean con la base de datos. Las claves de ícono las resuelve `CategoryIcons`. */
object DefaultData {
    data class Seed(val name: String, val iconKey: String, val colorArgb: Long)

    val categories = listOf(
        Seed("Streaming", "tv", 0xFFE57373),
        Seed("Música", "music", 0xFFBA68C8),
        Seed("Software", "laptop", 0xFF64B5F6),
        Seed("Juegos", "games", 0xFF7986CB),
        Seed("Nube", "cloud", 0xFF4DB6AC),
        Seed("Salud y deporte", "fitness", 0xFF81C784),
        Seed("Noticias y lectura", "news", 0xFFA1887F),
        Seed("Servicios", "bolt", 0xFFFFB74D),
        Seed("Otras", "category", 0xFF90A4AE),
    )

    val seedCallback = object : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            categories.forEach { c ->
                db.execSQL(
                    "INSERT INTO categories (name, iconKey, colorArgb, archived) VALUES (?, ?, ?, 0)",
                    arrayOf<Any>(c.name, c.iconKey, c.colorArgb),
                )
            }
        }
    }
}
