package br.edu.utfpr.vintem.model

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ContaBancariaDao {
    @Query("SELECT * FROM contas_bancarias ORDER BY conectada DESC, nome ASC")
    fun getAll(): Flow<List<ContaBancaria>>

    @Insert
    suspend fun insert(conta: ContaBancaria)

    @Update
    suspend fun atualizar(conta: ContaBancaria)

    @Delete
    suspend fun deletar(conta: ContaBancaria)
}
