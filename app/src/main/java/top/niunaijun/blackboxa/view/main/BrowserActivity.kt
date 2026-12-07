package top.niunaijun.blackboxa.view.main

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Message
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class BrowserActivity : AppCompatActivity() {

    private lateinit var webContainer: FrameLayout
    private lateinit var urlInput: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var tabCountBtn: TextView
    private lateinit var backBtn: TextView
    private lateinit var forwardBtn: TextView
    private lateinit var findBar: LinearLayout
    private lateinit var findInput: EditText

    private val tabs = mutableListOf<WebView>()
    private var currentTabIndex = 0
    private var isDesktopMode = false

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private lateinit var fullscreenContainer: FrameLayout

    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    private val FILE_CHOOSER_CODE = 1001

    private val MOBILE_UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        val rootFrame = FrameLayout(this)
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#F1F3F4"))
            setPadding(16, 10, 16, 10)
        }

        urlInput = EditText(this).apply {
            hint = "Search or enter URL"
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            setBackgroundColor(Color.WHITE)
            setPadding(24, 14, 24, 14)
            textSize = 14f
            setTextColor(Color.BLACK)
            setSelectAllOnFocus(true)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val refreshBtn = TextView(this).apply {
            text = "⟳"
            textSize = 20f
            setTextColor(Color.DKGRAY)
            setPadding(20, 8, 20, 8)
            setOnClickListener { getCurrentWebView()?.reload() }
        }

        val clonerSwitchBtn = TextView(this).apply {
            text = "⊞"
            textSize = 22f
            setTextColor(Color.parseColor("#1A73E8"))
            setPadding(16, 8, 12, 8)
            setOnClickListener {
                val intent = Intent(this@BrowserActivity, MainActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
            }
        }

        topBar.addView(urlInput)
        topBar.addView(refreshBtn)
        topBar.addView(clonerSwitchBtn)

        findBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#E8EAED"))
            setPadding(16, 8, 16, 8)
            visibility = View.GONE
        }

        findInput = EditText(this).apply {
            hint = "Find in page..."
            setSingleLine(true)
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) {
                    getCurrentWebView()?.findAllAsync(s.toString())
                }
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            })
        }

        val findNextBtn = TextView(this).apply {
            text = "↓"
            textSize = 18f
            setPadding(20, 8, 20, 8)
            setOnClickListener { getCurrentWebView()?.findNext(true) }
        }

        val findCloseBtn = TextView(this).apply {
            text = "✕"
            textSize = 16f
            setPadding(20, 8, 20, 8)
            setOnClickListener {
                getCurrentWebView()?.clearMatches()
                findBar.visibility = View.GONE
                hideKeyboard()
            }
        }

        findBar.addView(findInput)
        findBar.addView(findNextBtn)
        findBar.addView(findCloseBtn)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 6)
            max = 100
            visibility = View.GONE
        }

        webContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F8F9FA"))
            setPadding(8, 12, 8, 12)
        }

        backBtn = createNavButton("◀") { getCurrentWebView()?.let { if (it.canGoBack()) it.goBack() } }
        forwardBtn = createNavButton("▶") { getCurrentWebView()?.let { if (it.canGoForward()) it.goForward() } }
        val homeBtn = createNavButton("⌂") { getCurrentWebView()?.loadUrl("https://google.com") }
        tabCountBtn = createNavButton("1") { showTabsDialog() }.apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
        }
        val menuBtn = createNavButton("⋮") { showBrowserMenu(it) }

        bottomBar.addView(backBtn)
        bottomBar.addView(forwardBtn)
        bottomBar.addView(homeBtn)
        bottomBar.addView(tabCountBtn)
        bottomBar.addView(menuBtn)

        mainLayout.addView(topBar)
        mainLayout.addView(findBar)
        mainLayout.addView(progressBar)
        mainLayout.addView(webContainer)
        mainLayout.addView(bottomBar)

        fullscreenContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }

        rootFrame.addView(mainLayout)
        rootFrame.addView(fullscreenContainer)
        setContentView(rootFrame)

        urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                loadUrlOrSearch(urlInput.text.toString())
                hideKeyboard()
                true
            } else false
        }

        val incomingUrl = intent?.dataString
        if (!incomingUrl.isNullOrEmpty()) {
            createNewTab(incomingUrl)
        } else {
            createNewTab("https://google.com")
        }
    }

    private fun createNavButton(label: String, onClick: (View) -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(0, 8, 0, 8)
            setOnClickListener(onClick)
        }
    }
    @SuppressLint("SetJavaScriptEnabled")
    private fun createNewTab(url: String) {
        val webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = if (isDesktopMode) DESKTOP_UA else MOBILE_UA
        }

        webView.setDownloadListener { downloadUrl, userAgent, contentDisposition, mimetype, _ ->
            try {
                val request = DownloadManager.Request(Uri.parse(downloadUrl))
                val fileName = URLUtil.guessFileName(downloadUrl, contentDisposition, mimetype)
                request.setMimeType(mimetype)
                request.addRequestHeader("User-Agent", userAgent)
                request.setDescription("Downloading file...")
                request.setTitle(fileName)
                request.allowScanningByMediaScanner()
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)

                val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                Toast.makeText(this, "Downloading: $fileName", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Download failed", Toast.LENGTH_SHORT).show()
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                if (view == getCurrentWebView()) {
                    progressBar.visibility = View.VISIBLE
                    if (!pageUrl.isNullOrEmpty() && !urlInput.hasFocus()) {
                        urlInput.setText(pageUrl)
                    }
                    updateNavButtons()
                }
            }

            override fun onPageFinished(view: WebView?, pageUrl: String?) {
                if (view == getCurrentWebView()) {
                    progressBar.visibility = View.GONE
                    updateNavButtons()
                }
                CookieManager.getInstance().flush()
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val targetUrl = request?.url?.toString() ?: return false
                if (targetUrl.startsWith("http://") || targetUrl.startsWith("https://")) {
                    return false
                }
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
                    true
                } catch (e: Exception) {
                    true
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (view == getCurrentWebView()) {
                    progressBar.progress = newProgress
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                fullscreenContainer.addView(view)
                fullscreenContainer.visibility = View.VISIBLE
            }

            override fun onHideCustomView() {
                if (customView == null) return
                fullscreenContainer.removeView(customView)
                fullscreenContainer.visibility = View.GONE
                customView = null
                customViewCallback?.onCustomViewHidden()
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val tempWebView = WebView(this@BrowserActivity)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        request?.url?.toString()?.let { createNewTab(it) }
                        return true
                    }
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport
                transport?.webView = tempWebView
                resultMsg?.sendToTarget()
                return true
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileUploadCallback?.onReceiveValue(null)
                fileUploadCallback = filePathCallback
                return try {
                    val intent = fileChooserParams?.createIntent()
                    if (intent != null) {
                        startActivityForResult(intent, FILE_CHOOSER_CODE)
                    }
                    true
                } catch (e: Exception) {
                    fileUploadCallback = null
                    false
                }
            }
        }

        tabs.add(webView)
        switchToTab(tabs.size - 1)
        webView.loadUrl(url)
    }
    private fun switchToTab(index: Int) {
        if (index !in tabs.indices) return
        currentTabIndex = index
        webContainer.removeAllViews()
        val activeWebView = tabs[currentTabIndex]
        (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
        webContainer.addView(activeWebView)

        urlInput.setText(activeWebView.url ?: "")
        tabCountBtn.text = "${tabs.size}"
        updateNavButtons()
    }

    private fun closeTab(index: Int) {
        if (tabs.size <= 1) {
            tabs[0].loadUrl("https://google.com")
            return
        }
        val webView = tabs.removeAt(index)
        webView.destroy()
        val nextIndex = if (currentTabIndex >= tabs.size) tabs.size - 1 else currentTabIndex
        switchToTab(nextIndex)
    }

    private fun showTabsDialog() {
        val titles = tabs.mapIndexed { i, wv ->
            val title = wv.title?.takeIf { it.isNotBlank() } ?: wv.url ?: "New Tab"
            "${i + 1}. $title"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Open Tabs (${tabs.size})")
            .setItems(titles) { _, which -> switchToTab(which) }
            .setPositiveButton("+ New Tab") { _, _ -> createNewTab("https://google.com") }
            .setNegativeButton("Close Current") { _, _ -> closeTab(currentTabIndex) }
            .show()
    }

    private fun showBrowserMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, "New Tab")
        popup.menu.add(0, 2, 1, if (isDesktopMode) "✓ Desktop Site" else "Desktop Site")
        popup.menu.add(0, 3, 2, "Downloads")
        popup.menu.add(0, 4, 3, "Find in Page")
        popup.menu.add(0, 5, 4, "Share Link")
        popup.menu.add(0, 6, 5, "Clear History & Data")

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> createNewTab("https://google.com")
                2 -> {
                    isDesktopMode = !isDesktopMode
                    getCurrentWebView()?.apply {
                        settings.userAgentString = if (isDesktopMode) DESKTOP_UA else MOBILE_UA
                        reload()
                    }
                }
                3 -> {
                    try {
                        startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                    } catch (e: Exception) {
                        Toast.makeText(this, "Cannot open downloads", Toast.LENGTH_SHORT).show()
                    }
                }
                4 -> {
                    findBar.visibility = View.VISIBLE
                    findInput.requestFocus()
                }
                5 -> {
                    val shareUrl = getCurrentWebView()?.url ?: ""
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareUrl)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share link via"))
                }
                6 -> {
                    CookieManager.getInstance().removeAllCookies(null)
                    WebStorage.getInstance().deleteAllData()
                    getCurrentWebView()?.clearCache(true)
                    getCurrentWebView()?.clearHistory()
                    Toast.makeText(this, "Browser data cleared!", Toast.LENGTH_SHORT).show()
                }
            }
            true
        }
        popup.show()
    }

    private fun getCurrentWebView(): WebView? = tabs.getOrNull(currentTabIndex)

    private fun updateNavButtons() {
        val wv = getCurrentWebView()
        backBtn.alpha = if (wv?.canGoBack() == true) 1.0f else 0.3f
        forwardBtn.alpha = if (wv?.canGoForward() == true) 1.0f else 0.3f
    }

    private fun loadUrlOrSearch(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        val finalUrl = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://google.com{Uri.encode(trimmed)}"
        }
        getCurrentWebView()?.loadUrl(finalUrl)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(urlInput.windowToken, 0)
        urlInput.clearFocus()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        val newUrl = intent?.dataString
        if (!newUrl.isNullOrEmpty()) {
            createNewTab(newUrl)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == FILE_CHOOSER_CODE) {
            val result = if (resultCode == Activity.RESULT_OK && data != null) {
                WebChromeClient.FileChooserParams.parseResult(resultCode, data)
            } else null
            fileUploadCallback?.onReceiveValue(result)
            fileUploadCallback = null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (customView != null) {
            getCurrentWebView()?.webChromeClient?.onHideCustomView()
            return
        }
        if (findBar.visibility == View.VISIBLE) {
            findBar.visibility = View.GONE
            getCurrentWebView()?.clearMatches()
            return
        }
        val wv = getCurrentWebView()
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else if (tabs.size > 1) {
            closeTab(currentTabIndex)
        } else {
            moveTaskToBack(true)
        }
    }
}
