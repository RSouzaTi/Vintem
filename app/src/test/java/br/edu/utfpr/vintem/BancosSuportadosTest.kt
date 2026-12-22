package br.edu.utfpr.vintem

import br.edu.utfpr.vintem.util.BancosSuportados
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BancosSuportadosTest {

    @Test
    fun processarNotificacao_compraNubankCriaDespesaComNomeDoBanco() {
        val result = BancosSuportados.processarNotificacaoBancaria(
            packageName = "com.nu.production",
            titulo = "Compra no crédito aprovada",
            texto = "Compra de R$ 49,90 aprovada em Supermercado Bom Preco",
            pacotesAtivos = BancosSuportados.pacotesPadrao
        )
        assertNotNull(result)
        assertEquals("Despesa", result!!.tipo)
        assertEquals(49.90, result.valor, 0.001)
        assertEquals("Alimentação", result.categoria)
        assertTrue(result.descricao.contains("Supermercado Bom Preco"))
        assertTrue(result.descricao.contains("Nubank"))
    }

    @Test
    fun processarNotificacao_pixRecebidoInterCriaReceita() {
        val result = BancosSuportados.processarNotificacaoBancaria(
            packageName = "br.com.intermedium",
            titulo = "Pix recebido",
            texto = "Você recebeu um Pix de R$ 320,00 de Maria Silva",
            pacotesAtivos = BancosSuportados.pacotesPadrao
        )
        assertNotNull(result)
        assertEquals("Receita", result!!.tipo)
        assertEquals(320.00, result.valor, 0.001)
        assertTrue(result.descricao.contains("Inter"))
    }

    @Test
    fun processarNotificacao_ignoraPropagandaEBancoDesativado() {
        val promo = BancosSuportados.processarNotificacaoBancaria(
            packageName = "com.nu.production",
            titulo = "Oferta especial",
            texto = "Você tem empréstimo pré-aprovado de R$ 5.000,00! Aproveite agora.",
            pacotesAtivos = BancosSuportados.pacotesPadrao
        )
        assertNull(promo)

        val desativado = BancosSuportados.processarNotificacaoBancaria(
            packageName = "com.nu.production",
            titulo = "Compra aprovada",
            texto = "Compra de R$ 25,00 em Padaria",
            pacotesAtivos = setOf("br.com.intermedium")
        )
        assertNull(desativado)
    }

    @Test
    fun processarNotificacao_ignoraNovoBoletoDdaECompraRecusada() {
        val boletoDda = BancosSuportados.processarNotificacaoBancaria(
            packageName = "com.nu.production",
            titulo = "Você tem um novo boleto",
            texto = "JEITTO FUNDO DE INV no valor de R$ 1.316,30 com vencimento em 10/01/2027",
            pacotesAtivos = BancosSuportados.pacotesPadrao
        )
        assertNull(boletoDda)

        val compraRecusada = BancosSuportados.processarNotificacaoBancaria(
            packageName = "com.nu.production",
            titulo = "Compra recusada",
            texto = "Compra de R$ 23,99 em Google One. Transforme seus investimentos em limite.",
            pacotesAtivos = BancosSuportados.pacotesPadrao
        )
        assertNull(compraRecusada)
    }

    @Test
    fun processarNotificacao_transferenciaRecebidaNubankCriaReceita() {
        val result = BancosSuportados.processarNotificacaoBancaria(
            packageName = "com.nu.production",
            titulo = "Transferência recebida",
            texto = "Recebemos sua transferência de R$ 1.102,03 de Empresa ABC",
            pacotesAtivos = BancosSuportados.pacotesPadrao
        )
        assertNotNull(result)
        assertEquals("Receita", result!!.tipo)
        assertEquals(1102.03, result.valor, 0.001)
    }
}
