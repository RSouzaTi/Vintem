package br.edu.utfpr.vintem.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.edu.utfpr.vintem.model.CartaoCredito
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.model.ResumoMensal
import br.edu.utfpr.vintem.ui.theme.AmberWarning
import br.edu.utfpr.vintem.ui.theme.DespesaRed
import br.edu.utfpr.vintem.ui.theme.ReceitaGreen
import br.edu.utfpr.vintem.ui.theme.VerdeEnseada
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import br.edu.utfpr.vintem.util.ImportExportManager
import br.edu.utfpr.vintem.util.MesAno
import br.edu.utfpr.vintem.util.SugestaoCorrecaoLancamento
import br.edu.utfpr.vintem.util.TipoCorrecaoLancamento
import kotlin.math.roundToInt

enum class FiltroTransacao(val label: String) {
    TODAS("Todas"),
    RECEITAS("Receitas"),
    DESPESAS("Despesas"),
    PENDENTES("Pendentes")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransacoesScreen(
    mesSelecionado: MesAno,
    onMesAnterior: () -> Unit,
    onProximoMes: () -> Unit,
    lancamentos: List<Lancamento>,
    tagsDisponiveis: List<String> = emptyList(),
    filtroAtual: FiltroTransacao,
    onFiltroChange: (FiltroTransacao) -> Unit,
    onAlternarPago: (Lancamento) -> Unit,
    onEditar: (Lancamento) -> Unit,
    onDeletar: (Lancamento) -> Unit,
    onDeletarEmLote: (List<Lancamento>) -> Unit = {},
    onAplicarCorrecoes: (List<SugestaoCorrecaoLancamento>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var busca by remember { mutableStateOf("") }
    var filtrarPorMes by remember { mutableStateOf(true) }
    var tagFiltro by remember { mutableStateOf<String?>(null) }
    var lancamentoParaExcluir by remember { mutableStateOf<Lancamento?>(null) }
    var modoSelecao by remember { mutableStateOf(false) }
    var idsSelecionados by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var confirmarExclusaoLote by remember { mutableStateOf(false) }
    var mostrarDialogCorrecoes by remember { mutableStateOf(false) }

    val sugestoesCorrecao = remember(lancamentos) {
        ImportExportManager.analisarLancamentosParaCorrecao(lancamentos)
    }

    val listaFiltrada = remember(lancamentos, mesSelecionado, filtrarPorMes, filtroAtual, busca, tagFiltro) {
        lancamentos.filter { item ->
            val okMes = !filtrarPorMes || mesSelecionado.pertenceAoMes(item.data)
            val okTipo = when (filtroAtual) {
                FiltroTransacao.TODAS -> true
                FiltroTransacao.RECEITAS -> item.tipo == "Receita"
                FiltroTransacao.DESPESAS -> item.tipo == "Despesa"
                FiltroTransacao.PENDENTES -> !item.pago
            }
            val tagsItem = FormatadorFinanceiro.parseTags(item.tags)
            val okTag = tagFiltro == null || tagsItem.any { it.equals(tagFiltro, ignoreCase = true) }
            val termo = busca.trim()
            val okBusca = termo.isEmpty() ||
                item.descricao.contains(termo, ignoreCase = true) ||
                item.categoria.contains(termo, ignoreCase = true) ||
                item.tags.contains(termo, ignoreCase = true)
            okMes && okTipo && okTag && okBusca
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // Seletor de mês (linha própria) + ações rápidas abaixo (sem quebrar texto em telas menores)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (filtrarPorMes) {
                IconButton(onClick = onMesAnterior, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mês anterior")
                }
                Text(
                    text = mesSelecionado.tituloCompleto(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                IconButton(onClick = onProximoMes, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Próximo mês")
                }
            } else {
                Text(
                    text = "Todos os meses",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !filtrarPorMes,
                onClick = { filtrarPorMes = !filtrarPorMes },
                label = { Text(if (filtrarPorMes) "Ver todos" else "Por mês", maxLines = 1, softWrap = false) }
            )
            FilterChip(
                selected = modoSelecao,
                onClick = {
                    modoSelecao = !modoSelecao
                    if (!modoSelecao) idsSelecionados = emptySet()
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (modoSelecao) Icons.Default.Close else Icons.Default.Checklist,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (modoSelecao) "Cancelar" else "Selecionar", maxLines = 1, softWrap = false) }
            )
        }

        if (modoSelecao) {
            Spacer(Modifier.height(8.dp))
            val selecionadosNaLista = listaFiltrada.filter { it.id in idsSelecionados }
            val todosSelecionados = listaFiltrada.isNotEmpty() && selecionadosNaLista.size == listaFiltrada.size
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${idsSelecionados.size} selecionado(s)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                idsSelecionados = if (todosSelecionados) {
                                    emptySet()
                                } else {
                                    listaFiltrada.map { it.id }.toSet()
                                }
                            }
                        ) {
                            Text(if (todosSelecionados) "Desmarcar" else "Todos")
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            enabled = idsSelecionados.isNotEmpty(),
                            onClick = { confirmarExclusaoLote = true },
                            colors = ButtonDefaults.buttonColors(containerColor = DespesaRed),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Excluir (${idsSelecionados.size})")
                        }
                    }
                }
            }
        } else if (sugestoesCorrecao.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = AmberWarning.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${sugestoesCorrecao.size} item(ns) com erro de importação",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Boletos não pagos, recusadas, duplicatas ou RDB.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    TextButton(onClick = { mostrarDialogCorrecoes = true }) {
                        Text("Corrigir", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = busca,
            onValueChange = { busca = it },
            placeholder = { Text("Buscar por descrição ou categoria...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (busca.isNotEmpty()) {
                    IconButton(onClick = { busca = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FiltroTransacao.entries) { filtro ->
                FilterChip(
                    selected = filtroAtual == filtro,
                    onClick = { onFiltroChange(filtro) },
                    label = { Text(filtro.label) }
                )
            }
        }

        if (tagsDisponiveis.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = tagFiltro == null,
                        onClick = { tagFiltro = null },
                        label = { Text("Todas #tags", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                items(tagsDisponiveis) { tag ->
                    FilterChip(
                        selected = tagFiltro == tag,
                        onClick = { tagFiltro = if (tagFiltro == tag) null else tag },
                        label = { Text("#$tag", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (listaFiltrada.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Nenhuma transação encontrada.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = listaFiltrada, key = { it.id }) { lancamento ->
                    val selecionado = lancamento.id in idsSelecionados
                    LancamentoRowCard(
                        lancamento = lancamento,
                        modoSelecao = modoSelecao,
                        selecionado = selecionado,
                        onToggleSelecao = {
                            idsSelecionados = if (selecionado) {
                                idsSelecionados - lancamento.id
                            } else {
                                idsSelecionados + lancamento.id
                            }
                        },
                        onAlternarPago = { onAlternarPago(lancamento) },
                        onEditar = { onEditar(lancamento) },
                        onPedirExclusao = { lancamentoParaExcluir = lancamento }
                    )
                }
            }
        }
    }

    lancamentoParaExcluir?.let { item ->
        AlertDialog(
            onDismissRequest = { lancamentoParaExcluir = null },
            title = { Text("Excluir lançamento?") },
            text = { Text("Deseja remover \"${item.descricao}\" (${FormatadorFinanceiro.formatarMoeda(item.valor)})?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletar(item)
                        lancamentoParaExcluir = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DespesaRed)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { lancamentoParaExcluir = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (confirmarExclusaoLote && idsSelecionados.isNotEmpty()) {
        val itensParaExcluir = lancamentos.filter { it.id in idsSelecionados }
        AlertDialog(
            onDismissRequest = { confirmarExclusaoLote = false },
            title = { Text("Excluir ${itensParaExcluir.size} lançamento(s)?") },
            text = { Text("Esta ação removerá os ${itensParaExcluir.size} lançamentos selecionados do seu histórico.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletarEmLote(itensParaExcluir)
                        idsSelecionados = emptySet()
                        modoSelecao = false
                        confirmarExclusaoLote = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DespesaRed)
                ) {
                    Text("Excluir todos")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExclusaoLote = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarDialogCorrecoes && sugestoesCorrecao.isNotEmpty()) {
        CorrigirLancamentosDialog(
            sugestoes = sugestoesCorrecao,
            onDismiss = { mostrarDialogCorrecoes = false },
            onAplicar = { escolhidas ->
                onAplicarCorrecoes(escolhidas)
                mostrarDialogCorrecoes = false
            }
        )
    }
}

@Composable
private fun CorrigirLancamentosDialog(
    sugestoes: List<SugestaoCorrecaoLancamento>,
    onDismiss: () -> Unit,
    onAplicar: (List<SugestaoCorrecaoLancamento>) -> Unit
) {
    val marcados = remember(sugestoes) {
        mutableStateListOf<Boolean>().apply {
            repeat(sugestoes.size) { add(true) }
        }
    }
    val totalMarcados = marcados.count { it }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Corrigir Lançamentos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$totalMarcados de ${sugestoes.size} correção(ões) marcada(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar")
                    }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(sugestoes) { index, sugestao ->
                        val marcado = marcados.getOrElse(index) { false }
                        val (badgeTexto, badgeCor) = when (sugestao.acao) {
                            TipoCorrecaoLancamento.EXCLUIR -> "Excluir" to DespesaRed
                            TipoCorrecaoLancamento.CORRIGIR_PARA_RECEITA -> "Mudar p/ Receita" to ReceitaGreen
                            TipoCorrecaoLancamento.MARCAR_COMO_TRANSFERENCIA -> "Transferência" to MaterialTheme.colorScheme.primary
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { marcados[index] = !marcado },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (marcado) {
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = marcado,
                                    onCheckedChange = { marcados[index] = it }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sugestao.lancamento.descricao,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sugestao.lancamento.data} • ${FormatadorFinanceiro.formatarMoeda(sugestao.lancamento.valor)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = badgeCor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = badgeTexto,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeCor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = sugestao.motivo,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = totalMarcados > 0,
                        onClick = {
                            val escolhidas = sugestoes.filterIndexed { idx, _ -> marcados.getOrElse(idx) { false } }
                            onAplicar(escolhidas)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aplicar ($totalMarcados)")
                    }
                }
            }
        }
    }
}

@Composable
private fun LancamentoRowCard(
    lancamento: Lancamento,
    modoSelecao: Boolean = false,
    selecionado: Boolean = false,
    onToggleSelecao: () -> Unit = {},
    onAlternarPago: () -> Unit,
    onEditar: () -> Unit,
    onPedirExclusao: () -> Unit
) {
    val isReceita = lancamento.tipo == "Receita"
    val corValor = if (isReceita) ReceitaGreen else DespesaRed
    val prefixo = if (isReceita) "+ " else "- "
    val tags = remember(lancamento.tags) { FormatadorFinanceiro.parseTags(lancamento.tags) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = if (modoSelecao) onToggleSelecao else onEditar),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (modoSelecao && selecionado) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (modoSelecao) {
                Checkbox(
                    checked = selecionado,
                    onCheckedChange = { onToggleSelecao() }
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (lancamento.pago) corValor.copy(alpha = 0.14f)
                            else AmberWarning.copy(alpha = 0.18f)
                        )
                        .clickable(onClick = onAlternarPago),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (lancamento.pago) Icons.Default.Check else Icons.Default.Schedule,
                        contentDescription = if (lancamento.pago) "Pago" else "Pendente",
                        tint = if (lancamento.pago) corValor else AmberWarning,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lancamento.descricao,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lancamento.categoria,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = lancamento.data,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    if (!lancamento.pago) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AmberWarning.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Pendente",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarning,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        tags.take(3).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$prefixo${FormatadorFinanceiro.formatarMoeda(lancamento.valor)}",
                    color = corValor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditar,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onPedirExclusao,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Excluir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlanejamentoScreen(
    mesSelecionado: MesAno,
    lancamentos: List<Lancamento>,
    objetivos: List<Objetivo>,
    resumoMensal: List<ResumoMensal>,
    orcamentos: Map<String, Double>,
    onCriarObjetivo: () -> Unit,
    onAportarObjetivo: (Objetivo) -> Unit,
    onDeletarObjetivo: (Objetivo) -> Unit,
    onDefinirOrcamento: () -> Unit,
    onRemoverOrcamento: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var objetivoParaExcluir by remember { mutableStateOf<Objetivo?>(null) }

    val gastosPorCategoriaMes = remember(lancamentos, mesSelecionado) {
        lancamentos
            .filter {
                it.tipo == "Despesa" &&
                    it.pago &&
                    it.categoria != "Transferência" &&
                    mesSelecionado.pertenceAoMes(it.data)
            }
            .groupBy { it.categoria }
            .mapValues { (_, itens) -> itens.sumOf { it.valor } }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header_orcamentos") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Orçamento por Categoria",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = mesSelecionado.tituloCompleto(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onDefinirOrcamento,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Limite")
                }
            }
        }

        if (orcamentos.isEmpty()) {
            item(key = "orcamento_vazio") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Defina tetos de gasto por categoria (ex: Alimentação, Lazer) para acompanhar alertas visuais ao longo do mês.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(orcamentos.entries.toList(), key = { "orc_${it.key}" }) { (cat, limite) ->
                val gasto = gastosPorCategoriaMes[cat] ?: 0.0
                val frac = if (limite > 0) (gasto / limite).toFloat() else 0f
                val pct = (frac * 100f).roundToInt()
                val corBarra = when {
                    frac >= 1f -> DespesaRed
                    frac >= 0.75f -> AmberWarning
                    else -> ReceitaGreen
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (frac >= 1f) "$pct% • Excedido" else "$pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = corBarra
                                )
                                IconButton(
                                    onClick = { onRemoverOrcamento(cat) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remover limite",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { frac.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = corBarra,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Gasto: ${FormatadorFinanceiro.formatarMoeda(gasto)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = corBarra
                            )
                            Text(
                                text = "Limite: ${FormatadorFinanceiro.formatarMoeda(limite)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item(key = "header_objetivos") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Meus Objetivos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onCriarObjetivo,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VerdeEnseada,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Definir objetivo", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (objetivos.isEmpty()) {
            item(key = "objetivos_vazio") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Você ainda não definiu objetivos",
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Defina metas como reserva de emergência, viagem ou quitação de dívidas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onCriarObjetivo,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VerdeEnseada,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Definir meus objetivos", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(items = objetivos, key = { "obj_${it.id}" }) { obj ->
                val progresso = if (obj.valorAlvo > 0) {
                    (obj.valorAtual / obj.valorAlvo).toFloat().coerceIn(0f, 1f)
                } else 0f
                val percentual = (progresso * 100f).roundToInt()

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = obj.titulo,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (obj.prazo.isNotEmpty()) {
                                    Text(
                                        text = "Prazo: ${obj.prazo}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "$percentual%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { progresso },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = if (progresso >= 1f) ReceitaGreen else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${FormatadorFinanceiro.formatarMoeda(obj.valorAtual)} / ${FormatadorFinanceiro.formatarMoeda(obj.valorAlvo)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row {
                                TextButton(onClick = { onAportarObjetivo(obj) }) {
                                    Text("+ Aportar")
                                }
                                IconButton(
                                    onClick = { objetivoParaExcluir = obj },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Excluir objetivo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "header_resumo") {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Balanço Mensal",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (resumoMensal.isEmpty()) {
            item(key = "resumo_vazio") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Adicione lançamentos para visualizar o balanço mensal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(items = resumoMensal, key = { "res_${it.mesAno}" }) { resumo ->
                val balanco = resumo.totalReceita - resumo.totalDespesa
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = MesAno.formatarChaveMesAno(resumo.mesAno),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Receitas: ${FormatadorFinanceiro.formatarMoeda(resumo.totalReceita)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ReceitaGreen
                            )
                            Text(
                                text = "Despesas: ${FormatadorFinanceiro.formatarMoeda(resumo.totalDespesa)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DespesaRed
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Balanço: ${FormatadorFinanceiro.formatarMoeda(balanco)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (balanco >= 0) ReceitaGreen else DespesaRed
                        )
                    }
                }
            }
        }
    }

    objetivoParaExcluir?.let { obj ->
        AlertDialog(
            onDismissRequest = { objetivoParaExcluir = null },
            title = { Text("Excluir objetivo?") },
            text = { Text("Deseja remover o objetivo \"${obj.titulo}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletarObjetivo(obj)
                        objetivoParaExcluir = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DespesaRed)
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { objetivoParaExcluir = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun MaisScreen(
    qtdContas: Int,
    qtdCartoes: Int,
    qtdObjetivos: Int,
    qtdTags: Int,
    modoViagemAtivo: Boolean,
    lembreteTexto: String?,
    onAbrirSubTela: (MaisSubTela) -> Unit,
    onAbrirObjetivos: () -> Unit,
    onAbrirBalancoMensal: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "titulo_gerenciar") {
            Text(
                text = "Gerenciar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        item(key = "card_gerenciar") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    MaisMenuRow(
                        titulo = "Contas",
                        subtitulo = if (qtdContas == 0) "Bancos conectados e carteiras" else "$qtdContas conta(s) cadastrada(s)",
                        icon = Icons.Default.AccountBalance,
                        onClick = { onAbrirSubTela(MaisSubTela.CONTAS) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Cartões de crédito",
                        subtitulo = if (qtdCartoes == 0) "Limites, faturas e vencimentos" else "$qtdCartoes cartão(ões) cadastrado(s)",
                        icon = Icons.Default.CreditCard,
                        onClick = { onAbrirSubTela(MaisSubTela.CARTOES) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Categorias",
                        subtitulo = "Gerencie categorias de receitas e despesas",
                        icon = Icons.Default.Category,
                        onClick = { onAbrirSubTela(MaisSubTela.CATEGORIAS) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Tags",
                        subtitulo = "$qtdTags tag(s) configurada(s)",
                        icon = Icons.AutoMirrored.Filled.Label,
                        onClick = { onAbrirSubTela(MaisSubTela.TAGS) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Objetivos",
                        subtitulo = if (qtdObjetivos == 0) "Defina suas metas financeiras" else "$qtdObjetivos objetivo(s) em andamento",
                        icon = Icons.Default.Flag,
                        onClick = onAbrirObjetivos
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Importar dados",
                        subtitulo = "Notificações e SMS, OFX, CSV e XLS",
                        icon = Icons.Default.FileUpload,
                        onClick = { onAbrirSubTela(MaisSubTela.IMPORTAR) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Exportar Relatório",
                        subtitulo = "Gerar e compartilhar em XLS, CSV ou PDF",
                        icon = Icons.Default.FileDownload,
                        onClick = { onAbrirSubTela(MaisSubTela.EXPORTAR) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Backup e Restauração",
                        subtitulo = "Exportar ou restaurar todos os dados em JSON",
                        icon = Icons.Default.CloudSync,
                        onClick = { onAbrirSubTela(MaisSubTela.BACKUP) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Cards da tela inicial",
                        subtitulo = "Ativar e desativar cards do dashboard",
                        icon = Icons.Default.DashboardCustomize,
                        onClick = { onAbrirSubTela(MaisSubTela.CARDS_INICIO) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Calculadoras",
                        subtitulo = "Juros compostos, parcelamento e regra 50/30/20",
                        icon = Icons.Default.Calculate,
                        onClick = { onAbrirSubTela(MaisSubTela.CALCULADORAS) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Modo viagem",
                        subtitulo = if (modoViagemAtivo) "Ativo • Conversor de moeda habilitado" else "Moeda estrangeira, cotação e orçamento",
                        icon = Icons.Default.FlightTakeoff,
                        onClick = { onAbrirSubTela(MaisSubTela.MODO_VIAGEM) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Lembrete Diário",
                        subtitulo = lembreteTexto ?: "Desativado • Configure um horário diário",
                        icon = Icons.Default.NotificationsActive,
                        onClick = { onAbrirSubTela(MaisSubTela.LEMBRETE_DIARIO) }
                    )
                }
            }
        }

        item(key = "titulo_geral") {
            Text(
                text = "Geral",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        item(key = "card_geral") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    MaisMenuRow(
                        titulo = "Gráficos",
                        subtitulo = "Categorias e evolução mensal Receitas × Despesas",
                        icon = Icons.Default.PieChart,
                        onClick = { onAbrirSubTela(MaisSubTela.GRAFICOS) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Meu Desempenho",
                        subtitulo = "Score financeiro, taxa de poupança e indicadores",
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        onClick = { onAbrirSubTela(MaisSubTela.MEU_DESEMPENHO) }
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Balanço Mensal",
                        subtitulo = "Resumo consolidado mês a mês",
                        icon = Icons.Default.BarChart,
                        onClick = onAbrirBalancoMensal
                    )
                    HorizontalDivider()
                    MaisMenuRow(
                        titulo = "Calendário",
                        subtitulo = "Visualize receitas, despesas e pendências por dia",
                        icon = Icons.Default.CalendarMonth,
                        onClick = { onAbrirSubTela(MaisSubTela.CALENDARIO) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MaisMenuRow(
    titulo: String,
    subtitulo: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(text = titulo, fontWeight = FontWeight.Medium)
        },
        supportingContent = {
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingContent = {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}
