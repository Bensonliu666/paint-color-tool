package com.benson.colortool.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ColorCardDao {
    @Query("SELECT * FROM color_cards ORDER BY createdAt DESC")
    fun getAllColorCards(): Flow<List<ColorCardEntity>>

    @Insert
    suspend fun insertColorCard(colorCard: ColorCardEntity)

    @Delete
    suspend fun deleteColorCard(colorCard: ColorCardEntity)

    @Query("DELETE FROM color_cards WHERE id = :id")
    suspend fun deleteById(id: Long)
}
