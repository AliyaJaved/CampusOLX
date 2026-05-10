package com.example.campusolx

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.campusolx.databinding.ActivityPdfViewerBinding
import java.net.URLEncoder

class PdfViewerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPdfViewerBinding

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPdfViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get PDF URL from intent
        val pdfUrl = intent.getStringExtra("pdfUrl")
        val title = intent.getStringExtra("title") ?: "PDF Viewer"

        if (pdfUrl.isNullOrEmpty()) {
            Toast.makeText(this, "No PDF URL provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.tvTitle.text = title
        binding.backBtn.setOnClickListener { finish() }

        // Convert Google Drive link to viewable format
        val viewUrl = if (pdfUrl.contains("drive.google.com/file/d/")) {
            val fileId = pdfUrl.substringAfter("/d/").substringBefore("/").substringBefore("?")
            "https://drive.google.com/file/d/$fileId/preview"
        } else {
            pdfUrl
        }

        Log.d("PdfViewerActivity", "Loading PDF: $viewUrl")

        // Setup WebView
        binding.webView.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false

            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    binding.progressBar.visibility = View.GONE
                    Log.d("PdfViewerActivity", "Page loaded: $url")
                }

                override fun onReceivedError(view: WebView?, errorCode: Int, description: String?, failingUrl: String?) {
                    super.onReceivedError(view, errorCode, description, failingUrl)
                    binding.progressBar.visibility = View.GONE
                    Log.e("PdfViewerActivity", "Error loading: $description")
                    // Fallback to Google Docs viewer
                    loadWithGoogleDocs(pdfUrl)
                }
            }

            loadUrl(viewUrl)
        }
    }

    private fun loadWithGoogleDocs(pdfUrl: String) {
        try {
            val pdfDownloadUrl = if (pdfUrl.contains("drive.google.com/file/d/")) {
                val fileId = pdfUrl.substringAfter("/d/").substringBefore("/").substringBefore("?")
                "https://drive.google.com/uc?export=download&id=$fileId"
            } else {
                pdfUrl
            }
            val encodedUrl = URLEncoder.encode(pdfDownloadUrl, "UTF-8")
            val viewerUrl = "https://docs.google.com/gview?embedded=1&url=$encodedUrl"
            binding.webView.loadUrl(viewerUrl)
        } catch (e: Exception) {
            Log.e("PdfViewerActivity", "Failed to load with Google Docs", e)
            Toast.makeText(this, "Failed to load PDF", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onBackPressed() {
        if (binding.webView.canGoBack()) {
            binding.webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
