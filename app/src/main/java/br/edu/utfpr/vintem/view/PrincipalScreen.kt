package br.edu.utfpr.vintem.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.edu.utfpr.vintem.model.CartaoCredito
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.ui.theme.*
import br.edu.utfpr.vintem.util.ConfigCardsInicio
import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import br.edu.utfpr.vintem.util.MesAno
import br.edu.utfpr.vintem.util.ModoViagemConfig
import kotlin.math.roundToInt

@Composable
fun PrincipalScreen(
    mesSelecionado: MesAno,
    onMesAnterior: () -> Unit,
    onProximoMes: () -> Unit,
    lancamentos: List<Lancamento>,
    contas: List<ContaBancaria>,
    cartoes: List<CartaoCredito>,
    objetivos: List<Objetivo>,
    configCards: ConfigCardsInicio = ConfigCardsInicio(),
    modoViagem: ModoViagemConfig = ModoViagemConfig(),
    orcamentos: Map<String, Double> = emptyMap(),
    ocultarValores: Boolean = false,
    onToggleVisibilidade: () -> Unit = {},
    onMarcarPago: (Lancamento) -> Unit,
    onAbrirTransacoesPendentes: () -> Unit,
    onAdicionarConta: () -> Unit,
    onAdicionarCartao: () -> Unit,
    onDefinirObjetivos: () -> Unit,
    onAbrirPlanejamento: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lancamentosDoMes = remember(lancamentos, mesSelecionado) {
        lancamentos.filter { mesSelecionado.pertenceAoMes(it.data) }
    }

    val receitasMes = remember(lancamentosDoMes) {
        lancamentosDoMes
            .filter { it.tipo == "Receita" && it.pago && it.categoria != "Transferência" }
            .sumOf { it.valor }
    }
    val despesasMes = remember(lancamentosDoMes) {
        lancamentosDoMes
            .filter { it.tipo == "Despesa" && it.pago && it.categoria != "Transferência" }
            .sumOf { it.valor }
    }
    val saldoMes = receitasMes - despesasMes

    val pendenciasMes = remember(lancamentosDoMes) {
        lancamentosDoMes.filter { !it.pago }
    }
    val outrasPendencias = remember(lancamentos, mesSelecionado) {
        lancamentos.filter { !it.pago && !mesSelecionado.pertenceAoMes(it.data) }
    }

    val despesasPorCategoria = remember(lancamentosDoMes) {
        lancamentosDoMes
            .filter { it.tipo == "Despesa" && it.pago && it.categoria != "Transferência" }
            .groupBy { it.categoria }
            .mapValues { (_, itens) -> itens.sumOf { it.valor } }
            .entries
            .sortedByDescending { it.value }
    }

    val alertasOrcamento = remember(orcamentos, despesasPorCategoria) {
        val gastosMap = despesasPorCategoria.associate { it.key to it.value }
        orcamentos.entries.mapNotNull { (cat, limite) ->
            val gasto = gastosMap[cat] ?: 0.0
            val pct = if (limite > 0) (gasto / limite * 100.0).roundToInt() else 0
            if (pct >= 80) Triple(cat, gasto, limite) else null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (modoViagem.ativo) {
            item(key = "banner_viagem") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FlightTakeoff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Modo Viagem ativo${if (modoViagem.destino.isNotBlank()) " • ${modoViagem.destino}" else ""}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "1 ${modoViagem.moeda} = ${FormatadorFinanceiro.formatarMoeda(modoViagem.cotacao)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (alertasOrcamento.isNotEmpty()) {
            item(key = "alerta_orcamento") {
                val (cat, gasto, limite) = alertasOrcamento.first()
                val excedido = gasto >= limite
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (excedido) DespesaRed.copy(alpha = 0.14f) else AmberWarning.copy(alpha = 0.16f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (excedido) DespesaRed else AmberWarning
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (excedido) "Orçamento de $cat excedido!" else "Atenção ao orçamento de $cat",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (excedido) DespesaRed else AmberWarning
                            )
                            Text(
                                text = "${formatarOcultavel(gasto, ocultarValores)} de ${formatarOcultavel(limite, ocultarValores)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        TextButton(onClick = onAbrirPlanejamento) {
                            Text("Ver")
                        }
                    }
                }
            }
        }

        if (configCards.mostrarResumoMes) {
            item(key = "card_resumo_mes") {
                ResumoMesCard(
                    mesSelecionado = mesSelecionado,
                    saldoMes = saldoMes,
                    receitasMes = receitasMes,
                    despesasMes = despesasMes,
                    ocultarValores = ocultarValores,
                    onToggleVisibilidade = onToggleVisibilidade,
                    onMesAnterior = onMesAnterior,
                    onProximoMes = onProximoMes
                )
            }
        }

        if (configCards.mostrarPendencias) {
            item(key = "card_pendencias") {
                PendenciasCard(
                    pendenciasMes = pendenciasMes,
                    outrasPendenciasCount = outrasPendencias.size,
                    ocultarValores = ocultarValores,
                    onMarcarPago = onMarcarPago,
                    onVerTodas = onAbrirTransacoesPendentes
                )
            }
        }

        if (configCards.mostrarContas) {
            item(key = "card_contas") {
                ContasCard(
                    contas = contas,
                    lancamentos = lancamentos,
                    ocultarValores = ocultarValores,
                    onAdicionarConta = onAdicionarConta
                )
            }
        }

        if (configCards.mostrarCartoes) {
            item(key = "card_cartoes") {
                CartoesCreditoCard(
                    cartoes = cartoes,
                    ocultarValores = ocultarValores,
                    onAdicionarCartao = onAdicionarCartao
                )
            }
        }

        if (configCards.mostrarGraficoCategorias) {
            item(key = "card_grafico_categorias") {
                DespesasPorCategoriaCard(
                    mesSelecionado = mesSelecionado,
                    despesasPorCategoria = despesasPorCategoria,
                    ocultarValores = ocultarValores
                )
            }
        }

        if (configCards.mostrarObjetivos) {
            item(key = "card_objetivos") {
                ObjetivosBannerCard(
                    objetivos = objetivos,
                    ocultarValores = ocultarValores,
                    onDefinirObjetivos = onDefinirObjetivos,
                    onAbrirPlanejamento = onAbrirPlanejamento
                )
            }
        }
    }
}

private fun formatarOcultavel(valor: Double, ocultar: Boolean): String =
    if (ocultar) "R$ •••••" else FormatadorFinanceiro.formatarMoeda(valor)

@Composable
private fun ResumoMesCard(
    mesSelecionado: MesAno,
    saldoMes: Double,
    receitasMes: Double,
    despesasMes: Double,
    ocultarValores: Boolean,
    onToggleVisibilidade: () -> Unit,
    onMesAnterior: () -> Unit,
    onProximoMes: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = VerdeEnseada),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMesAnterior,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Mês anterior",
                            tint = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = mesSelecionado.tituloCompleto(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(
                        onClick = onProximoMes,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Próximo mês",
                            tint = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = onToggleVisibilidade,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (ocultarValores) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (ocultarValores) "Mostrar valores" else "Ocultar valores",
                        tint = Color.White
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Saldo do mês",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = formatarOcultavel(saldoMes, ocultarValores),
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniCardResumoMes(
                    titulo = "Receitas",
                    valorTexto = formatarOcultavel(receitasMes, ocultarValores),
                    icon = Icons.Default.ArrowUpward,
                    iconTint = Color(0xFFBBF7D0),
                    modifier = Modifier.weight(1f)
                )
                MiniCardResumoMes(
                    titulo = "Despesas",
                    valorTexto = formatarOcultavel(despesasMes, ocultarValores),
                    icon = Icons.Default.ArrowDownward,
                    iconTint = Color(0xFFFECACA),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MiniCardResumoMes(
    titulo: String,
    valorTexto: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    var tamanhoFonte by remember(valorTexto) {
        mutableStateOf(
            when {
                valorTexto.length >= 14 -> 11.5.sp
                valorTexto.length >= 11 -> 13.sp
                else -> 14.5.sp
            }
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = titulo,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = valorTexto,
                color = Color.White,
                fontSize = tamanhoFonte,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (result.hasVisualOverflow && tamanhoFonte.value > 9.5f) {
                        tamanhoFonte = (tamanhoFonte.value - 0.75f).sp
                    }
                }
            )
        }
    }
}

@Composable
private fun PendenciasCard(
    pendenciasMes: List<Lancamento>,
    outrasPendenciasCount: Int,
    ocultarValores: Boolean,
    onMarcarPago: (Lancamento) -> Unit,
    onVerTodas: () -> Unit
) {
    val totalDespesasPendentes = pendenciasMes.filter { it.tipo == "Despesa" }.sumOf { it.valor }
    val totalReceitasPendentes = pendenciasMes.filter { it.tipo == "Receita" }.sumOf { it.valor }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pendências",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (pendenciasMes.isNotEmpty() || outrasPendenciasCount > 0) {
                    TextButton(onClick = onVerTodas) {
                        Text("Ver todas")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (pendenciasMes.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = ReceitaGreen
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Tudo em dia neste mês!",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        val sub = if (outrasPendenciasCount > 0) {
                            "Você tem $outrasPendenciasCount pendência(s) em outros meses."
                        } else {
                            "Desmarque \"Já foi pago\" ao lançar para acompanhar contas a vencer."
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (totalDespesasPendentes > 0) {
                        AssistChip(
                            onClick = onVerTodas,
                            label = {
                                Text("A pagar: ${formatarOcultavel(totalDespesasPendentes, ocultarValores)}")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = DespesaRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    if (totalReceitasPendentes > 0) {
                        AssistChip(
                            onClick = onVerTodas,
                            label = {
                                Text("A receber: ${formatarOcultavel(totalReceitasPendentes, ocultarValores)}")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    tint = ReceitaGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                pendenciasMes.take(3).forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.descricao,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.categoria} • ${item.data}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatarOcultavel(item.valor, ocultarValores),
                            fontWeight = FontWeight.Bold,
                            color = if (item.tipo == "Receita") ReceitaGreen else DespesaRed
                        )
                        Spacer(Modifier.width(6.dp))
                        FilledTonalIconButton(
                            onClick = { onMarcarPago(item) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Marcar como pago",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContasCard(
    contas: List<ContaBancaria>,
    lancamentos: List<Lancamento>,
    ocultarValores: Boolean,
    onAdicionarConta: () -> Unit
) {
    val saldosPorConta = remember(contas, lancamentos) {
        contas.associate { conta ->
            val mov = lancamentos
                .filter { it.contaId == conta.id && it.pago }
                .sumOf { if (it.tipo == "Receita") it.valor else -it.valor }
            conta.id to (conta.saldoInicial + mov)
        }
    }
    val saldoTotalContas = saldosPorConta.values.sum()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Contas!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onAdicionarConta) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Adicionar")
                }
            }

            if (contas.isEmpty()) {
                Text(
                    text = "Nenhuma conta bancária cadastrada ou conectada ainda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                OutlinedButton(
                    onClick = onAdicionarConta,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AddLink, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Conectar ou cadastrar conta")
                }
            } else {
                Text(
                    text = "Total em contas: ${formatarOcultavel(saldoTotalContas, ocultarValores)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                contas.forEachIndexed { index, conta ->
                    if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    val saldoAtual = saldosPorConta[conta.id] ?: conta.saldoInicial
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (conta.conectada) Icons.Default.Sync else Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = conta.nome,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (conta.conectada) {
                                        ReceitaGreen.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = if (conta.conectada) "Conectada" else "Manual",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (conta.conectada) ReceitaGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${conta.instituicao} • ${conta.tipo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatarOcultavel(saldoAtual, ocultarValores),
                            fontWeight = FontWeight.Bold,
                            color = if (saldoAtual >= 0) MaterialTheme.colorScheme.onSurface else DespesaRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartoesCreditoCard(
    cartoes: List<CartaoCredito>,
    ocultarValores: Boolean,
    onAdicionarCartao: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Cartões de Crédito",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onAdicionarCartao) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Novo")
                }
            }

            if (cartoes.isEmpty()) {
                Text(
                    text = "Acompanhe faturas, limites disponíveis e datas de vencimento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                OutlinedButton(
                    onClick = onAdicionarCartao,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AddCard, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Cadastrar cartão de crédito")
                }
            } else {
                Spacer(Modifier.height(6.dp))
                cartoes.forEachIndexed { index, cartao ->
                    if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    val uso = if (cartao.limite > 0) {
                        (cartao.faturaAtual / cartao.limite).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    val disponivel = (cartao.limite - cartao.faturaAtual).coerceAtLeast(0.0)
                    val corBarra = when {
                        uso >= 0.85f -> DespesaRed
                        uso >= 0.6f -> AmberWarning
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cartao.nome,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cartao.bandeira} • Fecha dia ${cartao.diaFechamento} • Vence dia ${cartao.diaVencimento}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Fatura atual",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatarOcultavel(cartao.faturaAtual, ocultarValores),
                                    fontWeight = FontWeight.Bold,
                                    color = DespesaRed
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { uso },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = corBarra,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Disponível: ${formatarOcultavel(disponivel, ocultarValores)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Limite: ${formatarOcultavel(cartao.limite, ocultarValores)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DespesasPorCategoriaCard(
    mesSelecionado: MesAno,
    despesasPorCategoria: List<Map.Entry<String, Double>>,
    ocultarValores: Boolean
) {
    val totalDespesas = despesasPorCategoria.sumOf { it.value }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Despesas por Categoria",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = mesSelecionado.tituloCompleto(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (despesasPorCategoria.isEmpty() || totalDespesas <= 0.0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sem despesas registradas em ${mesSelecionado.nomeMes()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(148.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(136.dp)) {
                            var anguloInicial = -90f
                            despesasPorCategoria.forEachIndexed { index, entry ->
                                val sweep = ((entry.value / totalDespesas) * 360.0).toFloat()
                                val cor = ChartCategoryColors[index % ChartCategoryColors.size]
                                drawArc(
                                    color = cor,
                                    startAngle = anguloInicial,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Butt)
                                )
                                anguloInicial += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatarOcultavel(totalDespesas, ocultarValores),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        despesasPorCategoria.take(5).forEachIndexed { index, entry ->
                            val cor = ChartCategoryColors[index % ChartCategoryColors.size]
                            val percentual = ((entry.value / totalDespesas) * 100.0).roundToInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(cor)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = entry.key,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$percentual%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun ObjetivosBannerCard(
    objetivos: List<Objetivo>,
    ocultarValores: Boolean,
    onDefinirObjetivos: () -> Unit,
    onAbrirPlanejamento: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (objetivos.isEmpty()) "Seus objetivos financeiros" else "Objetivos em andamento (${objetivos.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (objetivos.isEmpty()) {
                        Text(
                            text = "Crie metas de economia e acompanhe seu progresso mês a mês.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val totalGuardado = objetivos.sumOf { it.valorAtual }
                        val totalAlvo = objetivos.sumOf { it.valorAlvo }
                        Text(
                            text = "${formatarOcultavel(totalGuardado, ocultarValores)} de ${formatarOcultavel(totalAlvo, ocultarValores)} guardados",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onDefinirObjetivos,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VerdeEnseada,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Definir meus objetivos", fontWeight = FontWeight.Bold)
                }
                if (objetivos.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onAbrirPlanejamento,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Ver")
                    }
                }
            }
        }
    }
}
