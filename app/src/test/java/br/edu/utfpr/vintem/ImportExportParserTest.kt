package br.edu.utfpr.vintem

import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.util.ImportExportManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportExportParserTest {

    @Test
    fun parsearNotificacaoOuSms_detectaDespesaEReceita() {
        val despesa = ImportExportManager.parsearNotificacaoOuSms(
            "Compra aprovada no cartao de R$ 64,50 em Padaria Central em 05/12/2026"
        )
        assertNotNull(despesa)
        assertEquals(64.50, despesa!!.valor, 0.001)
        assertEquals("Despesa", despesa.tipo)
        assertEquals("Alimentação", despesa.categoria)
        assertEquals("Padaria Central", despesa.descricao)
        assertEquals("05/12/2026", despesa.data)

        val receita = ImportExportManager.parsearNotificacaoOuSms(
            "Voce recebeu um Pix de R$ 1.250,00 de Empresa XYZ"
        )
        assertNotNull(receita)
        assertEquals(1250.00, receita!!.valor, 0.001)
        assertEquals("Receita", receita.tipo)
        assertEquals("Empresa XYZ", receita.descricao)
    }

    @Test
    fun parsearOfx_extraiTransacoesReceitaEDespesa() {
        val ofx = """
            <OFX>
              <BANKMSGSRSV1>
                <STMTTRN>
                  <TRNTYPE>DEBIT
                  <DTPOSTED>20261204120000
                  <TRNAMT>-120.45
                  <MEMO>Supermercado Modelo
                </STMTTRN>
                <STMTTRN>
                  <TRNTYPE>CREDIT
                  <DTPOSTED>20261205090000
                  <TRNAMT>3500.00
                  <MEMO>Salario Mensal
                </STMTTRN>
              </BANKMSGSRSV1>
            </OFX>
        """.trimIndent()

        val lista = ImportExportManager.parsearOfx(ofx)
        assertEquals(2, lista.size)
        assertEquals("Despesa", lista[0].tipo)
        assertEquals(120.45, lista[0].valor, 0.001)
        assertEquals("04/12/2026", lista[0].data)
        assertEquals("Supermercado Modelo", lista[0].descricao)

        assertEquals("Receita", lista[1].tipo)
        assertEquals(3500.00, lista[1].valor, 0.001)
        assertEquals("05/12/2026", lista[1].data)
    }

    @Test
    fun exportarEImportarCsv_preservaLancamentos() {
        val originais = listOf(
            Lancamento(valor = 85.90, descricao = "Mercado", data = "05/12/2026", tipo = "Despesa", categoria = "Alimentação", pago = true),
            Lancamento(valor = 200.00, descricao = "Conta de Luz", data = "10/12/2026", tipo = "Despesa", categoria = "Moradia", pago = false)
        )
        val csv = ImportExportManager.gerarConteudoCsv(originais)
        val importados = ImportExportManager.parsearCsv(csv)

        assertEquals(2, importados.size)
        assertEquals("Mercado", importados[0].descricao)
        assertEquals(85.90, importados[0].valor, 0.001)
        assertTrue(importados[0].pago)

        assertEquals("Conta de Luz", importados[1].descricao)
        assertFalse(importados[1].pago)
    }

    @Test
    fun exportarEImportarXls_preservaLancamentos() {
        val originais = listOf(
            Lancamento(valor = 5000.00, descricao = "Salário", data = "01/12/2026", tipo = "Receita", categoria = "Salário", pago = true)
        )
        val xls = ImportExportManager.gerarConteudoXls(originais)
        val importados = ImportExportManager.parsearXlsTexto(xls)

        assertEquals(1, importados.size)
        assertEquals("Salário", importados[0].descricao)
        assertEquals("Receita", importados[0].tipo)
        assertEquals(5000.00, importados[0].valor, 0.001)
    }

    @Test
    fun parsearCsvNubankContaECartao_importaCorretamente() {
        val csvNubankConta = """
            Data,Valor,Identificador,Descrição
            01/12/2026,380.00,6b0f1804-030f-4ea3-8ddb-91c1d6652e62,Resgate RDB
            01/12/2026,-379.09,6b0f1828-f99e-4194-b8e7-52c907c98c7f,Transferência enviada pelo Pix - CEF MATRIZ
            05/12/2026,-183.99,6b14879d-4286-4380-b68f-225accf9cbbf,Transferência enviada pelo Pix - Ifood Pago Instituicao de Pagamento S.A.
        """.trimIndent()

        val contaItens = ImportExportManager.parsearCsv(csvNubankConta)
        assertEquals(3, contaItens.size)

        assertEquals("01/12/2026", contaItens[0].data)
        assertEquals(380.00, contaItens[0].valor, 0.001)
        assertEquals("Receita", contaItens[0].tipo)
        assertEquals("Resgate RDB", contaItens[0].descricao)
        assertEquals("Transferência", contaItens[0].categoria)

        assertEquals(379.09, contaItens[1].valor, 0.001)
        assertEquals("Despesa", contaItens[1].tipo)
        assertTrue(contaItens[1].descricao.contains("CEF MATRIZ"))

        assertEquals(183.99, contaItens[2].valor, 0.001)
        assertEquals("Despesa", contaItens[2].tipo)
        assertEquals("Alimentação", contaItens[2].categoria)

        val csvNubankCartao = """
            date,title,amount
            2026-12-03,Uber *Trip,24.50
            2026-12-04,Estorno Loja,-50.00
        """.trimIndent()

        val cartaoItens = ImportExportManager.parsearCsv(csvNubankCartao)
        assertEquals(2, cartaoItens.size)
        assertEquals("03/12/2026", cartaoItens[0].data)
        assertEquals("Despesa", cartaoItens[0].tipo)
        assertEquals("Transporte", cartaoItens[0].categoria)
        assertEquals(24.50, cartaoItens[0].valor, 0.001)

        assertEquals("04/12/2026", cartaoItens[1].data)
        assertEquals("Receita", cartaoItens[1].tipo)
        assertEquals(50.00, cartaoItens[1].valor, 0.001)
    }

    @Test
    fun antiDuplicidade_identificaItensJaExistentes() {
        val existentes = listOf(
            Lancamento(id = 1, valor = 380.00, descricao = "Resgate RDB", data = "01/12/2026", tipo = "Receita", categoria = "Investimentos")
        )
        val novos = listOf(
            Lancamento(valor = 380.00, descricao = "resgate rdb", data = "01/12/2026", tipo = "Receita", categoria = "Investimentos"),
            Lancamento(valor = 50.00, descricao = "Padaria", data = "02/12/2026", tipo = "Despesa", categoria = "Alimentação")
        )
        val duplicados = ImportExportManager.encontrarIndicesDuplicados(novos, existentes)
        assertEquals(setOf(0), duplicados)
    }

    @Test
    fun backupERestauracaoJson_preservaTodasAsEntidades() {
        val lancamentos = listOf(
            Lancamento(valor = 120.50, descricao = "Mercado \"Bom\"", data = "05/12/2026", tipo = "Despesa", categoria = "Alimentação", pago = true, tags = "Fixo,Casa")
        )
        val contas = listOf(
            br.edu.utfpr.vintem.model.ContaBancaria(nome = "Nubank", instituicao = "Nu", saldoInicial = 500.0, tipo = "Conta Corrente", conectada = true)
        )
        val cartoes = listOf(
            br.edu.utfpr.vintem.model.CartaoCredito(nome = "Roxinho", bandeira = "Mastercard", limite = 3000.0, faturaAtual = 450.0, diaFechamento = 25, diaVencimento = 5)
        )
        val objetivos = listOf(
            br.edu.utfpr.vintem.model.Objetivo(titulo = "Reserva", valorAlvo = 10000.0, valorAtual = 2500.0, prazo = "12/2027")
        )

        val json = ImportExportManager.gerarBackupJson(lancamentos, contas, cartoes, objetivos)
        val restaurado = ImportExportManager.parsearBackupJson(json)

        assertNotNull(restaurado)
        assertEquals(1, restaurado!!.lancamentos.size)
        assertEquals("Mercado \"Bom\"", restaurado.lancamentos[0].descricao)
        assertEquals("Fixo,Casa", restaurado.lancamentos[0].tags)
        assertEquals(1, restaurado.contas.size)
        assertEquals("Nubank", restaurado.contas[0].nome)
        assertEquals(1, restaurado.cartoes.size)
        assertEquals(3000.0, restaurado.cartoes[0].limite, 0.001)
        assertEquals(1, restaurado.objetivos.size)
        assertEquals("Reserva", restaurado.objetivos[0].titulo)
    }

    @Test
    fun inferirCategoria_trataMovimentacoesInternasEFidcCorretamente() {
        assertEquals("Transferência", ImportExportManager.inferirCategoria("Aplicação RDB", "Despesa"))
        assertEquals("Transferência", ImportExportManager.inferirCategoria("Resgate RDB", "Receita"))
        assertEquals(
            "Transferência",
            ImportExportManager.inferirCategoria(
                "Valor adicionado na conta por cartão de crédito - Valor adicionado para Pix no Crédito",
                "Receita"
            )
        )
        assertEquals(
            "Outros",
            ImportExportManager.inferirCategoria(
                "JEITTO FUNDO DE INVESTIMENTO EM DIREITOS CREDITORIOS GUARDIAN RESPONSABILIDADE LIMITADA",
                "Despesa"
            )
        )
        assertEquals(
            "Outros",
            ImportExportManager.inferirCategoria(
                "FACIO 4 FUNDO DE INVESTIMENTO EM DIREITOS CREDITORIOS",
                "Despesa"
            )
        )
        assertEquals("Alimentação", ImportExportManager.inferirCategoria("PANIFICADORA BAUER LTD", "Despesa"))
        assertEquals("Educação", ImportExportManager.inferirCategoria("UTFPR", "Despesa"))
        assertEquals("Educação", ImportExportManager.inferirCategoria("FIES", "Despesa"))
        assertEquals("Assinaturas", ImportExportManager.inferirCategoria("Google One", "Despesa"))
    }

    @Test
    fun parsearNotificacaoOuSms_detectaTransferenciaRecebidaEPagamentoFatura() {
        val transferenciaRecebida = ImportExportManager.parsearNotificacaoOuSms(
            "Transferência recebida - Recebemos sua transferência de R$ 1.102,03 de Ricardo"
        )
        assertNotNull(transferenciaRecebida)
        assertEquals("Receita", transferenciaRecebida!!.tipo)
        assertEquals(1102.03, transferenciaRecebida.valor, 0.001)

        val pagamentoFatura = ImportExportManager.parsearNotificacaoOuSms(
            "Fatura paga - Recebemos o pagamento da sua fatura de R$ 744,96"
        )
        assertNotNull(pagamentoFatura)
        assertEquals("Despesa", pagamentoFatura!!.tipo)
        assertEquals(744.96, pagamentoFatura.valor, 0.001)
    }

    @Test
    fun analisarLancamentosParaCorrecao_identificaTodosOsProblemasDeImportacao() {
        val lista = listOf(
            Lancamento(id = 1, valor = 1316.30, descricao = "Você tem um novo boleto - JEITTO FUNDO DE INV (Nubank)", data = "21/12/2026", tipo = "Despesa", categoria = "Investimentos"),
            Lancamento(id = 2, valor = 23.99, descricao = "Google One. Transforme seus investimentos em (Nubank)", data = "21/12/2026", tipo = "Despesa", categoria = "Investimentos"),
            Lancamento(id = 3, valor = 23.99, descricao = "Google One. Transforme seus investimentos em (Nubank)", data = "21/12/2026", tipo = "Despesa", categoria = "Investimentos"),
            Lancamento(id = 4, valor = 1102.03, descricao = "Transferência recebida - Recebemos sua transf (Nubank)", data = "18/12/2026", tipo = "Despesa", categoria = "Outros"),
            Lancamento(id = 5, valor = 392.68, descricao = "Aplicação RDB", data = "05/12/2026", tipo = "Despesa", categoria = "Investimentos"),
            Lancamento(id = 6, valor = 1000.00, descricao = "Resgate RDB", data = "06/12/2026", tipo = "Receita", categoria = "Salário"),
            Lancamento(id = 7, valor = 183.99, descricao = "Valor adicionado na conta por cartão de crédito - Valor adicionado para Pix no Crédito", data = "05/12/2026", tipo = "Receita", categoria = "Salário"),
            Lancamento(id = 8, valor = 60.00, descricao = "PostoBarricao (Nubank)", data = "18/12/2026", tipo = "Despesa", categoria = "Transporte")
        )

        val sugestoes = ImportExportManager.analisarLancamentosParaCorrecao(lista)
        assertEquals(7, sugestoes.size)
        assertEquals(br.edu.utfpr.vintem.util.TipoCorrecaoLancamento.EXCLUIR, sugestoes.first { it.lancamento.id == 1 }.acao)
        assertEquals(br.edu.utfpr.vintem.util.TipoCorrecaoLancamento.EXCLUIR, sugestoes.first { it.lancamento.id == 2 }.acao)
        assertEquals(br.edu.utfpr.vintem.util.TipoCorrecaoLancamento.EXCLUIR, sugestoes.first { it.lancamento.id == 3 }.acao)
        assertEquals(br.edu.utfpr.vintem.util.TipoCorrecaoLancamento.CORRIGIR_PARA_RECEITA, sugestoes.first { it.lancamento.id == 4 }.acao)
        assertEquals(br.edu.utfpr.vintem.util.TipoCorrecaoLancamento.MARCAR_COMO_TRANSFERENCIA, sugestoes.first { it.lancamento.id == 5 }.acao)
        assertEquals(br.edu.utfpr.vintem.util.TipoCorrecaoLancamento.MARCAR_COMO_TRANSFERENCIA, sugestoes.first { it.lancamento.id == 6 }.acao)
        assertEquals(br.edu.utfpr.vintem.util.TipoCorrecaoLancamento.MARCAR_COMO_TRANSFERENCIA, sugestoes.first { it.lancamento.id == 7 }.acao)
        assertTrue(sugestoes.none { it.lancamento.id == 8 })
    }

    @Test
    fun gerarParcelas_divideValorComCentavosEAvancaMeses() {
        val base = Lancamento(
            valor = 100.00,
            descricao = "Notebook",
            data = "31/01/2026",
            tipo = "Despesa",
            categoria = "Outros",
            pago = true
        )
        val parcelas = br.edu.utfpr.vintem.util.FormatadorFinanceiro.gerarParcelas(base, 3)
        assertEquals(3, parcelas.size)
        assertEquals("31/01/2026", parcelas[0].data)
        assertEquals("28/02/2026", parcelas[1].data)
        assertEquals("31/03/2026", parcelas[2].data)
        assertTrue(parcelas[0].pago)
        assertFalse(parcelas[1].pago)
        assertFalse(parcelas[2].pago)
        assertEquals(100.00, parcelas.sumOf { it.valor }, 0.001)
        assertEquals("Notebook (1/3)", parcelas[0].descricao)
    }
}
