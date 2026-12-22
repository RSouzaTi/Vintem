package br.edu.utfpr.vintem.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.ui.theme.AmareloFarol
import br.edu.utfpr.vintem.ui.theme.DespesaRed
import br.edu.utfpr.vintem.ui.theme.OnAmareloFarol
import br.edu.utfpr.vintem.ui.theme.ReceitaGreen
import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import br.edu.utfpr.vintem.util.MesAno
import br.edu.utfpr.vintem.viewmodel.LancamentoViewModel
import kotlinx.coroutines.launch
import java.util.Locale

enum class VintemTab(val titulo: String, val labelCurto: String, val icon: ImageVector) {
    PRINCIPAL("Vintém", "Principal", Icons.Default.Home),
    TRANSACOES("Transações", "Transações", Icons.AutoMirrored.Filled.ReceiptLong),
    PLANEJAMENTO("Planejamento", "Planejamento", Icons.Default.Flag),
    MAIS("Mais", "Mais", Icons.Default.MoreHoriz)
}

private enum class AcaoRapidaDialog {
    TRANSFERENCIA,
    RECEITA,
    DESPESA_CARTAO,
    DESPESA
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VintemMainScreen(
    viewModel: LancamentoViewModel,
    onAbrirResumoMensalActivity: () -> Unit
) {
    val lancamentos by viewModel.allLancamentos.observeAsState(emptyList())
    val resumoMensal by viewModel.resumoMensal.observeAsState(emptyList())
    val contas by viewModel.contasBancarias.observeAsState(emptyList())
    val cartoes by viewModel.cartoesCredito.observeAsState(emptyList())
    val objetivos by viewModel.objetivos.observeAsState(emptyList())

    val configCards by viewModel.configCards.collectAsState()
    val modoViagem by viewModel.modoViagem.collectAsState()
    val lembreteDiario by viewModel.lembreteDiario.collectAsState()
    val categoriasPersonalizadas by viewModel.categoriasPersonalizadas.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val capturaNotificacoesAtiva by viewModel.capturaNotificacoesAtiva.collectAsState()
    val bancosMonitorados by viewModel.bancosMonitorados.collectAsState()
    val ultimaCapturaNotificacao by viewModel.ultimaCapturaNotificacao.collectAsState()
    val orcamentos by viewModel.orcamentosPorCategoria.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var abaSelecionada by remember { mutableStateOf(VintemTab.PRINCIPAL) }
    var maisSubTela by remember { mutableStateOf<MaisSubTela?>(null) }
    var mesSelecionado by remember { mutableStateOf(MesAno.atual()) }
    var filtroTransacao by remember { mutableStateOf(FiltroTransacao.TODAS) }
    var ocultarValores by rememberSaveable { mutableStateOf(false) }

    var menuAcoesRapidasAberto by remember { mutableStateOf(false) }
    var acaoRapidaDialog by remember { mutableStateOf<AcaoRapidaDialog?>(null) }
    var lancamentoParaEditar by remember { mutableStateOf<Lancamento?>(null) }

    var mostrarNovaConta by remember { mutableStateOf(false) }
    var mostrarNovoCartao by remember { mutableStateOf(false) }
    var mostrarNovoObjetivo by remember { mutableStateOf(false) }
    var mostrarOrcamentoDialog by remember { mutableStateOf(false) }
    var objetivoParaAporte by remember { mutableStateOf<Objetivo?>(null) }

    val exibindoSubTela = abaSelecionada == VintemTab.MAIS && maisSubTela != null

    BackHandler(enabled = menuAcoesRapidasAberto || exibindoSubTela) {
        if (menuAcoesRapidasAberto) {
            menuAcoesRapidasAberto = false
        } else {
            maisSubTela = null
        }
    }

    val tituloTopBar = if (exibindoSubTela) {
        maisSubTela!!.titulo
    } else {
        abaSelecionada.titulo
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tituloTopBar,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (exibindoSubTela) {
                        IconButton(onClick = { maisSubTela = null }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            VintemBottomNavigationBar(
                abaSelecionada = abaSelecionada,
                menuAcoesAberto = menuAcoesRapidasAberto,
                onSelecionarAba = { novaAba ->
                    menuAcoesRapidasAberto = false
                    if (novaAba == VintemTab.MAIS && abaSelecionada == VintemTab.MAIS) {
                        maisSubTela = null
                    } else if (novaAba != VintemTab.MAIS) {
                        maisSubTela = null
                    }
                    abaSelecionada = novaAba
                },
                onBotaoMaisClick = {
                    menuAcoesRapidasAberto = !menuAcoesRapidasAberto
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (abaSelecionada) {
                VintemTab.PRINCIPAL -> PrincipalScreen(
                    mesSelecionado = mesSelecionado,
                    onMesAnterior = { mesSelecionado = mesSelecionado.anterior() },
                    onProximoMes = { mesSelecionado = mesSelecionado.proximo() },
                    lancamentos = lancamentos,
                    contas = contas,
                    cartoes = cartoes,
                    objetivos = objetivos,
                    configCards = configCards,
                    modoViagem = modoViagem,
                    orcamentos = orcamentos,
                    ocultarValores = ocultarValores,
                    onToggleVisibilidade = { ocultarValores = !ocultarValores },
                    onMarcarPago = { viewModel.alternarStatusPago(it) },
                    onAbrirTransacoesPendentes = {
                        filtroTransacao = FiltroTransacao.PENDENTES
                        abaSelecionada = VintemTab.TRANSACOES
                    },
                    onAdicionarConta = { mostrarNovaConta = true },
                    onAdicionarCartao = { mostrarNovoCartao = true },
                    onDefinirObjetivos = { mostrarNovoObjetivo = true },
                    onAbrirPlanejamento = { abaSelecionada = VintemTab.PLANEJAMENTO }
                )

                VintemTab.TRANSACOES -> TransacoesScreen(
                    mesSelecionado = mesSelecionado,
                    onMesAnterior = { mesSelecionado = mesSelecionado.anterior() },
                    onProximoMes = { mesSelecionado = mesSelecionado.proximo() },
                    lancamentos = lancamentos,
                    tagsDisponiveis = tags,
                    filtroAtual = filtroTransacao,
                    onFiltroChange = { filtroTransacao = it },
                    onAlternarPago = { viewModel.alternarStatusPago(it) },
                    onEditar = { lancamentoParaEditar = it },
                    onDeletar = { excluido ->
                        viewModel.deletar(excluido)
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            val res = snackbarHostState.showSnackbar(
                                message = "\"${excluido.descricao}\" excluído",
                                actionLabel = "Desfazer",
                                duration = SnackbarDuration.Long
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                viewModel.insert(excluido.copy(id = 0))
                            }
                        }
                    },
                    onDeletarEmLote = { lista ->
                        viewModel.deletarEmLote(lista) { qtd ->
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("$qtd lançamento(s) excluído(s)")
                            }
                        }
                    },
                    onAplicarCorrecoes = { sugestoes ->
                        viewModel.aplicarCorrecoesEmLote(sugestoes) { qtd ->
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("$qtd correção(ões) aplicada(s) com sucesso!")
                            }
                        }
                    }
                )

                VintemTab.PLANEJAMENTO -> PlanejamentoScreen(
                    mesSelecionado = mesSelecionado,
                    lancamentos = lancamentos,
                    objetivos = objetivos,
                    resumoMensal = resumoMensal,
                    orcamentos = orcamentos,
                    onCriarObjetivo = { mostrarNovoObjetivo = true },
                    onAportarObjetivo = { objetivoParaAporte = it },
                    onDeletarObjetivo = { viewModel.deletarObjetivo(it) },
                    onDefinirOrcamento = { mostrarOrcamentoDialog = true },
                    onRemoverOrcamento = { viewModel.removerOrcamento(it) }
                )

                VintemTab.MAIS -> {
                    when (maisSubTela) {
                        null -> {
                            val lembreteResumo = if (lembreteDiario.ativo) {
                                String.format(Locale.US, "Ativo todos os dias às %02d:%02d", lembreteDiario.hora, lembreteDiario.minuto)
                            } else null
                            MaisScreen(
                                qtdContas = contas.size,
                                qtdCartoes = cartoes.size,
                                qtdObjetivos = objetivos.size,
                                qtdTags = tags.size,
                                modoViagemAtivo = modoViagem.ativo,
                                lembreteTexto = lembreteResumo,
                                onAbrirSubTela = { maisSubTela = it },
                                onAbrirObjetivos = {
                                    maisSubTela = null
                                    abaSelecionada = VintemTab.PLANEJAMENTO
                                },
                                onAbrirBalancoMensal = onAbrirResumoMensalActivity
                            )
                        }

                        MaisSubTela.CONTAS -> ContasSubScreen(
                            contas = contas,
                            lancamentos = lancamentos,
                            onAdicionarConta = { mostrarNovaConta = true },
                            onAlternarConexao = { conta ->
                                viewModel.atualizarConta(conta.copy(conectada = !conta.conectada))
                            },
                            onDeletarConta = { viewModel.deletarConta(it) },
                            onAbrirConexaoBancos = { maisSubTela = MaisSubTela.IMPORTAR }
                        )

                        MaisSubTela.CARTOES -> CartoesSubScreen(
                            cartoes = cartoes,
                            onAdicionarCartao = { mostrarNovoCartao = true },
                            onDeletarCartao = { viewModel.deletarCartao(it) }
                        )

                        MaisSubTela.CATEGORIAS -> CategoriasSubScreen(
                            categoriasPersonalizadas = categoriasPersonalizadas,
                            onAdicionarCategoria = { nome, tipo ->
                                viewModel.adicionarCategoriaPersonalizada(nome, tipo)
                            },
                            onRemoverCategoria = { viewModel.removerCategoriaPersonalizada(it) }
                        )

                        MaisSubTela.TAGS -> TagsSubScreen(
                            tags = tags,
                            onAdicionarTag = { viewModel.adicionarTag(it) },
                            onRemoverTag = { viewModel.removerTag(it) }
                        )

                        MaisSubTela.IMPORTAR -> ImportarDadosSubScreen(
                            lancamentosExistentes = lancamentos,
                            contas = contas,
                            categoriasPersonalizadas = categoriasPersonalizadas,
                            capturaAutomaticaAtiva = capturaNotificacoesAtiva,
                            bancosMonitorados = bancosMonitorados,
                            ultimaCaptura = ultimaCapturaNotificacao,
                            onAlternarCapturaAutomatica = { viewModel.atualizarCapturaNotificacoesAtiva(it) },
                            onAlternarBanco = { viewModel.alternarBancoMonitorado(it) },
                            onRecarregarUltimaCaptura = { viewModel.recarregarUltimaCaptura() },
                            onImportarLancamentos = { lista, onDone ->
                                viewModel.importarLancamentos(lista, onDone)
                            }
                        )

                        MaisSubTela.EXPORTAR -> ExportarRelatorioSubScreen(
                            lancamentos = lancamentos
                        )

                        MaisSubTela.BACKUP -> BackupRestauracaoSubScreen(
                            lancamentos = lancamentos,
                            contas = contas,
                            cartoes = cartoes,
                            objetivos = objetivos,
                            onRestaurarBackup = { backup, onDone ->
                                viewModel.restaurarBackup(backup, lancamentos, onDone)
                            }
                        )

                        MaisSubTela.CARDS_INICIO -> CardsTelaInicialSubScreen(
                            config = configCards,
                            onAtualizar = { viewModel.atualizarConfigCards(it) }
                        )

                        MaisSubTela.CALCULADORAS -> CalculadorasSubScreen()

                        MaisSubTela.MODO_VIAGEM -> ModoViagemSubScreen(
                            config = modoViagem,
                            onSalvar = { viewModel.atualizarModoViagem(it) }
                        )

                        MaisSubTela.LEMBRETE_DIARIO -> LembreteDiarioSubScreen(
                            config = lembreteDiario,
                            onSalvar = { viewModel.atualizarLembreteDiario(it) }
                        )

                        MaisSubTela.GRAFICOS -> GraficosSubScreen(
                            mesSelecionado = mesSelecionado,
                            onMesAnterior = { mesSelecionado = mesSelecionado.anterior() },
                            onProximoMes = { mesSelecionado = mesSelecionado.proximo() },
                            lancamentos = lancamentos,
                            resumoMensal = resumoMensal
                        )

                        MaisSubTela.MEU_DESEMPENHO -> MeuDesempenhoSubScreen(
                            mesSelecionado = mesSelecionado,
                            lancamentos = lancamentos,
                            objetivos = objetivos
                        )

                        MaisSubTela.CALENDARIO -> CalendarioSubScreen(
                            mesSelecionado = mesSelecionado,
                            onMesAnterior = { mesSelecionado = mesSelecionado.anterior() },
                            onProximoMes = { mesSelecionado = mesSelecionado.proximo() },
                            lancamentos = lancamentos,
                            onEditarLancamento = { lancamentoParaEditar = it }
                        )
                    }
                }
            }

            // Overlay escurecido + 4 sub-botões circulares em arco acima do botão "+"
            AnimatedVisibility(
                visible = menuAcoesRapidasAberto,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { menuAcoesRapidasAberto = false }
                        )
                )
            }

            AnimatedVisibility(
                visible = menuAcoesRapidasAberto,
                enter = fadeIn() + scaleIn(initialScale = 0.75f) + slideInVertically { it / 2 },
                exit = fadeOut() + scaleOut(targetScale = 0.75f) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp, start = 12.dp, end = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // 1º: Transferência
                    SubBotaoCircularAcao(
                        label = "Transferência",
                        icon = Icons.Default.SwapHoriz,
                        containerColor = Color(0xFF2563EB),
                        modifier = Modifier.padding(top = 28.dp),
                        onClick = {
                            menuAcoesRapidasAberto = false
                            acaoRapidaDialog = AcaoRapidaDialog.TRANSFERENCIA
                        }
                    )
                    // 2º: Receita
                    SubBotaoCircularAcao(
                        label = "Receita",
                        icon = Icons.Default.ArrowUpward,
                        containerColor = ReceitaGreen,
                        modifier = Modifier.padding(bottom = 26.dp),
                        onClick = {
                            menuAcoesRapidasAberto = false
                            acaoRapidaDialog = AcaoRapidaDialog.RECEITA
                        }
                    )
                    // 3º: Despesa cartão
                    SubBotaoCircularAcao(
                        label = "Despesa\ncartão",
                        icon = Icons.Default.CreditCard,
                        containerColor = Color(0xFF7C3AED),
                        modifier = Modifier.padding(bottom = 26.dp),
                        onClick = {
                            menuAcoesRapidasAberto = false
                            acaoRapidaDialog = AcaoRapidaDialog.DESPESA_CARTAO
                        }
                    )
                    // 4º: Despesa
                    SubBotaoCircularAcao(
                        label = "Despesa",
                        icon = Icons.Default.ArrowDownward,
                        containerColor = DespesaRed,
                        modifier = Modifier.padding(top = 28.dp),
                        onClick = {
                            menuAcoesRapidasAberto = false
                            acaoRapidaDialog = AcaoRapidaDialog.DESPESA
                        }
                    )
                }
            }
        }
    }

    when (acaoRapidaDialog) {
        AcaoRapidaDialog.TRANSFERENCIA -> {
            TransferenciaDialog(
                contas = contas,
                onDismiss = { acaoRapidaDialog = null },
                onTransferir = { valor, data, desc, origem, destino ->
                    viewModel.registrarTransferencia(valor, data, desc, origem, destino)
                    acaoRapidaDialog = null
                }
            )
        }

        AcaoRapidaDialog.RECEITA -> {
            NovoLancamentoDialog(
                contas = contas,
                categoriasPersonalizadas = categoriasPersonalizadas,
                tagsDisponiveis = tags,
                tipoInicial = "Receita",
                modoCartao = false,
                onDismiss = { acaoRapidaDialog = null },
                onSalvar = { novo, parcelas, _ ->
                    viewModel.registrarLancamentoComParcelas(novo, parcelas)
                    acaoRapidaDialog = null
                }
            )
        }

        AcaoRapidaDialog.DESPESA_CARTAO -> {
            NovoLancamentoDialog(
                contas = contas,
                cartoes = cartoes,
                categoriasPersonalizadas = categoriasPersonalizadas,
                tagsDisponiveis = tags,
                tipoInicial = "Despesa",
                modoCartao = true,
                onDismiss = { acaoRapidaDialog = null },
                onSalvar = { novo, parcelas, cartao ->
                    viewModel.registrarLancamentoComParcelas(novo, parcelas, cartao)
                    acaoRapidaDialog = null
                }
            )
        }

        AcaoRapidaDialog.DESPESA -> {
            NovoLancamentoDialog(
                contas = contas,
                categoriasPersonalizadas = categoriasPersonalizadas,
                tagsDisponiveis = tags,
                tipoInicial = "Despesa",
                modoCartao = false,
                onDismiss = { acaoRapidaDialog = null },
                onSalvar = { novo, parcelas, _ ->
                    viewModel.registrarLancamentoComParcelas(novo, parcelas)
                    acaoRapidaDialog = null
                }
            )
        }

        null -> Unit
    }

    lancamentoParaEditar?.let { itemEditando ->
        NovoLancamentoDialog(
            contas = contas,
            cartoes = cartoes,
            categoriasPersonalizadas = categoriasPersonalizadas,
            tagsDisponiveis = tags,
            lancamentoInicial = itemEditando,
            onDismiss = { lancamentoParaEditar = null },
            onSalvar = { atualizado, _, _ ->
                viewModel.atualizarLancamento(atualizado)
                lancamentoParaEditar = null
            }
        )
    }

    if (mostrarOrcamentoDialog) {
        val categoriasDespesa = remember(categoriasPersonalizadas) {
            val extras = categoriasPersonalizadas.filter { it.tipo == "Despesa" }.map { it.nome }
            (FormatadorFinanceiro.categoriasDespesa + extras).distinct()
        }
        OrcamentoCategoriaDialog(
            categoriasDisponiveis = categoriasDespesa,
            orcamentosAtuais = orcamentos,
            onDismiss = { mostrarOrcamentoDialog = false },
            onSalvar = { cat, limite ->
                viewModel.definirOrcamento(cat, limite)
                mostrarOrcamentoDialog = false
            }
        )
    }

    if (mostrarNovaConta) {
        NovaContaDialog(
            onDismiss = { mostrarNovaConta = false },
            onSalvar = { conta ->
                viewModel.insertConta(conta)
                mostrarNovaConta = false
            }
        )
    }

    if (mostrarNovoCartao) {
        NovoCartaoDialog(
            onDismiss = { mostrarNovoCartao = false },
            onSalvar = { cartao ->
                viewModel.insertCartao(cartao)
                mostrarNovoCartao = false
            }
        )
    }

    if (mostrarNovoObjetivo) {
        NovoObjetivoDialog(
            onDismiss = { mostrarNovoObjetivo = false },
            onSalvar = { objetivo ->
                viewModel.insertObjetivo(objetivo)
                mostrarNovoObjetivo = false
            }
        )
    }

    objetivoParaAporte?.let { obj ->
        AporteObjetivoDialog(
            objetivo = obj,
            onDismiss = { objetivoParaAporte = null },
            onConfirmar = { valor ->
                viewModel.adicionarProgressoObjetivo(obj, valor)
                objetivoParaAporte = null
            }
        )
    }
}

@Composable
private fun SubBotaoCircularAcao(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(min = 72.dp, max = 88.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xCC0F172A)
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun VintemBottomNavigationBar(
    abaSelecionada: VintemTab,
    menuAcoesAberto: Boolean,
    onSelecionarAba: (VintemTab) -> Unit,
    onBotaoMaisClick: () -> Unit
) {
    val rotacaoMais by animateFloatAsState(
        targetValue = if (menuAcoesAberto) 45f else 0f,
        label = "rotacaoBotaoMais"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavTabItem(
                tab = VintemTab.PRINCIPAL,
                selected = abaSelecionada == VintemTab.PRINCIPAL,
                onClick = { onSelecionarAba(VintemTab.PRINCIPAL) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTabItem(
                tab = VintemTab.TRANSACOES,
                selected = abaSelecionada == VintemTab.TRANSACOES,
                onClick = { onSelecionarAba(VintemTab.TRANSACOES) },
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(AmareloFarol)
                        .clickable(onClick = onBotaoMaisClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (menuAcoesAberto) "Fechar opções" else "Abrir ações rápidas",
                        tint = OnAmareloFarol,
                        modifier = Modifier
                            .size(28.dp)
                            .rotate(rotacaoMais)
                    )
                }
            }

            BottomNavTabItem(
                tab = VintemTab.PLANEJAMENTO,
                selected = abaSelecionada == VintemTab.PLANEJAMENTO,
                onClick = { onSelecionarAba(VintemTab.PLANEJAMENTO) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTabItem(
                tab = VintemTab.MAIS,
                selected = abaSelecionada == VintemTab.MAIS,
                onClick = { onSelecionarAba(VintemTab.MAIS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavTabItem(
    tab: VintemTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    var tamanhoLabel by remember(tab.labelCurto) { mutableStateOf(11.sp) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.labelCurto,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.labelCurto,
            color = tint,
            fontSize = tamanhoLabel,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (result.hasVisualOverflow && tamanhoLabel.value > 8.5f) {
                    tamanhoLabel = (tamanhoLabel.value - 0.5f).sp
                }
            }
        )
    }
}
