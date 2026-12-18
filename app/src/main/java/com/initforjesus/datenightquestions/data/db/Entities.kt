package com.initforjesus.datenightquestions.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String?,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
)

@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = SourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["name"],
            childColumns = ["category"],
            onUpdate = ForeignKey.CASCADE,
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("text", unique = true), Index("sourceId"), Index("category")],
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val category: String,
    /** Null for questions the user writes. */
    val sourceId: String?,
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    val skipCount: Int = 0,
    /** Epoch milliseconds of the last time the question was marked answered. */
    val lastAnsweredAt: Long? = null,
)
