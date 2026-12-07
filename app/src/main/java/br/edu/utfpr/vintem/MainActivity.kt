package br.edu.utfpr.vintem

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import br.edu.utfpr.vintem.ui.theme.VintemTheme
import br.edu.utfpr.vintem.view.ResumoMensalActivity
import br.edu.utfpr.vintem.view.VintemMainScreen
import br.edu.utfpr.vintem.viewmodel.LancamentoViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LancamentoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VintemTheme {
                VintemMainScreen(
                    viewModel = viewModel,
                    onAbrirResumoMensalActivity = {
                        startActivity(Intent(this, ResumoMensalActivity::class.java))
                    }
                )
            }
        }
    }
}
