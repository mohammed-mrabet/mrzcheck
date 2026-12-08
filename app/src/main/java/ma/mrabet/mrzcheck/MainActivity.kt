package ma.mrabet.mrzcheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import ma.mrabet.mrzcheck.ui.MrzCheckTheme
import ma.mrabet.mrzcheck.ui.MrzScreen

class MainActivity : ComponentActivity() {

    private val viewModel: MrzViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MrzCheckTheme {
                MrzScreen(viewModel)
            }
        }
    }
}
