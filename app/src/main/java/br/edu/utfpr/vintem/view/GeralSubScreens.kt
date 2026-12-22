package br.edu.utfpr.vintem.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.model.ResumoMensal
import br.edu.utfpr.vintem.ui.theme.AmberWarning
import br.edu.utfpr.vintem.ui.theme.ChartCategoryColors
import br.edu.utfpr.vintem.ui.theme.DespesaRed
import br.edu.utfpr.vintem.ui.theme.ReceitaGreen
import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import br.edu.utfpr.vintem.util.MesAno
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

// ==================================================
// 1. GRÁFICOS (Pizza por Categoria + Barras Mensais)
// ==================================================
@Composable
fun GraficosSubScreen(
    mesSelecionado: MesAno,
    onMesAnterior: () -> Unit,
    onProximoMes: () -> Unit,
    lancamentos: List<Lancamento>,
    resumoMensal: List<ResumoMensal>
) {
    val despesasMes = remember(lancamentos, mesSelecionado) {
        lancamentos
            .filter { it.tipo == "Despesa" && it.pago && it.categoria != "Transferência" && mesSelecionado.pertenceAoMes(it.data) }
            .groupBy { it.categoria }
            .mapValues { (_, list) -> list.sumOf { it.valor } }
            .entries
            .sortedByDescending { it.value }
    }
    val totalDespesas = despesasMes.sumOf { it.value }
    val ultimosMeses = remember(resumoMensal) { resumoMensal.take(6).reversed() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Despesas por Categoria",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onMesAnterior, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Anterior")
                            }
                            Text(
                                text = mesSelecionado.chaveMesAno(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = onProximoMes, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Próximo")
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (despesasMes.isEmpty() || totalDespesas <= 0.0) {
                        Text(
                            text = "Nenhuma despesa registrada em ${mesSelecionado.tituloCompleto()}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(152.dp)) {
                                var startAngle = -90f
                                despesasMes.forEachIndexed { idx, entry ->
                                    val sweep = ((entry.value / totalDespesas) * 360.0).toFloat()
                                    drawArc(
                                        color = ChartCategoryColors[idx % ChartCategoryColors.size],
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = 26.dp.toPx(), cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = FormatadorFinanceiro.formatarMoeda(totalDespesas),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        despesasMes.forEachIndexed { idx, entry ->
                            val cor = ChartCategoryColors[idx % ChartCategoryColors.size]
                            val pct = ((entry.value / totalDespesas) * 100.0).roundToInt()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(cor)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(entry.key, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${FormatadorFinanceiro.formatarMoeda(entry.value)} ($pct%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Receitas × Despesas (Mensal)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendaCor("Receitas", ReceitaGreen)
                        LegendaCor("Despesas", DespesaRed)
                    }
                    Spacer(Modifier.height(16.dp))

                    if (ultimosMeses.isEmpty()) {
                        Text(
                            text = "Adicione lançamentos para visualizar a evolução mensal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxValor = ultimosMeses.maxOf { max(it.totalReceita, it.totalDespesa) }.coerceAtLeast(1.0)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            val grupoLargura = size.width / ultimosMeses.size
                            val barraLargura = (grupoLargura * 0.28f).coerceAtMost(28.dp.toPx())
                            val espaco = 4.dp.toPx()

                            ultimosMeses.forEachIndexed { idx, item ->
                                val centroX = grupoLargura * idx + grupoLargura / 2f
                                val hRec = ((item.totalReceita / maxValor) * size.height).toFloat()
                                val hDes = ((item.totalDespesa / maxValor) * size.height).toFloat()

                                drawRoundRect(
                                    color = ReceitaGreen,
                                    topLeft = Offset(centroX - barraLargura - espaco / 2f, size.height - hRec),
                                    size = Size(barraLargura, hRec),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                drawRoundRect(
                                    color = DespesaRed,
                                    topLeft = Offset(centroX + espaco / 2f, size.height - hDes),
                                    size = Size(barraLargura, hDes),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            ultimosMeses.forEach { item ->
                                val rotuloCurto = if (item.mesAno.length == 7) {
                                    "${item.mesAno.take(2)}/${item.mesAno.takeLast(2)}"
                                } else item.mesAno.take(5)
                                Text(
                                    text = rotuloCurto,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendaCor(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

// ==================================================
// 2. MEU DESEMPENHO
// ==================================================
@Composable
fun MeuDesempenhoSubScreen(
    mesSelecionado: MesAno,
    lancamentos: List<Lancamento>,
    objetivos: List<Objetivo>
) {
    val doMes = remember(lancamentos, mesSelecionado) {
        lancamentos.filter { mesSelecionado.pertenceAoMes(it.data) && it.categoria != "Transferência" }
    }
    val doMesPagos = remember(doMes) {
        doMes.filter { it.pago }
    }
    val receitas = doMesPagos.filter { it.tipo == "Receita" }.sumOf { it.valor }
    val despesas = doMesPagos.filter { it.tipo == "Despesa" }.sumOf { it.valor }
    val despesasLista = doMesPagos.filter { it.tipo == "Despesa" }
    val taxaPoupanca = if (receitas > 0) ((receitas - despesas) / receitas * 100.0).coerceIn(-100.0, 100.0) else 0.0
    val pagosEmDia = if (doMes.isNotEmpty()) (doMes.count { it.pago }.toDouble() / doMes.size * 100.0) else 100.0
    val ticketMedio = if (despesasLista.isNotEmpty()) despesas / despesasLista.size else 0.0
    val maiorCategoria = despesasLista
        .groupBy { it.categoria }
        .maxByOrNull { (_, itens) -> itens.sumOf { it.valor } }

    // Score financeiro (0 a 100)
    val score = remember(receitas, despesas, pagosEmDia, objetivos) {
        var pts = 50
        if (receitas > 0 && despesas <= receitas) pts += 20
        if (taxaPoupanca >= 20.0) pts += 15 else if (taxaPoupanca >= 10.0) pts += 8
        if (pagosEmDia >= 90.0) pts += 10 else if (pagosEmDia < 70.0) pts -= 15
        if (objetivos.isNotEmpty()) pts += 5
        if (despesas > receitas && receitas > 0) pts -= 25
        pts.coerceIn(0, 100)
    }

    val corScore = when {
        score >= 75 -> ReceitaGreen
        score >= 50 -> AmberWarning
        else -> DespesaRed
    }
    val nivelScore = when {
        score >= 80 -> "Excelente controle!"
        score >= 60 -> "Bom caminho"
        score >= 40 -> "Atenção ao orçamento"
        else -> "Momento de ajustes"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.size(86.dp)) {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = corScore,
                                startAngle = -90f,
                                sweepAngle = (score / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$score",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = corScore
                        )
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saúde Financeira",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = nivelScore,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Referência: ${mesSelecionado.tituloCompleto()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IndicadorCard(
                    titulo = "Taxa de Poupança",
                    valor = "${taxaPoupanca.roundToInt()}%",
                    cor = if (taxaPoupanca >= 0) ReceitaGreen else DespesaRed,
                    modifier = Modifier.weight(1f)
                )
                IndicadorCard(
                    titulo = "Pagos em Dia",
                    valor = "${pagosEmDia.roundToInt()}%",
                    cor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IndicadorCard(
                    titulo = "Ticket Médio",
                    valor = FormatadorFinanceiro.formatarMoeda(ticketMedio),
                    cor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IndicadorCard(
                    titulo = "Maior Gasto",
                    valor = maiorCategoria?.key ?: "—",
                    cor = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resumo e dicas", fontWeight = FontWeight.Bold)
                    val dica = when {
                        doMes.isEmpty() -> "Registre suas receitas e despesas de ${mesSelecionado.nomeMes()} para gerar análises detalhadas."
                        despesas > receitas -> "Suas despesas superaram as receitas neste mês. Revise a categoria \"${maiorCategoria?.key ?: "Outros"}\"."
                        taxaPoupanca < 20.0 -> "Você está no positivo! Tente reservar ao menos 20% das receitas para seus objetivos."
                        else -> "Ótimo desempenho! Você poupou ${taxaPoupanca.roundToInt()}% neste mês."
                    }
                    Text(dica, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun IndicadorCard(
    titulo: String,
    valor: String,
    cor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==================================================
// 3. CALENDÁRIO FINANCEIRO
// ==================================================
@Composable
fun CalendarioSubScreen(
    mesSelecionado: MesAno,
    onMesAnterior: () -> Unit,
    onProximoMes: () -> Unit,
    lancamentos: List<Lancamento>,
    onEditarLancamento: (Lancamento) -> Unit = {}
) {
    val cal = remember(mesSelecionado) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, mesSelecionado.ano)
            set(Calendar.MONTH, mesSelecionado.mes - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val diasNoMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val primeiroDiaSemana = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Domingo

    var diaSelecionado by remember(mesSelecionado) {
        val hoje = Calendar.getInstance()
        val isMesAtual = hoje.get(Calendar.MONTH) + 1 == mesSelecionado.mes &&
            hoje.get(Calendar.YEAR) == mesSelecionado.ano
        mutableIntStateOf(if (isMesAtual) hoje.get(Calendar.DAY_OF_MONTH) else 1)
    }

    val lancamentosPorDia = remember(lancamentos, mesSelecionado) {
        lancamentos
            .filter { mesSelecionado.pertenceAoMes(it.data) }
            .groupBy { FormatadorFinanceiro.parseData(it.data)?.first ?: 0 }
    }

    val lancamentosDoDia = lancamentosPorDia[diaSelecionado].orEmpty()
    val diasSemana = listOf("D", "S", "T", "Q", "Q", "S", "S")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onMesAnterior) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Mês anterior")
                        }
                        Text(
                            text = mesSelecionado.tituloCompleto(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onProximoMes) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Próximo mês")
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        diasSemana.forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val totalCelulas = primeiroDiaSemana + diasNoMes
                    val linhas = (totalCelulas + 6) / 7

                    for (linha in 0 until linhas) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            for (col in 0 until 7) {
                                val indice = linha * 7 + col
                                val dia = indice - primeiroDiaSemana + 1
                                if (dia in 1..diasNoMes) {
                                    val itensDia = lancamentosPorDia[dia].orEmpty()
                                    val temReceita = itensDia.any { it.tipo == "Receita" }
                                    val temDespesa = itensDia.any { it.tipo == "Despesa" }
                                    val temPendencia = itensDia.any { !it.pago }
                                    val selecionado = dia == diaSelecionado

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selecionado) MaterialTheme.colorScheme.primary
                                                else androidx.compose.ui.graphics.Color.Transparent
                                            )
                                            .clickable { diaSelecionado = dia }
                                            .padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "$dia",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selecionado) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (temReceita) {
                                                Box(Modifier.size(5.dp).clip(CircleShape).background(ReceitaGreen))
                                            }
                                            if (temDespesa) {
                                                Box(Modifier.size(5.dp).clip(CircleShape).background(DespesaRed))
                                            }
                                            if (temPendencia) {
                                                Box(Modifier.size(5.dp).clip(CircleShape).background(AmberWarning))
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Lançamentos de ${FormatadorFinanceiro.formatarData(diaSelecionado, mesSelecionado.mes, mesSelecionado.ano)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (lancamentosDoDia.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Nenhum lançamento neste dia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(lancamentosDoDia, key = { it.id }) { item ->
                val isRec = item.tipo == "Receita"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditarLancamento(item) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.descricao, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${item.categoria} • ${if (item.pago) "Pago" else "Pendente"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.pago) MaterialTheme.colorScheme.onSurfaceVariant else AmberWarning
                            )
                        }
                        Text(
                            text = "${if (isRec) "+ " else "- "}${FormatadorFinanceiro.formatarMoeda(item.valor)}",
                            fontWeight = FontWeight.Bold,
                            color = if (isRec) ReceitaGreen else DespesaRed
                        )
                    }
                }
            }
        }
    }
}
