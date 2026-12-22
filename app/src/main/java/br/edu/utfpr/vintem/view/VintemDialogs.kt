package br.edu.utfpr.vintem.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.edu.utfpr.vintem.model.CartaoCredito
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.ui.theme.DespesaRed
import br.edu.utfpr.vintem.ui.theme.ReceitaGreen
import br.edu.utfpr.vintem.util.CategoriaPersonalizada
import br.edu.utfpr.vintem.util.FormatadorFinanceiro

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovoLancamentoDialog(
    contas: List<ContaBancaria>,
    cartoes: List<CartaoCredito> = emptyList(),
    categoriasPersonalizadas: List<CategoriaPersonalizada> = emptyList(),
    tagsDisponiveis: List<String> = emptyList(),
    lancamentoInicial: Lancamento? = null,
    tipoInicial: String = "Despesa",
    modoCartao: Boolean = false,
    onDismiss: () -> Unit,
    onSalvar: (Lancamento, Int, CartaoCredito?) -> Unit
) {
    val editando = lancamentoInicial != null
    var tipo by remember(lancamentoInicial, tipoInicial, modoCartao) {
        mutableStateOf(
            when {
                lancamentoInicial != null -> lancamentoInicial.tipo
                modoCartao -> "Despesa"
                else -> tipoInicial
            }
        )
    }
    var valorFormatado by remember(lancamentoInicial) {
        mutableStateOf(
            if (lancamentoInicial != null) FormatadorFinanceiro.formatarMoeda(lancamentoInicial.valor) else ""
        )
    }
    var descricao by remember(lancamentoInicial) {
        mutableStateOf(lancamentoInicial?.descricao.orEmpty())
    }
    var data by remember(lancamentoInicial) {
        mutableStateOf(lancamentoInicial?.data ?: FormatadorFinanceiro.dataHojeFormatada())
    }
    var categoria by remember(lancamentoInicial, tipo) {
        mutableStateOf(
            lancamentoInicial?.categoria ?: FormatadorFinanceiro.categoriasParaTipo(tipo).first()
        )
    }
    var pago by remember(lancamentoInicial) { mutableStateOf(lancamentoInicial?.pago ?: true) }
    var contaSelecionadaId by remember(lancamentoInicial) { mutableStateOf(lancamentoInicial?.contaId) }
    var cartaoSelecionado by remember(cartoes, modoCartao) {
        mutableStateOf(if (modoCartao && !editando) cartoes.firstOrNull() else null)
    }
    var totalParcelas by remember { mutableIntStateOf(1) }
    var parcelasTexto by remember { mutableStateOf("1") }
    var tagsSelecionadas by remember(lancamentoInicial) {
        mutableStateOf(
            lancamentoInicial?.let { FormatadorFinanceiro.parseTags(it.tags).toSet() } ?: emptySet()
        )
    }
    var erroMensagem by remember { mutableStateOf<String?>(null) }

    val categoriasDisponiveis = remember(tipo, categoriasPersonalizadas, lancamentoInicial) {
        val extras = categoriasPersonalizadas.filter { it.tipo == tipo }.map { it.nome }
        val inicial = listOfNotNull(lancamentoInicial?.categoria?.takeIf { it.isNotBlank() })
        (FormatadorFinanceiro.categoriasParaTipo(tipo) + extras + listOf("Transferência") + inicial).distinct()
    }

    LaunchedEffect(tipo, categoriasDisponiveis) {
        if (categoria !in categoriasDisponiveis) {
            categoria = categoriasDisponiveis.first()
        }
        if (tipo != "Despesa") {
            totalParcelas = 1
            parcelasTexto = "1"
        }
    }

    val tituloDialog = when {
        editando -> "Editar Lançamento"
        modoCartao -> "Despesa no Cartão"
        tipo == "Receita" -> "Nova Receita"
        else -> "Nova Despesa"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = tituloDialog, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!modoCartao) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = tipo == "Despesa",
                            onClick = { tipo = "Despesa" },
                            label = { Text("Despesa") },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DespesaRed.copy(alpha = 0.15f),
                                selectedLabelColor = DespesaRed
                            )
                        )
                        FilterChip(
                            selected = tipo == "Receita",
                            onClick = { tipo = "Receita" },
                            label = { Text("Receita") },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ReceitaGreen.copy(alpha = 0.15f),
                                selectedLabelColor = ReceitaGreen
                            )
                        )
                    }
                } else {
                    Text(
                        text = "Cartão de crédito",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (cartoes.isEmpty()) {
                        Text(
                            text = "Nenhum cartão cadastrado ainda. O gasto será registrado como despesa de cartão.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            cartoes.forEach { cartao ->
                                FilterChip(
                                    selected = cartaoSelecionado?.id == cartao.id,
                                    onClick = { cartaoSelecionado = cartao },
                                    label = { Text(cartao.nome) }
                                )
                            }
                        }
                    }
                }

                CampoValorMonetario(
                    valorFormatado = valorFormatado,
                    onValorChange = {
                        valorFormatado = it
                        erroMensagem = null
                    },
                    label = "Valor"
                )

                OutlinedTextField(
                    value = descricao,
                    onValueChange = {
                        descricao = it
                        erroMensagem = null
                    },
                    label = { Text("Descrição") },
                    placeholder = { Text("Ex: Supermercado, Salário...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                CampoDataSeletor(
                    data = data,
                    onDataSelecionada = {
                        data = it
                        erroMensagem = null
                    }
                )

                Text(
                    text = "Categoria",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categoriasDisponiveis.forEach { cat ->
                        FilterChip(
                            selected = categoria == cat,
                            onClick = { categoria = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                if (categoria == "Transferência") {
                    Text(
                        text = "Transferências não entram no cálculo de receitas/despesas do mês.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!modoCartao && contas.isNotEmpty()) {
                    Text(
                        text = "Conta vinculada (opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = contaSelecionadaId == null,
                            onClick = { contaSelecionadaId = null },
                            label = { Text("Nenhuma") }
                        )
                        contas.forEach { conta ->
                            FilterChip(
                                selected = contaSelecionadaId == conta.id,
                                onClick = { contaSelecionadaId = conta.id },
                                label = { Text(conta.nome) }
                            )
                        }
                    }
                }

                if (!editando && tipo == "Despesa") {
                    Text(
                        text = "Parcelamento",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val presets = listOf(1, 2, 3, 6, 12)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presets.forEach { qtd ->
                            FilterChip(
                                selected = totalParcelas == qtd,
                                onClick = {
                                    totalParcelas = qtd
                                    parcelasTexto = qtd.toString()
                                },
                                label = { Text(if (qtd == 1) "À vista" else "${qtd}x") }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = parcelasTexto,
                            onValueChange = { entrada ->
                                val dig = entrada.filter(Char::isDigit).take(2)
                                parcelasTexto = dig
                                totalParcelas = (dig.toIntOrNull() ?: 1).coerceIn(1, 48)
                            },
                            label = { Text("Parcelas (1 a 48)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(150.dp)
                        )
                        val valorTotal = FormatadorFinanceiro.parseCentavosParaDouble(valorFormatado)
                        if (totalParcelas > 1 && valorTotal > 0.0) {
                            Text(
                                text = "${totalParcelas}x de ${FormatadorFinanceiro.formatarMoeda(valorTotal / totalParcelas)}\n(próximas como pendentes)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (tagsDisponiveis.isNotEmpty()) {
                    Text(
                        text = "Tags (opcional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tagsDisponiveis.forEach { tag ->
                            val marcada = tag in tagsSelecionadas
                            FilterChip(
                                selected = marcada,
                                onClick = {
                                    tagsSelecionadas = if (marcada) tagsSelecionadas - tag else tagsSelecionadas + tag
                                },
                                label = { Text("#$tag", style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (tipo == "Receita") "Já foi recebido?" else "Já foi pago?",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (pago) "Entra no saldo realizado" else "Aparecerá em Pendências",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = pago, onCheckedChange = { pago = it })
                }

                if (erroMensagem != null) {
                    Text(
                        text = erroMensagem!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val valor = FormatadorFinanceiro.parseCentavosParaDouble(valorFormatado)
                    val descLimpa = descricao.trim()
                    when {
                        valor <= 0.0 -> erroMensagem = "Informe um valor maior que zero."
                        descLimpa.isEmpty() -> erroMensagem = "Informe uma descrição."
                        FormatadorFinanceiro.parseData(data) == null -> erroMensagem = "Selecione uma data válida."
                        else -> {
                            val descFinal = if (!editando && modoCartao && cartaoSelecionado != null) {
                                "$descLimpa (${cartaoSelecionado!!.nome})"
                            } else descLimpa
                            val lancamentoFinal = Lancamento(
                                id = lancamentoInicial?.id ?: 0,
                                valor = valor,
                                descricao = descFinal,
                                data = data,
                                tipo = if (modoCartao && !editando) "Despesa" else tipo,
                                categoria = categoria,
                                pago = pago,
                                contaId = if (modoCartao && !editando) null else contaSelecionadaId,
                                tags = FormatadorFinanceiro.formatarTags(tagsSelecionadas)
                            )
                            onSalvar(
                                lancamentoFinal,
                                if (editando) 1 else totalParcelas,
                                if (modoCartao && !editando) cartaoSelecionado else null
                            )
                        }
                    }
                }
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovaContaDialog(
    onDismiss: () -> Unit,
    onSalvar: (ContaBancaria) -> Unit
) {
    var nome by remember { mutableStateOf("") }
    var instituicao by remember { mutableStateOf("") }
    var saldoTexto by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(FormatadorFinanceiro.tiposConta.first()) }
    var conectada by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova Conta Bancária", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = {
                        nome = it
                        erro = null
                    },
                    label = { Text("Apelido da conta") },
                    placeholder = { Text("Ex: Conta Principal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = instituicao,
                    onValueChange = {
                        instituicao = it
                        erro = null
                    },
                    label = { Text("Banco / Instituição") },
                    placeholder = { Text("Ex: Nubank, Itaú, Inter, Caixa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                CampoValorMonetario(
                    valorFormatado = saldoTexto,
                    onValorChange = { saldoTexto = it },
                    label = "Saldo inicial"
                )

                Text(
                    text = "Tipo de conta",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FormatadorFinanceiro.tiposConta.forEach { t ->
                        FilterChip(
                            selected = tipo == t,
                            onClick = { tipo = t },
                            label = { Text(t, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Conta conectada ao app", fontWeight = FontWeight.Medium)
                        Text(
                            text = if (conectada) "Sincronização ativa (Open Finance)" else "Controle manual",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = conectada, onCheckedChange = { conectada = it })
                }

                if (erro != null) {
                    Text(erro!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val nomeLimpo = nome.trim()
                val instLimpa = instituicao.trim()
                if (nomeLimpo.isEmpty()) {
                    erro = "Informe o nome da conta."
                    return@Button
                }
                val saldo = FormatadorFinanceiro.parseCentavosParaDouble(saldoTexto)
                onSalvar(
                    ContaBancaria(
                        nome = nomeLimpo,
                        instituicao = instLimpa.ifEmpty { "Banco" },
                        saldoInicial = saldo,
                        tipo = tipo,
                        conectada = conectada
                    )
                )
            }) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovoCartaoDialog(
    onDismiss: () -> Unit,
    onSalvar: (CartaoCredito) -> Unit
) {
    var nome by remember { mutableStateOf("") }
    var bandeira by remember { mutableStateOf(FormatadorFinanceiro.bandeirasCartao.first()) }
    var limiteTexto by remember { mutableStateOf("") }
    var faturaTexto by remember { mutableStateOf("") }
    var fechamento by remember { mutableStateOf("25") }
    var vencimento by remember { mutableStateOf("5") }
    var erro by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Cartão de Crédito", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = {
                        nome = it
                        erro = null
                    },
                    label = { Text("Nome do cartão") },
                    placeholder = { Text("Ex: Nubank, Inter Gold") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Bandeira",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FormatadorFinanceiro.bandeirasCartao.forEach { b ->
                        FilterChip(
                            selected = bandeira == b,
                            onClick = { bandeira = b },
                            label = { Text(b, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                CampoValorMonetario(
                    valorFormatado = limiteTexto,
                    onValorChange = {
                        limiteTexto = it
                        erro = null
                    },
                    label = "Limite total"
                )

                CampoValorMonetario(
                    valorFormatado = faturaTexto,
                    onValorChange = { faturaTexto = it },
                    label = "Fatura atual"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fechamento,
                        onValueChange = { fechamento = it.filter(Char::isDigit).take(2) },
                        label = { Text("Fechamento") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = vencimento,
                        onValueChange = { vencimento = it.filter(Char::isDigit).take(2) },
                        label = { Text("Vencimento") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (erro != null) {
                    Text(erro!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val nomeLimpo = nome.trim()
                val limite = FormatadorFinanceiro.parseCentavosParaDouble(limiteTexto)
                val fatura = FormatadorFinanceiro.parseCentavosParaDouble(faturaTexto)
                val diaF = (fechamento.toIntOrNull() ?: 1).coerceIn(1, 31)
                val diaV = (vencimento.toIntOrNull() ?: 10).coerceIn(1, 31)
                when {
                    nomeLimpo.isEmpty() -> erro = "Informe o nome do cartão."
                    limite <= 0.0 -> erro = "Informe um limite maior que zero."
                    else -> onSalvar(
                        CartaoCredito(
                            nome = nomeLimpo,
                            bandeira = bandeira,
                            limite = limite,
                            faturaAtual = fatura,
                            diaFechamento = diaF,
                            diaVencimento = diaV
                        )
                    )
                }
            }) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun NovoObjetivoDialog(
    onDismiss: () -> Unit,
    onSalvar: (Objetivo) -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var valorAlvoTexto by remember { mutableStateOf("") }
    var valorAtualTexto by remember { mutableStateOf("") }
    var prazo by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Definir Novo Objetivo", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = {
                        titulo = it
                        erro = null
                    },
                    label = { Text("Qual é o seu objetivo?") },
                    placeholder = { Text("Ex: Reserva de emergência, Viagem") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                CampoValorMonetario(
                    valorFormatado = valorAlvoTexto,
                    onValorChange = {
                        valorAlvoTexto = it
                        erro = null
                    },
                    label = "Meta (valor alvo)"
                )

                CampoValorMonetario(
                    valorFormatado = valorAtualTexto,
                    onValorChange = { valorAtualTexto = it },
                    label = "Quanto já guardou?"
                )

                OutlinedTextField(
                    value = prazo,
                    onValueChange = { prazo = it },
                    label = { Text("Prazo (opcional)") },
                    placeholder = { Text("Ex: Dez/2026") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (erro != null) {
                    Text(erro!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val tituloLimpo = titulo.trim()
                val alvo = FormatadorFinanceiro.parseCentavosParaDouble(valorAlvoTexto)
                val atual = FormatadorFinanceiro.parseCentavosParaDouble(valorAtualTexto)
                when {
                    tituloLimpo.isEmpty() -> erro = "Informe o nome do objetivo."
                    alvo <= 0.0 -> erro = "Informe uma meta maior que zero."
                    else -> onSalvar(
                        Objetivo(
                            titulo = tituloLimpo,
                            valorAlvo = alvo,
                            valorAtual = atual,
                            prazo = prazo.trim()
                        )
                    )
                }
            }) {
                Text("Criar Objetivo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun AporteObjetivoDialog(
    objetivo: Objetivo,
    onDismiss: () -> Unit,
    onConfirmar: (Double) -> Unit
) {
    var valorTexto by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar aporte", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = objetivo.titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                CampoValorMonetario(
                    valorFormatado = valorTexto,
                    onValorChange = {
                        valorTexto = it
                        erro = null
                    },
                    label = "Valor do aporte"
                )
                if (erro != null) {
                    Text(erro!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val valor = FormatadorFinanceiro.parseCentavosParaDouble(valorTexto)
                if (valor <= 0.0) {
                    erro = "Informe um valor maior que zero."
                } else {
                    onConfirmar(valor)
                }
            }) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransferenciaDialog(
    contas: List<ContaBancaria>,
    onDismiss: () -> Unit,
    onTransferir: (
        valor: Double,
        data: String,
        descricao: String,
        contaOrigem: ContaBancaria?,
        contaDestino: ContaBancaria?
    ) -> Unit
) {
    var valorFormatado by remember { mutableStateOf("") }
    var data by remember { mutableStateOf(FormatadorFinanceiro.dataHojeFormatada()) }
    var descricao by remember { mutableStateOf("") }
    var contaOrigem by remember(contas) { mutableStateOf(contas.firstOrNull()) }
    var contaDestino by remember(contas) { mutableStateOf(contas.getOrNull(1)) }
    var erroMensagem by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova Transferência", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CampoValorMonetario(
                    valorFormatado = valorFormatado,
                    onValorChange = {
                        valorFormatado = it
                        erroMensagem = null
                    },
                    label = "Valor da transferência"
                )

                CampoDataSeletor(
                    data = data,
                    onDataSelecionada = {
                        data = it
                        erroMensagem = null
                    }
                )

                if (contas.isEmpty()) {
                    Text(
                        text = "Cadastre suas contas em \"Contas!\" para vincular origem e destino automaticamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Conta de origem",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        contas.forEach { conta ->
                            FilterChip(
                                selected = contaOrigem?.id == conta.id,
                                onClick = {
                                    contaOrigem = conta
                                    erroMensagem = null
                                },
                                label = { Text(conta.nome) }
                            )
                        }
                    }

                    Text(
                        text = "Conta de destino",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        contas.forEach { conta ->
                            FilterChip(
                                selected = contaDestino?.id == conta.id,
                                onClick = {
                                    contaDestino = conta
                                    erroMensagem = null
                                },
                                label = { Text(conta.nome) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição (opcional)") },
                    placeholder = { Text("Ex: Reserva mensal, Pix entre contas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (erroMensagem != null) {
                    Text(
                        text = erroMensagem!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val valor = FormatadorFinanceiro.parseCentavosParaDouble(valorFormatado)
                    when {
                        valor <= 0.0 -> erroMensagem = "Informe um valor maior que zero."
                        FormatadorFinanceiro.parseData(data) == null -> erroMensagem = "Selecione uma data válida."
                        contaOrigem != null && contaDestino != null && contaOrigem!!.id == contaDestino!!.id -> {
                            erroMensagem = "Selecione contas diferentes para origem e destino."
                        }
                        else -> {
                            onTransferir(valor, data, descricao, contaOrigem, contaDestino)
                        }
                    }
                }
            ) {
                Text("Transferir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrcamentoCategoriaDialog(
    categoriasDisponiveis: List<String>,
    orcamentosAtuais: Map<String, Double>,
    onDismiss: () -> Unit,
    onSalvar: (String, Double) -> Unit
) {
    var categoriaSelecionada by remember { mutableStateOf(categoriasDisponiveis.firstOrNull() ?: "Alimentação") }
    var limiteTexto by remember(categoriaSelecionada) {
        val existente = orcamentosAtuais[categoriaSelecionada]
        mutableStateOf(if (existente != null && existente > 0) FormatadorFinanceiro.formatarMoeda(existente) else "")
    }
    var erro by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Orçamento por Categoria", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Escolha a categoria de despesa:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categoriasDisponiveis.forEach { cat ->
                        FilterChip(
                            selected = categoriaSelecionada == cat,
                            onClick = {
                                categoriaSelecionada = cat
                                erro = null
                            },
                            label = { Text(cat, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                CampoValorMonetario(
                    valorFormatado = limiteTexto,
                    onValorChange = {
                        limiteTexto = it
                        erro = null
                    },
                    label = "Limite mensal para $categoriaSelecionada"
                )

                if (erro != null) {
                    Text(erro!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val valor = FormatadorFinanceiro.parseCentavosParaDouble(limiteTexto)
                    if (valor <= 0.0) {
                        erro = "Informe um limite mensal maior que zero."
                    } else {
                        onSalvar(categoriaSelecionada, valor)
                    }
                }
            ) {
                Text("Salvar limite")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
