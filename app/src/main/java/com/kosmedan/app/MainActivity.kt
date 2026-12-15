package com.kosmedan.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var container: FrameLayout
    private lateinit var webView: WebView
    private var popupWebView: WebView? = null

    // FIX UPLOAD FOTO: Penampung callback file picker
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (fileUploadCallback == null) return@registerForActivityResult
        var results: Array<Uri>? = null
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            if (data != null) {
                if (data.clipData != null) {
                    val count = data.clipData!!.itemCount
                    val uris = ArrayList<Uri>()
                    for (i in 0 until count) {
                        uris.add(data.clipData!!.getItemAt(i).uri)
                    }
                    results = uris.toTypedArray()
                } else if (data.data != null) {
                    results = arrayOf(data.data!!)
                }
            }
        }
        fileUploadCallback?.onReceiveValue(results)
        fileUploadCallback = null
    }

    private fun openFilePicker(filePathCallback: ValueCallback<Array<Uri>>?, fileChooserParams: WebChromeClient.FileChooserParams): Boolean {
        fileUploadCallback?.onReceiveValue(null)
        fileUploadCallback = filePathCallback
        try {
            val intent = fileChooserParams.createIntent()
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            filePickerLauncher.launch(intent)
        } catch (e: Exception) {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            intent.type = "image/*"
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            filePickerLauncher.launch(intent)
        }
        return true
    }

    // FIX WA: Fungsi khusus buka link WA / intent:// biar ga halaman putih
    private fun handleExternalLink(url: String): Boolean {
        if (url.startsWith("intent://")) {
            try {
                val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                startActivity(intent)
            } catch (e: Exception) {
                try {
                    val phone = url.substringAfter("phone=").substringBefore("&").substringBefore(";").substringBefore("#")
                    val textPart = if (url.contains("text=")) url.substringAfter("text=").substringBefore(";").substringBefore("#") else ""
                    val waUrl = if (phone.isNotEmpty()) "https://wa.me/$phone?text=$textPart" else "https://wa.me/6281260710087"
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)))
                } catch (e2: Exception) { }
            }
            return true
        }
        if (url.startsWith("https://wa.me") || url.startsWith("https://api.whatsapp.com") || url.startsWith("whatsapp://") || url.startsWith("tel:") || url.startsWith("mailto:")) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: Exception) { }
            return true
        }
        return false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_KosMedan)
        super.onCreate(savedInstanceState)

        container = FrameLayout(this)
        setContentView(container)

        webView = WebView(this)
        container.addView(webView)

        val s = webView.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.javaScriptCanOpenWindowsAutomatically = true
        s.setSupportMultipleWindows(true)
        s.allowFileAccess = true
        s.allowContentAccess = true
        s.cacheMode = WebSettings.LOAD_NO_CACHE
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        s.mediaPlaybackRequiresUserGesture = false
        s.userAgentString = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        webView.clearCache(true)
        webView.clearHistory()

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url.toString()

                // FIX WA: Cek dulu link WA / intent://
                if (handleExternalLink(url)) {
                    return true
                }

                // FIX DOMAIN .COM v1.0.4: Link ini WAJIB tetep di dalam APK, jangan mental ke Chrome
                // Kalau mental ke Chrome, link OAuth-nya kepotong -> Google 400 error
                // Cek .com dulu, .my.id tetap ditahan biar redirect lama gak mental
                if (url.contains("kosmedan.com") ||
                    url.contains("kosmedan.my.id") ||
                    url.contains("accounts.google.com") ||
                    url.contains("accounts.google.co.id") ||
                    url.contains("firebaseapp.com") ||
                    url.contains("firebase.com") ||
                    url.contains("googleapis.com") ||
                    url.contains("gstatic.com") ||
                    url.contains("google.com/o/oauth") ||
                    url.contains("auth")) {
                    return false
                }

                // Link luar lainnya buka di browser luar
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    startActivity(intent)
                } catch (e: Exception) { }
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                if (fileChooserParams == null) return false
                return openFilePicker(filePathCallback, fileChooserParams)
            }

            override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message?): Boolean {
                popupWebView = WebView(this@MainActivity)
                popupWebView!!.settings.javaScriptEnabled = true
                popupWebView!!.settings.domStorageEnabled = true
                popupWebView!!.settings.databaseEnabled = true
                popupWebView!!.settings.javaScriptCanOpenWindowsAutomatically = true
                popupWebView!!.settings.setSupportMultipleWindows(true)
                popupWebView!!.settings.allowFileAccess = true
                popupWebView!!.settings.allowContentAccess = true
                popupWebView!!.settings.cacheMode = WebSettings.LOAD_NO_CACHE
                popupWebView!!.settings.userAgentString = webView.settings.userAgentString

                // FIX WA POPUP: Pakai webViewClient yang sama biar popup juga bisa buka WA + Login Google
                popupWebView!!.webViewClient = webView.webViewClient
                popupWebView!!.webChromeClient = object : WebChromeClient() {
                    override fun onShowFileChooser(
                        webView: WebView?,
                        filePathCallback: ValueCallback<Array<Uri>>?,
                        fileChooserParams: FileChooserParams?
                    ): Boolean {
                        if (fileChooserParams == null) return false
                        return openFilePicker(filePathCallback, fileChooserParams)
                    }
                    override fun onCloseWindow(window: WebView?) {
                        super.onCloseWindow(window)
                        closePopup()
                    }
                }

                container.addView(popupWebView!!)

                val transport = resultMsg?.obj as WebView.WebViewTransport
                transport.webView = popupWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onCloseWindow(window: WebView?) {
                super.onCloseWindow(window)
                closePopup()
            }
        }

        // FIX DOMAIN .COM: APK sekarang buka .com, bukan .my.id lagi
        webView.loadUrl("https://www.kosmedan.com")
    }

    private fun closePopup() {
        if (popupWebView != null) {
            container.removeView(popupWebView)
            popupWebView?.destroy()
            popupWebView = null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (popupWebView != null) {
            closePopup()
            return
        }
        if (webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }
}
