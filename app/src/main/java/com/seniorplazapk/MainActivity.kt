package com.seniorplazapk

import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.seniorplazapk.ui.theme.SeniorplazapkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SeniorplazapkTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Llamamos a la función que cargará tu web
                    MyWebViewContent(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun MyWebViewContent(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                // --- CONFIGURACIÓN CRÍTICA PARA MODALES ---
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true // IMPORTANTE: Muchos modales usan esto para guardar estados
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.javaScriptCanOpenWindowsAutomatically = true // Permite que JS abra ventanas/modales

                // Esto es lo que permite que los diálogos y modales se dibujen
                webChromeClient = WebChromeClient()

                webViewClient = WebViewClient()
                // ------------------------------------------

                loadUrl("file:///android_asset/index.html")
            }
        }
    )
}
