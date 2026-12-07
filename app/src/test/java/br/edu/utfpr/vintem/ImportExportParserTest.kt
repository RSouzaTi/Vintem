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
}
