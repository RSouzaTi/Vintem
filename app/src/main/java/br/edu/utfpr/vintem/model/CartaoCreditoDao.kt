package br.edu.utfpr.vintem.model

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CartaoCreditoDao {
    @Query("SELECT * FROM cartoes_credito ORDER BY nome ASC")
    fun getAll(): Flow<List<CartaoCredito>>

    @Insert
    suspend fun insert(cartao: CartaoCredito)

    @Update
    suspend fun atualizar(cartao: CartaoCredito)

    @Delete
    suspend fun deletar(cartao: CartaoCredito)
}
