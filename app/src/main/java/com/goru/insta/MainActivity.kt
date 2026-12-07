package com.goru.insta

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.HttpAuthHandler
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.concurrent.Executor

/**
 * GORU INSTA is an independent app shell for Instagram's official website.
 * It does not collect Instagram passwords or imitate Instagram's login screen.
 */
class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var pageTitle: TextView
    private lateinit var proxyButton: Button
    private var uploadCallback: ValueCallback<Array<Uri>>? = null
    private val fileRequestCode = 4102

    private val homeUrl = "https://www.instagram.com/"
    private val proxyPrefs by lazy { getSharedPreferences("proxy_settings", MODE_PRIVATE) }
    private val secureProxyPrefs by lazy {
        val masterKey = MasterKey.Builder(this)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            this,
            "secure_proxy_credentials",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    private val proxyTypes = arrayOf("HTTP", "HTTPS", "SOCKS5")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 0 // Keep normal Android status/navigation bars.

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(8))
            setBackgroundColor(Color.WHITE)
        }
        val brand = TextView(this).apply {
            text = "GORU INSTA"
            textSize = 20f
            setTextColor(Color.rgb(38, 38, 38))
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
        pageTitle = TextView(this).apply {
            text = "Instagram"
            textSize = 12f
            setTextColor(Color.rgb(120, 120, 120))
        }
        header.addView(brand)
        header.addView(pageTitle)
        root.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
        }
        root.addView(progressBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(3)
        ))

        webView = WebView(this)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
            cacheMode = WebSettings.LOAD_DEFAULT
            allowFileAccess = false
            allowContentAccess = true
            builtInZoomControls = false
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                return when (uri.scheme?.lowercase()) {
                    "https", "http" -> false // Keep the site's normal navigation and sign-in redirects.
                    else -> {
                        try {
                            startActivity(Intent(Intent.ACTION_VIEW, uri))
                        } catch (_: Exception) {
                            Toast.makeText(this@MainActivity, "No app found to open this link", Toast.LENGTH_SHORT).show()
                        }
                        true
                    }
                }
            }

            override fun onReceivedHttpAuthRequest(
                view: WebView,
                handler: HttpAuthHandler,
                host: String,
                realm: String
            ) {
                val proxyHost = proxyPrefs.getString("host", "").orEmpty()
                val username = secureProxyPrefs.getString("username", "").orEmpty()
                val password = secureProxyPrefs.getString("password", "").orEmpty()
                if (proxyPrefs.getBoolean("enabled", false) &&
                    host.equals(proxyHost, ignoreCase = true) &&
                    username.isNotBlank()
                ) {
                    handler.proceed(username, password)
                } else {
                    super.onReceivedHttpAuthRequest(view, handler, host, realm)
                }
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                progressBar.visibility = View.VISIBLE
                pageTitle.text = "Loading Instagram…"
            }

            override fun onPageFinished(view: WebView, url: String) {
                progressBar.visibility = View.GONE
                pageTitle.text = try {
                    Uri.parse(url).host ?: "Instagram"
                } catch (_: Exception) {
                    "Instagram"
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }

            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                uploadCallback?.onReceiveValue(null)
                uploadCallback = callback
                return try {
                    startActivityForResult(params.createIntent(), fileRequestCode)
                    true
                } catch (_: Exception) {
                    uploadCallback = null
                    callback.onReceiveValue(null)
                    Toast.makeText(this@MainActivity, "Unable to open file picker", Toast.LENGTH_SHORT).show()
                    false
                }
            }
        }

        // WebView content and the floating proxy control share this frame.
        val webFrame = FrameLayout(this)
        webFrame.addView(webView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        proxyButton = Button(this).apply {
            textSize = 11f
            isAllCaps = false
            setPadding(dp(10), 0, dp(10), 0)
            setOnClickListener { showProxyDialog() }
        }
        val proxyButtonParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(48), Gravity.END or Gravity.BOTTOM
        ).apply {
            setMargins(dp(8), dp(8), dp(14), dp(16))
        }
        webFrame.addView(proxyButton, proxyButtonParams)
        root.addView(webFrame, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(5), dp(5), dp(5))
            setBackgroundColor(Color.rgb(250, 250, 250))
        }
        fun addControl(label: String, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 12f
                minHeight = dp(44)
                setPadding(dp(3), 0, dp(3), 0)
                setOnClickListener { action() }
            }
            controls.addView(button, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
        }
        addControl("Home") { webView.loadUrl(homeUrl) }
        addControl("Back") {
            if (webView.canGoBack()) webView.goBack()
            else Toast.makeText(this, "You're on the home page", Toast.LENGTH_SHORT).show()
        }
        addControl("Forward") { if (webView.canGoForward()) webView.goForward() }
        addControl("Refresh") { webView.reload() }
        addControl("Browser") { openInBrowser() }
        root.addView(controls)
        setContentView(root)
        updateProxyButton()

        // Apply a saved proxy before the first page navigation.
        if (proxyPrefs.getBoolean("enabled", false)) {
            val host = proxyPrefs.getString("host", "").orEmpty()
            val port = proxyPrefs.getInt("port", 0)
            val type = proxyPrefs.getString("type", "HTTP").orEmpty()
            if (host.isNotBlank() && port in 1..65535 && type in proxyTypes) {
                applyProxyConfig(type, host, port, reloadAfterApply = false) {
                    restoreOrOpenPage(savedInstanceState)
                }
            } else {
                proxyPrefs.edit().putBoolean("enabled", false).apply()
                restoreOrOpenPage(savedInstanceState)
            }
        } else {
            restoreOrOpenPage(savedInstanceState)
        }
    }

    private fun restoreOrOpenPage(savedInstanceState: Bundle?) {
        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(homeUrl)
        }
    }

    private fun showProxyDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val typeLabel = TextView(this).apply {
            text = "Proxy type"
            textSize = 14f
        }
        val typeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                proxyTypes
            )
            val savedType = proxyPrefs.getString("type", "HTTP")
            setSelection(proxyTypes.indexOf(savedType).coerceAtLeast(0))
        }
        val hostLabel = TextView(this).apply {
            text = "Proxy hostname or IP"
            textSize = 14f
            setPadding(0, dp(12), 0, 0)
        }
        val hostInput = EditText(this).apply {
            hint = "e.g. 192.0.2.10"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setText(proxyPrefs.getString("host", ""))
        }
        val portLabel = TextView(this).apply {
            text = "Port"
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }
        val portInput = EditText(this).apply {
            hint = "e.g. 8080 or 1080"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_NUMBER
            val savedPort = proxyPrefs.getInt("port", 0)
            if (savedPort > 0) setText(savedPort.toString())
        }
        form.addView(typeLabel)
        form.addView(typeSpinner)
        form.addView(hostLabel)
        form.addView(hostInput)
        form.addView(portLabel)
        form.addView(portInput)

        val usernameLabel = TextView(this).apply {
            text = "Proxy username (optional)"
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }
        val usernameInput = EditText(this).apply {
            hint = "Username"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            setText(secureProxyPrefs.getString("username", ""))
        }
        val passwordLabel = TextView(this).apply {
            text = "Proxy password (optional)"
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }
        val passwordInput = EditText(this).apply {
            hint = "Password"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(secureProxyPrefs.getString("password", ""))
        }
        form.addView(usernameLabel)
        form.addView(usernameInput)
        form.addView(passwordLabel)
        form.addView(passwordInput)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Floating Proxy")
            .setView(form)
            .setPositiveButton("Save & Turn ON", null)
            .setNeutralButton("Turn OFF", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val host = hostInput.text.toString().trim()
                val port = portInput.text.toString().toIntOrNull()
                val type = typeSpinner.selectedItem.toString()
                if (host.isBlank() || port == null || port !in 1..65535) {
                    Toast.makeText(this, "Enter a valid proxy host and port (1–65535)", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                proxyPrefs.edit()
                    .putString("type", type)
                    .putString("host", host)
                    .putInt("port", port)
                    .putBoolean("enabled", true)
                    .apply()
                secureProxyPrefs.edit()
                    .putString("username", usernameInput.text.toString())
                    .putString("password", passwordInput.text.toString())
                    .apply()
                applyProxyConfig(type, host, port, reloadAfterApply = true)
                dialog.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                turnProxyOff()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun applyProxyConfig(
        type: String,
        host: String,
        port: Int,
        reloadAfterApply: Boolean,
        onApplied: (() -> Unit)? = null
    ) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            proxyPrefs.edit().putBoolean("enabled", false).apply()
            updateProxyButton()
            Toast.makeText(this, "Proxy override is not supported by this Android System WebView", Toast.LENGTH_LONG).show()
            onApplied?.invoke()
            return
        }

        val scheme = when (type) {
            "SOCKS5" -> "socks"
            "HTTPS" -> "https"
            else -> "http"
        }
        val proxyUrl = "$scheme://$host:$port"
        try {
            val config = ProxyConfig.Builder().addProxyRule(proxyUrl).build()
            ProxyController.getInstance().setProxyOverride(
                config,
                Executor { command -> runOnUiThread(command) },
                Runnable {
                    updateProxyButton()
                    if (reloadAfterApply) webView.reload()
                    Toast.makeText(this, "$type proxy enabled", Toast.LENGTH_SHORT).show()
                    onApplied?.invoke()
                }
            )
        } catch (error: Exception) {
            proxyPrefs.edit().putBoolean("enabled", false).apply()
            updateProxyButton()
            Toast.makeText(this, "Could not enable proxy: ${error.message ?: "unsupported configuration"}", Toast.LENGTH_LONG).show()
            onApplied?.invoke()
        }
    }

    private fun turnProxyOff() {
        proxyPrefs.edit().putBoolean("enabled", false).apply()
        updateProxyButton()
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            webView.reload()
            Toast.makeText(this, "Proxy is OFF", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            ProxyController.getInstance().clearProxyOverride(
                Executor { command -> runOnUiThread(command) },
                Runnable {
                    updateProxyButton()
                    webView.reload()
                    Toast.makeText(this, "Proxy is OFF", Toast.LENGTH_SHORT).show()
                }
            )
        } catch (_: Exception) {
            webView.reload()
            Toast.makeText(this, "Proxy is OFF", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateProxyButton() {
        if (!::proxyButton.isInitialized) return
        val enabled = proxyPrefs.getBoolean("enabled", false)
        proxyButton.text = if (enabled) "Proxy ON" else "Proxy OFF"
        proxyButton.setTextColor(Color.WHITE)
        proxyButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
            if (enabled) Color.rgb(35, 145, 85) else Color.rgb(65, 75, 90)
        ))
    }

    private fun openInBrowser() {
        val current = if (::webView.isInitialized) webView.url ?: homeUrl else homeUrl
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current)))
        } catch (_: Exception) {
            Toast.makeText(this, "No browser is available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onSaveInstanceState(outState: Bundle) {
        if (::webView.isInitialized) webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == fileRequestCode) {
            val result = if (resultCode == Activity.RESULT_OK) {
                WebChromeClient.FileChooserParams.parseResult(resultCode, data)
            } else null
            uploadCallback?.onReceiveValue(result)
            uploadCallback = null
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        uploadCallback?.onReceiveValue(null)
        uploadCallback = null
        if (::webView.isInitialized) {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }
}
