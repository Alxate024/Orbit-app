package com.orbita.mobility.presentation.components

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.orbita.mobility.presentation.theme.OrbitNight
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

    LaunchedEffect(webView) {
        delay(1000) // Buffer for initial load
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
                        cont.resume(result == "true")
                    }
                }
            }
            
            if (isFinished) {
                onFinished()
                break
            }

            if (dataUrl != null && dataUrl.startsWith("\"data:image/jpeg")) {
                val decoded = withContext(Dispatchers.Default) {
                    val b64 = dataUrl.removeSurrounding("\"").substringAfter("base64,")
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
                if (decoded != null) frame = decoded
            }
            delay(50)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(OrbitNight)) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
        frame?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
        }
    }
}
