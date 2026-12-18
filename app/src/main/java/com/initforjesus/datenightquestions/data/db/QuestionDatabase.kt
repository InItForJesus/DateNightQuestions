package com.initforjesus.datenightquestions.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SourceEntity::class, CategoryEntity::class, QuestionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class QuestionDatabase : RoomDatabase() {

    abstract fun questionDao(): QuestionDao

    companion object {
        fun build(context: Context): QuestionDatabase =
            Room.databaseBuilder(context, QuestionDatabase::class.java, "date_night.db").build()
    }
}
