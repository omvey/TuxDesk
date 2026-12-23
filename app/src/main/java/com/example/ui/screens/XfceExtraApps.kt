package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TuxAmber
import com.example.ui.theme.TuxCyan
import com.example.ui.theme.TuxGreen
import com.example.ui.theme.TuxRed
import com.example.ui.theme.TuxTextPrimaryDark
import com.example.ui.theme.TuxTextSecondaryDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder
import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sqrt

private const val DEFAULT_BROWSER_HOME = "https://duckduckgo.com"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun XfceBrowserApp() {
    val context = LocalContext.current
    var addressText by remember { mutableStateOf(DEFAULT_BROWSER_HOME) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    val webView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            setBackgroundColor(android.graphics.Color.WHITE)
        }
    }

    DisposableEffect(webView) {
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val scheme = request?.url?.scheme?.lowercase(Locale.ROOT) ?: return true
                return scheme != "http" && scheme != "https"
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                isLoading = true
                if (!url.isNullOrBlank()) addressText = url
                canGoBack = view?.canGoBack() == true
                canGoForward = view?.canGoForward() == true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                isLoading = false
                if (!url.isNullOrBlank()) addressText = url
                canGoBack = view?.canGoBack() == true
                canGoForward = view?.canGoForward() == true
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress = newProgress
                isLoading = newProgress in 1..99
            }
        }
        webView.loadUrl(DEFAULT_BROWSER_HOME)
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val target = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.contains('.') && !trimmed.contains(' ') -> "https://$trimmed"
            else -> {
                val q = URLEncoder.encode(trimmed, "UTF-8")
                "https://duckduckgo.com/?q=$q"
            }
        }
        addressText = target
        webView.loadUrl(target)
    }

    val bookmarks = listOf(
        "DuckDuckGo" to "https://duckduckgo.com",
        "Wikipedia" to "https://en.m.wikipedia.org",
        "XFCE" to "https://www.xfce.org",
        "Debian" to "https://www.debian.org",
        "Termux" to "https://wiki.termux.com",
        "GitHub" to "https://github.com",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121923))
    ) {
        // Browser Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1B2432))
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { if (webView.canGoBack()) webView.goBack() },
                enabled = canGoBack,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_browser_back),
                    tint = if (canGoBack) TuxTextPrimaryDark else TuxTextSecondaryDark.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = { if (webView.canGoForward()) webView.goForward() },
                enabled = canGoForward,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = stringResource(R.string.cd_browser_forward),
                    tint = if (canGoForward) TuxTextPrimaryDark else TuxTextSecondaryDark.copy(alpha = 0.4f),
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0E141D))
                    .border(0.6.dp, Color(0xFF2D3C50), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = TuxTextSecondaryDark,
                    modifier = Modifier.size(14.dp),
                )
                BasicTextField(
                    value = addressText,
                    onValueChange = { addressText = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TuxTextPrimaryDark,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                    ),
                    cursorBrush = SolidColor(TuxCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigateTo(addressText) }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("xfce_browser_url_input"),
                )
            }

            IconButton(onClick = { webView.reload() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.cd_browser_reload),
                    tint = TuxCyan,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = { navigateTo(DEFAULT_BROWSER_HOME) }) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = stringResource(R.string.cd_browser_home),
                    tint = TuxTextSecondaryDark,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Quick Bookmarks Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F151E))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            bookmarks.forEach { (label, url) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1A2230))
                        .border(0.5.dp, Color(0xFF2B384B), RoundedCornerShape(6.dp))
                        .clickable { navigateTo(url) }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = label,
                        color = TuxCyan,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                    )
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = TuxCyan,
                trackColor = Color(0xFF0E141D),
            )
        } else {
            HorizontalDivider(color = Color(0xFF233044), thickness = 0.5.dp)
        }

        AndroidView(
            factory = { webView },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}

@Composable
fun XfceCalculatorApp() {
    var expression by remember { mutableStateOf("") }
    var lastHistory by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val previewResult = remember(expression) {
        if (expression.isBlank()) ""
        else MathEvaluator.evaluate(expression).getOrNull()?.let { formatNumber(it) } ?: ""
    }

    fun appendToken(token: String) {
        errorMsg = null
        expression += token
    }

    fun calculateEquals() {
        if (expression.isBlank()) return
        val res = MathEvaluator.evaluate(expression)
        res.onSuccess { value ->
            val formatted = formatNumber(value)
            lastHistory = "$expression = $formatted"
            expression = formatted
            errorMsg = null
        }.onFailure {
            errorMsg = it.message ?: "Error"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E141D))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Display Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF151E2B))
                .border(0.6.dp, Color(0xFF28374C), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = lastHistory.ifBlank { "XFCE Calc" },
                color = TuxTextSecondaryDark,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = expression.ifBlank { "0" },
                color = TuxTextPrimaryDark,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("xfce_calc_display"),
            )
            Text(
                text = errorMsg ?: if (previewResult.isNotBlank() && previewResult != expression) "= $previewResult" else "",
                color = if (errorMsg != null) TuxRed else TuxGreen,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }

        // Scientific Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            CalcKey("(", Modifier.weight(1f), bg = Color(0xFF1A2535), fg = TuxCyan) { appendToken("(") }
            CalcKey(")", Modifier.weight(1f), bg = Color(0xFF1A2535), fg = TuxCyan) { appendToken(")") }
            CalcKey("^", Modifier.weight(1f), bg = Color(0xFF1A2535), fg = TuxCyan) { appendToken("^") }
            CalcKey("√", Modifier.weight(1f), bg = Color(0xFF1A2535), fg = TuxCyan) { appendToken("sqrt(") }
            CalcKey("π", Modifier.weight(1f), bg = Color(0xFF1A2535), fg = TuxCyan) { appendToken("pi") }
        }

        // Standard Rows
        val rows = listOf(
            listOf("C", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "00", "="),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "%")
                        val isEq = key == "="
                        val isClear = key == "C"
                        val bg = when {
                            isEq -> TuxCyan
                            isClear -> TuxRed.copy(alpha = 0.22f)
                            isOp -> Color(0xFF223044)
                            else -> Color(0xFF17202C)
                        }
                        val fg = when {
                            isEq -> Color(0xFF001E2E)
                            isClear -> TuxRed
                            isOp -> TuxAmber
                            else -> TuxTextPrimaryDark
                        }

                        if (key == "⌫") {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF223044))
                                    .border(0.5.dp, Color(0xFF2D3C50), RoundedCornerShape(8.dp))
                                    .clickable {
                                        errorMsg = null
                                        if (expression.isNotEmpty()) {
                                            expression = if (expression.endsWith("sqrt(")) {
                                                expression.dropLast(5)
                                            } else if (expression.endsWith("pi")) {
                                                expression.dropLast(2)
                                            } else {
                                                expression.dropLast(1)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Backspace",
                                    tint = TuxAmber,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            CalcKey(
                                label = key,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                bg = bg,
                                fg = fg,
                                bold = isEq || isOp || isClear,
                            ) {
                                when (key) {
                                    "C" -> {
                                        expression = ""
                                        errorMsg = null
                                    }
                                    "=" -> calculateEquals()
                                    else -> appendToken(key)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    modifier: Modifier = Modifier,
    bg: Color,
    fg: Color,
    bold: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(0.5.dp, Color(0xFF2A394D), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("calc_key_$label"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp,
        )
    }
}

@Composable
fun XfceImageViewerApp(
    initialFilePath: String?,
) {
    val context = LocalContext.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var activeFilePath by remember(initialFilePath) { mutableStateOf(initialFilePath) }
    var loadedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var metaLabel by remember { mutableStateOf("xfce_wallpaper.jpg (sample)") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            activeFilePath = null
            zoom = 1f
            offset = Offset.Zero
            rotationDeg = 0f
        }
    }

    LaunchedEffect(pickedUri, activeFilePath) {
        errorText = null
        when {
            pickedUri != null -> {
                val uri = pickedUri!!
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                if (decoded != null) {
                    loadedBitmap = decoded
                    metaLabel = "${decoded.width}×${decoded.height} • Gallery photo"
                } else {
                    loadedBitmap = null
                    errorText = "Unable to decode selected image"
                }
            }
            !activeFilePath.isNullOrBlank() -> {
                val file = File(activeFilePath!!)
                val decoded = withContext(Dispatchers.IO) {
                    runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
                }
                if (decoded != null) {
                    loadedBitmap = decoded
                    metaLabel = "${file.name} • ${decoded.width}×${decoded.height}"
                } else {
                    loadedBitmap = null
                    errorText = "Cannot load ${file.name}"
                }
            }
            else -> {
                loadedBitmap = null
                metaLabel = "xfce_wallpaper.jpg (built-in sample)"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0E14))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A2331))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.testTag("xfce_img_open_button"),
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = TuxCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open", color = TuxCyan, fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { rotationDeg = (rotationDeg + 90f) % 360f }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.RotateRight,
                    contentDescription = stringResource(R.string.cd_rotate_image),
                    tint = TuxTextPrimaryDark,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = {
                zoom = 1f
                offset = Offset.Zero
                rotationDeg = 0f
            }) {
                Icon(
                    imageVector = Icons.Default.CenterFocusWeak,
                    contentDescription = "Reset image zoom",
                    tint = TuxTextSecondaryDark,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(0.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                        offset = if (zoom > 1.02f) offset + pan else Offset.Zero
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = {
                        zoom = if (zoom > 1.2f) 1f else 2.2f
                        offset = Offset.Zero
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            val imgModifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoom,
                    scaleY = zoom,
                    translationX = offset.x,
                    translationY = offset.y,
                    rotationZ = rotationDeg,
                )

            when {
                errorText != null -> {
                    Text(
                        text = errorText!!,
                        color = TuxRed,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                    )
                }
                loadedBitmap != null -> {
                    Image(
                        bitmap = loadedBitmap!!.asImageBitmap(),
                        contentDescription = metaLabel,
                        contentScale = ContentScale.Fit,
                        modifier = imgModifier,
                    )
                }
                else -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_xfce_wallpaper_1797992498563),
                        contentDescription = stringResource(R.string.cd_xfce_wallpaper),
                        contentScale = ContentScale.Fit,
                        modifier = imgModifier,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF151C26))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = metaLabel,
                color = TuxTextSecondaryDark,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(zoom * 100).toInt()}%",
                color = TuxCyan,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
            )
        }
    }
}

private fun formatNumber(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return "Error"
    return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
        value.toLong().toString()
    } else {
        DecimalFormat("0.########").format(value)
    }
}

/**
 * Pure-Kotlin recursive descent math evaluator for XfceCalculatorApp.
 */
private object MathEvaluator {
    fun evaluate(raw: String): Result<Double> = runCatching {
        val expr = raw
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "pi")
            .replace(" ", "")
        require(expr.isNotEmpty()) { "Empty" }
        val parser = Parser(expr)
        val result = parser.parseExpression()
        require(parser.isAtEnd()) { "Syntax error" }
        require(!result.isNaN() && !result.isInfinite()) { "Math error" }
        result
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        private fun peek(): Char = if (pos < s.length) s[pos] else '\u0000'

        private fun consume(expected: Char): Boolean {
            if (peek() == expected) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    consume('+') -> x + parseTerm()
                    consume('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                x = when {
                    consume('*') -> x * parsePower()
                    consume('/') -> {
                        val d = parsePower()
                        require(d != 0.0) { "Divide by 0" }
                        x / d
                    }
                    consume('%') -> x % parsePower()
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseUnary()
            if (consume('^')) {
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseUnary(): Double = when {
            consume('+') -> parseUnary()
            consume('-') -> -parseUnary()
            else -> parsePrimary()
        }

        private fun parsePrimary(): Double {
            if (consume('(')) {
                val x = parseExpression()
                require(consume(')')) { "Missing )" }
                return x
            }
            if (s.startsWith("sqrt(", pos)) {
                pos += 5
                val arg = parseExpression()
                require(consume(')')) { "Missing )" }
                require(arg >= 0.0) { "Negative √" }
                return sqrt(arg)
            }
            if (s.startsWith("pi", pos)) {
                pos += 2
                return PI
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                pos++
            }
            require(pos > start) { "Syntax error" }
            return s.substring(start, pos).toDoubleOrNull() ?: error("Invalid number")
        }
    }
}
