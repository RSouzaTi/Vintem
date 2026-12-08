package br.edu.utfpr.vintem.view

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.edu.utfpr.vintem.model.CartaoCredito
import br.edu.utfpr.vintem.model.ContaBancaria
import br.edu.utfpr.vintem.model.Lancamento
import br.edu.utfpr.vintem.model.Objetivo
import br.edu.utfpr.vintem.ui.theme.AmberWarning
import br.edu.utfpr.vintem.ui.theme.DespesaRed
import br.edu.utfpr.vintem.ui.theme.ReceitaGreen
import br.edu.utfpr.vintem.util.*
import java.util.Locale
import kotlin.math.pow

enum class MaisSubTela(val titulo: String) {
    CONTAS("Contas"),
    CARTOES("Cartões de Crédito"),
    CATEGORIAS("Categorias"),
    TAGS("Tags"),
    IMPORTAR("Importar Dados"),
    EXPORTAR("Exportar Relatório"),
    BACKUP("Backup e Restauração"),
    CARDS_INICIO("Cards da Tela Inicial"),
    CALCULADORAS("Calculadoras"),
    MODO_VIAGEM("Modo Viagem"),
    LEMBRETE_DIARIO("Lembrete Diário"),
    GRAFICOS("Gráficos"),
    MEU_DESEMPENHO("Meu Desempenho"),
    CALENDARIO("Calendário")
}

// ==================================================
// 1. CONTAS
// ==================================================
@Composable
fun ContasSubScreen(
    contas: List<ContaBancaria>,
    lancamentos: List<Lancamento>,
    onAdicionarConta: () -> Unit,
    onAlternarConexao: (ContaBancaria) -> Unit,
    onDeletarConta: (ContaBancaria) -> Unit,
    onAbrirConexaoBancos: () -> Unit = {}
) {
    val saldosPorConta = remember(contas, lancamentos) {
        contas.associate { conta ->
            val mov = lancamentos
                .filter { it.contaId == conta.id && it.pago }
                .sumOf { if (it.tipo == "Receita") it.valor else -it.valor }
            conta.id to (conta.saldoInicial + mov)
        }
    }
    var contaParaExcluir by remember { mutableStateOf<ContaBancaria?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAdicionarConta,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Adicionar conta manual")
                }
                OutlinedButton(
                    onClick = onAbrirConexaoBancos,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Conectar apps de banco (Notificações)")
                }
            }
        }

        if (contas.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Nenhuma conta cadastrada ainda. Adicione suas contas bancárias ou carteiras para controlar os saldos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(contas, key = { it.id }) { conta ->
                val saldo = saldosPorConta[conta.id] ?: conta.saldoInicial
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (conta.conectada) Icons.Default.Sync else Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conta.nome, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${conta.instituicao} • ${conta.tipo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatadorFinanceiro.formatarMoeda(saldo),
                                fontWeight = FontWeight.SemiBold,
                                color = if (saldo >= 0) ReceitaGreen else DespesaRed
                            )
                        }
                        IconButton(onClick = { onAlternarConexao(conta) }) {
                            Icon(
                                imageVector = if (conta.conectada) Icons.Default.Link else Icons.Default.LinkOff,
                                contentDescription = "Alternar conexão",
                                tint = if (conta.conectada) ReceitaGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { contaParaExcluir = conta }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remover conta")
                        }
                    }
                }
            }
        }
    }

    contaParaExcluir?.let { conta ->
        AlertDialog(
            onDismissRequest = { contaParaExcluir = null },
            title = { Text("Remover conta?") },
            text = { Text("Deseja remover a conta \"${conta.nome}\"? Os lançamentos já registrados serão mantidos.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletarConta(conta)
                        contaParaExcluir = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DespesaRed)
                ) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { contaParaExcluir = null }) { Text("Cancelar") }
            }
        )
    }
}

// ==================================================
// 2. CARTÕES DE CRÉDITO
// ==================================================
@Composable
fun CartoesSubScreen(
    cartoes: List<CartaoCredito>,
    onAdicionarCartao: () -> Unit,
    onDeletarCartao: (CartaoCredito) -> Unit
) {
    var cartaoParaExcluir by remember { mutableStateOf<CartaoCredito?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onAdicionarCartao,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddCard, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cadastrar novo cartão")
            }
        }

        if (cartoes.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Nenhum cartão de crédito cadastrado. Adicione seus cartões para acompanhar limite, fatura e vencimento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(cartoes, key = { it.id }) { cartao ->
                val uso = if (cartao.limite > 0) (cartao.faturaAtual / cartao.limite).toFloat().coerceIn(0f, 1f) else 0f
                val disponivel = (cartao.limite - cartao.faturaAtual).coerceAtLeast(0.0)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cartao.nome, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${cartao.bandeira} • Fecha dia ${cartao.diaFechamento} • Vence dia ${cartao.diaVencimento}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { cartaoParaExcluir = cartao }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remover cartão")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { uso },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (uso >= 0.85f) DespesaRed else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Fatura: ${FormatadorFinanceiro.formatarMoeda(cartao.faturaAtual)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DespesaRed,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Disponível: ${FormatadorFinanceiro.formatarMoeda(disponivel)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    cartaoParaExcluir?.let { cartao ->
        AlertDialog(
            onDismissRequest = { cartaoParaExcluir = null },
            title = { Text("Remover cartão?") },
            text = { Text("Deseja remover o cartão \"${cartao.nome}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletarCartao(cartao)
                        cartaoParaExcluir = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DespesaRed)
                ) { Text("Remover") }
            },
            dismissButton = {
                TextButton(onClick = { cartaoParaExcluir = null }) { Text("Cancelar") }
            }
        )
    }
}

// ==================================================
// 3. CATEGORIAS
// ==================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriasSubScreen(
    categoriasPersonalizadas: List<CategoriaPersonalizada>,
    onAdicionarCategoria: (String, String) -> Unit,
    onRemoverCategoria: (CategoriaPersonalizada) -> Unit
) {
    var tipoSelecionado by remember { mutableStateOf("Despesa") }
    var novaCategoria by remember { mutableStateOf("") }

    val padrao = remember(tipoSelecionado) { FormatadorFinanceiro.categoriasParaTipo(tipoSelecionado) }
    val customDoTipo = remember(categoriasPersonalizadas, tipoSelecionado) {
        categoriasPersonalizadas.filter { it.tipo == tipoSelecionado }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tipoSelecionado == "Despesa",
                    onClick = { tipoSelecionado = "Despesa" },
                    label = { Text("Despesas") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = tipoSelecionado == "Receita",
                    onClick = { tipoSelecionado = "Receita" },
                    label = { Text("Receitas") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = novaCategoria,
                        onValueChange = { novaCategoria = it },
                        label = { Text("Nova categoria de $tipoSelecionado") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = {
                            if (novaCategoria.isNotBlank()) {
                                onAdicionarCategoria(novaCategoria, tipoSelecionado)
                                novaCategoria = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Adicionar categoria")
                    }
                }
            }
        }

        if (customDoTipo.isNotEmpty()) {
            item {
                Text(
                    text = "Suas categorias personalizadas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(customDoTipo, key = { "${it.tipo}_${it.nome}" }) { cat ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(cat.nome, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        IconButton(onClick = { onRemoverCategoria(cat) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remover")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Categorias padrão",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        items(padrao, key = { "padrao_$it" }) { nome ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Label,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(nome, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

// ==================================================
// 4. TAGS
// ==================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsSubScreen(
    tags: List<String>,
    onAdicionarTag: (String) -> Unit,
    onRemoverTag: (String) -> Unit
) {
    var novaTag by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = novaTag,
                    onValueChange = { novaTag = it },
                    label = { Text("Criar nova tag") },
                    placeholder = { Text("Ex: Viagem, Casa, Reembolso") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (novaTag.isNotBlank()) {
                            onAdicionarTag(novaTag)
                            novaTag = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar tag")
                }
            }
        }

        Text(
            text = "Suas tags (${tags.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        if (tags.isEmpty()) {
            Text(
                text = "Nenhuma tag cadastrada ainda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tags.forEach { tag ->
                    InputChip(
                        selected = true,
                        onClick = {},
                        label = { Text("#$tag", fontWeight = FontWeight.Medium) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remover tag",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onRemoverTag(tag) }
                            )
                        }
                    )
                }
            }
        }
    }
}

// ==================================================
// 5. IMPORTAR DADOS (Notificações/SMS, OFX, CSV, XLS)
// ==================================================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportarDadosSubScreen(
    lancamentosExistentes: List<Lancamento>,
    contas: List<ContaBancaria>,
    categoriasPersonalizadas: List<CategoriaPersonalizada>,
    capturaAutomaticaAtiva: Boolean,
    bancosMonitorados: Set<String>,
    ultimaCaptura: String?,
    onAlternarCapturaAutomatica: (Boolean) -> Unit,
    onAlternarBanco: (String) -> Unit,
    onRecarregarUltimaCaptura: () -> Unit,
    onImportarLancamentos: (List<Lancamento>, (Int) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissaoHabilitada by remember {
        mutableStateOf(BancosSuportados.isPermissaoNotificacoesHabilitada(context))
    }
    var mostrarBancos by remember { mutableStateOf(false) }
    var mostrarDialogSms by remember { mutableStateOf(false) }
    var revisaoOrigem by remember { mutableStateOf<String?>(null) }
    var itensParaRevisar by remember { mutableStateOf<List<Lancamento>>(emptyList()) }
    var statusMensagem by remember { mutableStateOf<String?>(null) }

    fun abrirRevisao(origem: String, itens: List<Lancamento>) {
        if (itens.isEmpty()) {
            statusMensagem = "Nenhum lançamento válido encontrado no arquivo $origem."
        } else {
            revisaoOrigem = origem
            itensParaRevisar = itens
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissaoHabilitada = BancosSuportados.isPermissaoNotificacoesHabilitada(context)
                onRecarregarUltimaCaptura()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun lerTextoUri(uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
    } catch (_: Exception) {
        null
    }

    val ofxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val texto = lerTextoUri(uri)
        abrirRevisao("OFX", texto?.let { ImportExportManager.parsearOfx(it) }.orEmpty())
    }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val texto = lerTextoUri(uri)
        abrirRevisao("CSV", texto?.let { ImportExportManager.parsearCsv(it) }.orEmpty())
    }

    val xlsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val texto = lerTextoUri(uri)
        abrirRevisao("XLS", texto?.let { ImportExportManager.parsearXlsTexto(it) }.orEmpty())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Painel de Captura Automática de Notificações Bancárias
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (permissaoHabilitada && capturaAutomaticaAtiva) ReceitaGreen.copy(alpha = 0.16f)
                                else AmberWarning.copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (permissaoHabilitada && capturaAutomaticaAtiva) ReceitaGreen else AmberWarning
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Captura Automática de Bancos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                !permissaoHabilitada -> "Permissão pendente nas configurações do Android"
                                capturaAutomaticaAtiva -> "Ativa • Monitorando ${bancosMonitorados.size} app(s) de banco"
                                else -> "Permissão concedida • Captura pausada"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (permissaoHabilitada && capturaAutomaticaAtiva) ReceitaGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!permissaoHabilitada) {
                    Text(
                        text = "Ative o Vintém em \"Acesso a notificações\" para registrar compras, Pix e transferências dos seus bancos automaticamente, 100% no seu aparelho.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    "Abra Configurações > Notificações > Acesso a notificações e ative o Vintém.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Conceder acesso às notificações")
                    }

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    "Abra Configurações > Apps > Vintém > ⋮ > Permitir configurações restritas.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Liberar configuração restrita (Info do app)")
                    }

                    Text(
                        text = "Android 13+: se a chave aparecer bloqueada, toque em \"Liberar configuração restrita\" → menu ⋮ (ou fim da tela) → \"Permitir configurações restritas\" e volte aqui.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Registrar notificações automaticamente", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = capturaAutomaticaAtiva,
                            onCheckedChange = onAlternarCapturaAutomatica
                        )
                    }
                }

                ultimaCaptura?.let { resumo ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Última captura: $resumo",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { mostrarBancos = !mostrarBancos }) {
                        Text(if (mostrarBancos) "Ocultar bancos (${bancosMonitorados.size})" else "Escolher bancos (${bancosMonitorados.size})")
                    }
                    if (permissaoHabilitada) {
                        TextButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                } catch (_: Exception) {
                                }
                            }
                        ) {
                            Text("Config. Android")
                        }
                    }
                }

                if (mostrarBancos) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BancosSuportados.lista.forEach { banco ->
                            FilterChip(
                                selected = banco.packageName in bancosMonitorados,
                                onClick = { onAlternarBanco(banco.packageName) },
                                label = { Text(banco.nome, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Outras opções de importação:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ImportOptionCard(
            titulo = "Importar Notificações e SMS (Manual)",
            subtitulo = "Cole uma mensagem de banco, cartão ou Pix para testar e importar agora",
            icon = Icons.Default.Sms,
            onClick = { mostrarDialogSms = true }
        )

        ImportOptionCard(
            titulo = "Importar OFX",
            subtitulo = "Importe extratos bancários padrão OFX (Nubank, Itaú, BB, Inter, etc.)",
            icon = Icons.Default.AccountBalance,
            onClick = { ofxLauncher.launch(arrayOf("*/*")) }
        )

        ImportOptionCard(
            titulo = "Importar CSV",
            subtitulo = "Extratos do Nubank (Conta/Cartão), bancos e planilhas (.csv)",
            icon = Icons.Default.Description,
            onClick = { csvLauncher.launch(arrayOf("*/*")) }
        )

        ImportOptionCard(
            titulo = "Importar XLS",
            subtitulo = "Planilhas Excel (.xls) compatíveis com o modelo do Vintém",
            icon = Icons.Default.TableChart,
            onClick = { xlsLauncher.launch(arrayOf("application/vnd.ms-excel", "text/*", "*/*")) }
        )

        statusMensagem?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (mostrarDialogSms) {
        var textoSms by remember { mutableStateOf("") }
        val preview = remember(textoSms) { ImportExportManager.parsearNotificacaoOuSms(textoSms) }

        AlertDialog(
            onDismissRequest = { mostrarDialogSms = false },
            title = { Text("Importar Notificação / SMS", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Cole abaixo o texto da notificação do banco ou SMS:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = textoSms,
                        onValueChange = { textoSms = it },
                        placeholder = { Text("Ex: Compra aprovada R$ 58,90 em Mercado Central") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            textoSms = "Compra aprovada no cartao de R$ 64,50 em Padaria Pao Quente"
                        }
                    ) {
                        Text("Usar exemplo de teste")
                    }
                    if (preview != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Pré-visualização detectada:", style = MaterialTheme.typography.labelSmall)
                                Text(preview.descricao, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${preview.tipo} • ${preview.categoria} • ${FormatadorFinanceiro.formatarMoeda(preview.valor)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (preview.tipo == "Receita") ReceitaGreen else DespesaRed
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = preview != null,
                    onClick = {
                        preview?.let { item ->
                            mostrarDialogSms = false
                            abrirRevisao("SMS/Notificação", listOf(item))
                        }
                    }
                ) {
                    Text("Revisar e importar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogSms = false }) { Text("Cancelar") }
            }
        )
    }

    revisaoOrigem?.let { origem ->
        val duplicados = remember(itensParaRevisar, lancamentosExistentes) {
            ImportExportManager.encontrarIndicesDuplicados(itensParaRevisar, lancamentosExistentes)
        }
        RevisaoImportacaoDialog(
            origemTitulo = origem,
            itensIniciais = itensParaRevisar,
            indicesDuplicados = duplicados,
            contas = contas,
            categoriasPersonalizadas = categoriasPersonalizadas,
            onDismiss = {
                revisaoOrigem = null
                itensParaRevisar = emptyList()
            },
            onConfirmarImportacao = { selecionados ->
                val origemAtual = origem
                revisaoOrigem = null
                itensParaRevisar = emptyList()
                onImportarLancamentos(selecionados) { qtd ->
                    statusMensagem = "$qtd lançamento(s) importado(s) ($origemAtual) com categorias revisadas!"
                }
            }
        )
    }
}

// ==================================================
// 6B. BACKUP E RESTAURAÇÃO JSON
// ==================================================
@Composable
fun BackupRestauracaoSubScreen(
    lancamentos: List<Lancamento>,
    contas: List<ContaBancaria>,
    cartoes: List<CartaoCredito>,
    objetivos: List<Objetivo>,
    onRestaurarBackup: (BackupVintem, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var mensagem by remember { mutableStateOf<String?>(null) }

    val restaurarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val texto = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            val backup = texto?.let { ImportExportManager.parsearBackupJson(it) }
            if (backup == null) {
                mensagem = "Arquivo JSON inválido ou não pertence ao Vintém."
            } else {
                onRestaurarBackup(backup) { resumo ->
                    mensagem = resumo
                }
            }
        } catch (e: Exception) {
            mensagem = "Erro ao ler arquivo de backup: ${e.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Dados prontos para backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${lancamentos.size} lançamento(s) • ${contas.size} conta(s) • ${cartoes.size} cartão(ões) • ${objetivos.size} objetivo(s)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        ImportOptionCard(
            titulo = "Exportar Backup Completo (.json)",
            subtitulo = "Salva e compartilha todos os seus dados para guardar no Drive, e-mail ou PC",
            icon = Icons.Default.CloudUpload,
            onClick = {
                try {
                    val file = ImportExportManager.exportarBackupJson(
                        context = context,
                        lancamentos = lancamentos,
                        contas = contas,
                        cartoes = cartoes,
                        objetivos = objetivos
                    )
                    ImportExportManager.compartilharArquivo(context, file, "application/json")
                    mensagem = "Backup gerado com sucesso (${file.name})."
                } catch (e: Exception) {
                    Toast.makeText(context, "Erro ao gerar backup: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        )

        ImportOptionCard(
            titulo = "Restaurar de arquivo (.json)",
            subtitulo = "Importa lançamentos (sem duplicar), contas, cartões e objetivos",
            icon = Icons.Default.CloudDownload,
            onClick = { restaurarLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }
        )

        mensagem?.let { msg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun ImportOptionCard(
    titulo: String,
    subtitulo: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

// ==================================================
// 6. EXPORTAR RELATÓRIO (XLS, CSV, PDF)
// ==================================================
@Composable
fun ExportarRelatorioSubScreen(
    lancamentos: List<Lancamento>
) {
    val context = LocalContext.current
    var mensagem by remember { mutableStateOf<String?>(null) }

    fun executarExportacao(formato: String) {
        try {
            when (formato) {
                "XLS" -> {
                    val file = ImportExportManager.exportarXls(context, lancamentos)
                    ImportExportManager.compartilharArquivo(context, file, "application/vnd.ms-excel")
                    mensagem = "Relatório XLS gerado (${file.name})."
                }
                "CSV" -> {
                    val file = ImportExportManager.exportarCsv(context, lancamentos)
                    ImportExportManager.compartilharArquivo(context, file, "text/csv")
                    mensagem = "Relatório CSV gerado (${file.name})."
                }
                "PDF" -> {
                    val file = ImportExportManager.exportarPdf(context, lancamentos)
                    ImportExportManager.compartilharArquivo(context, file, "application/pdf")
                    mensagem = "Relatório PDF gerado (${file.name})."
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao exportar: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Pronto para exportar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${lancamentos.size} lançamento(s) serão incluídos no relatório.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        ImportOptionCard(
            titulo = "Exportar em XLS (Excel)",
            subtitulo = "Planilha estruturada compatível com Microsoft Excel e Google Planilhas",
            icon = Icons.Default.TableChart,
            onClick = { executarExportacao("XLS") }
        )

        ImportOptionCard(
            titulo = "Exportar em CSV",
            subtitulo = "Arquivo leve em texto separado por ponto e vírgula (UTF-8)",
            icon = Icons.Default.Description,
            onClick = { executarExportacao("CSV") }
        )

        ImportOptionCard(
            titulo = "Exportar em PDF",
            subtitulo = "Documento formatado com resumo de receitas, despesas, saldo e extrato",
            icon = Icons.Default.PictureAsPdf,
            onClick = { executarExportacao("PDF") }
        )

        mensagem?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ==================================================
// 7. CARDS DA TELA INICIAL (ATIVAR E DESATIVAR)
// ==================================================
@Composable
fun CardsTelaInicialSubScreen(
    config: ConfigCardsInicio,
    onAtualizar: (ConfigCardsInicio) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Ative ou desative os cards exibidos na tela Principal:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CardToggleRow("Resumo do Mês", "Saldo, receitas e despesas do mês selecionado", config.mostrarResumoMes) {
            onAtualizar(config.copy(mostrarResumoMes = it))
        }
        CardToggleRow("Pendências", "Contas a pagar e valores a receber em aberto", config.mostrarPendencias) {
            onAtualizar(config.copy(mostrarPendencias = it))
        }
        CardToggleRow("Contas!", "Contas bancárias conectadas e cadastradas", config.mostrarContas) {
            onAtualizar(config.copy(mostrarContas = it))
        }
        CardToggleRow("Cartões de Crédito", "Faturas, limites disponíveis e vencimentos", config.mostrarCartoes) {
            onAtualizar(config.copy(mostrarCartoes = it))
        }
        CardToggleRow("Gráfico por Categoria", "Distribuição das despesas do mês por categoria", config.mostrarGraficoCategorias) {
            onAtualizar(config.copy(mostrarGraficoCategorias = it))
        }
        CardToggleRow("Definir meus objetivos", "Atalho e resumo das metas financeiras", config.mostrarObjetivos) {
            onAtualizar(config.copy(mostrarObjetivos = it))
        }
    }
}

@Composable
private fun CardToggleRow(
    titulo: String,
    subtitulo: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

// ==================================================
// 8. CALCULADORAS FINANCEIRAS
// ==================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculadorasSubScreen() {
    var abaCalc by remember { mutableIntStateOf(0) }
    val abas = listOf("Juros Compostos", "Parcelamento", "Regra 50/30/20")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            abas.forEachIndexed { idx, nome ->
                FilterChip(
                    selected = abaCalc == idx,
                    onClick = { abaCalc = idx },
                    label = { Text(nome, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        when (abaCalc) {
            0 -> CalculadoraJurosCompostos()
            1 -> CalculadoraParcelamento()
            else -> Calculadora503020()
        }
    }
}

@Composable
private fun CalculadoraJurosCompostos() {
    var inicialTxt by remember { mutableStateOf("") }
    var mensalTxt by remember { mutableStateOf("") }
    var taxaTxt by remember { mutableStateOf("1.0") }
    var mesesTxt by remember { mutableStateOf("12") }

    val inicial = FormatadorFinanceiro.parseCentavosParaDouble(inicialTxt)
    val mensal = FormatadorFinanceiro.parseCentavosParaDouble(mensalTxt)
    val taxa = (taxaTxt.replace(",", ".").toDoubleOrNull() ?: 0.0) / 100.0
    val meses = (mesesTxt.toIntOrNull() ?: 0).coerceAtLeast(0)

    val montante = if (taxa > 0.0 && meses > 0) {
        val fator = (1.0 + taxa).pow(meses)
        inicial * fator + mensal * ((fator - 1.0) / taxa)
    } else {
        inicial + mensal * meses
    }
    val totalInvestido = inicial + mensal * meses
    val jurosGanhos = (montante - totalInvestido).coerceAtLeast(0.0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoValorMonetario(
                valorFormatado = inicialTxt,
                onValorChange = { inicialTxt = it },
                label = "Aporte inicial"
            )
            CampoValorMonetario(
                valorFormatado = mensalTxt,
                onValorChange = { mensalTxt = it },
                label = "Aporte mensal"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = taxaTxt,
                    onValueChange = { taxaTxt = it },
                    label = { Text("Taxa (% a.m.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = mesesTxt,
                    onValueChange = { mesesTxt = it.filter(Char::isDigit).take(3) },
                    label = { Text("Meses") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Montante final: ${FormatadorFinanceiro.formatarMoeda(montante)}", fontWeight = FontWeight.Bold, color = ReceitaGreen)
            Text("Total investido: ${FormatadorFinanceiro.formatarMoeda(totalInvestido)}", style = MaterialTheme.typography.bodySmall)
            Text("Juros acumulados: ${FormatadorFinanceiro.formatarMoeda(jurosGanhos)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CalculadoraParcelamento() {
    var valorTxt by remember { mutableStateOf("") }
    var parcelasTxt by remember { mutableStateOf("12") }
    var taxaTxt by remember { mutableStateOf("1.99") }

    val valor = FormatadorFinanceiro.parseCentavosParaDouble(valorTxt)
    val n = (parcelasTxt.toIntOrNull() ?: 1).coerceAtLeast(1)
    val i = (taxaTxt.replace(",", ".").toDoubleOrNull() ?: 0.0) / 100.0

    val parcela = if (i > 0.0) {
        val fator = (1.0 + i).pow(n)
        valor * (i * fator) / (fator - 1.0)
    } else {
        valor / n
    }
    val totalPago = parcela * n
    val juros = (totalPago - valor).coerceAtLeast(0.0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoValorMonetario(
                valorFormatado = valorTxt,
                onValorChange = { valorTxt = it },
                label = "Valor financiado"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = parcelasTxt,
                    onValueChange = { parcelasTxt = it.filter(Char::isDigit).take(3) },
                    label = { Text("Parcelas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = taxaTxt,
                    onValueChange = { taxaTxt = it },
                    label = { Text("Juros (% a.m.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Parcela mensal: ${FormatadorFinanceiro.formatarMoeda(parcela)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Total pago: ${FormatadorFinanceiro.formatarMoeda(totalPago)}", style = MaterialTheme.typography.bodySmall)
            Text("Total em juros: ${FormatadorFinanceiro.formatarMoeda(juros)}", style = MaterialTheme.typography.bodySmall, color = DespesaRed)
        }
    }
}

@Composable
private fun Calculadora503020() {
    var rendaTxt by remember { mutableStateOf("") }
    val renda = FormatadorFinanceiro.parseCentavosParaDouble(rendaTxt)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoValorMonetario(
                valorFormatado = rendaTxt,
                onValorChange = { rendaTxt = it },
                label = "Sua renda mensal líquida"
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("50% Necessidades essenciais: ${FormatadorFinanceiro.formatarMoeda(renda * 0.50)}", fontWeight = FontWeight.SemiBold)
            Text("30% Desejos e estilo de vida: ${FormatadorFinanceiro.formatarMoeda(renda * 0.30)}", fontWeight = FontWeight.SemiBold, color = AmberWarning)
            Text("20% Poupança e investimentos: ${FormatadorFinanceiro.formatarMoeda(renda * 0.20)}", fontWeight = FontWeight.Bold, color = ReceitaGreen)
        }
    }
}

// ==================================================
// 9. MODO VIAGEM
// ==================================================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModoViagemSubScreen(
    config: ModoViagemConfig,
    onSalvar: (ModoViagemConfig) -> Unit
) {
    var ativo by remember(config) { mutableStateOf(config.ativo) }
    var destino by remember(config) { mutableStateOf(config.destino) }
    var moeda by remember(config) { mutableStateOf(config.moeda) }
    var cotacaoTxt by remember(config) { mutableStateOf(String.format(Locale.US, "%.2f", config.cotacao)) }
    var orcamentoTxt by remember(config) {
        mutableStateOf(if (config.orcamento > 0) FormatadorFinanceiro.formatarMoeda(config.orcamento) else "")
    }
    var valorConverterTxt by remember { mutableStateOf("") }

    val moedas = listOf("USD", "EUR", "GBP", "ARS", "PYG")
    val cotacaoNum = cotacaoTxt.replace(",", ".").toDoubleOrNull() ?: 1.0
    val valorEstrangeiro = FormatadorFinanceiro.parseCentavosParaDouble(valorConverterTxt)
    val convertidoReais = valorEstrangeiro * cotacaoNum

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CardToggleRow(
            titulo = "Ativar Modo Viagem",
            subtitulo = "Exibe banner de conversão e acompanhamento na tela inicial",
            checked = ativo,
            onCheckedChange = {
                ativo = it
                onSalvar(
                    config.copy(
                        ativo = it,
                        destino = destino.trim(),
                        moeda = moeda,
                        cotacao = cotacaoNum,
                        orcamento = FormatadorFinanceiro.parseCentavosParaDouble(orcamentoTxt)
                    )
                )
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = destino,
                    onValueChange = { destino = it },
                    label = { Text("Destino da viagem") },
                    placeholder = { Text("Ex: Lisboa, Orlando, Buenos Aires") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Moeda da viagem", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    moedas.forEach { m ->
                        FilterChip(
                            selected = moeda == m,
                            onClick = { moeda = m },
                            label = { Text(m) }
                        )
                    }
                }
                OutlinedTextField(
                    value = cotacaoTxt,
                    onValueChange = { cotacaoTxt = it },
                    label = { Text("Cotação (1 $moeda em R$)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CampoValorMonetario(
                    valorFormatado = orcamentoTxt,
                    onValorChange = { orcamentoTxt = it },
                    label = "Orçamento previsto (R$)"
                )
                Button(
                    onClick = {
                        onSalvar(
                            ModoViagemConfig(
                                ativo = ativo,
                                destino = destino.trim(),
                                moeda = moeda,
                                cotacao = cotacaoNum,
                                orcamento = FormatadorFinanceiro.parseCentavosParaDouble(orcamentoTxt)
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Salvar configurações da viagem")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Conversor rápido ($moeda → BRL)", fontWeight = FontWeight.Bold)
                CampoValorMonetario(
                    valorFormatado = valorConverterTxt,
                    onValorChange = { valorConverterTxt = it },
                    label = "Valor em $moeda",
                    placeholder = "0,00"
                )
                Text(
                    text = "Equivalente: ${FormatadorFinanceiro.formatarMoeda(convertidoReais)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ==================================================
// 10. LEMBRETE DIÁRIO
// ==================================================
@Composable
fun LembreteDiarioSubScreen(
    config: LembreteDiarioConfig,
    onSalvar: (LembreteDiarioConfig) -> Unit
) {
    val context = LocalContext.current
    var ativo by remember(config) { mutableStateOf(config.ativo) }
    var hora by remember(config) { mutableIntStateOf(config.hora) }
    var minuto by remember(config) { mutableIntStateOf(config.minuto) }
    var mensagem by remember(config) { mutableStateOf(config.mensagem) }

    val horarioFormatado = String.format(Locale.US, "%02d:%02d", hora, minuto)

    val permissaoNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedida ->
        if (!concedida) {
            Toast.makeText(
                context,
                "Permissão de notificação negada. Ative nas configurações para receber o lembrete.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun solicitarPermissaoSeNecessario() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val status = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (status != PackageManager.PERMISSION_GRANTED) {
                permissaoNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CardToggleRow(
            titulo = "Ativar Lembrete Diário",
            subtitulo = "Lembra você todos os dias de registrar receitas e despesas",
            checked = ativo,
            onCheckedChange = {
                ativo = it
                if (it) solicitarPermissaoSeNecessario()
                onSalvar(LembreteDiarioConfig(it, hora, minuto, mensagem.trim()))
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Horário do lembrete", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = horarioFormatado,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    hora = h
                                    minuto = m
                                    onSalvar(LembreteDiarioConfig(ativo, h, m, mensagem.trim()))
                                },
                                hora,
                                minuto,
                                true
                            ).show()
                        }
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Alterar hora")
                    }
                }

                OutlinedTextField(
                    value = mensagem,
                    onValueChange = { mensagem = it },
                    label = { Text("Mensagem do lembrete") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSalvar(LembreteDiarioConfig(ativo, hora, minuto, mensagem.trim()))
                        Toast.makeText(context, "Lembrete diário salvo para $horarioFormatado!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Salvar lembrete")
                }
            }
        }
    }
}
