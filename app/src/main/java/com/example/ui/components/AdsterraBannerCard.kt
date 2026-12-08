package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.BuildConfig

private object AdsterraConfig {
    private val KEY_REGEX = Regex("^[a-zA-Z0-9_-]{8,64}$")
    private val HOST_REGEX = Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")
    private val HTTPS_URL_REGEX = Regex("^https://[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}(/[a-zA-Z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]*)?$")

    val bannerKey: String = BuildConfig.ADSTERRA_BANNER_KEY
        .trim()
        .removeSurrounding("\"")
        .removeSurrounding("'")

    val rawScriptConfig: String = BuildConfig.ADSTERRA_SCRIPT_HOST
        .trim()
        .removeSurrounding("\"")
        .removeSurrounding("'")
        .ifBlank { "www.highperformanceformat.com" }

    val resolvedHost: String
        get() = if (rawScriptConfig.startsWith("https://", ignoreCase = true)) {
            runCatching { Uri.parse(rawScriptConfig).host.orEmpty() }
                .getOrDefault("www.highperformanceformat.com")
                .ifBlank { "www.highperformanceformat.com" }
        } else {
            rawScriptConfig
        }

    val directClickUrl: String?
        get() = rawScriptConfig.takeIf {
            it.startsWith("https://", ignoreCase = true) && HTTPS_URL_REGEX.matches(it)
        }

    val isConfigured: Boolean
        get() {
            val validKey = bannerKey != "YOUR_ADSTERRA_BANNER_KEY" && KEY_REGEX.matches(bannerKey)
            val validHost = HOST_REGEX.matches(resolvedHost)
            val validConfig = validHost && (
                !rawScriptConfig.startsWith("https://", ignoreCase = true) ||
                    HTTPS_URL_REGEX.matches(rawScriptConfig)
                )
            return validKey && validConfig
        }

    fun buildBannerHtml(): String {
        val scriptTags = buildString {
            if (rawScriptConfig.startsWith("https://", ignoreCase = true) &&
                rawScriptConfig.endsWith(".js", ignoreCase = true) &&
                HTTPS_URL_REGEX.matches(rawScriptConfig)
            ) {
                appendLine("""<script type="text/javascript" src="$rawScriptConfig"></script>""")
            } else {
                appendLine("""<script type="text/javascript" src="https://$resolvedHost/$bannerKey/invoke.js"></script>""")
                if (resolvedHost != "www.highperformanceformat.com") {
                    appendLine("""<script type="text/javascript" src="https://www.highperformanceformat.com/$bannerKey/invoke.js"></script>""")
                }
            }
        }

        return """
            <!DOCTYPE html>
            <html>
              <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                <style>
                  html, body {
                    margin: 0;
                    padding: 0;
                    width: 100%;
                    height: 100%;
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    background: transparent;
                    overflow: hidden;
                  }
                </style>
              </head>
              <body>
                <script type="text/javascript">
                  atOptions = {
                    'key' : '$bannerKey',
                    'format' : 'iframe',
                    'height' : 50,
                    'width' : 320,
                    'params' : {}
                  };
                </script>
                $scriptTags
              </body>
            </html>
        """.trimIndent()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdsterraBannerCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isLive = remember { AdsterraConfig.isConfigured }
    val bannerHtml = remember(isLive) {
        if (isLive) AdsterraConfig.buildBannerHtml() else ""
    }
    val clickUrl = remember { AdsterraConfig.directClickUrl }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("adsterra_banner_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ADVERTISEMENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (isLive) "Sponsored" else "Ad Slot",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isLive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .then(
                            if (clickUrl != null) {
                                Modifier.clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clickUrl)))
                                    }
                                }
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                setBackgroundColor(AndroidColor.TRANSPARENT)
                                isVerticalScrollBarEnabled = false
                                isHorizontalScrollBarEnabled = false
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    setSupportMultipleWindows(false)
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val uri = request?.url ?: return true
                                        val scheme = uri.scheme?.lowercase()
                                        if (scheme == "https" || scheme == "http") {
                                            runCatching {
                                                ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            }
                                        }
                                        return true
                                    }
                                }
                                loadDataWithBaseURL(
                                    "https://${AdsterraConfig.resolvedHost}/",
                                    bannerHtml,
                                    "text/html",
                                    "UTF-8",
                                    null,
                                )
                            }
                        },
                        onRelease = { webView ->
                            webView.stopLoading()
                            webView.destroy()
                        },
                        modifier = Modifier
                            .width(320.dp)
                            .height(50.dp),
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Sponsored banner",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sponsored Banner (320×50)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Configure your Adsterra key in Secrets to show live ads",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
