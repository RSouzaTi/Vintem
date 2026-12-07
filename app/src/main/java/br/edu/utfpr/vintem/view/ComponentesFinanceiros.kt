package br.edu.utfpr.vintem.view

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import br.edu.utfpr.vintem.util.FormatadorFinanceiro
import java.util.Calendar

/**
 * Campo monetário seguro para Compose que mantém o cursor sempre no final
 * do texto formatado (evitando o bug de dígitos embaralhados).
 */
@Composable
fun CampoValorMonetario(
    valorFormatado: String,
    onValorChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "R$ 0,00"
) {
    OutlinedTextField(
        value = TextFieldValue(
            text = valorFormatado,
            selection = TextRange(valorFormatado.length)
        ),
        onValueChange = { novoValor ->
            val formatado = FormatadorFinanceiro.formatarEntradaMoeda(novoValor.text)
            onValorChange(formatado)
        },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Campo de data clicável em toda a sua área (contornando a limitação do
 * OutlinedTextField readOnly que consome toques no Material 3).
 */
@Composable
fun CampoDataSeletor(
    data: String,
    onDataSelecionada: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Data"
) {
    val context = LocalContext.current

    fun abrirDatePicker() {
        val parsed = FormatadorFinanceiro.parseData(data)
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, ano, mes, dia ->
                onDataSelecionada(FormatadorFinanceiro.formatarData(dia, mes + 1, ano))
            },
            parsed?.third ?: cal.get(Calendar.YEAR),
            (parsed?.second ?: (cal.get(Calendar.MONTH) + 1)) - 1,
            parsed?.first ?: cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = data,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(Icons.Default.CalendarToday, contentDescription = "Escolher data")
            },
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = ::abrirDatePicker)
        )
    }
}
