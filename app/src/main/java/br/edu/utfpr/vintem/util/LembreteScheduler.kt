package br.edu.utfpr.vintem.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object LembreteScheduler {

    private const val REQUEST_CODE = 4201

    fun atualizarAgendamento(context: Context, config: LembreteDiarioConfig) {
        if (config.ativo) {
            agendar(context, config.hora, config.minuto)
        } else {
            cancelar(context)
        }
    }

    private fun agendar(context: Context, hora: Int, minuto: Int) {
        LembreteDiarioReceiver.criarCanalSeNecessario(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = criarPendingIntent(context)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hora.coerceIn(0, 23))
            set(Calendar.MINUTE, minuto.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun cancelar(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(criarPendingIntent(context))
    }

    private fun criarPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, LembreteDiarioReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
