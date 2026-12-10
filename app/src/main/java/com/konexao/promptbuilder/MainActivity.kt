package com.konexao.promptbuilder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.konexao.promptbuilder.ui.navigation.KonexaoNavGraph
import com.konexao.promptbuilder.ui.theme.KonexaoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KonexaoTheme {
                KonexaoNavGraph()
            }
        }
    }
}
