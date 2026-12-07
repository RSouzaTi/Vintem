package br.edu.utfpr.vintem

import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import br.edu.utfpr.vintem.util.MesAno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatadorFinanceiroTest {

    @Test
    fun parseCentavos_lidaComNbspEReaisSemErro() {
        val formatadoComNbsp = "R$\u00A01.234,56"
        assertEquals(1234.56, FormatadorFinanceiro.parseCentavosParaDouble(formatadoComNbsp), 0.0001)
    }

    @Test
    fun parseCentavos_valorZeroEVazioRetornamZero() {
        assertEquals(0.0, FormatadorFinanceiro.parseCentavosParaDouble("R$\u00A00,00"), 0.0001)
        assertEquals(0.0, FormatadorFinanceiro.parseCentavosParaDouble(""), 0.0001)
        assertEquals(0.0, FormatadorFinanceiro.parseCentavosParaDouble("R$ "), 0.0001)
    }

    @Test
    fun formatarEntradaMoeda_entradaLongaNaoEstouraELimpaVazio() {
        assertEquals("", FormatadorFinanceiro.formatarEntradaMoeda(""))
        assertEquals("", FormatadorFinanceiro.formatarEntradaMoeda("R$ "))

        val grande = FormatadorFinanceiro.formatarEntradaMoeda("123456789012345")
        // Limitado a 11 dígitos -> 123456789.01
        assertEquals(123456789.01, FormatadorFinanceiro.parseCentavosParaDouble(grande), 0.0001)
    }

    @Test
    fun formatarMoeda_naoExibeZeroNegativo() {
        val formatado = FormatadorFinanceiro.formatarMoeda(-0.0001)
        assertFalse(formatado.contains("-"))
    }

    @Test
    fun mesAno_navegacaoViradaDeAnoEFiltroDeData() {
        val dez = MesAno(12, 2026)
        assertEquals(MesAno(1, 2027), dez.proximo())
        assertEquals(MesAno(11, 2026), dez.anterior())

        val jan = MesAno(1, 2026)
        assertEquals(MesAno(12, 2025), jan.anterior())

        assertEquals("Dezembro 2026", dez.tituloCompleto())
        assertEquals("12/2026", dez.chaveMesAno())
        assertTrue(dez.pertenceAoMes("04/12/2026"))
        assertFalse(dez.pertenceAoMes("04/11/2026"))
        assertNull(FormatadorFinanceiro.parseData("data-invalida"))
    }
}
