package br.edu.utfpr.vintem.repository

import br.edu.utfpr.vintem.model.CartaoCredito
import br.edu.utfpr.vintem.model.CartaoCreditoDao
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.ContaBancariaDao
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.LancamentoDao
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.model.ObjetivoDao
import br.edu.utfpr.vintem.model.ResumoMensal
import kotlinx.coroutines.flow.Flow

class LancamentoRepository(
    private val lancamentoDao: LancamentoDao,
    private val contaBancariaDao: ContaBancariaDao,
    private val cartaoCreditoDao: CartaoCreditoDao,
    private val objetivoDao: ObjetivoDao
) {
    val allLancamentos: Flow<List<Lancamento>> = lancamentoDao.getAll()
    val resumoMensal: Flow<List<ResumoMensal>> = lancamentoDao.getResumoMensal()
    val allContas: Flow<List<ContaBancaria>> = contaBancariaDao.getAll()
    val allCartoes: Flow<List<CartaoCredito>> = cartaoCreditoDao.getAll()
    val allObjetivos: Flow<List<Objetivo>> = objetivoDao.getAll()

    suspend fun insert(lancamento: Lancamento) = lancamentoDao.insert(lancamento)

    suspend fun atualizar(lancamento: Lancamento) = lancamentoDao.atualizar(lancamento)

    suspend fun atualizarStatusPago(id: Int, pago: Boolean) =
        lancamentoDao.atualizarStatusPago(id, pago)

    suspend fun deletar(lancamento: Lancamento) = lancamentoDao.deletar(lancamento)

    suspend fun deletarPorIds(ids: List<Int>) = lancamentoDao.deletarPorIds(ids)

    suspend fun insertConta(conta: ContaBancaria) = contaBancariaDao.insert(conta)

    suspend fun atualizarConta(conta: ContaBancaria) = contaBancariaDao.atualizar(conta)

    suspend fun deletarConta(conta: ContaBancaria) = contaBancariaDao.deletar(conta)

    suspend fun insertCartao(cartao: CartaoCredito) = cartaoCreditoDao.insert(cartao)

    suspend fun atualizarCartao(cartao: CartaoCredito) = cartaoCreditoDao.atualizar(cartao)

    suspend fun deletarCartao(cartao: CartaoCredito) = cartaoCreditoDao.deletar(cartao)

    suspend fun insertObjetivo(objetivo: Objetivo) = objetivoDao.insert(objetivo)

    suspend fun atualizarObjetivo(objetivo: Objetivo) = objetivoDao.atualizar(objetivo)

    suspend fun deletarObjetivo(objetivo: Objetivo) = objetivoDao.deletar(objetivo)
}
