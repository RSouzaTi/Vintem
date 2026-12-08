package br.edu.utfpr.vintem.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import br.edu.utfpr.vintem.model.Lancamento
import java.io.File
import java.util.Locale
import kotlin.math.abs

object ImportExportManager {

    // ========================
    // PARSERS DE IMPORTAÇÃO
    // ========================

    /**
     * Interpreta uma mensagem de notificação bancária ou SMS e extrai um Lancamento.
     * Ex.: "Compra aprovada no cartao de R$ 89,90 em Supermercado Central"
     * Ex.: "Voce recebeu um Pix de R$ 250,00 de Joao Silva"
     */
    fun parsearNotificacaoOuSms(texto: String): Lancamento? {
        val limpo = texto.trim()
        if (limpo.isEmpty()) return null

        val valorRegex = Regex("""(?:R\$\s*)?(\d{1,3}(?:\.\d{3})*,\d{2}|\d+[.,]\d{2})""")
        val matchValor = valorRegex.find(limpo) ?: return null
        val valorStr = matchValor.groupValues[1]
        val valor = parseValorFlexivel(valorStr) ?: return null
        if (valor <= 0.0) return null

        val lower = limpo.lowercase(Locale.ROOT)
        val isReceita = listOf(
            "recebeu", "recebido", "creditado", "crédito em conta",
            "deposito", "depósito", "salário", "salario", "estorno", "pix recebido"
        ).any { lower.contains(it) }

        val dataRegex = Regex("""(\d{2}/\d{2}/\d{4})""")
        val data = dataRegex.find(limpo)?.groupValues?.get(1)
            ?: FormatadorFinanceiro.dataHojeFormatada()

        val textoAposValor = limpo.substring(matchValor.range.last + 1)
            .replace(Regex("""\s+em\s+\d{2}/\d{2}/\d{4}.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\d{2}/\d{2}/\d{4}"""), "")
            .trim()

        val estRegex = Regex("""(?:em|no|na|para|de)\s+([A-Za-zÀ-ÿ0-9\s&._-]{2,45})""", RegexOption.IGNORE_CASE)
        val descricaoExtraida = estRegex.find(textoAposValor)?.groupValues?.get(1)?.trim()
            ?.trimEnd('.', ',', '-', ';')
            ?.takeIf { it.isNotBlank() }

        val descricao = descricaoExtraida?.take(45)
            ?: textoAposValor.takeIf { it.length >= 3 }?.take(45)
            ?: limpo.take(45)

        val categoria = when {
            isReceita -> "Outros"
            lower.contains("uber") || lower.contains("99") || lower.contains("posto") -> "Transporte"
            lower.contains("ifood") || lower.contains("mercado") || lower.contains("padaria") || lower.contains("restaurante") -> "Alimentação"
            lower.contains("farmacia") || lower.contains("farmácia") || lower.contains("drogaria") -> "Saúde"
            else -> "Outros"
        }

        return Lancamento(
            valor = valor,
            descricao = descricao,
            data = data,
            tipo = if (isReceita) "Receita" else "Despesa",
            categoria = categoria,
            pago = true
        )
    }

    /**
     * Faz parsing de arquivos OFX padrão bancário (<STMTTRN>).
     */
    fun parsearOfx(conteudo: String): List<Lancamento> {
        val blocos = Regex("""<STMTTRN>(.*?)</STMTTRN>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .findAll(conteudo)
            .toList()

        val blocosEfetivos = if (blocos.isNotEmpty()) {
            blocos.map { it.groupValues[1] }
        } else {
            // Alguns bancos usam OFX SGML sem tag de fechamento </STMTTRN>
            conteudo.split(Regex("""<STMTTRN>""", RegexOption.IGNORE_CASE)).drop(1)
        }

        return blocosEfetivos.mapNotNull { bloco ->
            val amtRaw = extrairTagOfx(bloco, "TRNAMT") ?: return@mapNotNull null
            val amt = amtRaw.replace(",", ".").toDoubleOrNull() ?: return@mapNotNull null
            if (amt == 0.0) return@mapNotNull null

            val dtRaw = extrairTagOfx(bloco, "DTPOSTED").orEmpty()
            val data = if (dtRaw.length >= 8 && dtRaw.substring(0, 8).all { it.isDigit() }) {
                "${dtRaw.substring(6, 8)}/${dtRaw.substring(4, 6)}/${dtRaw.substring(0, 4)}"
            } else {
                FormatadorFinanceiro.dataHojeFormatada()
            }

            val memo = extrairTagOfx(bloco, "MEMO")
                ?: extrairTagOfx(bloco, "NAME")
                ?: "Lançamento OFX"

            Lancamento(
                valor = abs(amt),
                descricao = memo.trim().ifEmpty { "Lançamento OFX" },
                data = data,
                tipo = if (amt > 0) "Receita" else "Despesa",
                categoria = "Outros",
                pago = true
            )
        }
    }

    private fun extrairTagOfx(bloco: String, tag: String): String? {
        val regex = Regex("""<$tag>([^<\r\n]+)""", RegexOption.IGNORE_CASE)
        return regex.find(bloco)?.groupValues?.get(1)?.trim()
    }

    /**
     * Faz parsing inteligente de CSV separado por ';', ',' ou tabulação.
     * Detecta automaticamente a ordem das colunas pelo cabeçalho, suportando:
     * - Nubank Conta: Data,Valor,Identificador,Descrição
     * - Nubank Cartão: date,title,amount
     * - Vintém: Data;Descrição;Categoria;Tipo;Status;Valor
     * - Outros bancos brasileiros (Inter, Itaú, BB, etc.) com ou sem cabeçalho.
     */
    fun parsearCsv(conteudo: String): List<Lancamento> {
        val linhas = conteudo.removePrefix("\uFEFF")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (linhas.isEmpty()) return emptyList()

        val primeiraLinha = linhas.first()
        val separador = detectarSeparadorCsv(primeiraLinha)
        val primeiraCols = dividirLinhaCsv(primeiraLinha, separador)
        val primeiraColsNorm = primeiraCols.map { normalizarCabecalho(it) }

        val temCabecalho = primeiraColsNorm.any { col ->
            col in setOf(
                "data", "date", "dt", "data lancamento", "data transacao",
                "valor", "amount", "value", "valor (r$)", "quantia",
                "descricao", "title", "titulo", "historico", "estabelecimento", "memo"
            )
        }

        var idxData = -1
        var idxValor = -1
        var idxDescricao = -1
        var idxCategoria = -1
        var idxTipo = -1
        var idxStatus = -1
        var isNubankCartao = false

        if (temCabecalho) {
            idxData = primeiraColsNorm.indexOfFirst { it == "data" || it == "date" || it.startsWith("data ") || it == "dt" }
            idxValor = primeiraColsNorm.indexOfFirst { it == "valor" || it == "amount" || it == "value" || it.startsWith("valor") || it == "quantia" }
            idxDescricao = primeiraColsNorm.indexOfFirst {
                it == "descricao" || it == "title" || it == "titulo" ||
                    it == "historico" || it == "estabelecimento" || it == "memo" || it == "lancamento"
            }
            idxCategoria = primeiraColsNorm.indexOfFirst { it == "categoria" || it == "category" }
            idxTipo = primeiraColsNorm.indexOfFirst { it == "tipo" || it == "type" }
            idxStatus = primeiraColsNorm.indexOfFirst { it == "status" || it == "situacao" }
            isNubankCartao = primeiraColsNorm.contains("date") &&
                primeiraColsNorm.contains("title") &&
                primeiraColsNorm.contains("amount")
        }

        val linhasDados = if (temCabecalho) linhas.drop(1) else linhas
        val resultado = mutableListOf<Lancamento>()

        linhasDados.forEach { linha ->
            val cols = dividirLinhaCsv(linha, separador)
            if (cols.size < 2) return@forEach

            // Data
            val dataBruta = if (idxData in cols.indices) {
                cols[idxData]
            } else {
                cols.firstOrNull { normalizarDataFlexivel(it) != null }.orEmpty()
            }
            val data = normalizarDataFlexivel(dataBruta) ?: FormatadorFinanceiro.dataHojeFormatada()

            // Valor
            val valorRaw = if (idxValor in cols.indices) {
                cols[idxValor]
            } else {
                cols.lastOrNull { parseValorFlexivelComSinal(it) != null } ?: return@forEach
            }
            val valorSigned = parseValorFlexivelComSinal(valorRaw) ?: return@forEach
            if (valorSigned == 0.0) return@forEach

            // Descrição
            val descricaoBruta = if (idxDescricao in cols.indices) {
                cols[idxDescricao]
            } else {
                cols.filterIndexed { i, v ->
                    i != idxData && i != idxValor && normalizarDataFlexivel(v) == null && parseValorFlexivelComSinal(v) == null
                }.maxByOrNull { it.length }.orEmpty()
            }
            val descricao = descricaoBruta.trim().ifEmpty { "Importado CSV" }

            // Tipo (Receita vs Despesa)
            val tipoCol = if (idxTipo in cols.indices) cols[idxTipo].trim() else ""
            val tipo = when {
                tipoCol.equals("Receita", true) || tipoCol.equals("Crédito", true) || tipoCol.equals("Credito", true) -> "Receita"
                tipoCol.equals("Despesa", true) || tipoCol.equals("Débito", true) || tipoCol.equals("Debito", true) -> "Despesa"
                isNubankCartao -> if (valorSigned >= 0) "Despesa" else "Receita"
                valorSigned > 0 -> "Receita"
                else -> "Despesa"
            }

            // Categoria
            val catCol = if (idxCategoria in cols.indices) cols[idxCategoria].trim() else ""
            val categoria = if (catCol.isNotBlank()) catCol else inferirCategoria(descricao, tipo)

            // Status
            val statusCol = if (idxStatus in cols.indices) cols[idxStatus].trim() else "Pago"
            val pago = !statusCol.equals("Pendente", true)

            resultado.add(
                Lancamento(
                    valor = abs(valorSigned),
                    descricao = descricao,
                    data = data,
                    tipo = tipo,
                    categoria = categoria,
                    pago = pago
                )
            )
        }
        return resultado
    }

    private fun detectarSeparadorCsv(linha: String): Char {
        val pontoVirgula = linha.count { it == ';' }
        val virgula = linha.count { it == ',' }
        val tab = linha.count { it == '\t' }
        return when {
            tab > pontoVirgula && tab > virgula -> '\t'
            pontoVirgula >= virgula && pontoVirgula > 0 -> ';'
            else -> ','
        }
    }

    private fun dividirLinhaCsv(linha: String, separador: Char): List<String> {
        val resultado = mutableListOf<String>()
        val atual = StringBuilder()
        var entreAspas = false
        var i = 0
        while (i < linha.length) {
            val c = linha[i]
            when {
                c == '"' -> {
                    if (entreAspas && i + 1 < linha.length && linha[i + 1] == '"') {
                        atual.append('"')
                        i++
                    } else {
                        entreAspas = !entreAspas
                    }
                }
                c == separador && !entreAspas -> {
                    resultado.add(atual.toString().trim())
                    atual.clear()
                }
                else -> atual.append(c)
            }
            i++
        }
        resultado.add(atual.toString().trim())
        return resultado
    }

    private fun normalizarCabecalho(texto: String): String {
        val lower = texto.trim().lowercase(Locale.ROOT)
        return lower
            .replace("á", "a").replace("à", "a").replace("â", "a").replace("ã", "a")
            .replace("é", "e").replace("ê", "e")
            .replace("í", "i")
            .replace("ó", "o").replace("ô", "o").replace("õ", "o")
            .replace("ú", "u")
            .replace("ç", "c")
    }

    private fun normalizarDataFlexivel(texto: String): String? {
        val limpo = texto.trim()
        if (FormatadorFinanceiro.parseData(limpo) != null) return limpo
        // Suporte a ISO yyyy-MM-dd (ex: 2026-12-01 usado no CSV de cartão do Nubank)
        val isoMatch = Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(limpo)
        if (isoMatch != null) {
            val ano = isoMatch.groupValues[1].toIntOrNull() ?: return null
            val mes = isoMatch.groupValues[2].toIntOrNull() ?: return null
            val dia = isoMatch.groupValues[3].toIntOrNull() ?: return null
            if (dia in 1..31 && mes in 1..12) {
                return FormatadorFinanceiro.formatarData(dia, mes, ano)
            }
        }
        return null
    }

    private fun inferirCategoria(descricao: String, tipo: String): String {
        val lower = normalizarCabecalho(descricao)
        return when {
            lower.contains("rdb") || lower.contains("cdb") || lower.contains("invest") || lower.contains("tesouro") -> "Investimentos"
            tipo == "Receita" && (lower.contains("salario") || lower.contains("pagamento folha")) -> "Salário"
            tipo == "Receita" -> "Outros"
            lower.contains("ifood") || lower.contains("mercado") || lower.contains("padaria") ||
                lower.contains("restaurante") || lower.contains("lanchonete") -> "Alimentação"
            lower.contains("uber") || lower.contains("99") || lower.contains("posto") ||
                lower.contains("combustivel") -> "Transporte"
            lower.contains("farmacia") || lower.contains("drogaria") || lower.contains("clinica") -> "Saúde"
            lower.contains("aluguel") || lower.contains("energia") || lower.contains("agua") ||
                lower.contains("condominio") -> "Moradia"
            lower.contains("netflix") || lower.contains("spotify") || lower.contains("amazon prime") -> "Assinaturas"
            else -> "Outros"
        }
    }

    /**
     * Faz parsing de XLS em formato SpreadsheetML (XML), HTML-table (.xls exportado pelo app) ou TSV.
     */
    fun parsearXlsTexto(conteudo: String): List<Lancamento> {
        val limpo = conteudo.trim()
        if (limpo.isEmpty()) return emptyList()

        // 1. HTML Table (.xls gerado por Excel/Vintem)
        if (limpo.contains("<tr", ignoreCase = true) && limpo.contains("<td", ignoreCase = true)) {
            val linhasHtml = Regex("""<tr[^>]*>(.*?)</tr>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(limpo)
                .map { tr ->
                    Regex("""<t[dh][^>]*>(.*?)</t[dh]>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                        .findAll(tr.groupValues[1])
                        .map { cell -> cell.groupValues[1].replace(Regex("<[^>]+>"), "").trim() }
                        .joinToString(";")
                }
                .joinToString("\n")
            return parsearCsv(linhasHtml)
        }

        // 2. XML SpreadsheetML 2003
        if (limpo.contains("<Row", ignoreCase = true) && limpo.contains("<Data", ignoreCase = true)) {
            val linhasXml = Regex("""<Row[^>]*>(.*?)</Row>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(limpo)
                .map { row ->
                    Regex("""<Data[^>]*>(.*?)</Data>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                        .findAll(row.groupValues[1])
                        .map { it.groupValues[1].trim() }
                        .joinToString(";")
                }
                .joinToString("\n")
            return parsearCsv(linhasXml)
        }

        // 3. Fallback: TSV ou CSV
        val normalizado = if (limpo.contains('\t')) limpo.replace('\t', ';') else limpo
        return parsearCsv(normalizado)
    }

    private fun parseValorFlexivel(texto: String): Double? {
        return parseValorFlexivelComSinal(texto)?.let { abs(it) }
    }

    private fun parseValorFlexivelComSinal(texto: String): Double? {
        val limpo = texto
            .replace("R$", "", ignoreCase = true)
            .replace("\u00A0", "")
            .replace(" ", "")
            .trim()
        if (limpo.isEmpty()) return null

        val normalizado = when {
            limpo.contains(",") && limpo.contains(".") -> {
                if (limpo.lastIndexOf(',') > limpo.lastIndexOf('.')) {
                    limpo.replace(".", "").replace(",", ".")
                } else {
                    limpo.replace(",", "")
                }
            }
            limpo.contains(",") -> limpo.replace(",", ".")
            else -> limpo
        }
        return normalizado.toDoubleOrNull()
    }

    // ========================
    // GERADORES DE EXPORTAÇÃO
    // ========================

    fun gerarConteudoCsv(lancamentos: List<Lancamento>): String {
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("Data;Descrição;Categoria;Tipo;Status;Valor")
        lancamentos.forEach { item ->
            val status = if (item.pago) "Pago" else "Pendente"
            val valorStr = String.format(Locale.forLanguageTag("pt-BR"), "%.2f", item.valor)
            val descSegura = item.descricao.replace(";", ",")
            sb.appendLine("${item.data};$descSegura;${item.categoria};${item.tipo};$status;$valorStr")
        }
        return sb.toString()
    }

    fun gerarConteudoXls(lancamentos: List<Lancamento>): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""  <Worksheet ss:Name="Vintem">""")
        sb.appendLine("""    <Table>""")
        sb.appendLine("""      <Row><Cell><Data ss:Type="String">Data</Data></Cell><Cell><Data ss:Type="String">Descrição</Data></Cell><Cell><Data ss:Type="String">Categoria</Data></Cell><Cell><Data ss:Type="String">Tipo</Data></Cell><Cell><Data ss:Type="String">Status</Data></Cell><Cell><Data ss:Type="String">Valor</Data></Cell></Row>""")
        lancamentos.forEach { item ->
            val status = if (item.pago) "Pago" else "Pendente"
            val descXml = escaparXml(item.descricao)
            val catXml = escaparXml(item.categoria)
            sb.appendLine(
                """      <Row><Cell><Data ss:Type="String">${item.data}</Data></Cell><Cell><Data ss:Type="String">$descXml</Data></Cell><Cell><Data ss:Type="String">$catXml</Data></Cell><Cell><Data ss:Type="String">${item.tipo}</Data></Cell><Cell><Data ss:Type="String">$status</Data></Cell><Cell><Data ss:Type="Number">${String.format(Locale.US, "%.2f", item.valor)}</Data></Cell></Row>"""
            )
        }
        sb.appendLine("""    </Table>""")
        sb.appendLine("""  </Worksheet>""")
        sb.appendLine("""</Workbook>""")
        return sb.toString()
    }

    private fun escaparXml(texto: String): String = texto
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    fun exportarCsv(context: Context, lancamentos: List<Lancamento>): File {
        val dir = File(context.filesDir, "relatorios").apply { mkdirs() }
        val file = File(dir, "relatorio_vintem.csv")
        file.writeText(gerarConteudoCsv(lancamentos), Charsets.UTF_8)
        return file
    }

    fun exportarXls(context: Context, lancamentos: List<Lancamento>): File {
        val dir = File(context.filesDir, "relatorios").apply { mkdirs() }
        val file = File(dir, "relatorio_vintem.xls")
        file.writeText(gerarConteudoXls(lancamentos), Charsets.UTF_8)
        return file
    }

    fun exportarPdf(context: Context, lancamentos: List<Lancamento>): File {
        val dir = File(context.filesDir, "relatorios").apply { mkdirs() }
        val file = File(dir, "relatorio_vintem.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val tituloPaint = Paint().apply {
            color = Color.rgb(14, 124, 102)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10f
            isAntiAlias = true
        }
        val headerRightPaint = Paint(headerPaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val valorRightPaint = Paint(rowPaint).apply {
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        val totalReceitas = lancamentos.filter { it.tipo == "Receita" }.sumOf { it.valor }
        val totalDespesas = lancamentos.filter { it.tipo == "Despesa" }.sumOf { it.valor }
        val saldo = totalReceitas - totalDespesas

        var y = 48f
        canvas.drawText("Vintém - Relatório Financeiro", 36f, y, tituloPaint)
        y += 20f
        canvas.drawText(
            "Gerado em ${FormatadorFinanceiro.dataHojeFormatada()} • ${lancamentos.size} lançamento(s)",
            36f,
            y,
            subPaint
        )
        y += 22f
        canvas.drawText(
            "Receitas: ${FormatadorFinanceiro.formatarMoeda(totalReceitas)}   |   Despesas: ${FormatadorFinanceiro.formatarMoeda(totalDespesas)}   |   Saldo: ${FormatadorFinanceiro.formatarMoeda(saldo)}",
            36f,
            y,
            headerPaint
        )
        y += 14f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 20f

        fun desenharCabecalhoTabela() {
            canvas.drawText("Data", 36f, y, headerPaint)
            canvas.drawText("Descrição", 104f, y, headerPaint)
            canvas.drawText("Categoria", 285f, y, headerPaint)
            canvas.drawText("Status", 380f, y, headerPaint)
            canvas.drawText("Valor", pageWidth - 36f, y, headerRightPaint)
            y += 8f
            canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
            y += 16f
        }

        desenharCabecalhoTabela()

        lancamentos.forEach { item ->
            if (y > pageHeight - 48f) {
                doc.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
                desenharCabecalhoTabela()
            }

            val prefixo = if (item.tipo == "Receita") "+" else "-"
            canvas.drawText(item.data, 36f, y, rowPaint)
            canvas.drawText(item.descricao.take(28), 104f, y, rowPaint)
            canvas.drawText(item.categoria.take(15), 285f, y, rowPaint)
            canvas.drawText(if (item.pago) "Pago" else "Pendente", 380f, y, rowPaint)
            canvas.drawText("$prefixo ${FormatadorFinanceiro.formatarMoeda(item.valor)}", pageWidth - 36f, y, valorRightPaint)
            y += 18f
        }

        doc.finishPage(page)
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun compartilharArquivo(context: Context, arquivo: File, mimeType: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            arquivo
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Relatório Financeiro - Vintém")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Exportar relatório"))
    }
}
