package br.edu.utfpr.vintem.util

import android.content.Context
import android.content.SharedPreferences

data class ConfigCardsInicio(
    val mostrarResumoMes: Boolean = true,
    val mostrarPendencias: Boolean = true,
    val mostrarContas: Boolean = true,
    val mostrarCartoes: Boolean = true,
    val mostrarGraficoCategorias: Boolean = true,
    val mostrarObjetivos: Boolean = true
)

data class ModoViagemConfig(
    val ativo: Boolean = false,
    val destino: String = "",
    val moeda: String = "USD",
    val cotacao: Double = 5.50,
    val orcamento: Double = 0.0
)

data class LembreteDiarioConfig(
    val ativo: Boolean = false,
    val hora: Int = 20,
    val minuto: Int = 0,
    val mensagem: String = "Não esqueça de registrar seus gastos de hoje no Vintém!"
)

data class CategoriaPersonalizada(
    val nome: String,
    val tipo: String // "Despesa" ou "Receita"
)

class VintemPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("vintem_prefs", Context.MODE_PRIVATE)

    fun carregarConfigCards(): ConfigCardsInicio = ConfigCardsInicio(
        mostrarResumoMes = prefs.getBoolean("card_resumo", true),
        mostrarPendencias = prefs.getBoolean("card_pendencias", true),
        mostrarContas = prefs.getBoolean("card_contas", true),
        mostrarCartoes = prefs.getBoolean("card_cartoes", true),
        mostrarGraficoCategorias = prefs.getBoolean("card_grafico", true),
        mostrarObjetivos = prefs.getBoolean("card_objetivos", true)
    )

    fun salvarConfigCards(config: ConfigCardsInicio) {
        prefs.edit()
            .putBoolean("card_resumo", config.mostrarResumoMes)
            .putBoolean("card_pendencias", config.mostrarPendencias)
            .putBoolean("card_contas", config.mostrarContas)
            .putBoolean("card_cartoes", config.mostrarCartoes)
            .putBoolean("card_grafico", config.mostrarGraficoCategorias)
            .putBoolean("card_objetivos", config.mostrarObjetivos)
            .apply()
    }

    fun carregarModoViagem(): ModoViagemConfig = ModoViagemConfig(
        ativo = prefs.getBoolean("viagem_ativo", false),
        destino = prefs.getString("viagem_destino", "").orEmpty(),
        moeda = prefs.getString("viagem_moeda", "USD").orEmpty().ifEmpty { "USD" },
        cotacao = java.lang.Double.longBitsToDouble(
            prefs.getLong("viagem_cotacao", java.lang.Double.doubleToRawLongBits(5.50))
        ),
        orcamento = java.lang.Double.longBitsToDouble(
            prefs.getLong("viagem_orcamento", java.lang.Double.doubleToRawLongBits(0.0))
        )
    )

    fun salvarModoViagem(config: ModoViagemConfig) {
        prefs.edit()
            .putBoolean("viagem_ativo", config.ativo)
            .putString("viagem_destino", config.destino)
            .putString("viagem_moeda", config.moeda)
            .putLong("viagem_cotacao", java.lang.Double.doubleToRawLongBits(config.cotacao))
            .putLong("viagem_orcamento", java.lang.Double.doubleToRawLongBits(config.orcamento))
            .apply()
    }

    fun carregarLembreteDiario(): LembreteDiarioConfig = LembreteDiarioConfig(
        ativo = prefs.getBoolean("lembrete_ativo", false),
        hora = prefs.getInt("lembrete_hora", 20),
        minuto = prefs.getInt("lembrete_minuto", 0),
        mensagem = prefs.getString(
            "lembrete_msg",
            "Não esqueça de registrar seus gastos de hoje no Vintém!"
        ).orEmpty()
    )

    fun salvarLembreteDiario(config: LembreteDiarioConfig) {
        prefs.edit()
            .putBoolean("lembrete_ativo", config.ativo)
            .putInt("lembrete_hora", config.hora)
            .putInt("lembrete_minuto", config.minuto)
            .putString("lembrete_msg", config.mensagem)
            .apply()
    }

    fun carregarCategoriasPersonalizadas(): List<CategoriaPersonalizada> {
        val raw = prefs.getString("categorias_custom", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").mapNotNull { linha ->
            val partes = linha.split("|")
            if (partes.size == 2 && partes[0].isNotBlank()) {
                CategoriaPersonalizada(nome = partes[0], tipo = partes[1])
            } else null
        }
    }

    fun salvarCategoriasPersonalizadas(lista: List<CategoriaPersonalizada>) {
        val serialized = lista.joinToString("\n") {
            "${it.nome.replace("|", "").replace("\n", " ").trim()}|${it.tipo}"
        }
        prefs.edit().putString("categorias_custom", serialized).apply()
    }

    fun carregarTags(): List<String> {
        if (!prefs.contains("tags_custom")) {
            return listOf("Fixo", "Trabalho", "Viagem", "Parcelado", "Essencial")
        }
        val raw = prefs.getString("tags_custom", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").filter { it.isNotBlank() }
    }

    fun salvarTags(tags: List<String>) {
        val limpas = tags.map { it.replace("\n", " ").trim() }.filter { it.isNotEmpty() }
        prefs.edit().putString("tags_custom", limpas.joinToString("\n")).apply()
    }

    // Captura automática de notificações bancárias

    fun carregarCapturaNotificacoesAtiva(): Boolean =
        prefs.getBoolean("notif_captura_ativa", true)

    fun salvarCapturaNotificacoesAtiva(ativa: Boolean) {
        prefs.edit().putBoolean("notif_captura_ativa", ativa).apply()
    }

    fun carregarBancosMonitorados(): Set<String> {
        if (!prefs.contains("notif_bancos_ativos")) {
            return BancosSuportados.pacotesPadrao
        }
        return prefs.getStringSet("notif_bancos_ativos", emptySet())?.toSet().orEmpty()
    }

    fun salvarBancosMonitorados(pacotes: Set<String>) {
        prefs.edit().putStringSet("notif_bancos_ativos", pacotes).apply()
    }

    fun carregarUltimaCaptura(): String? =
        prefs.getString("notif_ultima_captura", null)

    fun salvarUltimaCaptura(resumo: String) {
        prefs.edit().putString("notif_ultima_captura", resumo).apply()
    }

    fun isDuplicadaRecente(assinatura: String, janelaMs: Long = 300_000L): Boolean {
        val agora = System.currentTimeMillis()
        val sigLimpa = assinatura.replace("\n", " ").replace("\t", " ").trim()
        val historicoRaw = prefs.getString("notif_recent_sigs", "").orEmpty()
        val recentes = linkedMapOf<String, Long>()
        if (historicoRaw.isNotBlank()) {
            historicoRaw.split("\n").forEach { linha ->
                val sep = linha.lastIndexOf('\t')
                if (sep > 0) {
                    val sig = linha.substring(0, sep)
                    val ts = linha.substring(sep + 1).toLongOrNull()
                    if (ts != null && (agora - ts) in 0..janelaMs) {
                        recentes[sig] = ts
                    }
                }
            }
        }
        val jaExiste = sigLimpa in recentes
        recentes[sigLimpa] = agora
        val serializado = recentes.entries
            .sortedByDescending { it.value }
            .take(25)
            .joinToString("\n") { "${it.key}\t${it.value}" }
        prefs.edit()
            .putString("notif_recent_sigs", serializado)
            .putString("notif_last_sig", sigLimpa)
            .putLong("notif_last_ts", agora)
            .apply()
        return jaExiste
    }

    // Orçamento mensal por categoria

    fun carregarOrcamentos(): Map<String, Double> {
        val raw = prefs.getString("orcamentos_categoria", "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        val mapa = linkedMapOf<String, Double>()
        raw.split("\n").forEach { linha ->
            val partes = linha.split("|")
            if (partes.size == 2) {
                val cat = partes[0].trim()
                val valor = partes[1].toDoubleOrNull()
                if (cat.isNotEmpty() && valor != null && valor > 0.0) {
                    mapa[cat] = valor
                }
            }
        }
        return mapa
    }

    fun salvarOrcamentos(orcamentos: Map<String, Double>) {
        val serialized = orcamentos.entries
            .filter { it.key.isNotBlank() && it.value > 0.0 }
            .joinToString("\n") { "${it.key.replace("|", "").replace("\n", " ").trim()}|${it.value}" }
        prefs.edit().putString("orcamentos_categoria", serialized).apply()
    }
}
