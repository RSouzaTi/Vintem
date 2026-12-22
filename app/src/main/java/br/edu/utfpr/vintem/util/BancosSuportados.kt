package br.edu.utfpr.vintem.util

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import br.edu.utfpr.vintem.model.Lancamento
import java.util.Locale

data class BancoAppInfo(
    val nome: String,
    val packageName: String
)

object BancosSuportados {

    val lista: List<BancoAppInfo> = listOf(
        BancoAppInfo("Nubank", "com.nu.production"),
        BancoAppInfo("Inter", "br.com.intermedium"),
        BancoAppInfo("Itaú", "com.itau"),
        BancoAppInfo("Itaú Cartões", "com.itaucard.activity"),
        BancoAppInfo("Banco do Brasil", "br.com.bb.android"),
        BancoAppInfo("Caixa", "br.com.gabba.Caixa"),
        BancoAppInfo("Caixa Tem", "br.gov.caixa.tem"),
        BancoAppInfo("Bradesco", "com.bradesco"),
        BancoAppInfo("Santander", "com.santander.app"),
        BancoAppInfo("C6 Bank", "com.c6bank.app"),
        BancoAppInfo("Mercado Pago", "com.mercadopago.wallet"),
        BancoAppInfo("PicPay", "com.picpay"),
        BancoAppInfo("PagBank", "br.com.uol.ps.myaccount"),
        BancoAppInfo("BTG Pactual", "com.btg.pactual.digital.mobile"),
        BancoAppInfo("Sicredi", "br.com.sicredi.app"),
        BancoAppInfo("Sicoob", "br.com.sicoobnet"),
        BancoAppInfo("XP", "br.com.xp.carteira")
    )

    val pacotesPadrao: Set<String> = lista.map { it.packageName }.toSet()

    private val palavrasTransacao = listOf(
        "compra", "aprovada", "aprovado", "pix", "transferência", "transferencia",
        "pagamento", "pago", "pagou", "débito", "debito", "crédito", "credito",
        "recebeu", "recebido", "recebida", "recebemos", "creditado", "gasto", "gastou",
        "estorno", "saque", "depósito", "deposito", "boleto pago", "fatura paga"
    )

    private val palavrasIgnorar = listOf(
        "pré-aprovado", "pre-aprovado", "empréstimo", "emprestimo",
        "aproveite", "oferta", "promoção", "promocao", "cashback até",
        "cashback de até", "concorra", "sorteio", "convide", "indique",
        "fatura fechou", "fatura disponível", "fatura disponivel", "vence em",
        "novo boleto", "boleto emitido", "boleto registrado", "boleto disponível",
        "boleto disponivel", "boleto a vencer", "boleto vence",
        "recusada", "recusado", "negada", "negado", "não aprovada", "nao aprovada",
        "não autorizada", "nao autorizada", "cancelada", "cancelado",
        "não foi possível", "nao foi possivel", "falhou", "erro ao",
        "limite insuficiente", "saldo insuficiente", "sem limite", "sem saldo",
        "cartão bloqueado", "cartao bloqueado", "tentativa de compra",
        "transforme seus investimentos"
    )

    fun nomeBancoParaPacote(packageName: String): String? =
        lista.firstOrNull { it.packageName == packageName }?.nome

    fun isPermissaoNotificacoesHabilitada(context: Context): Boolean {
        return try {
            NotificationManagerCompat
                .getEnabledListenerPackages(context)
                .contains(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Analisa uma notificação recebida de um app bancário e converte em Lancamento,
     * ignorando notificações promocionais ou informativas sem transação real.
     */
    fun processarNotificacaoBancaria(
        packageName: String,
        titulo: String,
        texto: String,
        pacotesAtivos: Set<String>
    ): Lancamento? {
        if (packageName !in pacotesAtivos) return null

        val combinado = listOf(titulo.trim(), texto.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" - ")
        if (combinado.isEmpty()) return null

        val lower = combinado.lowercase(Locale.ROOT)
        if (palavrasIgnorar.any { lower.contains(it) }) return null
        if (palavrasTransacao.none { lower.contains(it) }) return null

        val parsed = ImportExportManager.parsearNotificacaoOuSms(combinado) ?: return null
        val banco = nomeBancoParaPacote(packageName)
        val descFinal = if (banco != null && !parsed.descricao.contains(banco, ignoreCase = true)) {
            "${parsed.descricao} ($banco)"
        } else {
            parsed.descricao
        }

        return parsed.copy(descricao = descFinal.take(60))
    }
}
