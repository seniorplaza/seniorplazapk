package com.seniorplazapk

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import android.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.seniorplazapk.ui.theme.SeniorplazapkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Como la app original (Capacitor con StatusBar overlaysWebView):
        // la web se extiende bajo las barras, sin margen extra arriba/abajo.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        enableEdgeToEdge()
        setContent {
            SeniorplazapkTheme {
                // Pantalla completa: la web ya gestiona sus cabeceras,
                // sin márgenes arriba/abajo como en la app original.
                MyWebViewContent(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun MyWebViewContent(modifier: Modifier = Modifier) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    // Selector de archivos del sistema para los <input type="file">
    // (subir fotos, nóminas PDF, GPX, restaurar copia...).
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(
            result.resultCode, result.data
        )
        fileCallback?.onReceiveValue(uris)
        fileCallback = null
    }

    // Botón atrás: navega atrás en la web antes de salir de la app.
    BackHandler {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack()
        else (wv?.context as? ComponentActivity)?.finish()
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.javaScriptCanOpenWindowsAutomatically = true
                // Gestos táctiles y zoom como en el navegador móvil.
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                webChromeClient = object : WebChromeClient() {
                    override fun onShowFileChooser(
                        view: WebView?,
                        callback: ValueCallback<Array<Uri>>?,
                        params: FileChooserParams?
                    ): Boolean {
                        fileCallback?.onReceiveValue(null)
                        fileCallback = callback
                        return try {
                            val intent = params?.createIntent()
                            if (intent == null) throw Exception("sin intent")
                            fileLauncher.launch(intent)
                            true
                        } catch (e: Exception) {
                            fileCallback = null
                            false
                        }
                    }
                }
                webViewClient = WebViewClient()

                // Descargas (copia de seguridad, CSV, PDF) a la carpeta Descargas.
                setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                    try {
                        val request = DownloadManager.Request(Uri.parse(url))
                        request.setMimeType(mimeType)
                        request.addRequestHeader("User-Agent", userAgent)
                        request.setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                        request.setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        )
                        request.setDestinationInExternalPublicDir(
                            Environment.DIRECTORY_DOWNLOADS,
                            URLUtil.guessFileName(url, contentDisposition, mimeType)
                        )
                        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE)
                            as DownloadManager
                        dm.enqueue(request)
                        Toast.makeText(context, "Descargando…", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(
                            context, "No se pudo descargar", Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                loadUrl("file:///android_asset/index.html")
                webView = this
            }
        }
    )
}
