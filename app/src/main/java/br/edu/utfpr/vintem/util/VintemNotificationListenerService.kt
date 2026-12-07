package br.edu.utfpr.vintem.util

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import br.edu.utfpr.vintem.model.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Escuta notificações de aplicativos bancários instalados no dispositivo e
 * registra automaticamente compras, Pix e transferências no banco Room do Vintém.
 */
class VintemNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val packageName = sbn.packageName ?: return
        if (packageName == applicationContext.packageName) return

        val prefs = VintemPreferences(applicationContext)
        if (!prefs.carregarCapturaNotificacoesAtiva()) return

        val extras = notification.extras ?: return
        val titulo = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val texto = bigText.ifBlank {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        }

        val pacotesAtivos = prefs.carregarBancosMonitorados()
        val lancamento = BancosSuportados.processarNotificacaoBancaria(
            packageName = packageName,
            titulo = titulo,
            texto = texto,
            pacotesAtivos = pacotesAtivos
        ) ?: return

        val assinatura = "$packageName|${lancamento.tipo}|${lancamento.valor}|${lancamento.descricao}"
        if (prefs.isDuplicadaRecente(assinatura)) return

        serviceScope.launch {
            try {
                val dao = AppDatabase.getDatabase(applicationContext).lancamentoDao()
                dao.insert(lancamento)
                val sinal = if (lancamento.tipo == "Receita") "+" else "-"
                prefs.salvarUltimaCaptura(
                    "${lancamento.descricao} • $sinal${FormatadorFinanceiro.formatarMoeda(lancamento.valor)}"
                )
            } catch (_: Exception) {
                // Evita derrubar o serviço em caso de erro inesperado de I/O
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
