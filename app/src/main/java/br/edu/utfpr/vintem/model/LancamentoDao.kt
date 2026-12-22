package br.edu.utfpr.vintem.model

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LancamentoDao {
    @Query(
        """
        SELECT * FROM lancamentos
        ORDER BY substr(data, 7, 4) DESC, substr(data, 4, 2) DESC, substr(data, 1, 2) DESC, id DESC
        """
    )
    fun getAll(): Flow<List<Lancamento>>

    @Insert
    suspend fun insert(lancamento: Lancamento)

    @Update
    suspend fun atualizar(lancamento: Lancamento)

    @Query("UPDATE lancamentos SET pago = :pago WHERE id = :id")
    suspend fun atualizarStatusPago(id: Int, pago: Boolean)

    @Delete
    suspend fun deletar(lancamento: Lancamento)

    @Query("DELETE FROM lancamentos WHERE id IN (:ids)")
    suspend fun deletarPorIds(ids: List<Int>)

    @Query(
        """
        SELECT
            substr(data, 4, 7) AS mesAno,
            SUM(CASE WHEN tipo = 'Receita' THEN valor ELSE 0 END) AS totalReceita,
            SUM(CASE WHEN tipo = 'Despesa' THEN valor ELSE 0 END) AS totalDespesa
        FROM lancamentos
        WHERE length(data) = 10 AND pago = 1 AND categoria != 'Transferência'
        GROUP BY mesAno
        ORDER BY substr(mesAno, 4, 4) DESC, substr(mesAno, 1, 2) DESC
        """
    )
    fun getResumoMensal(): Flow<List<ResumoMensal>>
}
