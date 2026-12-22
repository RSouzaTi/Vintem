package br.edu.utfpr.vintem.view

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.ui.theme.DespesaRed
import br.edu.utfpr.vintem.ui.theme.ReceitaGreen
import br.edu.utfpr.vintem.ui.theme.VintemTheme
import br.edu.utfpr.vintem.util.CategoriaPersonalizada
import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import br.edu.utfpr.vintem.viewmodel.LancamentoViewModel

class CadastroActivity : ComponentActivity() {

    private val viewModel: LancamentoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VintemTheme {
                val contas by viewModel.contasBancarias.observeAsState(emptyList())
                val categoriasPersonalizadas by viewModel.categoriasPersonalizadas.collectAsState()
                CadastroLancamentoScreen(
                    contas = contas,
                    categoriasPersonalizadas = categoriasPersonalizadas,
                    onVoltar = { finish() },
                    onSalvar = { novo ->
                        viewModel.insert(novo) {
                            finish()
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CadastroLancamentoScreen(
    contas: List<ContaBancaria>,
    categoriasPersonalizadas: List<CategoriaPersonalizada> = emptyList(),
    onVoltar: () -> Unit,
    onSalvar: (Lancamento) -> Unit
) {
    var tipo by remember { mutableStateOf("Despesa") }
    var valorFormatado by remember { mutableStateOf("") }
    var descricao by remember { mutableStateOf("") }
    var data by remember { mutableStateOf(FormatadorFinanceiro.dataHojeFormatada()) }
    var categoria by remember { mutableStateOf(FormatadorFinanceiro.categoriasDespesa.first()) }
    var pago by remember { mutableStateOf(true) }
    var contaSelecionadaId by remember { mutableStateOf<Int?>(null) }
    var erroMensagem by remember { mutableStateOf<String?>(null) }
    var salvando by remember { mutableStateOf(false) }

    val categoriasDisponiveis = remember(tipo, categoriasPersonalizadas) {
        val extras = categoriasPersonalizadas.filter { it.tipo == tipo }.map { it.nome }
        (FormatadorFinanceiro.categoriasParaTipo(tipo) + extras + listOf("Transferência")).distinct()
    }

    LaunchedEffect(tipo, categoriasDisponiveis) {
        if (categoria !in categoriasDisponiveis) {
            categoria = categoriasDisponiveis.first()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Novo Lançamento", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                        placeholder = { Text("Ex: Aluguel, Supermercado, Salário...") },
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
                                label = { Text(cat) }
                            )
                        }
                    }

                    if (contas.isNotEmpty()) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (tipo == "Receita") "Já foi recebido?" else "Já foi pago?",
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (pago) "Entra no saldo realizado" else "Aparecerá no card de Pendências",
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
            }

            Button(
                onClick = {
                    val valor = FormatadorFinanceiro.parseCentavosParaDouble(valorFormatado)
                    val descLimpa = descricao.trim()
                    when {
                        valor <= 0.0 -> erroMensagem = "Informe um valor maior que zero."
                        descLimpa.isEmpty() -> erroMensagem = "Dê uma descrição para o lançamento."
                        FormatadorFinanceiro.parseData(data) == null -> erroMensagem = "Selecione uma data válida."
                        else -> {
                            salvando = true
                            onSalvar(
                                Lancamento(
                                    valor = valor,
                                    descricao = descLimpa,
                                    data = data,
                                    tipo = tipo,
                                    categoria = categoria,
                                    pago = pago,
                                    contaId = contaSelecionadaId
                                )
                            )
                        }
                    }
                },
                enabled = !salvando,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Salvar Lançamento", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
