package com.orbita.mobility.presentation.components

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.orbita.mobility.presentation.theme.OrbitNight
import com.orbita.mobility.presentation.theme.OrbitAccent
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WelcomeTransition(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient()
            loadUrl("file:///android_asset/welcome.html")
        }
    }

    var frame by remember { mutableStateOf<ImageBitmap?>(null) }

    // Failsafe: Si a los 10 segundos no ha terminado la animación por JS, entrar a la app de todos modos
    LaunchedEffect(Unit) {
        delay(10000)
        onFinished()
    }

    LaunchedEffect(webView) {
        delay(1500) // Un poco más de tiempo para el buffer inicial
        while (true) {
            val dataUrl = withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { cont ->
                    webView.evaluateJavascript("(function(){return window.__v ? window.__v() : ''})()") { result ->
                        cont.resume(result as? String)
                    }
                }
            }
            
            val isFinished = withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { cont ->
                    webView.evaluateJavascript("window.__isFinished") { result ->
                        // Manejo más robusto del resultado de JS
                        cont.resume(result?.trim() == "true")
                    }
                }
            }
            
            if (isFinished) {
                onFinished()
                break
            }

            if (dataUrl != null && dataUrl.startsWith("\"data:image/jpeg")) {
                val decoded = withContext(Dispatchers.Default) {
                    try {
                        val b64 = dataUrl.removeSurrounding("\"").substringAfter("base64,")
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    } catch (e: Exception) {
                        null
                    }
                }
                if (decoded != null) frame = decoded
            }
            delay(100) // Bajamos a 10 FPS para evitar congelar el Main Thread en emuladores lentos
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(OrbitNight)) {
        // WebView oculto para procesamiento
        AndroidView(
            factory = { webView }, 
            modifier = Modifier.size(1.dp).alpha(0.01f) // Lo hacemos casi invisible y diminuto
        )
        
        frame?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
        }

        // Botón de emergencia para saltar si se queda colgado
        Text(
            text = "Skip >",
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .clickable { onFinished() }
        )
    }
}
