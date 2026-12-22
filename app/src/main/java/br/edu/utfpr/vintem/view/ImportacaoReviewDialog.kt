package br.edu.utfpr.vintem.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.ui.theme.AmberWarning
import br.edu.utfpr.vintem.ui.theme.DespesaRed
import br.edu.utfpr.vintem.ui.theme.ReceitaGreen
import br.edu.utfpr.vintem.util.CategoriaPersonalizada
import br.edu.utfpr.vintem.util.FormatadorFinanceiro

/**
 * Modal de revisão de importação (OFX, CSV, XLS ou SMS):
 * - Destaca e desmarca automaticamente possíveis duplicados
 * - Permite trocar a categoria de cada lançamento individualmente antes de importar
 * - Permite vincular uma conta bancária a todos os itens selecionados
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RevisaoImportacaoDialog(
    origemTitulo: String,
    itensIniciais: List<Lancamento>,
    indicesDuplicados: Set<Int>,
    contas: List<ContaBancaria>,
    categoriasPersonalizadas: List<CategoriaPersonalizada>,
    onDismiss: () -> Unit,
    onConfirmarImportacao: (List<Lancamento>) -> Unit
) {
    val itensEditaveis = remember(itensIniciais) {
        mutableStateListOf<Lancamento>().apply { addAll(itensIniciais) }
    }
    val selecionados = remember(itensIniciais, indicesDuplicados) {
        mutableStateListOf<Boolean>().apply {
            itensIniciais.indices.forEach { idx ->
                add(idx !in indicesDuplicados)
            }
        }
    }
    var contaVinculadaId by remember { mutableStateOf<Int?>(null) }

    val totalSelecionados = selecionados.count { it }
    val itensSelecionados = itensEditaveis.filterIndexed { idx, _ -> selecionados.getOrElse(idx) { false } }
    val totalReceitasSelecionadas = itensSelecionados
        .filter { it.tipo == "Receita" && it.pago && it.categoria != "Transferência" }
        .sumOf { it.valor }
    val totalDespesasSelecionadas = itensSelecionados
        .filter { it.tipo == "Despesa" && it.pago && it.categoria != "Transferência" }
        .sumOf { it.valor }
    val qtdTransferenciasSelecionadas = itensSelecionados.count { it.categoria == "Transferência" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Cabeçalho
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Revisar Importação ($origemTitulo)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$totalSelecionados de ${itensEditaveis.size} selecionado(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar")
                    }
                }

                if (indicesDuplicados.isNotEmpty()) {
                    Surface(
                        color = AmberWarning.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "${indicesDuplicados.size} item(ns) já existem no Vintém e foram desmarcados automaticamente para evitar duplicidade.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberWarning,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (totalSelecionados > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Receitas: +${FormatadorFinanceiro.formatarMoeda(totalReceitasSelecionadas)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ReceitaGreen
                                )
                                Text(
                                    text = "Despesas: -${FormatadorFinanceiro.formatarMoeda(totalDespesasSelecionadas)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DespesaRed
                                )
                            }
                            if (qtdTransferenciasSelecionadas > 0) {
                                Text(
                                    text = "$qtdTransferenciasSelecionadas movimentação(ões) interna(s) como Transferência (não alteram o saldo do mês).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (contas.isNotEmpty()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = "Vincular conta aos importados (opcional):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = contaVinculadaId == null,
                                onClick = { contaVinculadaId = null },
                                label = { Text("Nenhuma", style = MaterialTheme.typography.labelSmall) }
                            )
                            contas.forEach { conta ->
                                FilterChip(
                                    selected = contaVinculadaId == conta.id,
                                    onClick = { contaVinculadaId = conta.id },
                                    label = { Text(conta.nome, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }

                HorizontalDivider()

                // Lista de itens para revisar/categorizar
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(itensEditaveis) { index, item ->
                        val isDuplicado = index in indicesDuplicados
                        val isMarcado = selecionados.getOrElse(index) { false }
                        val isReceita = item.tipo == "Receita"
                        val categoriasDoItem = remember(item.tipo, categoriasPersonalizadas) {
                            val extras = categoriasPersonalizadas
                                .filter { it.tipo == item.tipo }
                                .map { it.nome }
                            (FormatadorFinanceiro.categoriasParaTipo(item.tipo) + extras + listOf("Transferência", item.categoria)).distinct()
                        }
                        var menuCatAberto by remember(index) { mutableStateOf(false) }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMarcado) {
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isMarcado,
                                        onCheckedChange = { selecionados[index] = it }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.descricao,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = item.data,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isDuplicado) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = AmberWarning.copy(alpha = 0.18f)
                                                ) {
                                                    Text(
                                                        text = "Já existe",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = AmberWarning,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = (if (isReceita) ReceitaGreen else DespesaRed).copy(alpha = 0.12f),
                                        modifier = Modifier.clickable {
                                            val novoTipo = if (isReceita) "Despesa" else "Receita"
                                            itensEditaveis[index] = item.copy(tipo = novoTipo)
                                        }
                                    ) {
                                        Text(
                                            text = "${if (isReceita) "+" else "-"} ${FormatadorFinanceiro.formatarMoeda(item.valor)}",
                                            fontWeight = FontWeight.Bold,
                                            color = if (isReceita) ReceitaGreen else DespesaRed,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // Seletor de categoria do item
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 44.dp, top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Categoria:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.clickable { menuCatAberto = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.categoria,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDropDown,
                                                    contentDescription = "Alterar categoria",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = menuCatAberto,
                                            onDismissRequest = { menuCatAberto = false }
                                        ) {
                                            categoriasDoItem.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(cat) },
                                                    onClick = {
                                                        itensEditaveis[index] = item.copy(categoria = cat)
                                                        menuCatAberto = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Rodapé de ação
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
                        enabled = totalSelecionados > 0,
                        onClick = {
                            val escolhidos = itensEditaveis.mapIndexedNotNull { idx, item ->
                                if (selecionados.getOrElse(idx) { false }) {
                                    item.copy(contaId = contaVinculadaId ?: item.contaId)
                                } else null
                            }
                            onConfirmarImportacao(escolhidos)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importar ($totalSelecionados)")
                    }
                }
            }
        }
    }
}
