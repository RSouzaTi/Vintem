package br.edu.utfpr.vintem.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import br.edu.utfpr.vintem.model.AppDatabase
import br.edu.utfpr.vintem.model.CartaoCredito
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.model.ResumoMensal
import br.edu.utfpr.vintem.repository.LancamentoRepository
import br.edu.utfpr.vintem.util.BackupVintem
import br.edu.utfpr.vintem.util.CategoriaPersonalizada
import br.edu.utfpr.vintem.util.ConfigCardsInicio
import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import br.edu.utfpr.vintem.util.ImportExportManager
import br.edu.utfpr.vintem.util.LembreteDiarioConfig
import br.edu.utfpr.vintem.util.LembreteScheduler
import br.edu.utfpr.vintem.util.ModoViagemConfig
import br.edu.utfpr.vintem.util.SugestaoCorrecaoLancamento
import br.edu.utfpr.vintem.util.TipoCorrecaoLancamento
import br.edu.utfpr.vintem.util.VintemPreferences
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LancamentoViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: LancamentoRepository
    private val preferences = VintemPreferences(application)

    val allLancamentos: LiveData<List<Lancamento>>
    val resumoMensal: LiveData<List<ResumoMensal>>
    val contasBancarias: LiveData<List<ContaBancaria>>
    val cartoesCredito: LiveData<List<CartaoCredito>>
    val objetivos: LiveData<List<Objetivo>>

    private val _configCards = MutableStateFlow(preferences.carregarConfigCards())
    val configCards: StateFlow<ConfigCardsInicio> = _configCards.asStateFlow()

    private val _modoViagem = MutableStateFlow(preferences.carregarModoViagem())
    val modoViagem: StateFlow<ModoViagemConfig> = _modoViagem.asStateFlow()

    private val _lembreteDiario = MutableStateFlow(preferences.carregarLembreteDiario())
    val lembreteDiario: StateFlow<LembreteDiarioConfig> = _lembreteDiario.asStateFlow()

    private val _categoriasPersonalizadas = MutableStateFlow(preferences.carregarCategoriasPersonalizadas())
    val categoriasPersonalizadas: StateFlow<List<CategoriaPersonalizada>> = _categoriasPersonalizadas.asStateFlow()

    private val _tags = MutableStateFlow(preferences.carregarTags())
    val tags: StateFlow<List<String>> = _tags.asStateFlow()

    private val _capturaNotificacoesAtiva = MutableStateFlow(preferences.carregarCapturaNotificacoesAtiva())
    val capturaNotificacoesAtiva: StateFlow<Boolean> = _capturaNotificacoesAtiva.asStateFlow()

    private val _bancosMonitorados = MutableStateFlow(preferences.carregarBancosMonitorados())
    val bancosMonitorados: StateFlow<Set<String>> = _bancosMonitorados.asStateFlow()

    private val _ultimaCapturaNotificacao = MutableStateFlow(preferences.carregarUltimaCaptura())
    val ultimaCapturaNotificacao: StateFlow<String?> = _ultimaCapturaNotificacao.asStateFlow()

    private val _orcamentosPorCategoria = MutableStateFlow(preferences.carregarOrcamentos())
    val orcamentosPorCategoria: StateFlow<Map<String, Double>> = _orcamentosPorCategoria.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = LancamentoRepository(
            lancamentoDao = db.lancamentoDao(),
            contaBancariaDao = db.contaBancariaDao(),
            cartaoCreditoDao = db.cartaoCreditoDao(),
            objetivoDao = db.objetivoDao()
        )

        allLancamentos = repository.allLancamentos.asLiveData()
        resumoMensal = repository.resumoMensal.asLiveData()
        contasBancarias = repository.allContas.asLiveData()
        cartoesCredito = repository.allCartoes.asLiveData()
        objetivos = repository.allObjetivos.asLiveData()
    }

    fun insert(lancamento: Lancamento, onConcluido: (() -> Unit)? = null) = viewModelScope.launch {
        withContext(NonCancellable) {
            repository.insert(lancamento)
        }
        onConcluido?.invoke()
    }

    fun registrarDespesaCartao(lancamento: Lancamento, cartao: CartaoCredito?) = viewModelScope.launch {
        registrarLancamentoComParcelas(lancamento, totalParcelas = 1, cartao = cartao)
    }

    fun registrarLancamentoComParcelas(
        lancamento: Lancamento,
        totalParcelas: Int,
        cartao: CartaoCredito? = null
    ) = viewModelScope.launch {
        val parcelas = FormatadorFinanceiro.gerarParcelas(lancamento, totalParcelas)
        withContext(NonCancellable) {
            parcelas.forEach { repository.insert(it) }
            if (cartao != null) {
                val valorNaFaturaAtual = parcelas.first().valor
                repository.atualizarCartao(
                    cartao.copy(faturaAtual = cartao.faturaAtual + valorNaFaturaAtual)
                )
            }
        }
    }

    fun restaurarBackup(
        backup: BackupVintem,
        lancamentosAtuais: List<Lancamento>,
        onConcluido: (String) -> Unit
    ) = viewModelScope.launch {
        var novosLancamentos = 0
        withContext(NonCancellable) {
            val duplicados = ImportExportManager.encontrarIndicesDuplicados(
                novos = backup.lancamentos,
                existentes = lancamentosAtuais
            )
            backup.lancamentos.forEachIndexed { idx, item ->
                if (idx !in duplicados) {
                    repository.insert(item.copy(id = 0))
                    novosLancamentos++
                }
            }
            backup.contas.forEach { repository.insertConta(it.copy(id = 0)) }
            backup.cartoes.forEach { repository.insertCartao(it.copy(id = 0)) }
            backup.objetivos.forEach { repository.insertObjetivo(it.copy(id = 0)) }
        }
        onConcluido(
            "Restaurado: $novosLancamentos lançamento(s), ${backup.contas.size} conta(s), ${backup.cartoes.size} cartão(ões) e ${backup.objetivos.size} objetivo(s)."
        )
    }

    fun registrarTransferencia(
        valor: Double,
        data: String,
        descricao: String,
        contaOrigem: ContaBancaria?,
        contaDestino: ContaBancaria?
    ) = viewModelScope.launch {
        val origemNome = contaOrigem?.nome ?: "Origem"
        val destinoNome = contaDestino?.nome ?: "Destino"
        val descBase = descricao.trim().ifEmpty { "Transferência $origemNome → $destinoNome" }
        withContext(NonCancellable) {
            repository.insert(
                Lancamento(
                    valor = valor,
                    descricao = "$descBase (Saída)",
                    data = data,
                    tipo = "Despesa",
                    categoria = "Transferência",
                    pago = true,
                    contaId = contaOrigem?.id
                )
            )
            repository.insert(
                Lancamento(
                    valor = valor,
                    descricao = "$descBase (Entrada)",
                    data = data,
                    tipo = "Receita",
                    categoria = "Transferência",
                    pago = true,
                    contaId = contaDestino?.id
                )
            )
        }
    }

    fun importarLancamentos(lista: List<Lancamento>, onConcluido: ((Int) -> Unit)? = null) = viewModelScope.launch {
        withContext(NonCancellable) {
            lista.forEach { repository.insert(it) }
        }
        onConcluido?.invoke(lista.size)
    }

    fun atualizarLancamento(lancamento: Lancamento) = viewModelScope.launch {
        repository.atualizar(lancamento)
    }

    fun alternarStatusPago(lancamento: Lancamento) = viewModelScope.launch {
        repository.atualizarStatusPago(lancamento.id, !lancamento.pago)
    }

    fun deletar(lancamento: Lancamento) = viewModelScope.launch {
        repository.deletar(lancamento)
    }

    fun deletarEmLote(lancamentos: List<Lancamento>, onConcluido: ((Int) -> Unit)? = null) = viewModelScope.launch {
        val ids = lancamentos.map { it.id }.distinct()
        if (ids.isEmpty()) return@launch
        withContext(NonCancellable) {
            repository.deletarPorIds(ids)
        }
        onConcluido?.invoke(ids.size)
    }

    fun aplicarCorrecoesEmLote(
        sugestoes: List<SugestaoCorrecaoLancamento>,
        onConcluido: ((Int) -> Unit)? = null
    ) = viewModelScope.launch {
        if (sugestoes.isEmpty()) return@launch
        withContext(NonCancellable) {
            val idsExcluir = sugestoes
                .filter { it.acao == TipoCorrecaoLancamento.EXCLUIR }
                .map { it.lancamento.id }
                .distinct()
            if (idsExcluir.isNotEmpty()) {
                repository.deletarPorIds(idsExcluir)
            }
            sugestoes.forEach { sugestao ->
                when (sugestao.acao) {
                    TipoCorrecaoLancamento.EXCLUIR -> Unit
                    TipoCorrecaoLancamento.CORRIGIR_PARA_RECEITA -> {
                        repository.atualizar(sugestao.lancamento.copy(tipo = "Receita"))
                    }
                    TipoCorrecaoLancamento.MARCAR_COMO_TRANSFERENCIA -> {
                        repository.atualizar(sugestao.lancamento.copy(categoria = "Transferência"))
                    }
                }
            }
        }
        onConcluido?.invoke(sugestoes.size)
    }

    fun insertConta(conta: ContaBancaria) = viewModelScope.launch {
        repository.insertConta(conta)
    }

    fun atualizarConta(conta: ContaBancaria) = viewModelScope.launch {
        repository.atualizarConta(conta)
    }

    fun deletarConta(conta: ContaBancaria) = viewModelScope.launch {
        repository.deletarConta(conta)
    }

    fun insertCartao(cartao: CartaoCredito) = viewModelScope.launch {
        repository.insertCartao(cartao)
    }

    fun atualizarCartao(cartao: CartaoCredito) = viewModelScope.launch {
        repository.atualizarCartao(cartao)
    }

    fun deletarCartao(cartao: CartaoCredito) = viewModelScope.launch {
        repository.deletarCartao(cartao)
    }

    fun insertObjetivo(objetivo: Objetivo) = viewModelScope.launch {
        repository.insertObjetivo(objetivo)
    }

    fun atualizarObjetivo(objetivo: Objetivo) = viewModelScope.launch {
        repository.atualizarObjetivo(objetivo)
    }

    fun adicionarProgressoObjetivo(objetivo: Objetivo, valorAdicional: Double) = viewModelScope.launch {
        val novoValor = (objetivo.valorAtual + valorAdicional).coerceAtLeast(0.0)
        repository.atualizarObjetivo(objetivo.copy(valorAtual = novoValor))
    }

    fun deletarObjetivo(objetivo: Objetivo) = viewModelScope.launch {
        repository.deletarObjetivo(objetivo)
    }

    // Preferências reativas do menu "Mais"

    fun atualizarConfigCards(config: ConfigCardsInicio) {
        _configCards.value = config
        preferences.salvarConfigCards(config)
    }

    fun atualizarModoViagem(config: ModoViagemConfig) {
        _modoViagem.value = config
        preferences.salvarModoViagem(config)
    }

    fun atualizarLembreteDiario(config: LembreteDiarioConfig) {
        _lembreteDiario.value = config
        preferences.salvarLembreteDiario(config)
        LembreteScheduler.atualizarAgendamento(getApplication(), config)
    }

    fun adicionarCategoriaPersonalizada(nome: String, tipo: String) {
        val limpo = nome.trim()
        if (limpo.isEmpty()) return
        val atual = _categoriasPersonalizadas.value
        if (atual.any { it.nome.equals(limpo, ignoreCase = true) && it.tipo == tipo }) return
        val nova = atual + CategoriaPersonalizada(limpo, tipo)
        _categoriasPersonalizadas.value = nova
        preferences.salvarCategoriasPersonalizadas(nova)
    }

    fun removerCategoriaPersonalizada(categoria: CategoriaPersonalizada) {
        val nova = _categoriasPersonalizadas.value - categoria
        _categoriasPersonalizadas.value = nova
        preferences.salvarCategoriasPersonalizadas(nova)
    }

    fun adicionarTag(tag: String) {
        val limpa = tag.trim().removePrefix("#")
        if (limpa.isEmpty()) return
        val atual = _tags.value
        if (atual.any { it.equals(limpa, ignoreCase = true) }) return
        val nova = atual + limpa
        _tags.value = nova
        preferences.salvarTags(nova)
    }

    fun removerTag(tag: String) {
        val nova = _tags.value - tag
        _tags.value = nova
        preferences.salvarTags(nova)
    }

    fun atualizarCapturaNotificacoesAtiva(ativa: Boolean) {
        _capturaNotificacoesAtiva.value = ativa
        preferences.salvarCapturaNotificacoesAtiva(ativa)
    }

    fun alternarBancoMonitorado(packageName: String) {
        val atual = _bancosMonitorados.value
        val novo = if (packageName in atual) atual - packageName else atual + packageName
        _bancosMonitorados.value = novo
        preferences.salvarBancosMonitorados(novo)
    }

    fun recarregarUltimaCaptura() {
        _ultimaCapturaNotificacao.value = preferences.carregarUltimaCaptura()
    }

    fun definirOrcamento(categoria: String, limite: Double) {
        val catLimpa = categoria.trim()
        if (catLimpa.isEmpty() || limite <= 0.0) return
        val novo = _orcamentosPorCategoria.value.toMutableMap().apply { put(catLimpa, limite) }
        _orcamentosPorCategoria.value = novo
        preferences.salvarOrcamentos(novo)
    }

    fun removerOrcamento(categoria: String) {
        val novo = _orcamentosPorCategoria.value.toMutableMap().apply { remove(categoria) }
        _orcamentosPorCategoria.value = novo
        preferences.salvarOrcamentos(novo)
    }
}
