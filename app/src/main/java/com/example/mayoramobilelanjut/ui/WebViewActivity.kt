package com.example.mayoramobilelanjut.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.util.SessionManager

/**
 * UAS #9: Komponen WebView In-App
 * Digunakan untuk membuka:
 * 1. Portal Web Terintegrasi Mayora SI-PRODIS (Laravel + React)
 * 2. Halaman Pembayaran Midtrans Snap Sandbox
 * 3. Pratinjau Faktur / Invoice HTML interaktif
 */
class WebViewActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_URL = "extra_url"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_HTML_FALLBACK = "extra_html_fallback"
    }

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvTitle: TextView
    private lateinit var tvUrl: TextView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_webview)

        val session = SessionManager(this)
        val url = intent.getStringExtra(EXTRA_URL)?.takeIf { it.isNotBlank() } ?: session.getWebPortalUrl()
        val title = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "Portal Web Mayora SI-PRODIS"
        val htmlFallback = intent.getStringExtra(EXTRA_HTML_FALLBACK)

        webView = findViewById(R.id.webViewContent)
        progressBar = findViewById(R.id.progressWebView)
        tvTitle = findViewById(R.id.tvWebTitle)
        tvUrl = findViewById(R.id.tvWebUrl)
        val btnBack = findViewById<ImageButton>(R.id.btnWebBack)
        val btnReload = findViewById<ImageButton>(R.id.btnWebReload)

        tvTitle.text = title
        tvUrl.text = url

        btnBack.setOnClickListener {
            if (webView.canGoBack()) webView.goBack() else finish()
        }
        btnReload.setOnClickListener { webView.reload() }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            builtInZoomControls = true
            displayZoomControls = false
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                if (!pageUrl.isNullOrBlank()) tvUrl.text = pageUrl
                progressBar.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, pageUrl: String?) {
                progressBar.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true && !htmlFallback.isNullOrBlank()) {
                    webView.loadDataWithBaseURL(null, htmlFallback, "text/html", "UTF-8", null)
                }
            }
        }

        if (!htmlFallback.isNullOrBlank() && url == "local://html") {
            webView.loadDataWithBaseURL(null, htmlFallback, "text/html", "UTF-8", null)
        } else {
            webView.loadUrl(url)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
