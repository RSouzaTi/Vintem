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
        assertEquals("Investimentos", contaItens[0].categoria)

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
}
