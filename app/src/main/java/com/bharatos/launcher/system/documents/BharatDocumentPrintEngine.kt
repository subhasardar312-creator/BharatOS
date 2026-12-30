package com.bharatos.launcher.system.documents

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * BHARAT OS Module 78: Android Print & Document Service Engine.
 * Integrates genuine Android PrintManager for printing notes, diagnostics,
 * and text/HTML records without simulating printer availability.
 */
object BharatDocumentPrintEngine {

    private fun escapeHtml(raw: String): String = buildString(raw.length) {
        for (ch in raw) when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(ch)
        }
    }

    fun buildSafePrintableHtml(title: String, bodyText: String): String {
        val safeTitle = escapeHtml(title)
        val safeBody = escapeHtml(bodyText).replace("\n", "<br/>")
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <style>
                body { font-family: sans-serif; padding: 24px; color: #111827; line-height: 1.5; }
                h1 { color: #7A1120; border-bottom: 2px solid #D4AF37; padding-bottom: 8px; }
                pre { white-space: pre-wrap; font-family: monospace; font-size: 12px; }
              </style>
            </head>
            <body>
              <h1>$safeTitle</h1>
              <pre>$safeBody</pre>
            </body>
            </html>
        """.trimIndent()
    }

    fun printTextDocument(context: Context, jobName: String, title: String, bodyText: String): Boolean {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        return runCatching {
            val wv = WebView(context)
            wv.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

                override fun onPageFinished(view: WebView?, url: String?) {
                    val adapter = wv.createPrintDocumentAdapter(jobName)
                    pm.print(jobName, adapter, PrintAttributes.Builder().build())
                }
            }
            wv.loadDataWithBaseURL(null, buildSafePrintableHtml(title, bodyText), "text/HTML", "UTF-8", null)
            true
        }.getOrDefault(false)
    }

    fun openDocumentWithSystemViewer(context: Context, uri: Uri, mimeType: String = "application/pdf"): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
