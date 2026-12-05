package com.mindkeep.app

import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    companion object {
        private const val MODEL_NAME = "qwen2.5-1.5b-instruct-q4_k_m.gguf"
        private const val MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
        private const val EXPECTED_BYTES = 1_200_000_000L
        init { System.loadLibrary("mindkeep_llama") }
    }

    private lateinit var webView: WebView
    private val worker = Executors.newSingleThreadExecutor()
    private val modelFile: File by lazy { File(File(filesDir, "models"), MODEL_NAME) }

    private external fun nativeLoadModel(path: String): Boolean
    private external fun nativeGenerate(prompt: String, maxTokens: Int): String
    private external fun nativeUnloadModel()

    @Suppress("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(10, 15, 29)
        window.navigationBarColor = android.graphics.Color.rgb(10, 15, 29)
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(LocalAiBridge(), "MindKeepAI")
        webView.loadUrl("file:///android_asset/index.html")
        setContentView(webView)
    }

    private fun js(name: String, vararg args: String) {
        val encoded = args.joinToString(",") { JSONObject.quote(it) }
        runOnUiThread { if (::webView.isInitialized) webView.evaluateJavascript("$name($encoded)", null) }
    }

    private inner class LocalAiBridge {
        @JavascriptInterface fun hasModel(): Boolean = modelFile.isFile && modelFile.length() > 100_000_000L

        @JavascriptInterface fun downloadModel() {
            worker.execute {
                var connection: HttpURLConnection? = null
                val part = File(modelFile.parentFile, "$MODEL_NAME.part")
                try {
                    modelFile.parentFile?.mkdirs()
                    val available = filesDir.usableSpace
                    if (available < EXPECTED_BYTES + 300_000_000L) throw IllegalStateException("فضای خالی کافی نیست؛ حدود ۱٫۵ گیگابایت فضا لازم است.")
                    js("window.onModelStatus", "در حال دانلود مدل حدود ۱٫۱۲ گیگابایتی…")
                    connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20000
                        readTimeout = 60000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "MindKeep-Android")
                    }
                    connection.connect()
                    if (connection.responseCode !in 200..299) throw IllegalStateException("دانلود مدل شروع نشد (HTTP ${connection.responseCode}).")
                    val total = connection.contentLengthLong
                    var copied = 0L
                    connection.inputStream.use { input ->
                        FileOutputStream(part).use { output ->
                            val buffer = ByteArray(1024 * 1024)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                copied += count
                                if (total > 0 && copied % (16L * 1024 * 1024) < buffer.size) {
                                    val percent = (copied * 100 / total).toInt()
                                    js("window.onModelProgress", percent.toString())
                                }
                            }
                            output.fd.sync()
                        }
                    }
                    if (part.length() < 100_000_000L) throw IllegalStateException("فایل دانلودشده کامل نیست.")
                    part.inputStream().use { input ->
                        val magic = ByteArray(4)
                        if (input.read(magic) != 4 || String(magic) != "GGUF") throw IllegalStateException("فایل دانلودشده قالب GGUF معتبر ندارد.")
                    }
                    if (modelFile.exists()) modelFile.delete()
                    if (!part.renameTo(modelFile)) throw IllegalStateException("ذخیره فایل مدل ناموفق بود.")
                    js("window.onModelStatus", "دانلود مدل کامل شد. حالا روی «بارگذاری مدل» بزن.")
                } catch (e: Exception) {
                    part.delete()
                    js("window.onModelStatus", e.message ?: "خطا در دانلود مدل.")
                } finally {
                    connection?.disconnect()
                }
            }
        }

        @JavascriptInterface fun loadModel() {
            worker.execute {
                try {
                    if (!hasModel()) throw IllegalStateException("اول مدل را دانلود کن.")
                    js("window.onModelStatus", "در حال بارگذاری مدل؛ ممکن است کمی طول بکشد…")
                    val ok = nativeLoadModel(modelFile.absolutePath)
                    if (!ok) throw IllegalStateException("بارگذاری مدل ناموفق بود. فضای آزاد و فایل مدل را بررسی کن.")
                    js("window.onModelStatus", "مدل آماده است؛ پردازش روی همین گوشی انجام می‌شود.")
                    js("window.onModelReady")
                } catch (e: Exception) {
                    js("window.onModelStatus", e.message ?: "خطا در بارگذاری مدل.")
                }
            }
        }

        @JavascriptInterface fun generate(action: String, topic: String, text: String) {
            worker.execute {
                try {
                    if (!hasModel()) throw IllegalStateException("مدل هنوز دانلود نشده است.")
                    val task = if (action == "summarize") {
                        "متن زیر را به فارسی روان و دقیق در چند نکته خلاصه کن. فقط خلاصه را برگردان."
                    } else {
                        "از متن زیر یک سؤال آموزشی و پاسخ کوتاه به فارسی بساز. فقط یک JSON معتبر با کلیدهای question و answer برگردان و بیرون JSON چیزی ننویس."
                    }
                    val prompt = "<|im_start|>system\nتو دستیار آموزشی مایندکیپ هستی. پاسخ‌ها را به فارسی ساده و دقیق بنویس. اگر درباره موضوعی مطمئن نیستی، حدس نزن.<|im_end|>\n<|im_start|>user\n$task\nموضوع: $topic\nمتن: $text<|im_end|>\n<|im_start|>assistant\n"
                    js("window.onAiStatus", "در حال تولید پاسخ روی گوشی…")
                    val result = nativeGenerate(prompt, 220)
                    if (result.isBlank()) throw IllegalStateException("مدل پاسخی تولید نکرد؛ دوباره تلاش کن.")
                    js("window.onAiResult", action, result)
                } catch (e: Exception) {
                    js("window.onAiError", e.message ?: "خطای اجرای مدل.")
                }
            }
        }

        @JavascriptInterface fun deleteModel() {
            worker.execute {
                nativeUnloadModel()
                val deleted = !modelFile.exists() || modelFile.delete()
                js("window.onModelStatus", if (deleted) "فایل مدل از گوشی حذف شد." else "حذف فایل مدل ناموفق بود.")
            }
        }
    }

    override fun onDestroy() {
        worker.execute { nativeUnloadModel() }
        worker.shutdown()
        if (::webView.isInitialized) {
            webView.removeJavascriptInterface("MindKeepAI")
            webView.destroy()
        }
        super.onDestroy()
    }
}