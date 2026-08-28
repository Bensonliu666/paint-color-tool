package com.benson.colortool.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "color_cards")
data class ColorCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val r: Int,
    val g: Int,
    val b: Int,
    val createdAt: Long = System.currentTimeMillis()
)
