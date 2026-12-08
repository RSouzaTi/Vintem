package br.edu.utfpr.vintem.util

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object FormatadorFinanceiro {

    private val localeBr = Locale.forLanguageTag("pt-BR")

    val categoriasDespesa = listOf(
        "Alimentação",
        "Transporte",
        "Moradia",
        "Lazer",
        "Saúde",
        "Educação",
        "Assinaturas",
        "Outros"
    )

    val categoriasReceita = listOf(
        "Salário",
        "Freelance",
        "Investimentos",
        "Presente",
        "Reembolso",
        "Outros"
    )

    val bandeirasCartao = listOf("Mastercard", "Visa", "Elo", "Amex", "Hipercard")

    val tiposConta = listOf("Conta Corrente", "Poupança", "Carteira", "Investimento")

    fun categoriasParaTipo(tipo: String): List<String> =
        if (tipo == "Receita") categoriasReceita else categoriasDespesa

    fun formatarMoeda(valor: Double): String {
        val normalizado = if (abs(valor) < 0.005) 0.0 else valor
        return NumberFormat.getCurrencyInstance(localeBr).format(normalizado)
    }

    /**
     * Converte uma string digitada (com ou sem R$, pontos, vírgulas ou NBSP \u00A0)
     * para Double em reais, interpretando os dígitos como centavos.
     */
    fun parseCentavosParaDouble(texto: String, maxDigitos: Int = 11): Double {
        val digitos = extrairDigitos(texto, maxDigitos)
        if (digitos.isEmpty()) return 0.0
        val centavos = digitos.toLongOrNull() ?: return 0.0
        return centavos / 100.0
    }

    /**
     * Formata uma entrada de texto livre (dígitos em centavos) para moeda BRL.
     * Retorna vazio se não houver dígitos.
     */
    fun formatarEntradaMoeda(texto: String, maxDigitos: Int = 11): String {
        val digitos = extrairDigitos(texto, maxDigitos)
        if (digitos.isEmpty()) return ""
        val valor = (digitos.toLongOrNull() ?: 0L) / 100.0
        return formatarMoeda(valor)
    }

    fun extrairDigitos(texto: String, maxDigitos: Int = 11): String {
        return texto.filter { it.isDigit() }.take(maxDigitos)
    }

    fun dataHojeFormatada(): String {
        val cal = Calendar.getInstance()
        return formatarData(
            dia = cal.get(Calendar.DAY_OF_MONTH),
            mes = cal.get(Calendar.MONTH) + 1,
            ano = cal.get(Calendar.YEAR)
        )
    }

    fun formatarData(dia: Int, mes: Int, ano: Int): String {
        return String.format(Locale.US, "%02d/%02d/%04d", dia, mes, ano)
    }

    fun parseData(data: String): Triple<Int, Int, Int>? {
        val partes = data.trim().split("/")
        if (partes.size != 3) return null
        val dia = partes[0].toIntOrNull() ?: return null
        val mes = partes[1].toIntOrNull() ?: return null
        val ano = partes[2].toIntOrNull() ?: return null
        if (dia !in 1..31 || mes !in 1..12 || ano < 1900) return null
        return Triple(dia, mes, ano)
    }

    fun avancarMeses(data: String, mesesAdicionais: Int): String {
        val parsed = parseData(data) ?: return data
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, parsed.third)
            set(Calendar.MONTH, parsed.second - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, mesesAdicionais)
            val maxDia = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, parsed.first.coerceAtMost(maxDia))
        }
        return formatarData(
            dia = cal.get(Calendar.DAY_OF_MONTH),
            mes = cal.get(Calendar.MONTH) + 1,
            ano = cal.get(Calendar.YEAR)
        )
    }

    fun gerarParcelas(
        base: br.edu.utfpr.vintem.model.Lancamento,
        totalParcelas: Int
    ): List<br.edu.utfpr.vintem.model.Lancamento> {
        val qtd = totalParcelas.coerceIn(1, 48)
        if (qtd == 1) return listOf(base)

        val valorParcela = kotlin.math.round((base.valor / qtd) * 100.0) / 100.0
        val diferencaCentavos = kotlin.math.round((base.valor - valorParcela * qtd) * 100.0) / 100.0

        return (1..qtd).map { parcela ->
            val valorAtual = if (parcela == 1) valorParcela + diferencaCentavos else valorParcela
            base.copy(
                id = 0,
                valor = valorAtual,
                descricao = "${base.descricao} ($parcela/$qtd)",
                data = avancarMeses(base.data, parcela - 1),
                pago = if (parcela == 1) base.pago else false
            )
        }
    }

    fun parseTags(tagsRaw: String): List<String> =
        tagsRaw.split(",").map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }.distinct()

    fun formatarTags(tags: Collection<String>): String =
        tags.map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }.distinct().joinToString(",")
}

data class MesAno(val mes: Int, val ano: Int) {

    fun anterior(): MesAno = if (mes == 1) MesAno(12, ano - 1) else MesAno(mes - 1, ano)

    fun proximo(): MesAno = if (mes == 12) MesAno(1, ano + 1) else MesAno(mes + 1, ano)

    fun chaveMesAno(): String = String.format(Locale.US, "%02d/%04d", mes, ano)

    fun nomeMes(): String = when (mes) {
        1 -> "Janeiro"
        2 -> "Fevereiro"
        3 -> "Março"
        4 -> "Abril"
        5 -> "Maio"
        6 -> "Junho"
        7 -> "Julho"
        8 -> "Agosto"
        9 -> "Setembro"
        10 -> "Outubro"
        11 -> "Novembro"
        12 -> "Dezembro"
        else -> ""
    }

    fun tituloCompleto(): String = "${nomeMes()} $ano"

    fun pertenceAoMes(data: String): Boolean {
        val parsed = FormatadorFinanceiro.parseData(data) ?: return false
        return parsed.second == mes && parsed.third == ano
    }

    companion object {
        fun atual(): MesAno {
            val cal = Calendar.getInstance()
            return MesAno(
                mes = cal.get(Calendar.MONTH) + 1,
                ano = cal.get(Calendar.YEAR)
            )
        }

        fun formatarChaveMesAno(mesAno: String): String {
            val partes = mesAno.split("/")
            if (partes.size != 2) return mesAno
            val mes = partes[0].toIntOrNull() ?: return mesAno
            val ano = partes[1].toIntOrNull() ?: return mesAno
            return MesAno(mes, ano).tituloCompleto()
        }
    }
}
