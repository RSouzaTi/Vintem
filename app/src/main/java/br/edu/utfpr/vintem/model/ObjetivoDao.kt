package br.edu.utfpr.vintem.model

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ObjetivoDao {
    @Query("SELECT * FROM objetivos ORDER BY id DESC")
    fun getAll(): Flow<List<Objetivo>>

    @Insert
    suspend fun insert(objetivo: Objetivo)

    @Update
    suspend fun atualizar(objetivo: Objetivo)

    @Delete
    suspend fun deletar(objetivo: Objetivo)
}
